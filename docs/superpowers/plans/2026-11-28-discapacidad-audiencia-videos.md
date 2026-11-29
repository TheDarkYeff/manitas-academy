# Audiencia de videos según discapacidad Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que el registro pregunte obligatoriamente si la persona tiene discapacidad y que cada video tenga un destino declarado, de modo que cada estudiante vea solo los videos de su audiencia.

**Architecture:** Un booleano nuevo en `users` es la única regla de audiencia; un booleano nuevo en `videos` declara el destino. Los ítems `VIDEO_LSP` existentes se rigen por el mismo booleano de la cuenta. `uses_lsp` queda solo como preferencia de interfaz. Se reutilizan los controladores y servicios actuales, agregando validación en el registro, en las dos altas de videos y en cada punto de entrega de video al estudiante.

**Tech Stack:** Java 21, Spring Boot, Thymeleaf, JPA/Hibernate, Flyway, PostgreSQL, JUnit 5, Mockito, MockMvc.

**Spec:** `C:\PROYECTO_FINAL_Mundo_Manitas\docs\superpowers\specs\2026-11-28-discapacidad-audiencia-videos-design.md`

## Global Constraints

- Rama `César_Uribe_2`; checkout `C:\PROYECTO_FINAL_Mundo_Manitas`. No hacer merge ni push salvo petición explícita.
- No editar migraciones V1→V19: cambiaría el checksum de Flyway. Las migraciones nuevas son `V20__audiencia_videos.sql` y `V21__video_audiencia.sql`; V20 ya está aplicada y no se toca.
- TDD: cada tarea escribe primero la prueba que falla, la ejecuta, implementa y la ejecuta de nuevo.
- Comandos con `.\mvnw.cmd -B`; para una prueba puntual: `.\mvnw.cmd -B -Dtest=NombreClase#nombreMetodo test`.
- La BD de prueba es PostgreSQL real `mundo_manitas_test`; si hace falta limpiar: `$env:POSTGRES_PASSWORD='74224214'; powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\reset-test-db.ps1`.
- No guardar ningún detalle médico: solo los dos booleanos.
- Los textos visibles deben dejar de afirmar que no se guarda discapacidad.

## Review Focus

- **Registro sin responder la pregunta:** no debe crear cuenta ni tratar el vacío como «No» → prueba `missingDiscapacidadShowsError` en la Tarea 2.
- **URL directa `?video=` con un video de la otra audiencia:** debe dar «no disponible» aunque el video exista → prueba `rejectsVideoOtraAudiencia` en la Tarea 6.
- **Marcar como visto un video ajeno:** no debe grabar progreso → prueba `noMarcaVideoOtraAudiencia` en la Tarea 5.
- **Alta de video desde Contenido sin elegir audiencia:** no debe crear el video → prueba `requiresAudienciaEnItemVideo` en la Tarea 4.
- **Cambiar la preferencia de LSP en Accesibilidad:** no debe cambiar la audiencia → prueba `videoLspSiguePorDiscapacidad` en la Tarea 5.

---

### Task 1: Registro guarda la discapacidad

**Files:**
- Create: `src/main/resources/db/migration/V20__audiencia_videos.sql`
- Modify: `src/main/java/com/mundomanitas/api/model/Usuario.java`
- Modify: `src/main/java/com/mundomanitas/api/dto/RegistroFormulario.java`
- Modify: `src/main/java/com/mundomanitas/api/service/AuthServiceImpl.java`
- Test: `src/test/java/com/mundomanitas/api/service/AuthServiceTest.java`

**Interfaces:**
- Consumes: `AuthServiceImpl(UsuarioRepository, PasswordEncoder)`, `authService.registro(RegistroFormulario)`.
- Produces: `RegistroFormulario.setTieneDiscapacidad(Boolean)`, `Usuario.isTieneDiscapacidad()`, `Usuario.changeTieneDiscapacidad(boolean)`.

- [ ] **Step 1: Write the failing test**

En `AuthServiceTest`, reemplazar `registersLspAccount` por:

```java
@Test
@DisplayName("guarda la discapacidad declarada y la refleja en el identificador LSP")
void registersDiscapacidad() {
    RegistroFormulario formulario = formulario("ana@correo.com", "Ana Quispe");
    formulario.setTieneDiscapacidad(true);
    when(contrasenaEncoder.encode("ClaveSegura2026")).thenReturn("bcrypt-nuevo");
    when(users.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));

    Usuario saved = service.registro(formulario);

    assertThat(saved.isTieneDiscapacidad()).isTrue();
    assertThat(saved.isUsaLsp()).isTrue();
}
```

Agregar otro test `registersSinDiscapacidad` con `setTieneDiscapacidad(false)` que afirme ambos `false`.

- [ ] **Step 2: Run test to verify it fails**

Run: `.\mvnw.cmd -B -Dtest=AuthServiceTest#registersDiscapacidad test`
Expected: fallo de compilación por `setTieneDiscapacidad` / `isTieneDiscapacidad` inexistentes.

- [ ] **Step 3: Implementar el campo en la cuenta y en el registro**

`V20__audiencia_videos.sql`: `alter table users add column tiene_discapacidad boolean not null default false;`, `update users set tiene_discapacidad = uses_lsp where uses_lsp;`, `comment on column users.tiene_discapacidad is 'Solo indica si la persona tiene discapacidad, para elegir la audiencia de los videos; sin detalle médico.';`.

`Usuario`: campo `@Column(name = "tiene_discapacidad", nullable = false) private boolean tieneDiscapacidad;` con getter `isTieneDiscapacidad()` y método `changeTieneDiscapacidad(boolean)`.

`RegistroFormulario`: sacar `quiereLsp` y sus accessorios; agregar `Boolean tieneDiscapacidad` con `@NotNull(message = "Indica si tienes discapacidad.")` y getter/setter.

`AuthServiceImpl`: en `registro(...)`, `usuario.changeTieneDiscapacidad(Boolean.TRUE.equals(formulario.getTieneDiscapacidad()))` y `usuario.changeUsaLsp(usuario.isTieneDiscapacidad())`.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\mvnw.cmd -B -Dtest=AuthServiceTest test`
Expected: todos los tests de la clase PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/resources/db/migration/V20__audiencia_videos.sql src/main/java/com/mundomanitas/api/model/Usuario.java src/main/java/com/mundomanitas/api/dto/RegistroFormulario.java src/main/java/com/mundomanitas/api/service/AuthServiceImpl.java src/test/java/com/mundomanitas/api/service/AuthServiceTest.java
git commit -m "feat: guardar la discapacidad declarada al crear la cuenta"
```

### Task 2: El registro exige la respuesta en página y modal

**Files:**
- Modify: `src/main/resources/templates/auth/register.html`
- Modify: `src/main/resources/templates/fragments/auth-dialog.html`
- Modify: `src/main/resources/static/js/auth-modal.js`
- Test: `src/test/java/com/mundomanitas/api/config/InputValidationTest.java`
- Test: `src/test/java/com/mundomanitas/api/software/SoftwareFlujoTest.java`

**Interfaces:**
- Consumes: `tieneDiscapacidad` del formulario (Tarea 1).
- Produces: POST `/registro` con `tieneDiscapacidad=true|false`; mensaje `Indica si tienes discapacidad.`; radios `name="tieneDiscapacidad"`.

- [ ] **Step 1: Write the failing test**

En `InputValidationTest`, agregar `missingDiscapacidadShowsError` usando el helper `registro(...)` sin el parámetro nuevo y afirmar que el HTML contiene `Indica si tienes discapacidad.` y que el view es `auth/register`. Agregar `discapacidadRendersRadios` sobre `GET /registro` afirmando que el HTML contiene `name="tieneDiscapacidad"` y `Sí, tengo discapacidad`.

En `SoftwareFlujoTest`, agregar `signUpConDiscapacidad` que llame a un helper `signUp(email, boolean tieneDiscapacidad)` con `.param("tieneDiscapacidad", "true")` y afirme que existe el usuario con `isTieneDiscapacidad()` en `true`.

- [ ] **Step 2: Run test to verify it fails**

Run: `.\mvnw.cmd -B -Dtest=InputValidationTest test`
Expected: FAIL porque no hay validación ni radios.

- [ ] **Step 3: Implementar los radios y la validación visible**

`register.html`: reemplazar el fieldset de `quiereLsp` por dos `<input type="radio" th:field="*{tieneDiscapacidad}" value="true">` y `value="false"`, con etiquetas «Sí, tengo discapacidad» / «No tengo discapacidad», `<p id="tieneDiscapacidad-error" ... th:errors="*{tieneDiscapacidad}">`, y el aviso de que solo se guarda ese dato para elegir los videos.

`auth-dialog.html`: mismo par de radios con `name="tieneDiscapacidad"`, ids distintos entre sí y `<p id="modal-tieneDiscapacidad-error">`; actualizar el texto de `auth-sub`.

`auth-modal.js`: agregar `"tieneDiscapacidad"` a `fieldNames`.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\mvnw.cmd -B -Dtest=InputValidationTest,SoftwareFlujoTest test`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/resources/templates/auth/register.html src/main/resources/templates/fragments/auth-dialog.html src/main/resources/static/js/auth-modal.js src/test/java/com/mundomanitas/api/config/InputValidationTest.java src/test/java/com/mundomanitas/api/software/SoftwareFlujoTest.java
git commit -m "feat: preguntar la discapacidad al crear la cuenta"
```

### Task 3: Los videos llevan audiencia en la pantalla Videos

**Files:**
- Create: `src/main/resources/db/migration/V21__video_audiencia.sql`
- Modify: `src/main/java/com/mundomanitas/api/model/Video.java`
- Modify: `src/main/java/com/mundomanitas/api/dto/admin/AdminVideoFormulario.java`
- Modify: `src/main/java/com/mundomanitas/api/dto/admin/FilaVideo.java`
- Modify: `src/main/java/com/mundomanitas/api/service/admin/AdminCatalogServiceImpl.java`
- Modify: `src/main/resources/templates/admin/video-form.html`
- Modify: `src/main/resources/templates/admin/videos.html`
- Test: `src/test/java/com/mundomanitas/api/service/admin/AdminCatalogServiceTest.java`
- Test: `src/test/java/com/mundomanitas/api/web/AdminPanelFlujoTest.java`

**Interfaces:**
- Consumes: `AdminVideoFormulario` y `catalog.createVideo/updateVideo/videoFormulario`.
- Produces: `Video.isParaDiscapacidad()`, constructor `Video(UUID, String, String, int, boolean)`, `Video.update(String, String, int, boolean)`, `AdminVideoFormulario.paraDiscapacidad()`.

- [ ] **Step 1: Write the failing test**

En `AdminCatalogServiceTest`, `createVideoGuardaAudiencia`: crear formulario con `paraDiscapacidad=true`, capturar el `Video` guardado y afirmar `isParaDiscapacidad()` en `true`; `updateVideoCambiaAudiencia` afirma que el cambio a `false` se persiste.

En `AdminPanelFlujoTest`, `createVideoConAudiencia`: post a `/admin/videos` con `.param("paraDiscapacidad", "true")` y capturar el formulario afirmando `paraDiscapacidad()` en `true`.

- [ ] **Step 2: Run test to verify it fails**

Run: `.\mvnw.cmd -B -Dtest=AdminCatalogServiceTest,AdminPanelFlujoTest test`
Expected: fallo de compilación por el nuevo parámetro.

- [ ] **Step 3: Implementar la audiencia del video**

Crear V21 con `alter table videos add column para_discapacidad boolean not null default false;` y su `comment`. No editar V20: ya está aplicada y cambiaría su checksum.

`Video`: campo `@Column(name = "para_discapacidad", nullable = false) private boolean paraDiscapacidad;`, constructor y `update(...)` con el nuevo argumento, getter `isParaDiscapacidad()`. Actualizar todas las llamadas existentes a `new Video(...)` y `video.update(...)` en `main` y `test` pasando `false` donde no se indique lo contrario.

`AdminVideoFormulario`: agregar `Boolean paraDiscapacidad` con `@NotNull(message = "Indica si el video es para personas con discapacidad.")`; actualizar los `new AdminVideoFormulario(...)` existentes con `false` y todos los POST a `/admin/videos` y `/admin/videos/{id}` en tests para enviar `.param("paraDiscapacidad", "true|false")`.

`AdminCatalogServiceImpl`: pasar `Boolean.TRUE.equals(formulario.paraDiscapacidad())` en `createVideo`/`updateVideo` y devolver el valor en `videoFormulario`.

`admin/video-form.html`: fieldset con dos radios `th:field="*{paraDiscapacidad}"` y error `paraDiscapacidad-error`. `admin/videos.html`: celda con etiqueta «Discapacidad» o «Sin discapacidad».

- [ ] **Step 4: Run test to verify it passes**

Run: `.\mvnw.cmd -B -Dtest=AdminCatalogServiceTest,AdminPanelFlujoTest test`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/resources/db/migration/V21__video_audiencia.sql src/main/java/com/mundomanitas/api/model/Video.java src/main/java/com/mundomanitas/api/dto/admin/AdminVideoFormulario.java src/main/java/com/mundomanitas/api/dto/admin/FilaVideo.java src/main/java/com/mundomanitas/api/service/admin/AdminCatalogServiceImpl.java src/main/resources/templates/admin/video-form.html src/main/resources/templates/admin/videos.html src/test/java/com/mundomanitas/api/service/admin/AdminCatalogServiceTest.java src/test/java/com/mundomanitas/api/web/AdminPanelFlujoTest.java
git commit -m "feat: elegir la audiencia al crear videos desde administración"
```

### Task 4: La audiencia también se elige al crear un índice VIDEO

**Files:**
- Modify: `src/main/java/com/mundomanitas/api/dto/admin/AdminItemFormulario.java`
- Modify: `src/main/java/com/mundomanitas/api/service/admin/AdminCursoContenidoServiceImpl.java`
- Modify: `src/main/resources/templates/admin/contenido.html`
- Test: `src/test/java/com/mundomanitas/api/service/admin/AdminCursoContenidoServiceTest.java`

**Interfaces:**
- Consumes: `AdminItemFormulario(type, ..., visible)` y `createItem/updateItem`.
- Produces: `AdminItemFormulario.paraDiscapacidad()`; Videos creados desde Contenido con el flag correcto.

- [ ] **Step 1: Write the failing test**

En `AdminCursoContenidoServiceTest`:
- `requiresAudienciaEnItemVideo`: `new AdminItemFormulario(..., "VIDEO", ..., false, null)` debe lanzar `IllegalArgumentException` con `Indica si el video es para personas con discapacidad.`
- `createItemVideoConAudiencia`: con `true`, capturar el `Video` guardado y afirmar `isParaDiscapacidad()`.
- `updateItemVideoConservaAudiencia`: cambiar el flag a `false` y afirmarlo en el video capturado.

- [ ] **Step 2: Run test to verify it fails**

Run: `.\mvnw.cmd -B -Dtest=AdminCursoContenidoServiceTest test`
Expected: fallo de compilación por el nuevo componente del record.

- [ ] **Step 3: Implementar el campo condicional**

`AdminItemFormulario`: agregar `Boolean paraDiscapacidad` al final del record. En `AdminCursoContenidoServiceImpl`, `createItem` y `updateItem` exigen el valor cuando `"VIDEO".equals(type)` y lanzan `IllegalArgumentException("Indica si el video es para personas con discapacidad.")` si está vacío; los demás tipos lo ignoran. Actualizar los constructores existentes en tests con `false` para ítems `VIDEO` y `null` para los demás, y los POST a `/admin/contenido` con tipo `VIDEO` para enviar `.param("paraDiscapacidad", "true|false")`.

`AdminCursoContenidoServiceImpl.createItem/updateItem`: pasar `Boolean.TRUE.equals(formulario.paraDiscapacidad())` al constructor y a `update(...)` de `Video` en la rama `VIDEO`; no tocar la rama `VIDEO_LSP`.

`admin/contenido.html`: dos radios `paraDiscapacidad` visibles solo cuando el tipo es `VIDEO`, con el mismo texto que `admin/video-form.html`.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\mvnw.cmd -B -Dtest=AdminCursoContenidoServiceTest test`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/mundomanitas/api/dto/admin/AdminItemFormulario.java src/main/java/com/mundomanitas/api/service/admin/AdminCursoContenidoServiceImpl.java src/main/resources/templates/admin/contenido.html src/test/java/com/mundomanitas/api/service/admin/AdminCursoContenidoServiceTest.java
git commit -m "feat: pedir la audiencia al crear un video desde contenido"
```

### Task 5: El temario filtra por audiencia y bloquea el avance ajeno

**Files:**
- Modify: `src/main/java/com/mundomanitas/api/service/CursoContenidoServiceImpl.java`
- Test: `src/test/java/com/mundomanitas/api/service/CursoContenidoServiceTest.java`

**Interfaces:**
- Consumes: `Usuario.isTieneDiscapacidad()`, `Video.isParaDiscapacidad()`, `VideoRepository.findById`.
- Produces: `esquema`, `videoItem`, `markVisto` con la regla de audiencia aplicada.

- [ ] **Step 1: Write the failing test**

En `CursoContenidoServiceTest`:
- `esquemaPorDiscapacidad`: dos ítems `VIDEO` (uno `paraDiscapacidad=true`, otro `false`) y uno `VIDEO_LSP`; la cuenta con discapacidad ve el video marcado y el LSP; la cuenta sin discapacidad ve solo el normal.
- `videoLspSiguePorDiscapacidad`: cuenta con discapacidad y `usaLsp=false` ve el ítem `VIDEO_LSP`; cuenta sin discapacidad y `usaLsp=true` no lo ve.
- `videoItemOtraAudiencia`: `videoItem(...)` para el video del otro grupo lanza `ResponseStatusException` con 404.
- `noMarcaVideoOtraAudiencia`: `markVisto(...)` sobre el video del otro grupo lanza excepción y no guarda `LeccionProgreso`.

Reemplazar `esquemaFiltraVideoSegunLsp` para que use `changeTieneDiscapacidad(true)` en vez de `changeUsaLsp(true)`.

- [ ] **Step 2: Run test to verify it fails**

Run: `.\mvnw.cmd -B -Dtest=CursoContenidoServiceTest test`
Expected: FAIL porque el filtro sigue usando `usaLsp`.

- [ ] **Step 3: Implementar la regla de audiencia**

En `CursoContenidoServiceImpl`:
- `esquema`: `boolean tieneDiscapacidad = viewer != null && viewer.isTieneDiscapacidad();`; pasarese valor a `visiblePara(...)`; cargar los videos de los ítems `VIDEO` en un `Map<UUID, Video>` con una sola consulta (`findAllById`) y filtrar por `video.isParaDiscapacidad() == tieneDiscapacidad`. `includeHidden=true` sigue mostrando todo.
- `videoItem`: para `VIDEO_LSP` exigir `tieneDiscapacidad`; para `VIDEO` exigir coincidencia del flag, si no 404 «La clase no está disponible para esta cuenta».
- `markVisto`: en la rama `VIDEO`, verificar la misma coincidencia antes de guardar/borrar progreso.
- No consultar `isUsaLsp()` para decidir audiencia.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\mvnw.cmd -B -Dtest=CursoContenidoServiceTest test`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/mundomanitas/api/service/CursoContenidoServiceImpl.java src/test/java/com/mundomanitas/api/service/CursoContenidoServiceTest.java
git commit -m "feat: filtrar el temario y el avance por audiencia"
```

### Task 6: El reproductor rechaza videos de otra audiencia

**Files:**
- Modify: `src/main/java/com/mundomanitas/api/service/VideoReproduccionService.java`
- Modify: `src/main/java/com/mundomanitas/api/controller/EstudianteController.java`
- Test: `src/test/java/com/mundomanitas/api/service/VideoReproduccionServiceTest.java`

**Interfaces:**
- Consumes: `Video.isParaDiscapacidad()`, `Usuario.isTieneDiscapacidad()`.
- Produces: `Reproduccion play(UUID videoId, Inscripcion inscripcion, Usuario usuario)`.

- [ ] **Step 1: Write the failing test**

En `VideoReproduccionServiceTest`, `rejectsVideoOtraAudiencia`: `Video` con `paraDiscapacidad=true`, usuario sin discapacidad, `assertThatThrownBy(() -> service.play(videoId, inscripcion, usuario)).isInstanceOf(ResponseStatusException.class)`. Agregar `playsVideoDeSuAudiencia` con ambos flags en `true` afirmando la URL de embed. Actualizar las llamadas existentes a `play(...)` con un usuario acorde al video.

- [ ] **Step 2: Run test to verify it fails**

Run: `.\mvnw.cmd -B -Dtest=VideoReproduccionServiceTest test`
Expected: fallo de compilación por la nueva firma.

- [ ] **Step 3: Implementar la comprobación**

`VideoReproduccionService.play(UUID, Inscripcion, Usuario)`: después de `findById` y antes de construir la URL, si `video.isParaDiscapacidad() != usuario.isTieneDiscapacidad()`, lanzar `ResponseStatusException(HttpStatus.NOT_FOUND, "La clase no está disponible para esta cuenta")`.

`EstudianteController` línea 199: `reproduccion.play(videoId, inscripcion, usuario)`. Revisar `toggleVideo(...)` (línea ~283) para que el marcar visto pase por la misma validación del servicio de contenido; no agregar una segunda comprobación divergente.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\mvnw.cmd -B -Dtest=VideoReproduccionServiceTest,EstudianteControllerTest test`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/mundomanitas/api/service/VideoReproduccionService.java src/main/java/com/mundomanitas/api/controller/EstudianteController.java src/test/java/com/mundomanitas/api/service/VideoReproduccionServiceTest.java
git commit -m "fix: bloquear la reproducción de videos de otra audiencia"
```

### Task 7: Textos honestos de privacidad y accesibilidad

**Files:**
- Modify: `src/main/resources/templates/student/accesibilidad.html`
- Modify: `src/main/resources/templates/legal/privacidad.html`
- Modify: `src/main/java/com/mundomanitas/api/model/AccesibilidadPreferencias.java`
- Test: `src/test/java/com/mundomanitas/api/config/DatosExposureAndRateLimitTest.java`

**Interfaces:**
- Consumes: GET `/privacidad`, GET `/accesibilidad`.
- Produces: texto nuevo que menciona el bit de discapacidad y su finalidad.

- [ ] **Step 1: Write the failing test**

En `DatosExposureAndRateLimitTest`, `privacidadMencionaDiscapacidad`: `GET /privacidad` devuelve HTML que contiene `si tienes discapacidad` y no contiene `No pedimos datos de salud ni información sensible`.

- [ ] **Step 2: Run test to verify it fails**

Run: `.\mvnw.cmd -B -Dtest=DatosExposureAndRateLimitTest test`
Expected: FAIL por el texto actual.

- [ ] **Step 3: Actualizar los textos**

`accesibilidad.html`: reemplazar «No guardamos datos médicos ni discapacidades» por «Guardamos solo si tienes discapacidad, para mostrarte los videos correspondientes; no guardamos ningún detalle médico».

`privacidad.html`: agregar a «Qué datos pedimos» el bit de discapacidad declarado al registrarse; reemplazar el párrafo «No pedimos datos de salud ni información sensible» por uno que explique que no se pide diagnóstico ni documentos, solo esa respuesta; agregar la finalidad de elegir videos.

`AccesibilidadPreferencias.java`: corregir el javadoc para decir que esta entidad guarda solo preferencias y que el bit de discapacidad vive en `users`.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\mvnw.cmd -B -Dtest=DatosExposureAndRateLimitTest test`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/resources/templates/student/accesibilidad.html src/main/resources/templates/legal/privacidad.html src/main/java/com/mundomanitas/api/model/AccesibilidadPreferencias.java src/test/java/com/mundomanitas/api/config/DatosExposureAndRateLimitTest.java
git commit -m "docs: alinear privacidad y accesibilidad con el dato de discapacidad"
```

### Task 8: Verificación y arranque de la aplicación

**Files:**
- Commit: `docs/superpowers/specs/2026-11-28-discapacidad-audiencia-videos-design.md`
- Commit: `docs/superpowers/plans/2026-11-28-discapacidad-audiencia-videos.md`

**Interfaces:**
- Consumes: todas las tareas anteriores.
- Produces: suite verde, JAR, app en `http://localhost:8080`.

- [ ] **Step 1: Recrear la BD de prueba**

Run: `$env:POSTGRES_PASSWORD='74224214'; powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\reset-test-db.ps1`
Expected: BD `mundo_manitas_test` recreated sin error.

- [ ] **Step 2: Suite completa**

Run: `.\mvnw.cmd -B test`
Expected: `BUILD SUCCESS`, `Failures: 0, Errors: 0` (más de 343 pruebas).

- [ ] **Step 3: Empaquetar**

Run: `.\mvnw.cmd -B -DskipTests package`
Expected: `BUILD SUCCESS` con JAR en `target/`.

- [ ] **Step 4: Reiniciar la app y comprobar en el navegador**

Detener el proceso Java anterior, iniciar con `DATABASE_URL=jdbc:postgresql://localhost:5433/mundo_manitas_app`, `DB_USER=mundo_manitas`, `DB_PASSWORD=mundo_manitas`, y verificar `GET /registro` (radios de discapacidad), `GET /admin/videos/nuevo` (opción de audiencia) y `GET /privacidad` (texto nuevo).

- [ ] **Step 5: Commit de documentos**

```bash
git add docs/superpowers/specs/2026-11-28-discapacidad-audiencia-videos-design.md docs/superpowers/plans/2026-11-28-discapacidad-audiencia-videos.md
git commit -m "docs: registrar diseño y plan de audiencia de videos"
```
