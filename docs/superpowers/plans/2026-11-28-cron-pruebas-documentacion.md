# Cron, pruebas reproducibles y documentación alineada — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dejar `mvnw test` en verde desde una BD vacía, programar el backup con `@Scheduled` y alinear la documentación con el código.

**Architecture:** Se agrega un perfil de prueba con una migración Flyway exclusiva de test que siembra los datos que ya esperan los tests. El cron se implementa como un `@Scheduled` condicional que invoca el script `backup-db.ps1` existente, parseando `DATABASE_URL` sin exponer secretos. La documentación se reescribe con las cifras y comandos reales.

**Tech Stack:** Spring Boot 4.1.2, Java 25, Maven wrapper, PostgreSQL 18, Flyway, JUnit 5, AssertJ, PowerShell.

**Spec:** `docs/superpowers/specs/2026-11-28-cron-pruebas-documentacion-design.md`

## Global Constraints

- Rama de trabajo: `César_Uribe_2`.
- No editar migraciones `V1__` a `V18__`: cambiaría el checksum de Flyway.
- La BD de la app es `mundo_manitas_app` en `localhost:5433`; la BD de prueba será `mundo_manitas_test` en el mismo puerto.
- Usuario de BD: `mundo_manitas`; contraseña solo por variable de entorno, nunca en código ni en argumentos de línea de comandos.
- Los textos visibles y la documentación van en español; identificadores de código en inglés.
- El perfil de prueba debe desactivar el backup automático.
- Resultado esperado del suite completo: **336 pruebas, 0 fallos**.

## Review Focus

- **La BD de prueba no debe ser la de la app:** `TestFixturesTest` verifica que el URL de datasource termine en `mundo_manitas_test`.
- **Los fixtures no deben revivir los cursos falsos prohibidos:** `TestFixturesTest` verifica que los títulos sembrados no contengan `Python desde cero` ni los otros textos de `FakeDatosCleanupTest`.
- **El backup no debe ejecutarse durante los tests:** `BackupSchedulerTest` verifica que `app.backup.enabled` es `false` en el perfil de prueba y que no hay bean `BackupScheduler`.
- **La contraseña no debe viajar en la línea de comandos:** `BackupSchedulerTest` verifica que `buildCommand(...)` no contiene ningún argumento con `password`.
- **Una URL JDBC inválida debe fallar rápido:** `BackupSchedulerTest` cubre el caso inválido de `parse(...)`.

---

### Task 1: Pruebas reproducibles con perfil de test y fixtures Flyway

**Files:**
- Create: `scripts/reset-test-db.ps1`
- Create: `src/test/resources/application-test.yml`
- Create: `src/test/resources/db/test-migration/V19__test_fixtures.sql`
- Create: `src/test/java/com/mundomanitas/api/config/TestFixturesTest.java`
- Modify: `pom.xml`

**Interfaces:**
- Consumes: migraciones `V1__…V18__`, repositorios `UsuarioRepository`, `CursoRepository`, `InscripcionRepository`, `ContenidoItemRepository`.
- Produces: BD `mundo_manitas_test` con datos deterministas; propiedad de sistema `spring.profiles.active=test`; 336 pruebas ejecutables.

- [ ] **Step 1: Crear y ejecutar el script de BD de prueba**

Escribir `scripts/reset-test-db.ps1` con parámetros `-PgBin` (por defecto `C:\Program Files\PostgreSQL\18\bin`), `-DbHost localhost`, `-DbPort 5433`, `-DbName mundo_manitas_test` y `-DbOwner mundo_manitas`. Debe leer `$env:POSTGRES_PASSWORD`, usar `psql.exe` con `-v ON_ERROR_STOP=1` y ejecutar `DROP DATABASE IF EXISTS`, luego `CREATE DATABASE ... OWNER ...`. Debe fallar si la variable de entorno no está definida. No debe imprimir la contraseña.

Run:

```powershell
$env:POSTGRES_PASSWORD='<clave-de-postgres>'
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\reset-test-db.ps1
```

Expected: salida con `DROP DATABASE` y `CREATE DATABASE`, código 0.

- [ ] **Step 2: Escribir la prueba que falla**

Crear `TestFixturesTest` con `@SpringBootTest` y `@Transactional`. Inyectar `DataSource` (o `@Value("${spring.datasource.url}")`), `UsuarioRepository`, `CursoRepository`, `InscripcionRepository` y `ContenidoItemRepository`. Afirmar:

- el URL de datasource contiene `mundo_manitas_test`;
- existe `luisfernandocastrodamian8@gmail.com` con `role = STUDENT` y `plan = MONTHLY`;
- existen los cursos con slug `python` y `redes`, ambos con `status = PUBLICADO`;
- sus títulos no contienen `Python desde cero` ni `Redes Neuronales`;
- existe matrícula de ese usuario en `redes`;
- hay exactamente 7 `content_items` en el curso `redes`;
- no hay filas de progreso para esa matrícula.

- [ ] **Step 3: Verificar que falla**

Run: `.\mvnw.cmd -B -Dtest=TestFixturesTest test`

Expected: FAIL por `NoSuchElementException` o conteo 0, antes de crear los fixtures.

- [ ] **Step 4: Agregar perfil, fixtures y configuración de Surefire**

`src/test/resources/application-test.yml`:

```yaml
spring:
  flyway:
    locations: classpath:db/migration,classpath:db/test-migration
app:
  backup:
    enabled: false
```

`V19__test_fixtures.sql` debe ser idempotente (`where not exists`) e insertar:

- usuario `luisfernandocastrodamian8@gmail.com`, `role='STUDENT'`, `plan='MONTHLY'`, hash BCrypt cualquiera válido, `active=true`;
- cursos `python` (free, publicado) y `redes` (premium, publicado), con resumen e `image` no vacíos;
- matrícula del usuario en `redes`;
- para `redes`: 3 módulos (`Sesion 01`, `Sesion 02`, `Sesion 03`), 3 secciones (`Temas de la sesion`), 3 filas en `videos`, 2 filas en `exercises` con `mark_on_quiz=true`, y 2 `content_items` de tipo `MATERIAL`, de modo que los disparadores de V14 generen 5 ítems y el total sea 7; actualizar los ítems generados para asignar `section_id`; cualquier `youtube_id` debe tener 11 caracteres válidos;
- sin filas en `lesson_progress`, `item_progress` ni `quiz_attempts` para esa matrícula.

`pom.xml`: agregar plugin `maven-surefire-plugin` con `systemPropertyVariables`: `spring.profiles.active=test` y `spring.datasource.url=jdbc:postgresql://localhost:5433/mundo_manitas_test`.

- [ ] **Step 5: Verificar que pasa la prueba nueva**

Run: `.\mvnw.cmd -B -Dtest=TestFixturesTest test`

Expected: PASS.

- [ ] **Step 6: Verificar el suite completo**

Run: `.\mvnw.cmd -B test`

Expected: `Tests run: 336, Failures: 0, Errors: 0, Skipped: 0` y BUILD SUCCESS.

- [ ] **Step 7: Commit**

```bash
git add scripts/reset-test-db.ps1 src/test/resources/application-test.yml src/test/resources/db/test-migration/V19__test_fixtures.sql src/test/java/com/mundomanitas/api/config/TestFixturesTest.java pom.xml
git commit -m "test: make suite reproducible from clean database"
```

---

### Task 2: Backup programado con `@Scheduled`

**Files:**
- Create: `src/main/java/com/mundomanitas/api/config/BackupSchedulingConfig.java`
- Create: `src/main/java/com/mundomanitas/api/service/BackupScheduler.java`
- Create: `src/test/java/com/mundomanitas/api/service/BackupSchedulerTest.java`
- Modify: `src/main/resources/application.yml`

**Interfaces:**
- Consumes: `scripts/backup-db.ps1` y propiedades `app.backup.*`.
- Produces: bean `BackupScheduler` solo cuando `app.backup.enabled=true`; método estático `parse(String jdbcUrl)`; método package-private `buildCommand(ParsedUrl url)`.

- [ ] **Step 1: Escribir la prueba que falla**

Crear `BackupSchedulerTest` con pruebas JUnit 5 sin contexto Spring para:

- `BackupScheduler.parse("jdbc:postgresql://localhost:5433/mundo_manitas_app")` devuelve `host=localhost`, `port=5433`, `dbName=mundo_manitas_app`;
- `BackupScheduler.parse("jdbc:postgresql://db.example.com/mundo_manitas?sslmode=require")` devuelve puerto por defecto `5432`;
- `BackupScheduler.parse("jdbc:mysql://localhost/db")` lanza `IllegalArgumentException`;
- `buildCommand(...)` devuelve una lista que contiene `powershell.exe`, `-File`, `backup-db.ps1`, `-DbHost`, `-DbPort`, `-DbName`, `-BackupDir`, y ningún elemento que coincida con `(?i).*password.*`;
- `BackupScheduler.class` tiene anotación `@Scheduled` en el método `runBackup`;
- con `@SpringBootTest(properties={"app.backup.enabled=false"})`, el contexto no contiene beans de tipo `BackupScheduler` y el valor de `app.backup.enabled` es `false`.

- [ ] **Step 2: Verificar que falla**

Run: `.\mvnw.cmd -B -Dtest=BackupSchedulerTest test`

Expected: FAIL de compilación por `BackupScheduler` inexistente.

- [ ] **Step 3: Implementar propiedades y clases**

Agregar a `src/main/resources/application.yml`, dentro de `app`:

```yaml
  backup:
    enabled: ${APP_BACKUP_ENABLED:false}
    cron: ${BACKUP_CRON:0 0 3 * * *}
    script: ${BACKUP_SCRIPT:./scripts/backup-db.ps1}
    backup-dir: ${BACKUP_DIR:./backups}
```

`BackupSchedulingConfig`: `@Configuration`, `@EnableScheduling`, `@ConditionalOnProperty(prefix="app.backup", name="enabled", havingValue="true")`.

`BackupScheduler`: `@Component`, `@ConditionalOnProperty(prefix="app.backup", name="enabled", havingValue="true")`, constructor con `@Value` para las cuatro propiedades y `@Value("${DATABASE_URL:jdbc:postgresql://localhost:5432/mundo_manitas_api}")`. Debe exponer:

- `record ParsedUrl(String host, int port, String dbName)`;
- `static ParsedUrl parse(String jdbcUrl)`, usando `URI` sobre la substring después de `jdbc:` y validando esquema `postgresql`;
- `List<String> buildCommand(ParsedUrl url)`, con `powershell.exe -NoProfile -ExecutionPolicy Bypass -File <script> -DbHost <host> -DbPort <port> -DbName <dbName> -BackupDir <dir>`;
- `@Scheduled(cron = "${app.backup.cron}") public void runBackup()`, que valida que exista el script, ejecuta `ProcessBuilder` heredando el entorno, lee la salida, registra `INFO` sin secretos y lanza `IllegalStateException` si el código de salida no es 0.

- [ ] **Step 4: Verificar que pasa la prueba nueva**

Run: `.\mvnw.cmd -B -Dtest=BackupSchedulerTest test`

Expected: PASS.

- [ ] **Step 5: Verificar el suite completo y el empaquetado**

Run: `.\mvnw.cmd -B test` y luego `.\mvnw.cmd -B -DskipTests package`

Expected: 336 pruebas en verde y BUILD SUCCESS con JAR generado.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/mundomanitas/api/config/BackupSchedulingConfig.java src/main/java/com/mundomanitas/api/service/BackupScheduler.java src/test/java/com/mundomanitas/api/service/BackupSchedulerTest.java src/main/resources/application.yml
git commit -m "feat: schedule daily database backup with @Scheduled"
```

---

### Task 3: Documentación alineada

**Files:**
- Modify: `README.md`
- Modify: `docs/sustentacion.md`
- Modify: `docs/plan-de-backups.md`
- Create: `docs/plan-de-cron.md`

**Interfaces:**
- Consumes: resultados de Tasks 1 y 2.
- Produces: documentación sin cifras obsoletas y con comandos reproducibles.

- [ ] **Step 1: Reescribir `docs/sustentacion.md`**

Reemplazar el documento con fases actuales: arquitectura y contratos, seguridad y pruebas, monitoreo y logs, mantenimiento y backups. Usar cifras reales: Spring Boot 4.1.2, Java 25, Flyway V1→V18, 336 pruebas, perfil `test`, cron diario. Eliminar “57 pruebas” y “migraciones hasta V6”.

- [ ] **Step 2: Actualizar README**

En el comando de pruebas cambiar el comentario a `# 336 pruebas` y agregar:

```powershell
$env:POSTGRES_PASSWORD='<clave-de-postgres>'
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\reset-test-db.ps1
.\mvnw.cmd test
```

En la tabla de pruebas agregar filas para `TestFixturesTest` y `BackupSchedulerTest`. En la sección de estado o mantenimiento mencionar el cron diario y `docs/plan-de-cron.md`.

- [ ] **Step 3: Actualizar planes de backup y cron**

En `docs/plan-de-backups.md`, agregar una sección “Programación automática” que explique `APP_BACKUP_ENABLED=true`, `BACKUP_CRON`, el `@Scheduled` y que la contraseña se hereda de `DB_PASSWORD`.

Crear `docs/plan-de-cron.md` con: propiedades, cron por defecto `0 0 3 * * *`, cómo activarlo, cómo verificarlo en logs y cómo probar el backup manualmente.

- [ ] **Step 4: Verificar que no queden cifras viejas**

Run:

```powershell
git grep -n -E '57 pruebas|migraciones hasta V6|335 de 335' -- README.md docs
```

Expected: sin coincidencias.

- [ ] **Step 5: Commit**

```bash
git add README.md docs/sustentacion.md docs/plan-de-backups.md docs/plan-de-cron.md
git commit -m "docs: align sustentation guide with current code"
```
