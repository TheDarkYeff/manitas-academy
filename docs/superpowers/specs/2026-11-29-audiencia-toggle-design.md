# Interruptor de audiencia — diseño

Estado: propuesta para aprobación (2026-11-29).

## Contexto

Los formularios de `/registro`, el modal de registro, Admin → Videos y Admin → Contenido (ítem `VIDEO`) muestran hoy un `fieldset`, un párrafo de 2–3 líneas y dos radios con frases completas. El usuario pidió reemplazar eso por un solo botón de encendido/apagado, con un diseño que contraste con la página y sin tanta información.

La lógica ya está cerrada: `users.tiene_discapacidad` y `videos.para_discapacidad` deciden qué video ve cada estudiante. Este cambio es solo de presentación; no altera endpoints, base de datos ni reglas de audiencia.

## Decisión

Reemplazar los radios visibles por un único control deslizante con tres estados visuales: **Elige** (inicial) y dos opciones con etiquetas explícitas (apagado / encendido). Detrás siguen existiendo dos radios nativos con `required` y valores `false`/`true`, para conservar la elección obligatoria y el envío del formulario sin JavaScript.

- Orden visual: la opción "sin discapacidad" a la izquierda, la de "con discapacidad" a la derecha; el knob arranca centrado con la palabra `Elige`.
- Al elegir la izquierda el knob va a la izquierda; al elegir la derecha, a la derecha. El lado activo usa `--accent` (#00ff00) con `--on-accent` (negro); el lado inactivo usa `--field` y `--line-strong`.
- Sin selección, ningún lado se resalta. El foco se muestra con `--focus`: negro en modo claro y verde en modo oscuro.
- Las etiquetas dentro del control son explícitas y responden a la pregunta del `legend`; `Elige` aparece solo en el knob inicial. El control se ajusta en ancho y tipografía para que no se corten.

## Texto en los formularios

- Estudiante (`/registro` y modal): la pregunta `¿Tienes discapacidad?` en el `legend` y una sola línea: `Elige qué videos ver. Es un dato sensible; se usa con tu consentimiento. Ver privacidad.` El enlace apunta a `/privacidad`. Las opciones del interruptor son `Sí, tengo discapacidad` / `No tengo discapacidad`.
- Administrador (Admin → Videos y ítem `VIDEO`): la pregunta `¿A quién va dirigido este video?` en el `legend` y una sola línea: `Elige a quién va dirigido este video.` Las opciones del interruptor son `Para personas con discapacidad` / `Sin discapacidad`. No se repite en el formulario el texto sobre diagnósticos.

`/privacidad` se ajusta para afirmar explícitamente que la respuesta de discapacidad sí es un dato sensible recogido con consentimiento, y que no se piden diagnósticos ni documentos médicos. Eso cierra el finding *Required 3* de la revisión anterior.

## Accesibilidad

- Se mantiene `fieldset` + `legend`.
- Los radios nativos siguen siendo enfocables y anunciados por su etiqueta; el adorno visual del knob es `aria-hidden="true"`.
- `aria-describedby` apunta a la línea corta y al error; `aria-invalid` se conserva cuando hay error.
- El estado inicial sigue siendo inválido: el formulario no envía hasta elegir una de las dos opciones, con el mismo mensaje de validación de hoy.
- El texto sobre el verde es negro (`--on-accent`), nunca verde sobre blanco. En modo oscuro se reutilizan los mismos tokens.

## Alcance en archivos

- `src/main/resources/templates/auth/register.html`
- `src/main/resources/templates/fragments/auth-dialog.html`
- `src/main/resources/templates/admin/video-form.html`
- `src/main/resources/templates/admin/contenido.html`
- `src/main/resources/static/css/styles.css`: componente reutilizable `audiencia-switch`, válido en claro, oscuro y panel admin.
- `src/main/resources/static/css/admin-ui.css`: solo si hace falta ajustar medida dentro del panel; se evita duplicar reglas.
- `src/main/resources/static/js/auth-modal.js`: solo si cambian ids/nombres; se conservan los actuales si es posible.
- `src/main/resources/templates/legal/privacidad.html` y `src/test/java/com/mundomanitas/api/config/DatosExposureAndRateLimitTest.java`.

## Fuera de alcance

- Cambios en servicios, repositorios, DTOs, migrations ni reglas de filtrado por audiencia.
- Cambios en `uses_lsp` ni en el flujo de progreso.
- Nuevos textos legales además del ajuste puntual de `/privacidad`.

## Verificación

- Tests focalizados: `.\mvnw.cmd -B "-Dtest=DatosExposureAndRateLimitTest,AdminCatalogServiceTest,AdminPanelFlujoTest,CursoContenidoServiceTest,LeccionProgresoServiceTest,EstudianteContenidoServiceTest" test`; después suite completa.
- Revisión visual en `/registro`, modal de registro, `/admin/videos/nuevo` y Admin → Contenido con ítem `VIDEO`, en claro y oscuro: estado `Elige`, selección de cada opción, foco con teclado y que las etiquetas no se corten.
- Confirmar que un POST de admin sin `paraDiscapacidad` sigue siendo rechazado por el servidor.

## Aprobación

Aprobado y ejecutado el 2026-11-29. El 2026-11-29 se aprobó además volver a la pregunta explícita y a las etiquetas descriptivas, manteniendo el interruptor compacto.
