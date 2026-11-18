package com.mundomanitas.api.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Panel de la persona autenticada.
 *
 * <p>Es la entrada a la plataforma y vive separado del sitio público: usa
 * {@code fragments/app-layout} en vez de la cabecera de marketing. El acceso
 * lo exige {@link com.mundomanitas.api.config.SecurityConfig}; acá solo se
 * elige la plantilla.</p>
 */
@Controller
public class PanelController {

    @GetMapping("/panel")
    public String panel() {
        return "panel";
    }
}
