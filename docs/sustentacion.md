# Guion de sustentación

Este documento explica, en lenguaje simple, qué se hizo en cada fase, por qué
se hizo y cómo se comprobó. Las cifras coinciden con el código de esta rama:
Java 25, Spring Boot 4.1.2, PostgreSQL 18, Flyway `V1`→`V18` y **343 pruebas
en verde**. La migración `V19` existe solo en el perfil de prueba.

## Fase 1 — Arquitectura y contratos

### Qué se buscó

Separar la interfaz pública de cada servicio de su implementación para que el
resto del sistema dependa de contratos y no de clases concretas. Las reglas de
negocio debían estar cubiertas por pruebas antes de seguir agregando pantallas.

### Qué cambió

- Los servicios críticos tienen una interfaz `XService` y una implementación
  `XServiceImpl`: autenticación, progreso, matrículas, pagos y catálogo.
- Las dependencias se inyectan por constructor; no hay `@Autowired` en campos.
- `GlobalModelAdvice` delega en `CurrentUserService`, que carga la cuenta y sus
  avisos una sola vez por petición.
- Las entidades no llegan a las vistas: se convierten en `dto`.
- Commons Lang3 normaliza textos y Guava construye el conjunto de lecciones
  completadas.

### Cómo se probó

JUnit 5, AssertJ y Mockito cubren tanto el camino feliz como los rechazos:
correo duplicado, curso premium sin plan, lección fuera de rango, checkout
apagado e identificador repetido. La verificación es
`.\mvnw.cmd -B test`.

### Qué se puede explicar en la demo

1. Un controlador pide `AuthService`, no `AuthServiceImpl`.
2. Spring inyecta la implementación por constructor.
3. Un intento de entrar a `/admin` sin `ROLE_ADMIN` es frenado por la seguridad
   por URL y por método.

## Fase 2 — Seguridad y pruebas sobre datos reales

### Qué se buscó

Que las reglas de acceso se demostraran con la base real, sin depender de datos
sembrados a mano en la máquina de quien corre las pruebas.

### Qué cambió

- `@EnableMethodSecurity` y `@PreAuthorize("hasRole('ADMIN')")` en los
  controladores administrativos.
- BCrypt para claves, CSRF en todos los formularios, remember-me de 14 días,
  cookie `HttpOnly` con `SameSite=Lax` y límite de intentos por IP.
- Correo único sin distinguir mayúsculas (`unique index lower(email)`).
- Perfil `test` con `application-test.yml`: Surefire fija
  `spring.profiles.active=test` y apunta el datasource a
  `jdbc:postgresql://localhost:5433/mundo_manitas_test`. Un `DATABASE_URL`
  externo no desvía la suite.
- `V19__test_fixtures.sql` siembra, solo en ese perfil, la cuenta premium, los
  cursos `python` y `redes`, una matrícula y siete ítems sin progreso.
- `scripts/reset-test-db.ps1` recrea la base de prueba en un comando; la clave
  de postgres se lee de `POSTGRES_PASSWORD`.

### Cómo se probó

`TestFixturesTest` comprueba que las pruebas de render y de seguridad tengan
datos deterministas, que no se use la base de la aplicación y que los fixtures
no revivan los cursos ni las imágenes prohibidas compartiendo la misma lista de
textos con `FakeDatosCleanupTest`. Primero falló por el usuario ausente y, al
reforzar la guarda, por `/img/cursos/`; pasó al corregir los fixtures. La suite
completa termina en **343 pruebas, 0 fallos** desde una base recién creada.

### Qué se puede explicar en la demo

1. Borrar y recrear `mundo_manitas_test` con `reset-test-db.ps1`.
2. Correr `.\mvnw.cmd test` y mostrar el resultado: 343/343.
3. Mostrar que los siete ítems y la matrícula salen de Flyway, no de un script
   manual.

## Fase 3 — Monitoreo y logs

### Qué se buscó

Responder “qué pasó” sin mirar la base ni exponer secretos.

### Qué cambió

- Cada petición recibe un `requestId` que aparece en el log y en la respuesta.
- Logs con niveles por paquete, rotación por tamaño y días, sin correos,
  contraseñas, tokens ni claves.
- Actuator expone `health`, `info`, `metrics` y `prometheus`, protegidos con la
  cuenta ADMIN o con un usuario propio si se define `MONITOR_PASSWORD`.
- Health indicator `payments`: informa `UNKNOWN` cuando la pasarela no está
  configurada, no `DOWN`.
- Contadores `mundomanitas_*` para checkouts, pagos, matrículas y certificados.
- Ejemplos de Prometheus, alertas y Grafana en `ops/monitoring/`; el detalle en
  `docs/plan-de-monitoreo.md`.

### Cómo se probó

Pruebas para el filtro de `requestId`, los contadores, los health indicators y
el acceso a Actuator: sin credenciales, los cuatro endpoints devuelven `401`.

### Qué se puede explicar en la demo

1. Mostrar una respuesta con su header `X-Request-Id`.
2. Buscar ese id en el log y explicar que no expone datos personales.
3. Llamar a `/actuator/prometheus` sin credenciales: debe fallar.

## Fase 4 — Mantenimiento, backups y cron

### Qué se buscó

Poder recuperar la base sin depender de memoria y que la programación del
backup quede versionada y visible en el código, no en la configuración del
equipo.

### Qué cambió

- `scripts/backup-db.ps1` genera backups lógicos con `pg_dump`, calcula un
  checksum SHA-256 y conserva 14 días.
- `scripts/restore-db.ps1` exige `-ConfirmRestore`, valida el checksum y
  restaura con `pg_restore` en una transacción.
- `scripts/test-backup-restore.ps1` prueba el ciclo completo en un schema
  temporario, sin tocar las tablas de la aplicación.
- `BackupScheduler` usa `@Scheduled(cron = "${app.backup.cron}")`, por defecto
  `0 0 3 * * *` (03:00 diario), y delega en `backup-db.ps1`. La contraseña se
  hereda de `DB_PASSWORD`: nunca viaja en argumentos ni aparece en logs.
- `BackupSchedulingConfig` activa `@EnableScheduling` solo cuando
  `APP_BACKUP_ENABLED=true`. En el perfil `test` el cron queda apagado.
- Los `.dump` y la carpeta `backups/` se ignoran para no versionar archivos
  sensibles.

### Cómo se probó

`BackupSchedulerTest` verifica el parseo de `DATABASE_URL`, el comando sin
secretos, la anotación `@Scheduled` y que el perfil de prueba no registre el
bean. La prueba real de restauración se ejecuta con
`.\scripts\test-backup-restore.ps1`. El cron y su verificación están en
`docs/plan-de-cron.md` y `docs/plan-de-backups.md`; `package` genera el JAR.

### Qué se puede explicar en la demo

1. Mostrar el `.dump` y su `.sha256` generados por el script.
2. Explicar que la restauración pide confirmación y valida el checksum.
3. Mostrar el `@Scheduled`, su cron de las 03:00 y el log del último backup.
