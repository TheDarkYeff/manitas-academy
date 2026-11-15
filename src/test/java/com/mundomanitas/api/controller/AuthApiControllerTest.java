package com.mundomanitas.api.controller;

import com.mundomanitas.api.exception.AuthExceptionHandler;
import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP del endpoint de login: 200, 401 y 400.
 */
class AuthApiControllerTest {

    private UsuarioService usuarioService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        usuarioService = mock(UsuarioService.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AuthApiController(usuarioService))
                .setControllerAdvice(new AuthExceptionHandler())
                .build();
    }

    private Usuario usuario() {
        Usuario usuario = new Usuario("ana@mail.com", "hash-bcrypt", "Ana Torres", "STUDENT");
        usuario.setId(UUID.randomUUID());
        return usuario;
    }

    @Test
    @DisplayName("200 cuando las credenciales son correctas")
    void devuelveOk() throws Exception {
        when(usuarioService.autenticar("ana@mail.com", "manitas123"))
                .thenReturn(Optional.of(usuario()));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@mail.com\",\"password\":\"manitas123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Bienvenido de nuevo"))
                .andExpect(jsonPath("$.fullName").value("Ana Torres"));
    }

    @Test
    @DisplayName("401 cuando las credenciales fallan")
    void devuelveNoAutorizado() throws Exception {
        when(usuarioService.autenticar(anyString(), anyString())).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@mail.com\",\"password\":\"incorrecta1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales incorrectas"));
    }

    @Test
    @DisplayName("400 con formato de correo inválido")
    void rechazaCorreoInvalido() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"no-es-un-correo\",\"password\":\"manitas123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.email").exists());

        verifyNoInteractions(usuarioService);
    }

    @Test
    @DisplayName("400 con contraseña menor a 8 caracteres")
    void rechazaPasswordCorta() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@mail.com\",\"password\":\"corta\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.password").exists());

        verifyNoInteractions(usuarioService);
    }
}
