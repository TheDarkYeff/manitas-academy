# Plan del cron de backups

El backup automático vive en la aplicación: `BackupScheduler` tiene un método
`@Scheduled(cron = "${app.backup.cron}")` que llama a `scripts/backup-db.ps1`.
No depende de una tarea programada del equipo ni del cron del servidor, así que
la programación queda versionada junto al código.

## Propiedades

| Variable | Propiedad | Valor por defecto |
|---|---|---|
| `APP_BACKUP_ENABLED` | `app.backup.enabled` | `false` (apagado) |
| `BACKUP_CRON` | `app.backup.cron` | `0 0 3 * * *` (03:00 diario) |
| `BACKUP_SCRIPT` | `app.backup.script` | `./scripts/backup-db.ps1` |
| `BACKUP_DIR` | `app.backup.backup-dir` | `./backups` |
| `DATABASE_URL` | `spring.datasource.url` | `jdbc:postgresql://localhost:5432/mundo_manitas_api` |
| `DB_PASSWORD` | `spring.datasource.password` y contraseña del script | `mundo_manitas` |

`app.backup.enabled` controla dos beans a la vez: `BackupSchedulingConfig`
(`@EnableScheduling`) y el propio `BackupScheduler`. Si está en `false`, no se
crea ninguno y no se programa ninguna tarea. El perfil `test` lo deja en
`false` explícitamente.

La contraseña nunca se pasa como argumento: el scheduler hereda el entorno del
proceso y el script la toma de `DB_PASSWORD`, la copia a `PGPASSWORD` y la limpia
al terminar. Los logs solo informan la base, el código de salida y el número de
líneas de salida del script.

## Activar el cron

```powershell
$env:APP_BACKUP_ENABLED = 'true'
$env:BACKUP_CRON = '0 0 3 * * *'
$env:BACKUP_DIR = '.\backups'
$env:DATABASE_URL = 'jdbc:postgresql://localhost:5433/mundo_manitas_app'
$env:DB_PASSWORD = 'valor-secreto'
.\mvnw.cmd spring-boot:run
```

El valor de `BACKUP_CRON` sigue la sintaxis de cron de Spring de seis Campos:
`segundo minuto hora día mes día-de-la-semana`. El valor por defecto dispara el
backup a las 03:00:00 de cada día.

## Verificar que está activo

- Al arrancar con `APP_BACKUP_ENABLED=true`, el log no debe mostrar errores de
  `@Scheduled` ni de resolución de `${app.backup.cron}`.
- Cada ejecución termina con un mensaje `Backup programado completado para
  <base> (N líneas de salida)` de `com.mundomanitas.api.service.BackupScheduler`.
- Si el script no existe, el método lanza `IllegalStateException` y el error
  aparece en el log con la ruta configurada en `BACKUP_SCRIPT`.
- Si `pg_dump` falla, el script termina con código distinto de cero y el
  scheduler lanza `IllegalStateException` con ese código.
- Sin backup programado, `BackupSchedulerTest.perfilDePruebaSinBackupAutomatico`
  comprueba que el contexto de test no contiene el bean.

## Probar el backup manualmente

No hace falta esperar a las 03:00:

```powershell
$env:DB_PASSWORD = 'valor-secreto'
.\scripts\backup-db.ps1 -BackupDir .\backups
.\scripts\test-backup-restore.ps1
```

El primer comando genera el `.dump` y su `.sha256`; el segundo prueba el ciclo
completo de restauración en un schema temporario. El detalle está en
[`plan-de-backups.md`](plan-de-backups.md).

## Pruebas automatizadas

`BackupSchedulerTest` cubre el parseo de la URL JDBC (puerto explícito, puerto
por defecto y motor no PostgreSQL), el comando sin argumentos con `password`,
la anotación `@Scheduled` y la ausencia del bean en el perfil de prueba. Para
correrlas:

```powershell
$env:POSTGRES_PASSWORD = '<clave-de-postgres>'
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\reset-test-db.ps1
.\mvnw.cmd -B -Dtest=BackupSchedulerTest test
```
