package com.mundomanitas.api.service;

import com.mundomanitas.api.model.PasswordResetToken;
import com.mundomanitas.api.model.User;
import com.mundomanitas.api.repository.PasswordResetTokenRepository;
import com.mundomanitas.api.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Flujo de recuperación de contraseña, sin Spring ni base de datos.
 *
 * <p>Se usan BCrypt real, un repositorio simulado y un {@link EmailService}
 * simulado, para comprobar el token, su vencimiento y el cambio de hash.</p>
 */
class PasswordResetServiceTest {

    private static final String EMAIL = "ana@mail.com";
    private static final String BASE_URL = "http://localhost:8080";

    private UserRepository users;
    private PasswordResetTokenRepository tokens;
    private EmailService emailService;
    private PasswordEncoder passwordEncoder;
    private PasswordResetService service;
    private User user;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        tokens = mock(PasswordResetTokenRepository.class);
        emailService = mock(EmailService.class);
        passwordEncoder = new BCryptPasswordEncoder();
        service = new PasswordResetService(users, tokens, passwordEncoder, emailService, BASE_URL);

        user = new User(EMAIL, passwordEncoder.encode("manitas123"), "Ana Torres");
    }

    /** Devuelve el token en claro que el servicio mandó por correo. */
    private String captureSentToken() {
        ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordReset(eq(user), url.capture());

        String sent = url.getValue();
        assertTrue(sent.startsWith(BASE_URL + "/recuperar/"));
        return sent.substring((BASE_URL + "/recuperar/").length());
    }

    private void givenTokenIsStored() {
        when(tokens.findByTokenHash(anyString()))
                .thenAnswer(invocation -> Optional.of(new PasswordResetToken(
                        user,
                        invocation.getArgument(0),
                        OffsetDateTime.now().plusMinutes(30)
                )));
    }

    @Test
    @DisplayName("emite un token y manda el enlace cuando el correo existe")
    void emiteTokenParaCuentaExistente() {
        when(users.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));

        service.requestReset("  ANA@Mail.com ");

        verify(tokens).deleteByUserId(user.getId());

        ArgumentCaptor<PasswordResetToken> saved = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokens).save(saved.capture());

        String rawToken = captureSentToken();
        assertEquals(PasswordResetService.hash(rawToken), saved.getValue().getTokenHash());
        assertNotEquals(rawToken, saved.getValue().getTokenHash());
        assertNull(saved.getValue().getUsedAt());
        assertTrue(saved.getValue().isUsable());
        assertTrue(saved.getValue().getExpiresAt().isAfter(OffsetDateTime.now().plusMinutes(25)));
        assertTrue(saved.getValue().getExpiresAt().isBefore(OffsetDateTime.now().plusMinutes(31)));
    }

    @Test
    @DisplayName("no manda nada si el correo no existe")
    void ignoraCorreoDesconocido() {
        when(users.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.empty());

        service.requestReset(EMAIL);

        verifyNoInteractions(emailService);
        verify(tokens, never()).save(any());
    }

    @Test
    @DisplayName("valida el token emitido y rechaza uno inventado")
    void validaElTokenEmitido() {
        givenTokenIsStored();

        assertTrue(service.isValid("token-real"));
        assertFalse(service.isValid(" "));
        assertFalse(service.isValid(null));
    }

    @Test
    @DisplayName("cambia la contraseña y quema el token")
    void cambiaLaContrasena() {
        givenTokenIsStored();

        assertTrue(service.resetPassword("token-real", "nuevaClave123"));

        assertTrue(passwordEncoder.matches("nuevaClave123", user.getPasswordHash()));
        assertFalse(passwordEncoder.matches("manitas123", user.getPasswordHash()));
    }

    @Test
    @DisplayName("rechaza un token vencido")
    void rechazaTokenVencido() {
        PasswordResetToken expired = new PasswordResetToken(
                user,
                PasswordResetService.hash("viejo"),
                OffsetDateTime.now().minusMinutes(1)
        );
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(expired));

        assertFalse(service.isValid("viejo"));
        assertFalse(service.resetPassword("viejo", "nuevaClave123"));
        assertNull(expired.getUsedAt());
        assertTrue(passwordEncoder.matches("manitas123", user.getPasswordHash()));
    }

    @Test
    @DisplayName("rechaza un token ya usado")
    void rechazaTokenUsado() {
        PasswordResetToken used = new PasswordResetToken(
                user,
                PasswordResetService.hash("usado"),
                OffsetDateTime.now().plusMinutes(10)
        );
        used.markUsed();
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(used));

        assertFalse(service.isValid("usado"));
        assertFalse(service.resetPassword("usado", "nuevaClave123"));
    }

    @Test
    @DisplayName("el hash es SHA-256 en hexadecimal")
    void hashEsSha256() {
        assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                PasswordResetService.hash("abc")
        );
    }
}
