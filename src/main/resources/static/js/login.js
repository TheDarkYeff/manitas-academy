/* =====================================================================
   Login — validación en el navegador + Fetch API
   Sin frameworks. Los mensajes se muestran debajo de cada campo y el
   botón se bloquea mientras se espera la respuesta del servidor.
   ===================================================================== */
(() => {
    "use strict";

    const ENDPOINT = "/api/auth/login";
    const MIN_PASSWORD_LENGTH = 8;
    const MAX_PASSWORD_LENGTH = 72;
    const MAX_EMAIL_LENGTH = 254;

    // Dominio con al menos un punto y una extensión de 2 o más letras.
    const EMAIL_PATTERN = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)*\.[A-Za-z]{2,}$/;

    const form = document.getElementById("login-form");
    const emailInput = document.getElementById("email");
    const passwordInput = document.getElementById("password");
    const submitButton = document.getElementById("submit-button");
    const submitLabel = submitButton.querySelector(".btn-text");
    const alertBox = document.getElementById("form-alert");
    const togglePassword = document.getElementById("toggle-password");

    const fields = {
        email: { input: emailInput, error: document.getElementById("email-error") },
        password: { input: passwordInput, error: document.getElementById("password-error") }
    };

    let submitting = false;

    /* -----------------------------------------------------------------
       Mensajes y estados visuales
       ----------------------------------------------------------------- */

    function showAlert(message) {
        alertBox.textContent = message;
        alertBox.hidden = false;
    }

    function hideAlert() {
        alertBox.hidden = true;
        alertBox.textContent = "";
    }

    function setFieldError(name, message) {
        const field = fields[name];

        if (!field) {
            return;
        }

        if (message) {
            field.error.textContent = message;
            field.error.hidden = false;
            field.input.setAttribute("aria-invalid", "true");
            field.input.classList.add("input-invalid");
        } else {
            field.error.textContent = "";
            field.error.hidden = true;
            field.input.removeAttribute("aria-invalid");
            field.input.classList.remove("input-invalid");
        }
    }

    function clearErrors() {
        setFieldError("email", "");
        setFieldError("password", "");
        hideAlert();
    }

    /* -----------------------------------------------------------------
       Reglas de validación
       ----------------------------------------------------------------- */

    function validateEmail() {
        const value = emailInput.value.trim();

        if (value === "") {
            return "Ingresá tu correo electrónico.";
        }

        if (value.length > MAX_EMAIL_LENGTH) {
            return "El correo es demasiado largo.";
        }

        if (!EMAIL_PATTERN.test(value)) {
            return "Ingresá un correo válido, por ejemplo nombre@dominio.com.";
        }

        return "";
    }

    function validatePassword() {
        const value = passwordInput.value;

        if (value === "") {
            return "Ingresá tu contraseña.";
        }

        if (value.length < MIN_PASSWORD_LENGTH) {
            return `La contraseña debe tener al menos ${MIN_PASSWORD_LENGTH} caracteres.`;
        }

        if (value.length > MAX_PASSWORD_LENGTH) {
            return `La contraseña no puede superar los ${MAX_PASSWORD_LENGTH} caracteres.`;
        }

        return "";
    }

    function validateField(name) {
        const message = name === "email" ? validateEmail() : validatePassword();
        setFieldError(name, message);
        return message === "";
    }

    function focusFirstInvalid() {
        const firstInvalid = [emailInput, passwordInput].find(
            (input) => input.getAttribute("aria-invalid") === "true"
        );

        if (firstInvalid) {
            firstInvalid.focus();
        }
    }

    /* -----------------------------------------------------------------
       Estado de carga (evita el doble envío)
       ----------------------------------------------------------------- */

    function setSubmitting(value) {
        submitting = value;
        submitButton.disabled = value;
        submitButton.setAttribute("aria-busy", value ? "true" : "false");
        submitLabel.textContent = value ? "Iniciando sesión…" : "Iniciar sesión";
    }

    /* -----------------------------------------------------------------
       Servidor
       ----------------------------------------------------------------- */

    async function readJson(response) {
        try {
            return await response.json();
        } catch (error) {
            return null;
        }
    }

    function applyServerErrors(data) {
        let applied = false;

        if (data && data.fields) {
            Object.entries(data.fields).forEach(([name, message]) => {
                if (fields[name]) {
                    setFieldError(name, message);
                    applied = true;
                }
            });
        }

        if (applied) {
            focusFirstInvalid();
        }

        showAlert((data && data.message) || "Revisá los datos ingresados.");
    }

    async function sendCredentials(email, password) {
        const response = await fetch(ENDPOINT, {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Accept": "application/json"
            },
            credentials: "same-origin",
            body: JSON.stringify({ email, password })
        });

        return { response, data: await readJson(response) };
    }

    /* -----------------------------------------------------------------
       Eventos
       ----------------------------------------------------------------- */

    Object.keys(fields).forEach((name) => {
        const input = fields[name].input;

        input.addEventListener("blur", () => {
            validateField(name);
        });

        input.addEventListener("input", () => {
            hideAlert();

            // Solo se revalida si el campo ya estaba marcado en rojo:
            // así no se molesta a quien todavía está escribiendo.
            if (input.getAttribute("aria-invalid") === "true") {
                validateField(name);
            }
        });
    });

    togglePassword.addEventListener("click", () => {
        const visible = passwordInput.type === "text";

        passwordInput.type = visible ? "password" : "text";
        togglePassword.textContent = visible ? "Mostrar" : "Ocultar";
        togglePassword.setAttribute("aria-pressed", visible ? "false" : "true");
        passwordInput.focus();
    });

    form.addEventListener("submit", async (event) => {
        event.preventDefault();

        if (submitting) {
            return;
        }

        clearErrors();

        const emailOk = validateField("email");
        const passwordOk = validateField("password");

        if (!emailOk || !passwordOk) {
            focusFirstInvalid();
            return;
        }

        setSubmitting(true);

        try {
            const { response, data } = await sendCredentials(
                emailInput.value.trim(),
                passwordInput.value
            );

            if (response.ok) {
                // Login correcto: la página principal del sistema.
                window.location.assign("/");
                return;
            }

            if (response.status === 401) {
                showAlert((data && data.message) || "Credenciales incorrectas.");
                passwordInput.select();
                return;
            }

            if (response.status === 400) {
                applyServerErrors(data);
                return;
            }

            showAlert(
                (data && data.message) ||
                `No pudimos iniciar sesión (error ${response.status}). Intentá de nuevo.`
            );
        } catch (error) {
            showAlert("No pudimos conectar con el servidor. Revisá tu conexión e intentá de nuevo.");
        } finally {
            setSubmitting(false);
        }
    });
})();
