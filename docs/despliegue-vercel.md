# Despliegue de Spring Boot en Vercel

## URL pública

**https://manitas-academy.vercel.app/**

![Portada de Mundo Manitas en producción](img/produccion-vercel.png)

*Captura tomada el 2026-11-30 desde la URL pública, en escritorio a 1440 px.*

## La respuesta corta

Vercel está orientado a funciones serverless, pero **también admite contenedores**
(framework `container`, Vercel Container Runtime sobre Fluid compute). Mundo
Manitas no se ejecuta como una función: se ejecuta como un **contenedor Docker**
que arranca la JVM y mantiene el JAR de Spring Boot en ejecución.

La diferencia práctica:

| Enfoque | Cómo funciona | ¿Se usa aquí? |
|---|---|---|
| Función serverless | Un handler se ejecuta por petición; el runtime arranca y apaga el código. | No |
| Contenedor | Se construye una imagen, se publica en el registry de Vercel y se ejecuta un proceso persistente que escucha en `$PORT`. | **Sí** |

Spring Boot necesita un contexto de aplicación vivo (conexión JDBC, pool de
Hibernate, seguridad, sesiones, scheduler de backups). Meterlo en una función
por petición obligaría a adaptar el arranque, externalizar el estado y aceptar
latencias de arranque en cada invocación. El contenedor evita esa reescritura y
es el camino soportado por Vercel para este tipo de aplicación.

## Archivos que lo hacen posible

| Archivo | Función |
|---|---|
| `vercel.json` | Declara `"framework": "container"`, el puerto y las variables públicas del despliegue. |
| `Dockerfile.vercel` | Build en dos etapas: Maven compila el JAR y la imagen final solo lleva el JRE y el JAR. |
| `.dockerignore` | Deja fuera `.git`, `target`, `logs`, `uploads`, `docs`, `.env` y backups. |
| `pom.xml` | Dependencias y `spring-boot-maven-plugin`, que genera `target/api-0.0.1-SNAPSHOT.jar`. |

## Cómo se construye la imagen

`Dockerfile.vercel` tiene dos etapas:

```dockerfile
# Etapa 1: build con Maven y JDK 25
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace
COPY pom.xml ./
RUN mvn -B -Dmaven.test.skip=true dependency:go-offline
COPY src ./src
RUN mvn -B -Dmaven.test.skip=true clean package

# Etapa 2: runtime mínimo con JRE 25
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN mkdir -p /app/uploads/avatars /app/uploads/covers /app/uploads/materials /app/logs
COPY --from=build /workspace/target/api-0.0.1-SNAPSHOT.jar /app/api.jar
ENV PORT=80
EXPOSE 80
ENTRYPOINT ["sh", "-c", "exec java ${JAVA_OPTS:-} -jar /app/api.jar"]
```

Puntos clave:

1. **Build con Maven:** la primera etapa descarga dependencias, copia `src` y
   ejecuta `clean package`. El resultado es un JAR ejecutable de Spring Boot.
2. **Runtime con JRE:** la imagen final no lleva Maven ni el código fuente; solo
   el JRE 25 y `/app/api.jar`. Esto reduce tamaño y superficie de ataque.
3. **Puerto:** Vercel inyecta `PORT=80`; Spring Boot lo toma de
   `server.port: ${PORT:8080}`. El contenedor debe escuchar en `$PORT`.
4. **Arranque:** `java -jar /app/api.jar`. `JAVA_OPTS` permite ajustar memoria
   (por ejemplo `-Xmx512m`) sin reconstruir la imagen.
5. **Sin reescritura de `DATABASE_URL`:** a diferencia del `Dockerfile` local,
   `NeonDatabaseConfig` convierte la URL de Neon a JDBC y conserva
   usuario/contraseña.

## Flujo de despliegue

```text
git push origin main
        |
        v
Vercel detecta vercel.json -> framework: container
        |
        v
Construye Dockerfile.vercel (Maven -> JAR -> imagen JRE)
        |
        v
Publica la imagen en el Container Registry del proyecto
        |
        v
Ejecuta el contenedor con las variables de entorno
        |
        v
Spring Boot escucha en $PORT y responde en
https://manitas-academy.vercel.app/
```

## Variables de entorno

`vercel.json` fija las variables no secretas:

| Variable | Valor |
|---|---|
| `PORT` | `80` |
| `APP_NEON_ENABLED` | `true` |
| `APP_STORAGE_DRIVER` | `s3` |
| `NEON_BUCKET` | `media` |
| `NEON_STORAGE_REGION` | `us-east-2` |
| `NEON_STORAGE_ENDPOINT` | endpoint de Neon Object Storage |
| `APP_BASE_URL` | `https://manitas-academy.vercel.app` |
| `MAIL_FROM` | `Mundo Manitas <hola@odiseacloud.com>` |
| `SESSION_COOKIE_SECURE` | `true` |
| `ADMIN_EMAIL` | correo del administrador |

Los secretos se cargan en **Vercel → Project → Settings → Environment
Variables**, nunca en el repositorio:

| Variable | Uso |
|---|---|
| `DATABASE_URL` | PostgreSQL de Neon (pooled) |
| `DATABASE_URL_UNPOOLED` | migraciones Flyway |
| `NEON_STORAGE_ACCESS_KEY_ID` / `NEON_STORAGE_SECRET_ACCESS_KEY` | Object Storage |
| `MERCADOPAGO_ACCESS_TOKEN` / `MERCADOPAGO_PUBLIC_KEY` | pagos |
| `MERCADOPAGO_WEBHOOK_SECRET` | firma del webhook |
| `RESEND_API_KEY` | correos |
| `REMEMBER_ME_KEY` | firma de remember-me (obligatoria en producción) |
| `MONITOR_USER` / `MONITOR_PASSWORD` | Actuator |
| `ADMIN_PASSWORD` | clave inicial del administrador (solo bootstrap) |

## Reproducir el build en local

Con Docker instalado:

```powershell
docker build -f Dockerfile.vercel -t mundo-manitas:local .
docker run --rm -p 8080:80 `
  -e PORT=80 `
  -e SPRING_PROFILES_ACTIVE=prod `
  -e DATABASE_URL="postgresql://..." `
  -e APP_STORAGE_DRIVER=local `
  mundo-manitas:local
```

Luego abrir `http://localhost:8080`. Para una prueba sin Docker, el JAR se
genera con:

```powershell
.\mvnw.cmd -B -q -DskipTests package
java -jar target\api-0.0.1-SNAPSHOT.jar
```

## Cómo verificar producción

```powershell
curl.exe -s -o NUL -w "%{http_code}`n" https://manitas-academy.vercel.app/
```

Debe devolver `200`. También se puede comprobar:

- La portada carga con el curso destacado y el modal de acceso.
- Las cabeceras incluyen `X-Content-Type-Options: nosniff`,
  `X-Frame-Options: DENY` y la cookie de sesión con `Secure`, `HttpOnly` y
  `SameSite=Lax`.
- `/admin` y `/panel` redirigen a `/?login` sin sesión.
- `/actuator/**` no responde al público.

## Problemas comunes

| Síntoma | Causa | Solución |
|---|---|---|
| `Pushing vcr.vercel.com/.../dockerfile:... was denied` | El repositorio del Container Registry no existe o faltan permisos. | Crearlo en **Sandboxes → Container Registry** y reintentar el deploy. |
| El contenedor arranca y muere | No escucha en `$PORT` o falta una variable obligatoria. | Revisar logs del deploy; confirmar `PORT=80` y las variables de base. |
| `OutOfMemoryError` | Límite de memoria del contenedor. | Ajustar `JAVA_OPTS=-Xmx512m` o subir el plan. |
| Flyway falla al migrar | `DATABASE_URL_UNPOOLED` ausente o credenciales incorrectas. | Configurar la URL directa de Neon y revisar permisos. |
| Las imágenes subidas se pierden | `APP_STORAGE_DRIVER=local` en un contenedor efímero. | Usar `s3` con el Object Storage de Neon. |

## Referencia rápida para la sustentación

- **¿Vercel no es serverless?** Sí, pero también soporta contenedores; este
  proyecto usa `"framework": "container"`.
- **¿Dónde está el JAR?** Se compila con Maven dentro de `Dockerfile.vercel` y
  queda en `/app/api.jar`.
- **¿Cómo arranca?** `java -jar /app/api.jar`, escuchando en `$PORT` (80).
- **¿Dónde vive el estado?** En PostgreSQL/Neon y Object Storage, no en el
  sistema de archivos del contenedor.
- **¿Cuál es la URL?** https://manitas-academy.vercel.app/
