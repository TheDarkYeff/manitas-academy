<div align="center">

<img src="docs/img/logo-mundo-manitas.png" alt="Mundo Manitas: un globo con manos en Lengua de Señas y el nombre de la marca" width="420">

### Cursos de tecnología en Lengua de Señas Peruana

Aprendé a tu ritmo, con intérprete y subtítulos en cada clase.

<br>

![Java 25](https://img.shields.io/badge/Java-25-0d0d0d)
![Spring Boot 4.1.2](https://img.shields.io/badge/Spring_Boot-4.1.2-0d0d0d)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-3-0d0d0d)
![PostgreSQL 18](https://img.shields.io/badge/PostgreSQL-18-0d0d0d)
![Flyway](https://img.shields.io/badge/Flyway-migraciones-0d0d0d)
![Tests](https://img.shields.io/badge/tests-10_en_verde-00a63e)

</div>

---

## Qué es

Mundo Manitas es una plataforma de cursos de tecnología pensada para personas
sordas usuarias de Lengua de Señas Peruana (LSP). Cada curso combina video,
intérprete en LSP y subtítulos revisados, para que el contenido se entienda sin
depender del audio.

El repositorio es el sitio completo: portada, catálogo, fichas de curso, páginas
legales, cuentas reales y el diseño documentado. Es una aplicación **monolítica**
con Spring Boot que genera el HTML en el servidor; no hay frontend aparte ni API
pública todavía.

- **Portada** con video, curso destacado y llamadas a la acción que abren el
  modal de cuenta.
- **Catálogo** de seis cursos con búsqueda por texto y filtros por área.
- **Cuentas** con registro, inicio y cierre de sesión, BCrypt y CSRF.
- **Legal**: términos y privacidad con índice lateral.
- **Accesibilidad**: teclado, foco visible, movimiento reducido y contraste AA.

## Capturas

![Portada de Mundo Manitas en escritorio](docs/img/portada.jpg)

![Catálogo de cursos con filtros por área](docs/img/catalogo.jpg)

<p align="center">
  <img src="docs/img/portada-movil.jpg" alt="Portada en un teléfono" width="290">
</p>

---

## Stack

| Pieza | Tecnología |
|---|---|
| Lenguaje | Java 25 |
| Framework | Spring Boot 4.1.2 (MVC + Security + Validation) |
| Vistas | Thymeleaf, HTML, CSS y JavaScript sin frameworks |
| Base de datos | PostgreSQL 18 |
| Migraciones | Flyway (`ddl-auto: validate`) |
| Build | Maven con wrapper incluido |
| Pruebas | JUnit 5 + AssertJ (10 pruebas) |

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

Se pueden pisar con variables de entorno: `DATABASE_URL`, `DB_USER`,
`DB_PASSWORD` y `REMEMBER_ME_KEY`.

La migración vigente es `V3__password_reset.sql`. `V1` crea usuarios, roles,
preferencias de accesibilidad y el trigger de `updated_at`; `V2` deja la cuenta
de demostración; `V3` agrega los enlaces de recuperación de contraseña (solo se
guarda el hash del token). Una migración ya ejecutada **no se edita** (Flyway
guarda su checksum); el cambio va en la versión siguiente.

## Correo

La plataforma usa la cuenta **`mundomanitas2026@gmail.com`** para mandar el
correo de bienvenida y los enlaces de recuperación. El envío sale por Gmail
SMTP (`smtp.gmail.com:587`, STARTTLS) y el backend es Java puro
(`spring-boot-starter-mail`): no hay servicio externo ni Node.

Gmail no acepta la contraseña normal desde una aplicación. Hace falta una
**contraseña de aplicación**:

1. Entrar a la cuenta y activar la **verificación en 2 pasos**.
2. Ir a <https://myaccount.google.com/apppasswords>.
3. Crear una contraseña para "Mundo Manitas" (16 caracteres) y copiarla.

Después se define antes de arrancar:

```powershell
$env:MAIL_PASSWORD = "abcd efgh ijkl mnop"   # la de 16 caracteres
$env:APP_URL = "https://mundomanitas.com"    # base de los enlaces del correo
.\mvnw.cmd spring-boot:run
```

| Variable | Para qué |
|---|---|
| `MAIL_PASSWORD` | Contraseña de aplicación de Gmail. **Nunca va al repositorio.** |
| `MAIL_USERNAME` | Cuenta que envía. Por defecto `mundomanitas2026@gmail.com`. |
| `MAIL_FROM` / `MAIL_FROM_NAME` | Remitente visible. |
| `APP_URL` | Dominio público para armar los enlaces del correo. |

Sin `MAIL_PASSWORD`, la app **no se rompe**: `EmailService` queda en modo
consola y escribe en el log el destinatario, el asunto y el enlace. Sirve para
probar el flujo completo sin credenciales. Un fallo de SMTP tampoco corta el
registro ni la recuperación: se registra y la operación sigue.

## Arrancar

```powershell
.\mvnw.cmd spring-boot:run
```

| URL | Qué es |
|---|---|
| http://localhost:8080 | Sitio |
| http://localhost:8080/actuator/health | Estado de la app y de la base |

Compilar y probar:

```powershell
.\mvnw.cmd clean package      # jar en target\api-0.0.1-SNAPSHOT.jar
.\mvnw.cmd test               # 33 pruebas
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
| `/terminos` | Términos de uso |
| `/privacidad` | Política de privacidad |
| `/login` | Inicio de sesión (página completa) |
| `/registro` | Alta de cuenta (página completa) |
| `/recuperar` | Pedir el enlace de recuperación por correo |
| `/recuperar/{token}` | Elegir contraseña nueva con el enlace del correo |
| `/logout` | Cierre de sesión (POST con token CSRF) |
| `/actuator/health` · `/actuator/info` | Estado de la aplicación |

Las páginas del sitio cargan el modal de cuenta como fragmento. Los botones
"Iniciar sesión", "Crear cuenta", "Empezar gratis", "Crear mi cuenta" y "Crear
cuenta gratis" llevan `data-auth-open` y abren el modal sobre la página con el
fondo difuminado, sin recargar. `/login` y `/registro` siguen funcionando como
páginas completas: si el JavaScript no corre, los enlaces llevan ahí.

## Estructura

```
api/
├── pom.xml                          dependencias
├── mvnw / mvnw.cmd                  Maven
├── skills-lock.json                 skills del agente, fijadas por commit
├── docs/
│   ├── design-system.md             contrato visual y reglas de detalle
│   ├── git-conventions.md           ramas y mensajes de commit
│   └── img/                         logo y capturas del README
└── src/
    ├── main/
    │   ├── java/com/mundomanitas/api/
    │   │   ├── ApiApplication.java      arranca la aplicación
    │   │   ├── config/                  Spring Security y beans
    │   │   ├── controller/              URLs del sitio
    │   │   ├── dto/                     datos entre capas y vistas
    │   │   ├── exception/               errores propios
    │   │   ├── model/                   entidades JPA
    │   │   ├── repository/              consultas a la base
    │   │   ├── security/                usuario autenticado
    │   │   └── service/                 reglas de negocio
    │   └── resources/
    │       ├── application.yml          configuración
    │       ├── db/migration/            SQL versionado (Flyway)
    │       ├── static/                  css, js, fuentes, imágenes y video
    │       └── templates/
    │           ├── fragments/           cabecera, pie y modal de cuenta
    │           ├── auth/                login, registro y recuperación
    │           ├── mail/                correos de bienvenida y de enlace
    │           ├── cursos/              catálogo y detalle
    │           ├── legal/               términos y privacidad
    │           └── error/               páginas de error
    └── test/java/com/mundomanitas/api/  pruebas
```

La regla de dependencias es `controller → service → repository`, con `model`
debajo. El controlador no consulta el repositorio, el repositorio no tiene reglas
y las entidades no llegan a las vistas: se convierten en `dto`.

## Cuentas y seguridad

- Contraseñas con **BCrypt**; nunca se guarda el texto plano.
- Correo único sin distinguir mayúsculas (`unique index lower(email)`).
- Sesión administrada por Spring Security y **remember-me** de 14 días.
- **CSRF** activo en todos los formularios, incluido el modal.
- Validación en el servidor con Bean Validation y errores por campo.
- El modal envía con `fetch`; si el navegador no ejecuta JavaScript, el mismo
  formulario funciona como POST normal y vuelve a la página con el error.
- **Recuperación de contraseña**: token aleatorio de 32 bytes, se guarda solo su
  SHA-256, vence en 30 minutos y se quema al usarse. La respuesta al pedir el
  enlace es la misma exista o no la cuenta, para no revelar correos registrados.

## Diseño y accesibilidad

La identidad es **verde `#00FF00`, blanco y negro**, con Tanker en los titulares
y Open Sans en navegación, textos y pie. El contrato completo, los tokens y las
reglas de detalle están en [`docs/design-system.md`](docs/design-system.md).

El piso de calidad que se revisa en cada pantalla nueva:

- Enlace "Saltar al contenido" y `:focus-visible` visible en todo.
- Contraste AA: 4.5:1 en texto normal, 3:1 en texto grande y placeholders.
- Todo operable con teclado; el modal atrapa el foco y lo devuelve al cerrar.
- `prefers-reduced-motion` apaga animaciones y realces.
- Hover solo con puntero fino; en táctil no quedan estados pegados.
- Sin rótulos sobre los titulares y sin saltos de nivel en los encabezados.

## Pruebas

```powershell
.\mvnw.cmd test
```

| Prueba | Qué cubre |
|---|---|
| `ApiApplicationTests` | El contexto de Spring arranca con la base y las migraciones |
| `CourseCatalogTest` | Búsqueda, filtros, slugs y fichas del catálogo (9 casos) |

Resultado actual: **10 de 10 en verde**.

## Estado

Funciona hoy: portada con video, catálogo de seis cursos con búsqueda y filtros,
fichas de curso, páginas de nosotros, términos y privacidad, y cuentas reales con
sesión, remember-me y cierre de sesión.

Falta: preferencias de accesibilidad editables, inscripción y lecciones,
reproductor con video en LSP y subtítulos, progreso, membresía con pagos y panel
de administración. El reparto de tareas está en
[`REGLAS-EQUIPO.txt`](REGLAS-EQUIPO.txt).

## Para contribuir

1. Leé [`REGLAS-EQUIPO.txt`](REGLAS-EQUIPO.txt) y
   [`docs/git-conventions.md`](docs/git-conventions.md).
2. Trabajá en una rama `feature/...` o `fix/...`; `main` queda siempre estable.
3. Antes de abrir el merge: `.\mvnw.cmd test` y una mirada al render en 1440 px y
   390 px.
4. Los textos visibles van en español; clases, métodos y nombres de código, en
   inglés.

---

<div align="center">

**Mundo Manitas** · [hola@mundomanitas.com](mailto:hola@mundomanitas.com)

</div>
