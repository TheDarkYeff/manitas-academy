/* Menús del panel (cuenta y notificaciones): se cierran al tocar fuera
   o con Escape. */

(() => {
    const menus = [...document.querySelectorAll("[data-panel-menu]")];
    if (!menus.length) return;

    const closeAll = (except) => {
        for (const menu of menus) {
            if (menu !== except) menu.open = false;
        }
    };

    document.addEventListener("click", (event) => {
        for (const menu of menus) {
            if (menu.open && !menu.contains(event.target)) {
                menu.open = false;
            }
        }
    });

    for (const menu of menus) {
        menu.addEventListener("keydown", (event) => {
            if (event.key !== "Escape") return;
            menu.open = false;
            menu.querySelector("summary")?.focus();
        });

        // Al abrir uno, el otro se cierra: dos popovers a la vez se pisan.
        menu.addEventListener("toggle", () => {
            if (menu.open) closeAll(menu);
        });
    }
})();

/* El temario abre video, PDF o cuestionario en el panel izquierdo, sin
   recargar la página. Si la petición falla, se navega como siempre. */
(() => {
    const marcarActiva = (card) => {
        if (!card) return;
        document.querySelectorAll(".syllabus-item.is-activo")
                .forEach((otra) => otra.classList.remove("is-activo"));
        card.classList.add("is-activo");
    };

    const cargar = (url, card) => {
        const stage = document.querySelector(".course-stage");
        if (!stage) { window.location.assign(url); return; }
        fetch(url, {
            headers: { "X-Requested-With": "XMLHttpRequest" },
            credentials: "same-origin"
        })
        .then((respuesta) => {
            if (!respuesta.ok) throw new Error(String(respuesta.status));
            return respuesta.text();
        })
        .then((html) => {
            stage.outerHTML = html.trim();
            history.pushState({ url }, "", url);
            marcarActiva(card);
            window.dispatchEvent(new Event("stage:loaded"));
        })
        .catch(() => window.location.assign(url));
    };

    document.addEventListener("click", (event) => {
        const enlace = event.target.closest(".syllabus-item a, .syllabus-session-link");
        if (enlace && enlace.target !== "_blank" && !enlace.hasAttribute("download")) {
            event.preventDefault();
            cargar(enlace.href, enlace.closest(".syllabus-item"));
            return;
        }
        const card = event.target.closest(".syllabus-item");
        if (!card) return;
        if (event.target.closest("button, form, input, label, select, textarea")) return;
        const action = card.querySelector(".syllabus-item-actions a.syllabus-action");
        if (action) {
            event.preventDefault();
            cargar(action.href, card);
        }
    });

    /* Los formularios del escenario (marcar visto, enviar, reintentar)
       vuelven a pintar solo el panel izquierdo. */
    document.addEventListener("submit", (event) => {
        const form = event.target;
        if (!form.closest(".course-stage")) return;
        event.preventDefault();
        fetch(form.action, {
            method: "POST",
            body: new FormData(form),
            headers: { "X-Requested-With": "XMLHttpRequest" },
            credentials: "same-origin"
        })
        .then((respuesta) => {
            if (!respuesta.ok) throw new Error(String(respuesta.status));
            return respuesta.text();
        })
        .then((html) => {
            document.querySelector(".course-stage").outerHTML = html.trim();
            window.dispatchEvent(new Event("stage:loaded"));
        })
        .catch(() => form.submit());
    });

    window.addEventListener("popstate", () => cargar(window.location.href));
})();

/* El certificado se imprime (o se guarda en PDF) desde el navegador. */
(() => {
    for (const button of document.querySelectorAll("[data-print]")) {
        button.addEventListener("click", () => window.print());
    }
})();

/* YouTube informa el fin de la clase por postMessage. Es una pista, no una
   acción: marcar como visto sigue siendo una decisión confirmada con el botón. */
(() => {
    const allowed = ["https://www.youtube-nocookie.com", "https://www.youtube.com"];
    window.addEventListener("message", (event) => {
        if (!allowed.includes(event.origin)) return;
        // Se consulta en cada mensaje: el reproductor puede cambiar sin recarga.
        const hint = document.querySelector("[data-video-end-hint]");
        const frame = document.querySelector("[data-video-frame]");
        if (!hint || !frame || event.source !== frame.contentWindow) return;
        let data = event.data;
        if (typeof data === "string") {
            try {
                data = JSON.parse(data);
            } catch (error) {
                return;
            }
        }
        if (data && data.event === "onStateChange" && data.info === 0) {
            hint.textContent = "El video terminó. Si lo viste, marca la clase como vista.";
        }
    });
})();

/* Visor de PDF del temario. El archivo se pide con la sesión y se muestra
   desde un blob: así no se enmarca la respuesta privada, que el sitio sirve
   con X-Frame-Options: DENY. */
(() => {
    let objectUrl = null;
    window.addEventListener("pagehide", () => {
        if (objectUrl) URL.revokeObjectURL(objectUrl);
    });

    const cargar = () => {
        const frame = document.querySelector("[data-pdf-frame]");
        if (!frame || frame.src) return;
        const url = frame.dataset.pdfUrl;
        const status = document.querySelector("[data-pdf-status]");
        const say = (text) => {
            if (status) status.textContent = text;
        };

        if (!url) {
            say("No se pudo abrir el documento.");
            return;
        }

        say("Cargando documento…");
        fetch(url, { credentials: "same-origin" })
            .then((response) => {
                if (!response.ok) throw new Error("No se pudo abrir el documento");
                return response.blob();
            })
            .then((blob) => {
                if (objectUrl) URL.revokeObjectURL(objectUrl);
                objectUrl = URL.createObjectURL(blob);
                frame.src = objectUrl;
                say("Documento listo para leer.");
            })
            .catch(() => {
                say("No se pudo abrir el documento. Prueba descargarlo.");
            });
    };

    cargar();
    window.addEventListener("stage:loaded", cargar);
})();
