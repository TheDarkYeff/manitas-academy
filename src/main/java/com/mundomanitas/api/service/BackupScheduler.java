package com.mundomanitas.api.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Backup lógico diario invocado desde el propio arranque de Spring.
 *
 * <p>La contraseña nunca se escribe en los argumentos ni en los logs: el
 * proceso hijo hereda el entorno y {@code backup-db.ps1} la toma de
 * {@code DB_PASSWORD}.</p>
 */
@Component
@ConditionalOnProperty(prefix = "app.backup", name = "enabled", havingValue = "true")
public class BackupScheduler {

    private static final Logger log = LoggerFactory.getLogger(BackupScheduler.class);
    private static final String JDBC_PREFIX = "jdbc:postgresql://";

    private final String script;
    private final String backupDir;
    private final String databaseUrl;

    public BackupScheduler(
            @Value("${app.backup.script}") String script,
            @Value("${app.backup.backup-dir}") String backupDir,
            @Value("${DATABASE_URL:jdbc:postgresql://localhost:5432/mundo_manitas_api}") String databaseUrl) {
        this.script = script;
        this.backupDir = backupDir;
        this.databaseUrl = databaseUrl;
    }

    /** Datos de conexión que el script necesita; la contraseña se hereda del entorno. */
    public record ParsedUrl(String host, int port, String dbName) {
    }

    /** Convierte una URL JDBC de PostgreSQL en host, puerto y base de datos. */
    static ParsedUrl parse(String jdbcUrl) {
        if (jdbcUrl == null || !jdbcUrl.startsWith(JDBC_PREFIX)) {
            throw new IllegalArgumentException("DATABASE_URL debe ser una URL JDBC de PostgreSQL");
        }

        URI uri;
        try {
            uri = URI.create(jdbcUrl.substring("jdbc:".length()));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("DATABASE_URL inválida", e);
        }
        if (!"postgresql".equals(uri.getScheme()) || uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("DATABASE_URL debe incluir esquema postgresql y host");
        }

        String path = uri.getPath();
        String dbName = path == null ? "" : path.replaceFirst("^/", "");
        if (dbName.isBlank()) {
            throw new IllegalArgumentException("DATABASE_URL debe incluir el nombre de la base");
        }
        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        return new ParsedUrl(uri.getHost(), port, dbName);
    }

    /** Comando delegado en el script versionado, sin secretos en la línea de comandos. */
    List<String> buildCommand(ParsedUrl url) {
        return List.of(
                "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass",
                "-File", script,
                "-DbHost", url.host(),
                "-DbPort", String.valueOf(url.port()),
                "-DbName", url.dbName(),
                "-BackupDir", backupDir);
    }

    /** Tarea programada: por defecto diaria a las 03:00 según {@code app.backup.cron}. */
    @Scheduled(cron = "${app.backup.cron}")
    public void runBackup() {
        Path scriptPath = Path.of(script);
        if (!Files.isRegularFile(scriptPath)) {
            throw new IllegalStateException("No existe el script de backup: " + script);
        }

        ParsedUrl url = parse(databaseUrl);
        List<String> command = buildCommand(url);
        int lines = 0;
        int exit;
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                while (reader.readLine() != null) {
                    lines++;
                }
            }
            exit = process.waitFor();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo ejecutar el backup de " + url.dbName(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Backup interrumpido para " + url.dbName(), e);
        }

        if (exit != 0) {
            throw new IllegalStateException("El script de backup terminó con código " + exit);
        }
        log.info("Backup programado completado para {} ({} líneas de salida)", url.dbName(), lines);
    }
}
