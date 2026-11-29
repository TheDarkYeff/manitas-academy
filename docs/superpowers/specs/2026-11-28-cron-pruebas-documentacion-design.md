# Diseño: cron de backups, pruebas reproducibles y documentación alineada

Fecha: 2026-11-28
Rama: `César_Uribe_2`

## Intención

Cerrar tres brechas detectadas en la auditoría de sustentación:

1. No existe ningún cron job para el backup de PostgreSQL.
2. `mvnw test` depende de datos sembrados a mano; en una base limpia fallan 7 pruebas.
3. La documentación no coincide con el código (57 pruebas, V6, “335/335 en verde”).

## Objetivos

- Programar un backup diario con `@Scheduled` que invoque el `backup-db.ps1` existente.
- Lograr que `.\mvnw.cmd -B test` termine en verde después de crear una BD de prueba vacía.
- Dejar documentación coherente con el estado real: 335 pruebas, migraciones V1→V18, perfil de prueba y cron.

## No objetivos

- CI/CD, Render, autoría de commits, intérprete LSP, subtítulos propios ni despliegue de Prometheus/Grafana.

## Restricciones

- PostgreSQL real en `localhost:5433`, usuario/base de la app `mundo_manitas` / `mundo_manitas_app`.
- Las migraciones V1→V18 no se editan: cambiaría el checksum de Flyway.
- Los tests siguen usando PostgreSQL real, no H2.
- No se versionan contraseñas ni archivos `.dump`.

## Approaches considerados

### Pruebas reproducibles

- **Elegido:** perfil `test` + migración Flyway solo de test (`V19__test_fixtures.sql`) + `scripts/reset-test-db.ps1`. Es fiel a PostgreSQL, no agrega dependencias y se puede verificar en esta máquina.
- Descartado: **Testcontainers**. Requiere Docker y no se puede verificar aquí.
- Descartado: **H2**. Las migraciones usan `gen_random_uuid()`, `timestamptz`, índices parciales y otras particularidades de PostgreSQL.

### Cron jobs

- **Elegido:** `@Scheduled` en Spring que llama a `scripts/backup-db.ps1`, con cron y habilitación por propiedades. Queda versionado, es observable en logs y no depende de la máquina más que de PowerShell, que ya usan los scripts actuales.
- Descartado: registro manual con `schtasks`. Depende del equipo y no se ve en el repositorio.

### Documentación

- **Elegido:** actualizar `docs/sustentacion.md`, el apartado de pruebas del README y `docs/plan-de-backups.md`; agregar `docs/plan-de-cron.md`.

## Decisiones de implementación

- `src/test/resources/application-test.yml`: activa la migración de prueba y desactiva el backup automático durante los tests.
- `pom.xml`: Surefire fija `spring.profiles.active=test` y `spring.datasource.url=jdbc:postgresql://localhost:5433/mundo_manitas_test`, para que un `DATABASE_URL` externo no desvíe los tests.
- `src/test/resources/db/test-migration/V19__test_fixtures.sql`: siembra el usuario `luisfernandocastrodamian8@gmail.com` con plan `MONTHLY`, los cursos publicados `python` y `redes`, la matrícula de `redes` y siete ítems (3 videos, 2 ejercicios, 2 materiales) sin progreso.
- `scripts/reset-test-db.ps1`: deja la BD `mundo_manitas_test` limpia y con owner `mundo_manitas`; lee la clave de postgres desde `POSTGRES_PASSWORD`.
- `DatabaseBackupScheduler`: `@Component` condicionado a `app.backup.enabled=true`, con `@Scheduled(cron="${app.backup.cron:0 0 3 * * *}")`. Parsea `DATABASE_URL` para pasar `-DbHost`, `-DbPort` y `-DbName` al script; hereda `DB_PASSWORD` del proceso y nunca lo escribe en logs.
- `@EnableScheduling` se habilita solo cuando el backup está activo, mediante una configuración condicional.
- Prueba nueva: `DatabaseBackupSchedulerTest` valida el parseo de la URL JDBC y la anotación `@Scheduled`; no ejecuta `pg_dump`.

## Verificación aceptada

- `powershell -ExecutionPolicy Bypass -File scripts\reset-test-db.ps1` con `POSTGRES_PASSWORD` definido.
- `.\mvnw.cmd -B test` → 336 pruebas, 0 fallos.
- `.\mvnw.cmd -B -DskipTests package` → BUILD SUCCESS.
- Revisión de que el cron queda documentado y de que no se edita ninguna migración V1→V18.
