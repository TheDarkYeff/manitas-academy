package com.mundomanitas.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public record MercadoPagoConfig(
        @Value("${app.mercadopago.public-key:}") String publicKey,
        @Value("${app.mercadopago.access-token:}") String accessToken,
        @Value("${app.mercadopago.webhook-secret:}") String webhookSecret,
        @Value("${app.mercadopago.collector-id:2920035809}") String collectorId,
        @Value("${app.mercadopago.application-id:376933370671413}") String applicationId) {

    /**
     * Credenciales mínimas para mostrar el formulario de tarjeta y cobrar.
     *
     * <p>La firma del webhook no se necesita para iniciar el cobro: el pago se
     * confirma en el servidor apenas Mercado Pago responde. Sin webhook solo se
     * pierden las confirmaciones asíncronas (por ejemplo, pagos pendientes).</p>
     */
    public boolean checkoutEnabled() {
        return !publicKey.isBlank() && !accessToken.isBlank();
    }

    /** Cobro y webhook configurados: confirmación completa, incluida la asíncrona. */
    public boolean enabled() {
        return checkoutEnabled() && !webhookSecret.isBlank();
    }
}
