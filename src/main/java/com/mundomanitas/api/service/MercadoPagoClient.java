package com.mundomanitas.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mundomanitas.api.config.MercadoPagoConfig;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** Solo transmite tokens de tarjeta. Nunca registra cuerpos ni credenciales. */
@Component
public class MercadoPagoClient {
    private final MercadoPagoConfig config;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public MercadoPagoClient(MercadoPagoConfig config) { this.config = config; }

    public JsonNode create(String key, Map<String, Object> body) {
        try {
            return send(request("/v1/payments").header("X-Idempotency-Key", key)
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build());
        } catch (java.io.IOException e) { throw unavailable(); }
    }

    public JsonNode get(String id) {
        if (id == null || !id.matches("[0-9]{1,30}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return send(request("/v1/payments/" + id).GET().build());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("https://api.mercadopago.com" + path))
                .timeout(Duration.ofSeconds(25)).header("Authorization", "Bearer " + config.accessToken())
                .header("Content-Type", "application/json");
    }

    private JsonNode send(HttpRequest request) {
        try {
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) throw unavailable();
            return json.readTree(response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (java.io.IOException e) { throw unavailable(); }
    }

    private ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "No se pudo confirmar el pago. Reintenta la misma operación.");
    }
}
