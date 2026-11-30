package com.mundomanitas.api.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Pantalla de facturación")
class FacturacionVistaTest {

    @Test
    @DisplayName("los planes muestran botón de compra cuando el cobro está habilitado")
    void planesTienenBotonDeCompra() throws IOException {
        String facturacion = read("templates/student/facturacion.html");

        assertThat(facturacion)
                .contains("data-checkout-plan=${opcion.name()}")
                .contains("th:if=\"${pagoEnabled}\"")
                .contains("/js/mercadopago.js");
    }

    @Test
    @DisplayName("sin credenciales explica qué variables faltan")
    void sinCredencialesExplicaLaCausa() throws IOException {
        String facturacion = read("templates/student/facturacion.html");

        assertThat(facturacion)
                .contains("MERCADOPAGO_PUBLIC_KEY")
                .contains("MERCADOPAGO_ACCESS_TOKEN")
                .contains("th:unless=\"${pagoEnabled}\"");
    }

    @Test
    @DisplayName("avisa cuando el webhook está desactivado")
    void avisaSiFaltaWebhook() throws IOException {
        String facturacion = read("templates/student/facturacion.html");

        assertThat(facturacion)
                .contains("MERCADOPAGO_WEBHOOK_SECRET")
                .contains("th:if=\"${pagoEnabled and !webhookConfigured}\"");
    }

    private String read(String path) throws IOException {
        try (var stream = new ClassPathResource(path).getInputStream()) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
