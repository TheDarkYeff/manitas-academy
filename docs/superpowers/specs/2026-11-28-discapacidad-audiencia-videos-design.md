# Diseño: audiencia de videos según discapacidad declarada al registrarse

Fecha: 2026-11-28
Rama: `César_Uribe_2`
Checkout de trabajo: `C:\PROYECTO_FINAL_Mundo_Manitas`

## Intención

La persona debe decir, **al crear su cuenta**, si tiene discapacidad o no. Esa respuesta decide qué videos ve: los marcados para personas con discapacidad (en lengua de señas) o los videos normales. En administración, quien sube un video debe marcar para cuál de los dos grupos es, y el otro grupo no debe poder verlo.

Hoy ya existe una separación parecida con otro nombre: `users.uses_lsp` (la casilla «soy sordomudo/a o uso LSP») y los ítems `VIDEO_LSP` del temario. Se reutiliza esa base y se agrega una opción equivalente en el alta de videos.

## Objetivos

1. El registro —tanto la página `/registro` como el modal— pide de forma obligatoria `¿Tienes discapacidad? Sí / No`.
2. La respuesta se guarda como un bit en la cuenta y se usa como criterio de audiencia.
3. Cada video guarda si es `Para personas con discapacidad` o `Para personas sin discapacidad`, elegido al crearlo y editable al editarlo.
4. El estudiante solo ve, reproduce y marca como visto videos de su audiencia; los ítems `VIDEO_LSP` siguen reservados a cuentas con discapacidad.
5. El formulario de administración muestra la opción al subir y editar videos, y el listado permite ver el destino de cada video.
6. Los textos visibles dejan de afirmar que no se guardan datos de discapacidad.

## No objetivos y anti-objetivos

- No guardar tipo, grado, causa, diagnóstico ni documentos de discapacidad: **un solo booleano**, sin detalle médico.
- No pedir la opción después del registro ni ofrecer editarla en el panel en este cambio; se pregunta solo al crear la cuenta.
- No cambiar las preferencias de subtítulos, contraste, velocidad ni intérprete: `uses_lsp` sigue siendo esa preferencia, no el criterio de audiencia.
- No filtrar materiales, ejercicios, cursos ni certificados: solo videos.
- No detectar la discapacidad automáticamente ni deducirla del uso de LSP.

## Restricciones

- Flyway: no editar V1→V19 (cambiaría el checksum). La columna nueva va en `V20__audiencia_videos.sql`.
- PostgreSQL real en `localhost:5433`; la BD de prueba `mundo_manitas_test` se reconstruye con `scripts/reset-test-db.ps1`. La suite parte de 343 pruebas en verde.
- `templates/fragments/auth-dialog.html` envía el registro con `FormData`, y `static/js/auth-modal.js` tiene una lista `fieldNames` que replica los nombres de campo para mostrar errores.
- `templates/legal/privacidad.html:78` dice «No pedimos datos de salud ni información sensible»; `templates/student/accesibilidad.html:93` dice «No guardamos datos médicos ni discapacidades». Ambos textos quedan falsos con este cambio.
- Guardar una discapacidad es un dato sensible: debe ir acompañado de un aviso claro junto a la pregunta y de una explicación en privacidad.

## Approaches considerados

- **A — Elegido.** Un criterio nuevo (`tiene_discapacidad`) en la cuenta y otro (`para_discapacidad`) en cada video; se reutilizan los ítems `VIDEO_LSP` ya existentes y se corrigen los textos. Cumple literalmente lo pedido, mantiene una sola regla de audiencia y no exige migrar contenido.
- **B — Descartado.** Solo renombrar la pregunta actual y usar el tipo «Video LSP» de la pantalla *Contenido*. No pondría la opción al subir videos y no impediría que un video normal se vea desde una cuenta con discapacidad.
- **C — Descartado.** Eliminar `VIDEO_LSP` y unificar todo en el flag nuevo. Es más limpio a largo plazo, pero obliga a migrar el contenido ya cargado y aumenta el riesgo en este cambio.

## Decisiones de implementación

### Base de datos

- `V20__audiencia_videos.sql`:
  - `users.tiene_discapacidad boolean not null default false`; en la misma migración, `update users set tiene_discapacidad = uses_lsp where uses_lsp` para no perder el criterio de cuentas ya registradas.
  - `videos.para_discapacidad boolean not null default false`; los videos ya cargados quedan como «para personas sin discapacidad».
  - Comentarios de columna que describen el significado y que dejan claro que no se guarda ningún detalle médico. No se edita el comentario de V1 aunque diga «No se guarda ninguna discapacidad»: es histórico.
  - Los datos sembrados solo en test (`V19__test_fixtures.sql`) no se modifican: heredan los valores por defecto.

### Registro

- `RegistroFormulario`: se saca `quiereLsp`; se agrega `Boolean tieneDiscapacidad` con `@NotNull(message = "Indica si tienes discapacidad.")`. Se usa `Boolean` (no `boolean`) para que no responder sea un error y no se interprete como «No».
- `AuthServiceImpl.registro`: escribe el valor en `Usuario.tieneDiscapacidad` y mantiene `usaLsp` igual a esa respuesta, para que las cuentas nuevas sigan teniendo la experiencia en señas que ya ofrecía el registro.
- `auth/register.html`: reemplaza el fieldset de LSP por dos radios (`true`/`false`) con el texto de la opción A; incluye `id="tieneDiscapacidad-error"` para el error de validación y un aviso que explica que solo se guarda ese dato para elegir los videos.
- `fragments/auth-dialog.html`: mismo par de radios con `name="tieneDiscapacidad"`; `static/js/auth-modal.js` agrega `tieneDiscapacidad` a `fieldNames`. Los ids de los radios son distintos entre sí; el elemento de error se llama `modal-tieneDiscapacidad-error` para que el JS encuentre el mensaje del servidor.
- `AuthController` no cambia: `@Valid` ya devuelve la misma plantilla con los errores.

### Videos y audiencia

- `Video`: campo `paraDiscapacidad` mapeado a `videos.para_discapacidad`, pasado por el constructor y por `update(...)`.
- `AdminVideoFormulario`: `Boolean paraDiscapacidad` con `@NotNull(message = "Indica si el video es para personas con discapacidad.")`.
- `AdminCatalogServiceImpl`: propaga el valor en `createVideo`, `updateVideo` y `videoFormulario`; `admin/video-form.html` muestra los dos radios y su error; `admin/videos.html` muestra una etiqueta de audiencia por fila.
- La otra pantalla que crea videos (`admin/contenido.html`, tipo `VIDEO`) también pide la audiencia: `AdminItemFormulario` agrega `Boolean paraDiscapacidad`, exigido solo cuando `type = VIDEO` y ignorado en los demás tipos; `AdminCursoContenidoServiceImpl.createItem/updateItem` lo pasan al constructor y a `update(...)` de `Video`. El tipo `VIDEO_LSP` sigue siendo un ítem aparte y no usa este campo. Así ningún video entra sin destino declarado.
- `CursoContenidoServiceImpl`: la regla de audiencia pasa a usar `usuario.isTieneDiscapacidad()`:
  - `VIDEO_LSP`: solo para cuentas con discapacidad.
  - `VIDEO`: solo si `video.paraDiscapacidad` coincide con `tieneDiscapacidad`; si no, se trata como no disponible (404), también en `videoItem` y en `markVisto`.
  - `esquema(..., includeHidden=true)` sigue mostrando todo, para las vistas de administración.
  - Al filtrar varios videos de un módulo, cargar los videos en un mapa por id en vez de consultar uno por uno.
- `VideoReproduccionService.play`: recibe también el `Usuario` y rechaza con 404 un video de la otra audiencia; `EstudianteController` le pasa el usuario ya disponible. Ningún endpoint (`?video=…`, marcar visto) debe permitir saltarse esta comprobación.
- `uses_lsp` queda reducido a la preferencia de intérprete que se edita en Accesibilidad; **no** controla acceso. La audiencia de `VIDEO_LSP` y de `VIDEO` la decide `tiene_discapacidad` (con el flag del video en el segundo caso). Por eso, si alguien cambia su preferencia de LSP después, no cambia de audiencia.

### Textos

- `student/accesibilidad.html`: reemplazar «No guardamos datos médicos ni discapacidades» por una explicación de que se guarda solo si la persona tiene discapacidad, para mostrarle los videos correspondientes, y que no se guarda ningún detalle médico.
- `legal/privacidad.html`: agregar el bit de discapacidad a «Qué datos pedimos», quitar la frase «No pedimos datos de salud ni información sensible» y mencionar su finalidad (elegir videos) y la base de consentimiento.
- `AccesibilidadPreferencias.java`: corregir el javadoc que dice que no se guardan discapacidades; aclarar que esta entidad sigue guardando solo preferencias y que el dato de discapacidad vive en `users`.

### Pruebas (TDD)

- Escribir primero la prueba que falla y luego el código, en este orden:
  1. `AuthServiceTest`: el registro guarda `tieneDiscapacidad=true/false` y `usaLsp` espejo.
  2. `InputValidationTest` y `SoftwareFlujoTest`: falta la respuesta → error en `/registro`; la página y el modal incluyen los radios.
  3. `AdminCatalogServiceTest`, `AdminCursoContenidoServiceTest` y `AdminPanelFlujoTest`: alta y edición conservan el flag en las dos pantallas; los formularios lo muestran.
  4. `CursoContenidoServiceTest` y `VideoReproduccionServiceTest`: cada audiencia ve solo sus videos; `VIDEO_LSP` sigue restringido a cuentas con discapacidad aunque cambie `uses_lsp`; marcar visto un video ajeno falla.
- Verificación aceptada: reset de BD de prueba, `.\mvnw.cmd -B test` en verde y `.\mvnw.cmd -B -DskipTests package` con JAR; reiniciar la app y comprobar `/registro` y `/admin/videos/nuevo` en el navegador.

## Lo que queda al builder

- Nombres concretos de métodos y helpers, y dónde centralizar la comprobación de audiencia para que ningún endpoint la esquive.
- Detalles de CSS y de la etiqueta del listado de videos.
- Ajustes mecánicos en tests existentes que construyan `AdminVideoFormulario` o `Video` con el nuevo argumento.
- Si durante el TDD aparece un caso límite no cubierto aquí (por ejemplo, una cuenta con `uses_lsp=true` y videos normales), resolverlo con la regla de audiencia de este documento.
