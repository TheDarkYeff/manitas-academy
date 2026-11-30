package com.mundomanitas.api.controller;

import com.mundomanitas.api.model.Plan;
import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.security.AutenticadoUsuario;
import com.mundomanitas.api.service.CuentaService;
import com.mundomanitas.api.service.PagoService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Suscripción e historial de cobros.
 *
 * <p>Los botones de compra aparecen al configurar Mercado Pago. La membresía
 * se activa únicamente después de verificar un cargo aprobado.</p>
 */
@Controller
@RequestMapping("/panel/facturacion")
public class FacturacionController {

    private final CuentaService accounts;
    private final PagoService payments;

    public FacturacionController(CuentaService accounts, PagoService payments) {
        this.accounts = accounts;
        this.payments = payments;
    }

    @GetMapping
    public String history(
            @AuthenticationPrincipal AutenticadoUsuario principal,
            Model model
    ) {
        Usuario usuario = accounts.require(principal.getId());
        Locale spanish = Locale.forLanguageTag("es");

        model.addAttribute("payments", payments.history(usuario));
        model.addAttribute("planes", Plan.purchasable());
        model.addAttribute("pagoEnabled", payments.isCheckoutEnabled());
        model.addAttribute("webhookConfigured", payments.isEnabled());
        model.addAttribute("subscriptionFinLabel", usuario.getSubscriptionFin() == null ? "" :
                usuario.getSubscriptionFin().format(
                        DateTimeFormatter.ofPattern("d 'de' MMMM yyyy", spanish)));
        return "student/facturacion";
    }
}
