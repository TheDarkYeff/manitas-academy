package com.mundomanitas.api.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Scheduled;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrato del backup automático: parametrizado, sin secretos y apagado en tests. */
@SpringBootTest(properties = "app.backup.enabled=false")
@DisplayName("Backup programado")
class BackupSchedulerTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private Environment environment;

    @Test
    @DisplayName("parsea el host, el puerto y la base de una URL JDBC con puerto explícito")
    void parseaPuertoExplicito() {
        BackupScheduler.ParsedUrl url =
                BackupScheduler.parse("jdbc:postgresql://localhost:5433/mundo_manitas_app");

        assertThat(url).isEqualTo(new BackupScheduler.ParsedUrl(
                "localhost", 5433, "mundo_manitas_app"));
    }

    @Test
    @DisplayName("usa el puerto 5432 cuando la URL no lo indica y descarta la query")
    void parseaPuertoPorDefecto() {
        BackupScheduler.ParsedUrl url =
                BackupScheduler.parse("jdbc:postgresql://db.example.com/mundo_manitas?sslmode=require");

        assertThat(url).isEqualTo(new BackupScheduler.ParsedUrl(
                "db.example.com", 5432, "mundo_manitas"));
    }

    @Test
    @DisplayName("rechaza una URL que no sea de PostgreSQL")
    void rechazaOtroMotor() {
        assertThatThrownBy(() -> BackupScheduler.parse("jdbc:mysql://localhost/db"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("compone el comando sin pasar la contraseña por argumentos")
    void comandoSinContraseña() {
        BackupScheduler scheduler = new BackupScheduler(
                "./scripts/backup-db.ps1", "./backups",
                "jdbc:postgresql://localhost:5433/mundo_manitas_app");

        List<String> command = scheduler.buildCommand(
                BackupScheduler.parse("jdbc:postgresql://localhost:5433/mundo_manitas_app"));

        assertThat(command).containsSubsequence(
                "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
                "./scripts/backup-db.ps1", "-DbHost", "localhost", "-DbPort", "5433",
                "-DbName", "mundo_manitas_app", "-BackupDir", "./backups");
        assertThat(command).noneMatch(arg -> arg.matches("(?i).*password.*"));
    }

    @Test
    @DisplayName("programa runBackup con un cron configurable por propiedad")
    void runBackupEstaProgramado() throws NoSuchMethodException {
        Method method = BackupScheduler.class.getDeclaredMethod("runBackup");
        Scheduled scheduled = method.getAnnotation(Scheduled.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.cron()).isEqualTo("${app.backup.cron}");
    }

    @Test
    @DisplayName("el perfil de prueba deja el cron desactivado y sin bean scheduler")
    void perfilDePruebaSinBackupAutomatico() {
        assertThat(environment.getProperty("app.backup.enabled")).isEqualTo("false");
        assertThat(context.getBeansOfType(BackupScheduler.class)).isEmpty();
    }
}
