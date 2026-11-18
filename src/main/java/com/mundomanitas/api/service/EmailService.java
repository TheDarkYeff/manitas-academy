package com.mundomanitas.api.service;

import com.mundomanitas.api.model.User;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Envío de correos de la plataforma.
 *
 * <p>Si no hay contraseña de aplicación configurada
 * ({@code MAIL_PASSWORD}), no se intenta conectar con Gmail: el correo se
 * escribe en el log con su enlace para poder probar el flujo en desarrollo.</p>
 *
 * <p>Un fallo de SMTP nunca corta el registro ni la recuperación: se registra
 * en el log y la operación sigue.</p>
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;
    private final String from;
    private final String fromName;
    private final String baseUrl;
    private final boolean configured;

    public EmailService(
            JavaMailSender mailSender,
            SpringTemplateEngine templateEngine,
            @Value("${app.mail.from:mundomanitas2026@gmail.com}") String from,
            @Value("${app.mail.from-name:Mundo Manitas}") String fromName,
            @Value("${app.url:http://localhost:8080}") String baseUrl,
            @Value("${spring.mail.password:}") String mailPassword
    ) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.from = from;
        this.fromName = fromName;
        this.baseUrl = baseUrl;
        this.configured = mailPassword != null && !mailPassword.isBlank();

        if (!this.configured) {
            log.warn("MAIL_PASSWORD vacío: los correos se escriben en el log (modo consola).");
        }
    }

    public void sendWelcome(User user) {
        Context context = context(user);
        context.setVariable("urlLogin", baseUrl + "/login");

        send(user.getEmail(),
                "Tu cuenta en Mundo Manitas está lista",
                "mail/welcome",
                context);
    }

    public void sendPasswordReset(User user, String resetUrl) {
        Context context = context(user);
        context.setVariable("url", resetUrl);
        context.setVariable("minutos", PasswordResetService.TOKEN_VALIDITY.toMinutes());

        send(user.getEmail(),
                "Restablecé tu contraseña",
                "mail/reset-password",
                context);
    }

    private Context context(User user) {
        Context context = new Context(Locale.forLanguageTag("es-PE"));
        context.setVariable("nombre", firstName(user.getFullName()));
        return context;
    }

    private void send(String to, String subject, String template, Context context) {
        String html = templateEngine.process(template, context);

        if (!configured) {
            log.info("[correo modo consola] para={} asunto={}", to, subject);
            Object link = context.getVariable("url");
            if (link != null) {
                log.info("[correo modo consola] enlace={}", link);
            }
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    true,
                    StandardCharsets.UTF_8.name()
            );

            helper.setFrom(new InternetAddress(from, fromName, StandardCharsets.UTF_8.name()));
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);

            mailSender.send(message);
            log.info("Correo '{}' enviado a {}", subject, to);
        } catch (Exception exception) {
            log.error("No se pudo enviar el correo '{}' a {}: {}", subject, to, exception.getMessage());
        }
    }

    private static String firstName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "hola";
        }

        return fullName.trim().split("\\s+")[0];
    }
}
