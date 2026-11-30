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
    public boolean enabled() {
        return !publicKey.isBlank() && !accessToken.isBlank() && !webhookSecret.isBlank();
    }
}
