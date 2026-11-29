# Interruptor de audiencia Sí/No Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Reemplazar los radios extensos de audiencia por un interruptor compacto con estados visuales `Elige` / `No` / `Sí` en registro, modal y formularios de administración, sin cambiar la lógica de filtrado de videos.

**Architecture:** Se mantiene un `fieldset` con dos radios nativos `required` (valores `false` y `true`) y se ocultan visualmente detrás de un componente CSS reutilizable `.audiencia-switch`. El estado neutro se detecta con `:has(input:checked)`, así que ninguna opción queda preseleccionada y la validación existente (`@NotNull` / mensaje de servicio) sigue siendo la autoridad. Los tokens de la paleta (`--field`, `--line-strong`, `--accent`, `--on-accent`, `--focus`) garantizan contraste en claro, oscuro y panel admin.

**Tech Stack:** Spring Boot + Thymeleaf, CSS vanilla con `:has`, JavaScript vanilla existente (`auth-modal.js`), JUnit 5 + MockMvc + AssertJ, Maven Wrapper en Windows.

**Spec:** `docs/superpowers/specs/2026-11-29-audiencia-toggle-design.md`

## Global Constraints

- No cambiar servicios, repositorios, DTOs, migraciones ni reglas de filtrado por audiencia.
- No cambiar `uses_lsp` ni el flujo de progreso.
- Los únicos textos visibles dentro del control son `No`, `Elige` y `Sí`.
- Texto exacto del hint de estudiante: `Elige qué videos ver. Es un dato sensible; se usa con tu consentimiento. Ver privacidad.` (`Ver privacidad` enlaza a `/privacidad`).
- Texto exacto del hint de administrador: `Elige a quién va dirigido este video.`
- El estado inicial debe ser inválido: sin `Sí` o `No`, el formulario muestra el error correspondiente.
- Contraste: lado activo con `var(--accent)` (#00ff00) y texto `var(--on-accent)` (negro); nunca verde sobre blanco. Foco con `var(--focus)`.
- No hacer `merge`, PR ni `push` a `origin/main` salvo pedido explícito.
- Comandos se ejecutan desde `C:\PROYECTO_FINAL_Mundo_Manitas`; en PowerShell anteponer `.\` a `mvnw.cmd`.
- El árbol ya trae 7 archivos modificados sin commitear de los *Required 1/2* de la revisión anterior; no mezclarlos con los commits de UI.

## Review Focus

- Registro enviado sin elegir audiencia → debe mostrar `Indica si tienes discapacidad.` y no crear cuenta; test `InputValidationTest.missingDiscapacidadShowsError`, Task 2.
- Admin → Videos enviado sin `paraDiscapacidad` → debe volver al formulario con `Indica si el video es para personas con discapacidad.` y no llamar a `createVideo`; test `AdminPanelFlujoTest.createVideoSinAudienciaEsRechazado`, Task 3.
- Estado inicial sin preselección → debe verse `Elige` centrado y ningún lado resaltado; tests `discapacidadRendersAudienciaSwitch` y `rendersPage` con `audiencia-switch` + `Elige`, Tasks 2 y 3.
- Envío explícito de `false` y `true` → debe llegar intacto al servidor; tests existentes `SoftwareFlujoTest.signUp` y `AdminPanelFlujoTest.createVideoConAudiencia`, Tasks 2 y 3.
- Contraste y foco en claro/oscuro → knob activo verde con texto negro y `:focus-visible` con `--focus`; test `AudienciaSwitchCssTest`, Task 2, más revisión visual en Task 5.

---

### Task 1: Commits de partida

**Files:**
- Create: `docs/superpowers/specs/2026-11-29-audiencia-toggle-design.md` (ya escrito y aprobado)
- Create: `docs/superpowers/plans/2026-11-29-audiencia-toggle.md` (este plan)
- Modify: `src/main/java/com/mundomanitas/api/repository/VideoRepository.java`
- Modify: `src/main/java/com/mundomanitas/api/service/CursoContenidoServiceImpl.java`
- Modify: `src/main/java/com/mundomanitas/api/service/EstudianteContenidoServiceImpl.java`
- Modify: `src/main/java/com/mundomanitas/api/service/LeccionProgresoServiceImpl.java`
- Modify: `src/test/java/com/mundomanitas/api/service/CursoContenidoServiceTest.java`
- Modify: `src/test/java/com/mundomanitas/api/service/EstudianteContenidoServiceTest.java`
- Modify: `src/test/java/com/mundomanitas/api/service/LeccionProgresoServiceTest.java`

**Interfaces:**
- Consumes: cambios ya presentes en el árbol de trabajo para los *Required 1/2* de la revisión.
- Produces: historial limpio antes de tocar plantillas; ningún nombre nuevo.

- [ ] **Step 1: Verificar los fixes ya escritos**

Run: `.\mvnw.cmd -B "-Dtest=CursoContenidoServiceTest,LeccionProgresoServiceTest,EstudianteContenidoServiceTest" test`

Expected: PASS; ningún fallo.

- [ ] **Step 2: Commitear el diseño aprobado y este plan**

```bash
git add docs/superpowers/specs/2026-11-29-audiencia-toggle-design.md docs/superpowers/plans/2026-11-29-audiencia-toggle.md
git commit -m "docs: diseño y plan del interruptor de audiencia Sí/No"
```

- [ ] **Step 3: Commitear separadamente los fixes de revisión**

```bash
git add src/main/java/com/mundomanitas/api/repository/VideoRepository.java src/main/java/com/mundomanitas/api/service/CursoContenidoServiceImpl.java src/main/java/com/mundomanitas/api/service/EstudianteContenidoServiceImpl.java src/main/java/com/mundomanitas/api/service/LeccionProgresoServiceImpl.java src/test/java/com/mundomanitas/api/service/CursoContenidoServiceTest.java src/test/java/com/mundomanitas/api/service/EstudianteContenidoServiceTest.java src/test/java/com/mundomanitas/api/service/LeccionProgresoServiceTest.java
git commit -m "fix: filtrar audiencia también en progreso y visionado"
```

Expected: `git status --short` queda vacío.

### Task 2: Interruptor en registro y modal

**Files:**
- Modify: `src/main/resources/static/css/styles.css` (componente nuevo junto a `.auth-radio-row`)
- Modify: `src/main/resources/templates/auth/register.html:19-22,96-123`
- Modify: `src/main/resources/templates/fragments/auth-dialog.html:95-98,156-177`
- Test: `src/test/java/com/mundomanitas/api/config/InputValidationTest.java:136-147`
- Test: `src/test/java/com/mundomanitas/api/config/LoginModalOnlyTest.java:49-56`
- Create: `src/test/java/com/mundomanitas/api/config/AudienciaSwitchCssTest.java`

**Interfaces:**
- Consumes: estados `Elige` / `No` / `Sí` y textos exactos del spec.
- Produces: clases `.audiencia-switch`, `.audiencia-switch__input`, `.audiencia-switch__face`, `.audiencia-switch__face--no`, `.audiencia-switch__face--si`, `.audiencia-switch__knob`, `.audiencia-switch__empty`; ids `tieneDiscapacidad-no` / `tieneDiscapacidad-si` y `modal-tieneDiscapacidad-no` / `modal-tieneDiscapacidad`; valores `false` / `true`.

- [ ] **Step 1: Escribir los tests que fallan**

En `InputValidationTest`, renombrar `discapacidadRendersRadios` a `discapacidadRendersAudienciaSwitch` y dejar estas aserciones sobre el HTML de `GET /registro`:

```java
assertThat(html)
        .contains("audiencia-switch")
        .contains("audiencia-switch__face--no")
        .contains(">No</label>")
        .contains("audiencia-switch__face--si")
        .contains(">Sí</label>")
        .contains(">Elige<")
        .contains("Elige qué videos ver. Es un dato sensible; se usa con tu consentimiento.")
        .doesNotContain("Sí, tengo discapacidad")
        .doesNotContain("No tengo discapacidad");
```

En `LoginModalOnlyTest.homeWithFlagRendersDialog`, agregar aserciones sobre el HTML de `GET /?login`:

```java
.andExpect(content().string(containsString("id=\"modal-tieneDiscapacidad\"")))
.andExpect(content().string(containsString("id=\"modal-tieneDiscapacidad-no\"")))
.andExpect(content().string(containsString("audiencia-switch")))
.andExpect(content().string(containsString(">Elige<")));
```

Crear `AudienciaSwitchCssTest` con un test `cssUsaTokensDeContrasteYFoco` que lea `classpath:static/css/styles.css` y afirme que el bloque `.audiencia-switch__knob` contiene `var(--accent)` y `var(--on-accent)`, y que `.audiencia-switch__input:focus-visible + .audiencia-switch__face` contiene `var(--focus)`.

- [ ] **Step 2: Ejecutar y confirmar que fallan**

Run: `.\mvnw.cmd -B "-Dtest=InputValidationTest,LoginModalOnlyTest,AudienciaSwitchCssTest" test`

Expected: FAIL; el registro todavía contiene los radios largos y el CSS no existe.

- [ ] **Step 3: Agregar el componente CSS en `styles.css`**

Definir `.audiencia-switch` como `position: relative; display: grid; grid-template-columns: 1fr 1fr; min-width: 220px; max-width: 100%; border: 1px solid var(--line-strong); border-radius: var(--radius-pill); background: var(--field);`. Los `.audiencia-switch__input` van ocultos con `position: absolute; opacity: 0; width: 1px; height: 1px` (nunca `display:none`) para seguir enfocables. Las `.audiencia-switch__face` van centradas en su columna con `z-index: 2`. El `.audiencia-switch__knob` va absoluto, con `left: 4px`, `width: calc(50% - 4px)`, `z-index: 1`, `transform: translateX(50%)` por defecto, fondo `var(--surface-2)`, borde `var(--line-strong)` y color `var(--muted)`. El `.audiencia-switch__empty` solo se muestra en el estado neutro. Agregar reglas con `:has`:

- `.audiencia-switch:has(.audiencia-switch__input[value="false"]:checked) .audiencia-switch__knob { transform: translateX(0); background: var(--accent); color: var(--on-accent); border-color: var(--accent); }`
- `.audiencia-switch:has(.audiencia-switch__input[value="true"]:checked) .audiencia-switch__knob { transform: translateX(100%); background: var(--accent); color: var(--on-accent); border-color: var(--accent); }`
- La cara `[value="false"]:checked ~ .audiencia-switch__face--no` y la cara `[value="true"]:checked ~ .audiencia-switch__face--si` pasan a `color: var(--on-accent); font-weight: 700`.
- `.audiencia-switch__input:focus-visible + .audiencia-switch__face { outline: 2px solid var(--focus); outline-offset: 2px; }`
- `.audiencia-field:not(:has(.audiencia-switch__input:checked)) .audiencia-switch__empty { display: inline; }` y ocultarlo en los otros estados.

No tocar `admin-ui.css`: el mismo componente sirve en el panel.

- [ ] **Step 4: Reemplazar el fieldset de `register.html`**

Usar este esqueleto, conservando `th:field="*{tieneDiscapacidad}"`, `required`, `aria-invalid` y `aria-describedby` en ambos radios:

```html
<fieldset class="field audiencia-field"
          aria-describedby="tieneDiscapacidad-hint tieneDiscapacidad-error">
    <legend>Videos que vas a ver</legend>
    <p class="field-hint" id="tieneDiscapacidad-hint">
        Elige qué videos ver. Es un dato sensible; se usa con tu consentimiento.
        <a th:href="@{/privacidad}">Ver privacidad</a>.
    </p>
    <div class="audiencia-switch">
        <input id="tieneDiscapacidad-no" class="audiencia-switch__input" type="radio"
               th:field="*{tieneDiscapacidad}" value="false" required>
        <label class="audiencia-switch__face audiencia-switch__face--no"
               for="tieneDiscapacidad-no">No</label>
        <input id="tieneDiscapacidad-si" class="audiencia-switch__input" type="radio"
               th:field="*{tieneDiscapacidad}" value="true" required>
        <label class="audiencia-switch__face audiencia-switch__face--si"
               for="tieneDiscapacidad-si">Sí</label>
        <span class="audiencia-switch__knob" aria-hidden="true">
            <span class="audiencia-switch__empty">Elige</span>
        </span>
    </div>
    <p class="field-error" id="tieneDiscapacidad-error"
       th:if="${#fields.hasErrors('tieneDiscapacidad')}"
       th:errors="*{tieneDiscapacidad}" role="alert"></p>
</fieldset>
```

Además acortar el `auth-sub` de la línea 19-22 a `Empieza gratis y sin tarjeta.`.

- [ ] **Step 5: Reemplazar el fieldset de `auth-dialog.html`**

Mismo esqueleto con `name="tieneDiscapacidad"` en vez de `th:field`, ids `modal-tieneDiscapacidad-no` y `modal-tieneDiscapacidad` (el id actual del radio `true`, que `auth-modal.js:34` usa para errores), hints/errores `modal-tieneDiscapacidad-hint` / `modal-tieneDiscapacidad-error`, y `aria-describedby` equivalente. No cambiar `auth-modal.js` ni su `fieldNames`. Acortar también el `auth-sub` del modal a `Empieza gratis y sin tarjeta.`.

- [ ] **Step 6: Ejecutar los tests focalizados**

Run: `.\mvnw.cmd -B "-Dtest=InputValidationTest,LoginModalOnlyTest,AudienciaSwitchCssTest" test`

Expected: PASS, incluido `missingDiscapacidadShowsError` sin cambios.

- [ ] **Step 7: Commit**

```bash
git add src/main/resources/static/css/styles.css src/main/resources/templates/auth/register.html src/main/resources/templates/fragments/auth-dialog.html src/test/java/com/mundomanitas/api/config/InputValidationTest.java src/test/java/com/mundomanitas/api/config/LoginModalOnlyTest.java src/test/java/com/mundomanitas/api/config/AudienciaSwitchCssTest.java
git commit -m "feat: interruptor de audiencia en registro y modal"
```

### Task 3: Interruptor en Admin → Videos y Admin → Contenido

**Files:**
- Modify: `src/main/resources/templates/admin/video-form.html:63-82`
- Modify: `src/main/resources/templates/admin/contenido.html:232-246`
- Test: `src/test/java/com/mundomanitas/api/web/AdminPanelFlujoTest.java:529-537,303-321`
- Test: `src/test/java/com/mundomanitas/api/web/AdminContenidoPlantillaTest.java:107-123`

**Interfaces:**
- Consumes: clases `.audiencia-switch` de Task 2.
- Produces: ids `video-audiencia-no` / `video-audiencia-si` e `item-audiencia-no` / `item-audiencia-si`; hints `hint-video-audiencia` / `hint-item-audiencia`; errores `error-video-audiencia` / `error-item-audiencia`.

- [ ] **Step 1: Escribir los tests que fallan**

En `AdminContenidoPlantillaTest.rendersPage`, agregar:

```java
.andExpect(content().string(containsString("Audiencia del video")))
.andExpect(content().string(containsString("audiencia-switch")))
.andExpect(content().string(containsString("Elige")))
.andExpect(content().string(not(containsString("Sin discapacidad"))));
```

En `AdminPanelFlujoTest`, ampliar la comprobación de `GET /admin/videos/nuevo` con `content().string(containsString("audiencia-switch"))` y `content().string(containsString("Elige a quién va dirigido este video."))` (usa `MockMvcResultMatchers.content`).

Crear `createVideoSinAudienciaEsRechazado` en `AdminPanelFlujoTest`: mismo POST de `createVideoConAudiencia` pero sin `.param("paraDiscapacidad", ...)`, esperando `view().name("admin/video-form")`, contenido con `Indica si el video es para personas con discapacidad.` y `verify(catalog, never()).createVideo(any(AdminVideoFormulario.class), eq(actor))`.

- [ ] **Step 2: Ejecutar y confirmar que fallan**

Run: `.\mvnw.cmd -B "-Dtest=AdminPanelFlujoTest,AdminContenidoPlantillaTest" test`

Expected: FAIL; los fieldsets siguen con radios largos y el POST sin audiencia hoy no se comprueba.

- [ ] **Step 3: Reemplazar el fieldset de `video-form.html`**

Usar `fieldset class="admin-field admin-span-2 audiencia-field"` con `legend` `Audiencia del video`, `<small id="hint-video-audiencia" class="admin-hint">Elige a quién va dirigido este video.</small>`, radios `th:field="*{paraDiscapacidad}"` con `value="false"` / `value="true"` y `required`, caras `No` / `Sí`, knob con `Elige`, y `<small id="error-video-audiencia" class="admin-error" th:if="..." th:errors="*{paraDiscapacidad}">`. Conservar `aria-invalid` y `aria-describedby` actuales. No tocar DTO ni servicio: `@NotNull` en `AdminVideoFormulario` ya produce el mensaje esperado.

- [ ] **Step 4: Reemplazar el fieldset de `contenido.html`**

Mismo componente dentro de `<fieldset id="item-audiencia" class="admin-field admin-span-2 audiencia-field" data-item-audiencia th:hidden="*{type} != 'VIDEO'">`. Agregar `aria-describedby="hint-item-audiencia error-item-audiencia"`; radios `th:field="*{paraDiscapacidad}"` con `value="false"` / `value="true"`; `th:attr="aria-invalid=..."`; y un `<small id="error-item-audiencia" class="admin-error" th:if="${#fields.hasErrors('paraDiscapacidad')}" th:errors="*{paraDiscapacidad}"></small>`. Mantener `data-item-audiencia` y el `th:hidden` para que el control siga apareciendo solo con tipo `VIDEO`. No tocar el servicio: `AdminCursoContenidoServiceImpl` ya rechaza `paraDiscapacidad == null`.

- [ ] **Step 5: Ejecutar los tests focalizados**

Run: `.\mvnw.cmd -B "-Dtest=AdminPanelFlujoTest,AdminContenidoPlantillaTest" test`

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add src/main/resources/templates/admin/video-form.html src/main/resources/templates/admin/contenido.html src/test/java/com/mundomanitas/api/web/AdminPanelFlujoTest.java src/test/java/com/mundomanitas/api/web/AdminContenidoPlantillaTest.java
git commit -m "feat: interruptor de audiencia en formularios de admin"
```

### Task 4: Texto honesto en `/privacidad`

**Files:**
- Modify: `src/main/resources/templates/legal/privacidad.html:78-83`
- Test: `src/test/java/com/mundomanitas/api/config/DatosExposureAndRateLimitTest.java:118-127`

**Interfaces:**
- Consumes: texto actual del *Required 3* pendiente.
- Produces: párrafo que nombra el dato como sensible y recogido con consentimiento.

- [ ] **Step 1: Escribir el test que falla**

En `privacidadMencionaDiscapacidad`, reemplazar las aserciones por:

```java
assertThat(html).contains("si tienes discapacidad");
assertThat(html).contains("dato sensible que recogemos con tu consentimiento");
assertThat(html).contains("No pedimos diagnósticos ni documentos médicos");
assertThat(html).doesNotContain("No pedimos diagnósticos, documentos médicos ni información sensible");
```

- [ ] **Step 2: Ejecutar y confirmar que falla**

Run: `.\mvnw.cmd -B "-Dtest=DatosExposureAndRateLimitTest#privacidadMencionaDiscapacidad" test` (Si el surefire del proyecto no acepta el `#`, usar `.\mvnw.cmd -B "-Dtest=DatosExposureAndRateLimitTest" test`.)

Expected: FAIL; el párrafo todavía dice que no se pide información sensible.

- [ ] **Step 3: Corregir el párrafo**

Reemplazar el `<p>` de las líneas 78-83 por:

```html
<p>
    Tu respuesta sobre si tienes discapacidad es un dato sensible que recogemos
    con tu consentimiento al crear la cuenta y usamos solo para mostrarte los
    videos de tu audiencia. No pedimos diagnósticos ni documentos médicos.
</p>
```

- [ ] **Step 4: Ejecutar el test**

Run: `.\mvnw.cmd -B "-Dtest=DatosExposureAndRateLimitTest" test`

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/resources/templates/legal/privacidad.html src/test/java/com/mundomanitas/api/config/DatosExposureAndRateLimitTest.java
git commit -m "docs: aclarar el dato sensible de discapacidad en privacidad"
```

### Task 5: Verificación completa y revisión visual

**Files:**
- Ninguno obligatorio; solo ajustes correctivos si la verificación los encuentra.

**Interfaces:**
- Consumes: Tasks 1–4.
- Produces: rama lista para revisión, sin merge ni push.

- [ ] **Step 1: Suite completa**

Run: `.\mvnw.cmd -B test`

Expected: BUILD SUCCESS con todos los tests verdes.

- [ ] **Step 2: Empaquetar con la app detenida**

Detener el proceso Java que tenga abierto `target/api-0.0.1-SNAPSHOT.jar`, luego ejecutar:

Run: `.\mvnw.cmd -B -DskipTests package`

Expected: BUILD SUCCESS y JAR regenerado.

- [ ] **Step 3: Reiniciar la app y revisar visualmente**

Run: use el procedimiento ya conocido con `DATABASE_URL=jdbc:postgresql://localhost:5433/mundo_manitas_app`, `DB_USER=mundo_manitas`, `DB_PASSWORD=mundo_manitas` y log en `C:\Users\cesar\AppData\Local\Temp\opencode\cesar-uribe-2-app.log`.

Expected en `http://localhost:8080/`:

- `/registro`: `Elige` centrado, sin resaltado; clic en `No` desliza a la izquierda; clic en `Sí` desliza a la derecha con texto negro sobre verde; enviar sin elegir muestra `Indica si tienes discapacidad.`
- Modal de registro (portada con `?login`): mismo comportamiento y mismos ids.
- `/admin/videos/nuevo`: mismo control y error al guardar sin audiencia.
- Admin → Contenido con ítem `VIDEO`: mismo control, oculto al cambiar el tipo a `MATERIAL`.
- Modo claro y oscuro: foco visible con teclado y contraste del texto sobre el verde.

- [ ] **Step 4: Commit de ajustes visuales, si los hubiera**

```bash
git add <archivos ajustados>
git commit -m "fix: ajustes visuales del interruptor de audiencia"
```

Expected: `git status --short` limpio y sin `merge`, PR ni `push`.
