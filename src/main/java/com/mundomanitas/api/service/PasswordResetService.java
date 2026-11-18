package com.mundomanitas.api.service;

import com.mundomanitas.api.model.PasswordResetToken;
import com.mundomanitas.api.model.User;
import com.mundomanitas.api.repository.PasswordResetTokenRepository;
import com.mundomanitas.api.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

/**
 * Recuperación de contraseña con enlaces de un solo uso.
 *
 * <p>El token se genera con {@link SecureRandom}, viaja por correo y en la
 * base solo se guarda su hash SHA-256. Vale 30 minutos y se invalida al
 * usarse o al pedir uno nuevo.</p>
 */
@Service
public class PasswordResetService {

    /** Cuánto dura el enlace del correo. */
    public static final Duration TOKEN_VALIDITY = Duration.ofMinutes(30);

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 32;

    private final UserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final String baseUrl;

    public PasswordResetService(
            UserRepository users,
            PasswordResetTokenRepository tokens,
            PasswordEncoder passwordEncoder,
            EmailService emailService,
            @Value("${app.url:http://localhost:8080}") String baseUrl
    ) {
        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.baseUrl = baseUrl;
    }

    /**
     * Genera un enlace nuevo si el correo pertenece a una cuenta activa.
     *
     * <p>No informa si el correo existe: el controlador responde lo mismo en
     * los dos casos para no revelar qué cuentas están registradas.</p>
     */
    @Transactional
    public void requestReset(String rawEmail) {
        if (rawEmail == null || rawEmail.isBlank()) {
            return;
        }

        String email = rawEmail.trim().toLowerCase(Locale.ROOT);

        users.findByEmailIgnoreCase(email)
                .filter(User::isActive)
                .ifPresent(this::issueToken);
    }

    private void issueToken(User user) {
        String rawToken = generateToken();

        tokens.deleteByUserId(user.getId());
        tokens.save(new PasswordResetToken(
                user,
                hash(rawToken),
                OffsetDateTime.now().plus(TOKEN_VALIDITY)
        ));

        emailService.sendPasswordReset(user, baseUrl + "/recuperar/" + rawToken);
    }

    /**
     * Indica si el enlace todavía sirve para mostrar el formulario.
     */
    @Transactional(readOnly = true)
    public boolean isValid(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return false;
        }

        return tokens.findByTokenHash(hash(rawToken))
                .filter(PasswordResetToken::isUsable)
                .isPresent();
    }

    /**
     * Cambia la contraseña y quema el token.
     *
     * @return {@code false} si el enlace no existe, venció o ya se usó
     */
    @Transactional
    public boolean resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank() || newPassword == null || newPassword.isBlank()) {
            return false;
        }

        Optional<PasswordResetToken> found = tokens.findByTokenHash(hash(rawToken))
                .filter(PasswordResetToken::isUsable);

        if (found.isEmpty()) {
            return false;
        }

        PasswordResetToken token = found.get();
        token.getUser().setPasswordHash(passwordEncoder.encode(newPassword));
        token.markUsed();

        return true;
    }

    private static String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * SHA-256 en hexadecimal. Paquete privado para poder probarlo.
     */
    static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] result = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(result);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible", exception);
        }
    }
}
