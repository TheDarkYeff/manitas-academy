package com.mundomanitas.api.controller;

import com.mundomanitas.api.dto.ForgotPasswordForm;
import com.mundomanitas.api.dto.ResetPasswordForm;
import com.mundomanitas.api.service.PasswordResetService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * Recuperación de contraseña.
 *
 * <p>Flujo en dos pasos:</p>
 * <ol>
 *   <li>{@code GET /recuperar}: se pide el correo y se envía un enlace.</li>
 *   <li>{@code GET /recuperar/{token}}: el enlace del correo abre el
 *       formulario de contraseña nueva; {@code POST} la guarda.</li>
 * </ol>
 *
 * <p>El mensaje después de pedir el enlace es siempre el mismo, exista o no
 * la cuenta: así nadie puede averiguar qué correos están registrados.</p>
 */
@Controller
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    public PasswordResetController(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @GetMapping("/recuperar")
    public String forgotPassword(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new ForgotPasswordForm());
        }
        return "auth/forgot-password";
    }

    @PostMapping("/recuperar")
    public String sendResetLink(
            @Valid @ModelAttribute("form") ForgotPasswordForm form,
            BindingResult result
    ) {
        if (result.hasErrors()) {
            return "auth/forgot-password";
        }

        passwordResetService.requestReset(form.getEmail());
        return "redirect:/recuperar?enviado";
    }

    @GetMapping("/recuperar/{token}")
    public String resetPassword(
            @PathVariable String token,
            Model model
    ) {
        if (!passwordResetService.isValid(token)) {
            return "redirect:/recuperar?invalido";
        }

        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new ResetPasswordForm());
        }
        model.addAttribute("token", token);
        return "auth/reset-password";
    }

    @PostMapping("/recuperar/{token}")
    public String saveNewPassword(
            @PathVariable String token,
            @Valid @ModelAttribute("form") ResetPasswordForm form,
            BindingResult result,
            Model model
    ) {
        if (!passwordResetService.isValid(token)) {
            return "redirect:/recuperar?invalido";
        }

        if (!form.getPassword().equals(form.getConfirmPassword())) {
            result.rejectValue(
                    "confirmPassword",
                    "password.mismatch",
                    "Las contraseñas no coinciden."
            );
        }

        if (result.hasErrors()) {
            model.addAttribute("token", token);
            return "auth/reset-password";
        }

        if (!passwordResetService.resetPassword(token, form.getPassword())) {
            return "redirect:/recuperar?invalido";
        }

        return "redirect:/login?reset";
    }
}
