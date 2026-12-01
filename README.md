<div align="center">

<img src="docs/img/logo-mundo-manitas.png" alt="Mundo Manitas: un globo con manos en Lengua de Señas y el nombre de la marca" width="420">

### Cursos de tecnología en Lengua de Señas Peruana

Aprende a tu ritmo, con intérprete y subtítulos en cada clase.

<br>

![Java 25](https://img.shields.io/badge/Java-25-0d0d0d)
![Spring Boot 4.1.2](https://img.shields.io/badge/Spring_Boot-4.1.2-0d0d0d)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-3-0d0d0d)
![PostgreSQL 18](https://img.shields.io/badge/PostgreSQL-18-0d0d0d)
![Flyway](https://img.shields.io/badge/Flyway-migraciones-0d0d0d)
![Tests](https://img.shields.io/badge/tests-421_en_verde-00a63e)

</div>

---

## Qué es

Mundo Manitas es una plataforma de cursos de tecnología pensada para personas
sordas usuarias de Lengua de Señas Peruana (LSP). Cada curso combina video,
intérprete en LSP y subtítulos revisados para que el contenido se entienda sin
depender del audio.

El repositorio es el sitio completo: portada, catálogo, fichas de curso, páginas
legales, cuentas reales, panel del estudiante, panel administrativo y el diseño
documentado. Es una aplicación **monolítica** con Spring Boot que genera el HTML
en el servidor; no hay frontend aparte.

## Qué incluye

- **Portada** con video, curso destacado y acciones que abren el modal de cuenta.
- **Catálogo** de cursos reales de PostgreSQL, con búsqueda y filtros por área.
- **Cuentas** con registro, acceso, cierre de sesión, BCrypt, CSRF y
  remember-me de 14 días.
- **Panel del estudiante** con sus cursos, avance por ítem, certificados y datos
  de la cuenta.
- **Panel administrativo** con usuarios, cursos, módulos por curso, videos,
  ejercicios, certificados, reportes, monitoreo, auditoría y configuración.
- **Temario estructurado**: módulos, secciones e ítems (`VIDEO`, `VIDEO_LSP`,
  `MATERIAL` y `EJERCICIO`), sílabo y recursos descargables.
- **Membresías** con pagos únicos por tarjeta mediante Mercado Pago Checkout API (API Pagos), confirmación en servidor e historial. Requiere configurar credenciales.
- **Correos** de bienvenida y restablecimiento de contraseña con Resend.
- **Accesibilidad**: teclado, foco visible, movimiento reducido y contraste AA.

## Membresías

Crear la cuenta es gratis y sin tarjeta; el cobro de la membresía se habilita
dentro de la cuenta. Cada tarjeta separa lo que **incluye** de lo que **no
incluye**.

| Plan | Costo | Qué incluye |
|---|---|---|
| **Gratis** | Sin costo | Cursos gratuitos, intérprete en LSP, subtítulos revisados y progreso guardado |
| **Mensual** | S/ 29 al mes | Todo el catálogo, certificado por curso, cursos nuevos y cancelación libre |
| **Anual** | S/ 290 al año | Todo lo del mensual, 12 meses continuos y precio fijo (equivale a S/ 24,17 al mes) |

El plan anual es el destacado: se pagan diez meses y se usan doce. Los tres
botones abren el modal de registro sobre la misma página.

![Los tres planes con lo que incluye y lo que no incluye](docs/img/membresia.jpg)

## Paneles

### Configurar Mercado Pago

La aplicación usa Card Payment Brick y `POST /v1/payments` (API Pagos), según
la aplicación de la captura: User ID `2920035809`, aplicación `376933370671413`.
Estos identificadores no sustituyen las credenciales. Configura en el entorno del servidor:

En desarrollo puedes completar las tres claves en `.env` (ignorado por Git) y
cargarlo en PowerShell antes de arrancar. El script no ejecuta el contenido del archivo:

```powershell
. .\scripts\load-env.ps1
.\mvnw.cmd spring-boot:run
```

### Neon (Postgres y Object Storage)

El proyecto incluye `neon.ts` y `.neon` para el proyecto de Neon. El CLI se
autentica con `NEON_API_KEY` desde `.env` (no hace falta `neon login`):

```powershell
# Pega tu API key de Neon (napi_...) en NEON_API_KEY dentro de .env
neon deploy -y        # crea el bucket "uploads" y escribe DATABASE_URL/AWS_* en .env
.\scripts\start-all.ps1
```

`start-all.ps1` carga `.env`, despliega si falta `DATABASE_URL`, compila y
arranca en `http://localhost:8080`. Para forzar el despliegue:
`.\scripts\start-all.ps1 -Deploy`.

Variables que usa la app:

| Variable | Uso | Origen |
|---|---|---|
| `NEON_API_KEY` | Autenticar el CLI de Neon | Neon Console → API keys |
| `DATABASE_URL` | Postgres (pooled) | `neon deploy` |
| `DATABASE_URL_UNPOOLED` | Migraciones Flyway | `neon deploy` |
| `NEON_STORAGE_ACCESS_KEY_ID`, `NEON_STORAGE_SECRET_ACCESS_KEY` | Object Storage (Vercel reserva `AWS_*`; en local sirven `AWS_ACCESS_KEY_ID`/`AWS_SECRET_ACCESS_KEY`) | Vercel / `neon deploy` |
| `NEON_STORAGE_ENDPOINT`, `NEON_STORAGE_REGION` | Object Storage (o `AWS_ENDPOINT_URL_S3`/`AWS_REGION` en local) | `vercel.json` / `neon deploy` |
| `NEON_BUCKET` | Bucket declarado en `neon.ts` | `.env` (`uploads`) |
| `APP_NEON_ENABLED` | Activa la conexión JDBC de Neon | `.env` (`true`) |
| `APP_STORAGE_DRIVER` | `local` o `s3` | `.env` (`s3`) |

Sin `APP_NEON_ENABLED=true` la app usa el PostgreSQL local y los archivos en
`uploads/`. Las pruebas usan siempre el perfil `test` y su base local.

También puedes definir las variables directamente:

```powershell
$env:MERCADOPAGO_PUBLIC_KEY = 'tu-public-key'
$env:MERCADOPAGO_ACCESS_TOKEN = 'tu-access-token'
$env:MERCADOPAGO_WEBHOOK_SECRET = 'tu-secreto-de-webhooks'
```

En Mercado Pago, configura el evento **Pagos** con la URL pública HTTPS
`https://tu-dominio/webhooks/mercadopago`. Copia su secreto de firma al entorno.
El Access Token y el secreto se usan únicamente en el servidor; no los subas al repositorio.
Para otra cuenta (incluida una cuenta de prueba), configura también
`MERCADOPAGO_COLLECTOR_ID` y `MERCADOPAGO_APPLICATION_ID` con sus identificadores.
El application ID es metadato de configuración; la autenticación de la API usa el Access Token.

Reinicia la aplicación: Flyway aplicará `V23__mercadopago.sql` y aparecerán los
botones en `/panel/facturacion` en cuanto estén `MERCADOPAGO_PUBLIC_KEY` y
`MERCADOPAGO_ACCESS_TOKEN`. El secreto de webhooks es opcional para probar el
formulario: sin él, cada cobro se confirma al terminar el pago, pero los pagos
pendientes ya no se actualizan solos. Configúralo en producción. Los importes se
fijan en servidor: mensual S/ 29 y anual S/ 290, en PEN, con un solo pago y sin
renovación automática. La tarjeta se tokeniza en el SDK de Mercado Pago; no se
almacena el token ni el número de tarjeta.

Antes de producción, prueba con las credenciales y tarjetas de prueba de Mercado
Pago: aprobación, rechazo, pago pendiente, notificación repetida y reintento de
la misma operación. Verifica que el historial y el período se actualicen solo
una vez. Cada intento local tiene una clave de idempotencia estable; si falla
la red, reintenta ese formulario antes de iniciar otra compra. Un pago pendiente
se confirma mediante webhook, incluso después de cerrar el navegador.

Los reembolsos completos y contracargos marcan el pago como reembolsado; si
corresponde al período vigente lo desactivan. Los reembolsos de períodos anteriores
con renovaciones posteriores y los reembolsos parciales requieren revisión administrativa.
No se generan reembolsos desde esta aplicación.

Referencias: [envío de pagos](https://www.mercadopago.com.pe/developers/es/docs/checkout-bricks/card-payment-brick/payment-submission),
[formulario de tarjeta](https://www.mercadopago.com.pe/developers/es/docs/checkout-bricks/card-payment-brick/default-rendering),
[firma de webhooks](https://www.mercadopago.com.pe/developers/en/docs/checkout-api-payments/additional-content/your-integrations/notifications/webhooks).

### Estudiante

Al iniciar sesión se entra directo a `/panel`. Reúne el próximo curso, los cursos
disponibles, el progreso, los certificados y los datos de la cuenta. A los cursos
se entra por `/panel/cursos` y el temario guarda el avance ítem por ítem.

![Panel del estudiante con el curso siguiente y el progreso](docs/img/panel.jpg)

### Administrativo

`/admin` es el inicio del panel y muestra KPIs, actividad, cursos populares,
usuarios recientes, gestión rápida y estado del sistema. La barra lateral lleva a
usuarios, cursos, módulos, videos, ejercicios, certificados, reportes, monitoreo,
auditoría y configuración.

En **Módulos** primero se elige un curso y después se listan solo sus módulos,
con su posición y las acciones de ordenar, editar o eliminar. En el temario de
cada curso se cargan secciones, ítems, sílabo y recursos, y se publica o
despublica el contenido.

**Monitoreo** es una consola operativa con reloj en vivo, sondeo cada 2 segundos,
CPU y memoria reales del proceso, KPIs con tendencia, tráfico, latencias
p50/p95/p99, mapa de calor por minuto, respuestas recientes, rutas calientes,
caídas con su `requestId` y actividad de PostgreSQL. La vista consulta
`/admin/api/monitoreo`; el JSON sale del buffer de peticiones del servidor, no de
un `fetch` a Actuator desde el navegador.

![Inicio del panel administrativo con KPIs y actividad reciente](docs/img/admin-inicio.jpg)

| Módulos por curso | Configuración |
|---|---|
| ![Módulos del curso elegido con sus acciones](docs/img/admin-modulos.jpg) | ![Integraciones, plataforma y cuenta en una tarjeta](docs/img/admin-configuracion.jpg) |

![Reportes con indicadores y gráficos de tamaño contenido](docs/img/admin-reportes.jpg)

## Capturas

![Portada de Mundo Manitas en escritorio](docs/img/portada.jpg)

![Catálogo de cursos con filtros por área](docs/img/catalogo.jpg)

![Inicio de sesión en modo oscuro](docs/img/login-oscuro.png)

<p align="center">
  <img src="docs/img/portada-movil.jpg" alt="Portada en un teléfono" width="290">
  <img src="docs/img/panel-movil.jpg" alt="Panel en un teléfono" width="290">
</p>

## Producción en Vercel

**https://manitas-academy.vercel.app/**

Vercel está pensado para funciones serverless, pero este proyecto se despliega
como **contenedor** (`"framework": "container"` en `vercel.json`). Vercel
construye `Dockerfile.vercel`: Maven compila el JAR de Spring Boot y la imagen
final lo ejecuta con `java -jar /app/api.jar` escuchando en `$PORT` (80). El
estado vive en PostgreSQL/Neon y Object Storage, no en el contenedor.

![Portada de Mundo Manitas en producción](docs/img/produccion-vercel.png)

El detalle del build, las variables de entorno y los problemas comunes está en
[`docs/despliegue-vercel.md`](docs/despliegue-vercel.md).

## Stack

| Pieza | Tecnología |
|---|---|
| Lenguaje | Java 25 |
| Framework | Spring Boot 4.1.2 (MVC + Security + Validation) |
| Vistas | Thymeleaf, HTML, CSS y JavaScript sin frameworks |
| Base de datos | PostgreSQL 18 |
| Migraciones | Flyway (`ddl-auto: validate`) |
| Build | Maven con wrapper incluido |
| Pruebas | JUnit 5 + AssertJ + Mockito (421 pruebas) |
| Métricas | Spring Boot Actuator + Micrometer/Prometheus |
| Iconos | Lucide local en `static/vendor/` |

## Requisitos

| Herramienta | Versión | Cómo verificar |
|---|---|---|
| JDK | 25 | `java -version` |
| PostgreSQL | 18 | `Get-Service postgresql-x64-18` |
| Maven | no hace falta | se usa `.\mvnw.cmd` |

Si tu `java` por defecto es otro:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.5.0.2"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

En IntelliJ: `File > Project Structure > Project` → SDK **25**, Language level **25**.

## Base de datos

La base se crea una sola vez; las tablas las crea Flyway al arrancar.

```powershell
& 'C:\Program Files\PostgreSQL\18\bin\psql.exe' -U postgres -h localhost -c "CREATE USER mundo_manitas WITH PASSWORD 'mundo_manitas';"
& 'C:\Program Files\PostgreSQL\18\bin\psql.exe' -U postgres -h localhost -c "CREATE DATABASE mundo_manitas_api OWNER mundo_manitas;"
```

| Dato | Valor por defecto |
|---|---|
| Host y puerto | `localhost:5432` |
| Base | `mundo_manitas_api` |
| Usuario | `mundo_manitas` |
| Contraseña | `mundo_manitas` |

Variables de entorno disponibles: `DATABASE_URL`, `DB_USER`, `DB_PASSWORD` y
`REMEMBER_ME_KEY`.

La migración `V18__admin_inicial.sql` deja creada la cuenta
`admin@damianprint.com` con rol ADMIN desde el primer arranque. La clave se
guarda como hash BCrypt, nunca en texto plano, y no se sobrescribe si la cuenta
ya existe. Es una clave inicial para entrar la primera vez: cámbiala desde
**Mi perfil** después del primer inicio de sesión.

Además, con `ADMIN_PASSWORD` (y opcionalmente `ADMIN_EMAIL`) la app crea al
arrancar otra cuenta ADMIN si no existe; si ya existe con otro rol la promueve,
sin cambiarle la clave. Sin esa variable no se crea ni se modifica ninguna
cuenta adicional.

Las migraciones van de `V1__accounts.sql` a
`V18__admin_inicial.sql`: cuentas, recuperación, cursos e
inscripciones, módulos de cuenta, administración, videos privados, progreso,
publicación, estructura de contenido (módulos, secciones, ítems y sílabo),
documentos descargables, cuestionarios de ejercicios, marcado configurable del
ejercicio, identificador LSP de la cuenta y cuenta administradora inicial.
`V14` no borra las tablas anteriores:
crea `content_items` con `source_type`/`source_id` y los triggers que conservan
videos, ejercicios y progreso ya cargados. Una migración ya ejecutada **no se
edita** (Flyway guarda su checksum); el cambio va en una migración posterior.

### Backup y restauración

Los scripts están en `scripts/` y trabajan con `pg_dump`/`pg_restore` en formato
custom. La contraseña se pasa por `DB_PASSWORD`, nunca se guarda en el repo.

```powershell
$env:DB_PASSWORD = 'valor-secreto'
.\scripts\backup-db.ps1 -BackupDir .\backups   # genera .dump y .sha256
.\scripts\restore-db.ps1 -BackupFile .\backups\mundomanitas_....dump -ConfirmRestore
.\scripts\test-backup-restore.ps1              # prueba real en un schema temporario
```

Los backups se conservan 14 días; la restauración exige `-ConfirmRestore` y
verifica el checksum antes de tocar la base. El detalle está en
[`docs/plan-de-backups.md`](docs/plan-de-backups.md).

### Utilidades

`scripts/java-ratio.ps1` cuenta líneas reales por lenguaje y calcula el
porcentaje de Java del proyecto; con `-Detailed` muestra el detalle por archivo.

## Arrancar

```powershell
.\mvnw.cmd spring-boot:run
```

| URL | Qué es |
|---|---|
| http://localhost:8080 | Sitio |
| http://localhost:8080/admin | Panel administrativo (requiere `ROLE_ADMIN`) |
| http://localhost:8080/actuator/health | Estado de la app y de los pagos (protegido) |

Compilar, probar y ejecutar el JAR:

```powershell
.\mvnw.cmd clean package      # jar en target\api-0.0.1-SNAPSHOT.jar
.\mvnw.cmd test               # 421 pruebas
java -jar target\api-0.0.1-SNAPSHOT.jar
```

## Rutas

| Ruta | Qué muestra |
|---|---|
| `/` | Portada con el curso destacado |
| `/cursos` | Catálogo con búsqueda y filtros por área |
| `/buscar?q=` | Resultados de búsqueda sobre el catálogo |
| `/cursos/{slug}` | Ficha del curso, "Qué incluye" y cursos relacionados |
| `/nosotros` | El proyecto, la misión y el equipo |
| `/panel` | Panel del estudiante (requiere sesión) |
| `/panel/cursos` · `/panel/cursos/{slug}` | Mis cursos y temario del curso |
| `/panel/cursos/{slug}/items/{itemId}/visto` | Solo POST: guarda el avance de un ítem |
| `/panel/certificados` · `/panel/certificados/{slug}` | Certificados obtenidos y descarga |
| `/admin` | Inicio del panel administrativo (`ROLE_ADMIN`) |
| `/admin/cursos/{id}/contenido` | Temario, sílabo y recursos del curso |
| `/admin/modulos?curso={id}` | Módulos de un curso, en orden |
| `/admin/reportes` · `/admin/monitoreo` · `/admin/auditoria` | Reportes, consola operativa y registro |
| `/admin/configuracion` · `/admin/perfil` | Ajustes de la plataforma y cuenta |
| `/terminos` · `/privacidad` | Términos de uso y política de privacidad |
| `/login` | Solo POST: procesa el acceso; la vista es el modal en `/?login` |
| `/registro` | Alta de cuenta (página completa) |
| `/recuperar` · `/restablecer?token=` | Pedir el enlace y elegir la contraseña nueva |
| `/logout` | Cierre de sesión (POST con token CSRF) |
| `/actuator/health` | Estado de la app y de los pagos (protegido) |
| `/actuator/info` · `/actuator/metrics` · `/actuator/prometheus` | Métricas (protegido) |

Las páginas cargan el modal de cuenta como fragmento. Los botones "Iniciar
sesión", "Crear cuenta", "Empezar gratis" y similares llevan `data-auth-open` y
abren el modal sobre la página, sin recargar. No existe página de login:
`GET /login` vuelve a la portada y `/login` solo atiende el POST. `/registro`
sigue siendo una página completa.

Al iniciar sesión —o al terminar el registro, que deja la sesión abierta— se
entra directo al panel según el rol. Si la sesión no existe, `/panel` y `/admin`
redirigen a `/?login`.

## Estructura

```
api/
├── pom.xml                          dependencias
├── mvnw / mvnw.cmd                  Maven
├── Dockerfile / .dockerignore       imagen de despliegue opcional
├── docs/
│   ├── design-system.md             contrato visual, tokens y reglas de detalle
│   ├── git-conventions.md           ramas y mensajes de commit
│   ├── guia-administrador-contenido.md  cómo cargar temario, sílabo y recursos
│   ├── plan-de-backups.md           respaldo y restauración de la base
│   ├── plan-de-cron.md              backup automático con @Scheduled
│   ├── plan-de-monitoreo.md         consola operativa y métricas
│   ├── seguridad-y-rate-limiting.md límites de intentos y cabeceras
│   ├── sustentacion.md              guion de sustentación por fases
│   └── img/                         logo y capturas del README
├── ops/monitoring/                  Prometheus, alertas y panel de Grafana
├── scripts/                         backup, restauración, reset de BD de prueba y conteo de Java
└── src/
    ├── main/
    │   ├── java/com/mundomanitas/api/
    │   │   ├── ApiApplication.java  arranca la aplicación
    │   │   ├── config/              seguridad, beans y arranque del admin
    │   │   ├── controller/          URLs del sitio y del panel
    │   │   ├── dto/                 datos entre capas y vistas
    │   │   ├── exception/           errores propios
    │   │   ├── model/               entidades JPA
    │   │   ├── repository/          consultas a la base
    │   │   ├── security/            usuario autenticado
    │   │   └── service/             reglas de negocio (incluye admin)
    │   └── resources/
    │       ├── application.yml      configuración
    │       ├── db/migration/        SQL versionado (Flyway)
    │       ├── static/              css, js, fuentes, imágenes y vendor
    │       └── templates/
    │           ├── fragments/       cabecera, pie, modal de cuenta e iconos
    │           ├── auth/            registro y recuperación
    │           ├── cursos/          catálogo y detalle
    │           ├── admin/           panel de administración y contenido
    │           ├── student/         panel del estudiante
    │           └── legal/           términos y privacidad
    └── test/java/com/mundomanitas/api/  pruebas
```

La regla de dependencias es `controller → service → repository`, con `model`
debajo. El controlador no consulta el repositorio, el repositorio no tiene reglas
y las entidades no llegan a las vistas: se convierten en `dto`.

## Cuentas y seguridad

- Contraseñas con **BCrypt**; nunca se guarda el texto plano.
- Correo único sin distinguir mayúsculas (`unique index lower(email)`).
- Sesión administrada por Spring Security y remember-me de 14 días.
- **CSRF** activo en todos los formularios, incluido el modal.
- Cabeceras `Referrer-Policy` y `Permissions-Policy`; cookie de sesión
  `HttpOnly` con `SameSite=Lax`.
- Validación en el servidor con Bean Validation y errores por campo.
- Límite de intentos por IP en formularios sensibles (`429` con `Retry-After`);
  el detalle está en
  [`docs/seguridad-y-rate-limiting.md`](docs/seguridad-y-rate-limiting.md).
- El modal envía con `fetch`; sin JavaScript, el mismo formulario funciona como
  POST normal y vuelve a la página con el error.

## Correos y recuperación de contraseña

Los correos salen con **Resend** por su API REST, no por SMTP. Se envían dos:
bienvenida al crear la cuenta y enlace para restablecer la contraseña.

```powershell
$env:RESEND_API_KEY = "re_..."
$env:MAIL_FROM = "Mundo Manitas <hola@tudominio.com>"
$env:APP_BASE_URL = "https://mundomanitas.com"
$env:RESET_MINUTES = "60"
```

| Variable | Para qué | Valor por defecto |
|---|---|---|
| `RESEND_API_KEY` | Clave de Resend | vacía: el correo se omite |
| `MAIL_FROM` | Remitente verificado en Resend | `onboarding@resend.dev` |
| `APP_BASE_URL` | Dominio de los enlaces de los correos | `http://localhost:8080` |
| `RESEND_ENDPOINT` | Raíz de la API (pruebas) | `https://api.resend.com` |
| `RESET_MINUTES` | Vigencia del enlace | `60` |

Sin clave, el registro y el resto del sitio funcionan: el envío se anota en el
log y se omite.

Reglas del restablecimiento:

- El token viaja solo en el correo; en la base queda su **hash SHA-256**.
- Sirve **una vez**, vence a los 60 minutos y el pedido nuevo borra los anteriores.
- La pantalla de `/recuperar` responde igual exista o no la cuenta.
- Al guardar la contraseña se quema el token y se vuelve al inicio con el modal
  en `/?login&reset`.
- La migración es `V2__password_reset.sql`.

## Diseño y accesibilidad

La identidad es **verde `#00FF00`, blanco y negro**, con Tanker en los titulares,
Open Sans en la navegación y el pie, y la tipografía del sistema en el cuerpo. El
contrato completo, los tokens y las reglas de detalle están en
[`docs/design-system.md`](docs/design-system.md).

El sitio respeta `prefers-color-scheme` y el botón de la cabecera alterna claro y
oscuro; la elección queda en `localStorage` y se fija antes de pintar para evitar
el destello blanco. El mismo interruptor funciona en la portada, las páginas
internas y los paneles.

| Claro | Oscuro |
|---|---|
| ![Portada en modo claro](docs/img/portada.jpg) | ![Portada en modo oscuro](docs/img/portada-oscuro.jpg) |
| ![Panel en modo claro](docs/img/panel.jpg) | ![Panel en modo oscuro](docs/img/panel-oscuro.jpg) |

El piso de calidad que se revisa en cada pantalla nueva:

- Enlace "Saltar al contenido" y `:focus-visible` visible en todo.
- Contraste AA: 4.5:1 en texto normal, 3:1 en texto grande y placeholders.
- Todo operable con teclado; los modales atrapan el foco y lo devuelven al cerrar.
- `prefers-reduced-motion` apaga animaciones y realces.
- Hover solo con puntero fino; en táctil no quedan estados pegados.
- Sin rótulos sobre los titulares y sin saltos de nivel en los encabezados.

## Pruebas

La suite usa PostgreSQL real con el perfil `test`. Surefire fija
`spring.profiles.active=test` y el datasource hacia `mundo_manitas_test`, así
que un `DATABASE_URL` del entorno no la desvía a la base de la aplicación.
Para empezar limpio, recrea esa base y corre las pruebas:

```powershell
$env:POSTGRES_PASSWORD='<clave-de-postgres>'
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\reset-test-db.ps1
.\mvnw.cmd test               # 421 pruebas
```

Flyway aplica `V1`→`V18` y, solo en este perfil, `V19__test_fixtures.sql` con
la cuenta, los cursos, la matrícula y los siete ítems que esperan las pruebas
de render.

| Prueba | Qué cubre |
|---|---|
| `ApiApplicationTests` | El contexto arranca con la base y las migraciones |
| `TestFixturesTest` | Perfil `test`: base aislada y datos deterministas sin cursos falsos |
| `BackupSchedulerTest` | Cron `@Scheduled`, URL JDBC, comando sin secretos y scheduler apagado en tests |
| `CursoCatalogTest` | Búsqueda, filtros, slugs y fichas del catálogo |
| `AuthServiceTest`, `ActualUsuarioServiceTest` | Registro y usuario de la sesión |
| `LeccionProgresoServiceTest`, `InscripcionServiceTest`, `CertificadoEmisorServiceTest` | Progreso, matrículas y certificados |
| `PagoServiceTest`, `PagoHealthIndicatorTest` | Checkout, webhook, confirmación y estado de la pasarela |
| `AdminCatalogServiceTest`, `AdminMethodSecurityTest` | CRUD admin y exigencia de `ROLE_ADMIN` |
| `SecurityAccessTest`, `DatosExposureAndRateLimitTest` | Roles, CSRF, cabeceras, cookie `SameSite`, Actuator y límite por IP |
| `InputValidationTest` | Bean Validation, enlaces `https`/YouTube, escape de markup y errores sin 500 |
| `SoftwareFlujoTest` | Componentes, integración y autenticación de un flujo real |
| `CursoContenidoServiceTest`, `CursoContenidoBaseTest` | Temario, edición, orden, borrado, sílabo y progreso |
| `AdminCursoEstructuraFlujoTest`, `AdminContenidoPlantillaTest` | Rutas del panel de contenido y render con datos reales |
| `AdminPanelFlujoTest`, `AdminDesignVistaTest`, `AdminDeleteConfirmationTest` | Listados, diseño, módulos por curso y modales de borrado |
| `AdminPerfilVistaTest`, `AdminSesionPdfVistaTest` | Perfil del admin y temario sin enlace PDF |
| `AccesibilidadVistaTest`, `PanelDialogsRenderTest` | Avisos `aria-live`, foco, ayuda y errores enlazados |
| `EstudianteContenidoFlujoTest`, `EstudianteDashboardVistaTest`, `EstudianteCursoVistaTest` | Panel del alumno, avance real y render contra la matrícula |
| `DashboardPerformanceTest` | Avance del panel en consultas constantes, medido con Hibernate |
| `EstudianteCertificadoServiceTest`, `EstudianteCertificadoVistaTest` | Certificados vigentes, código emitido y revocaciones |
| `AdminCertificadoVistapreviaServiceTest`, `CertificadoPlantillaTest` | Vista previa admin y documento compartido con el alumno |
| `ContrasenaRestablecerServiceTest` | Hash del token, vencimiento, un solo uso y correo |
| `RequestIdFilterTest`, `MonitorServiceTest`, `MonitorRequestFilterTest` | `X-Request-Id`, series reales, latencias y caídas |
| `ActuatorSecurityTest`, `BusinessMetricsTest` | Acceso a Actuator y contadores `mundomanitas_*` |

Resultado de referencia: **421 pruebas declaradas**; las suites focalizadas de
panel, diseño, seguridad y monitoreo se ejecutan en verde. Para correr la suite
completa, recrea primero la base de prueba con
`.\scripts\reset-test-db.ps1` (PostgreSQL en `localhost:5433`). El detalle de
monitoreo está en [`docs/plan-de-monitoreo.md`](docs/plan-de-monitoreo.md).

## Estado

Funciona hoy: portada con video, catálogo real con búsqueda y filtros, fichas de
curso, páginas de nosotros, términos y privacidad, cuentas con sesión,
remember-me y cierre de sesión, membresías con planes e historial de pagos,
panel del estudiante con inscripción, temario de módulos, secciones e ítems,
avance por clase y certificados, panel administrativo con alta, edición, orden y
borrado de contenido, módulos filtrados por curso, sílabo y recursos, reportes,
monitoreo, auditoría, configuración, modo claro/oscuro y correos con Resend.

El contenido se arma en `/admin/cursos/{id}/contenido` y se ve en
`/panel/cursos/{slug}` sin datos de ejemplo: los videos salen de YouTube sin
cookies, los materiales son enlaces `https` y los ejercicios muestran su
consigna. Al hacer clic en una sesión del temario se abre su video a la
izquierda. El registro pregunta si la persona usa LSP; esas cuentas ven solo los
ítems `VIDEO_LSP` cargados desde el panel admin. Los ejercicios se marcan como
vistos con 20/20; con menor puntaje se puede volver a rendir, y el admin puede
pasar el marcado a manual desde `/admin/ejercicios`. La guía de carga está en
[`docs/guia-administrador-contenido.md`](docs/guia-administrador-contenido.md).

El backup puede programarse desde la propia aplicación: con
`APP_BACKUP_ENABLED=true`, un `@Scheduled` invoca `backup-db.ps1` a las 03:00
diarias (`BACKUP_CRON`). Viene apagado por defecto y en el perfil `test`; la
contraseña se hereda de `DB_PASSWORD`. Ver
[`docs/plan-de-cron.md`](docs/plan-de-cron.md).

Falta: intérprete en LSP y subtítulos propios sincronizados dentro del
reproductor; los videos en señas son ítems independientes y la velocidad y el
tamaño de subtítulos son preferencias guardadas, pero YouTube controla su
presentación.

## Para contribuir

1. Leé [`docs/git-conventions.md`](docs/git-conventions.md).
2. Trabajá en una rama `feature/...` o `fix/...`; `main` queda siempre estable.
3. Antes de abrir el merge: `.\mvnw.cmd test` y una mirada al render en 1440 px y
   390 px.
4. Los textos visibles van en español; clases, métodos y nombres de código, en
   inglés.

---

<div align="center">

**Mundo Manitas** · [hola@mundomanitas.com](mailto:hola@mundomanitas.com)

</div>
# test
