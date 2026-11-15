package com.mundomanitas.api.service;

import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Pruebas de la validación de credenciales.
 *
 * <p>No levantan Spring ni la base de datos: el repositorio se simula y el
 * BCrypt es el real, para comprobar que la comparación del hash funciona.</p>
 */
class UsuarioServiceTest {

    private static final String EMAIL = "ana@mail.com";
    private static final String PASSWORD = "manitas123";

    private UsuarioRepository usuarioRepository;
    private UsuarioService usuarioService;
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        usuarioRepository = mock(UsuarioRepository.class);
        usuarioService = new UsuarioService(usuarioRepository, passwordEncoder);
    }

    private Usuario usuario(String email, String passwordPlano, boolean activo) {
        Usuario usuario = new Usuario(email, passwordEncoder.encode(passwordPlano), "Ana Torres", "STUDENT");
        usuario.setId(UUID.randomUUID());
        usuario.setActive(activo);
        return usuario;
    }

    @Test
    @DisplayName("autentica con correo y contraseña correctos")
    void autenticaCredencialesValidas() {
        when(usuarioRepository.findByEmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(usuario(EMAIL, PASSWORD, true)));

        assertTrue(usuarioService.autenticar("  ANA@Mail.com ", PASSWORD).isPresent());
    }

    @Test
    @DisplayName("rechaza una contraseña incorrecta")
    void rechazaPasswordIncorrecta() {
        when(usuarioRepository.findByEmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(usuario(EMAIL, PASSWORD, true)));

        assertTrue(usuarioService.autenticar(EMAIL, "otraClave123").isEmpty());
    }

    @Test
    @DisplayName("rechaza una cuenta desactivada")
    void rechazaCuentaInactiva() {
        when(usuarioRepository.findByEmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(usuario(EMAIL, PASSWORD, false)));

        assertTrue(usuarioService.autenticar(EMAIL, PASSWORD).isEmpty());
    }

    @Test
    @DisplayName("rechaza un correo que no está registrado")
    void rechazaCorreoInexistente() {
        when(usuarioRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.empty());

        assertTrue(usuarioService.autenticar(EMAIL, PASSWORD).isEmpty());
    }

    @Test
    @DisplayName("rechaza datos vacíos sin consultar la base")
    void rechazaDatosVacios() {
        assertTrue(usuarioService.autenticar("   ", PASSWORD).isEmpty());
        assertTrue(usuarioService.autenticar(EMAIL, "").isEmpty());
        assertTrue(usuarioService.autenticar(null, PASSWORD).isEmpty());

        verifyNoInteractions(usuarioRepository);
    }
}
