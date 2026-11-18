package com.mundomanitas.api.controller;

import com.mundomanitas.api.service.PasswordResetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Rutas de recuperación de contraseña: formulario, enlace y contraseña nueva.
 */
class PasswordResetControllerTest {

    private PasswordResetService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(PasswordResetService.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new PasswordResetController(service))
                .build();
    }

    @Test
    @DisplayName("GET /recuperar muestra el formulario")
    void muestraElFormulario() throws Exception {
        mockMvc.perform(get("/recuperar"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/forgot-password"))
                .andExpect(model().attributeExists("form"));
    }

    @Test
    @DisplayName("POST /recuperar pide el enlace y avisa siempre lo mismo")
    void pideElEnlace() throws Exception {
        mockMvc.perform(post("/recuperar").param("email", "ana@mail.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/recuperar?enviado"));

        verify(service).requestReset("ana@mail.com");
    }

    @Test
    @DisplayName("POST /recuperar no llama al servicio con un correo inválido")
    void rechazaCorreoInvalido() throws Exception {
        mockMvc.perform(post("/recuperar").param("email", "no-es-correo"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/forgot-password"))
                .andExpect(model().attributeHasFieldErrors("form", "email"));

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("un enlace vencido vuelve al formulario con aviso")
    void enlaceInvalido() throws Exception {
        when(service.isValid("viejo")).thenReturn(false);

        mockMvc.perform(get("/recuperar/viejo"))
                .andExpect(redirectedUrl("/recuperar?invalido"));
    }

    @Test
    @DisplayName("un enlace válido abre el formulario de contraseña nueva")
    void enlaceValido() throws Exception {
        when(service.isValid("bueno")).thenReturn(true);

        mockMvc.perform(get("/recuperar/bueno"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/reset-password"))
                .andExpect(model().attribute("token", "bueno"));
    }

    @Test
    @DisplayName("las contraseñas distintas no se guardan")
    void rechazaContrasenasDistintas() throws Exception {
        when(service.isValid("bueno")).thenReturn(true);

        mockMvc.perform(post("/recuperar/bueno")
                        .param("password", "nuevaClave123")
                        .param("confirmPassword", "otraClave123"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/reset-password"))
                .andExpect(model().attributeHasFieldErrors("form", "confirmPassword"));

        verify(service, never()).resetPassword(anyString(), anyString());
    }

    @Test
    @DisplayName("con datos válidos guarda y manda al login")
    void guardaLaContrasena() throws Exception {
        when(service.isValid("bueno")).thenReturn(true);
        when(service.resetPassword("bueno", "nuevaClave123")).thenReturn(true);

        mockMvc.perform(post("/recuperar/bueno")
                        .param("password", "nuevaClave123")
                        .param("confirmPassword", "nuevaClave123"))
                .andExpect(redirectedUrl("/login?reset"));
    }
}
