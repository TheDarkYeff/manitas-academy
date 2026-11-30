package com.mundomanitas.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.mundomanitas.api.config.MercadoPagoConfig;
import com.mundomanitas.api.model.*;
import com.mundomanitas.api.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class MercadoPagoService {
    private final PagoRepository payments;
    private final UsuarioRepository users;
    private final MercadoPagoClient client;
    private final MercadoPagoConfig config;

    public MercadoPagoService(PagoRepository payments, UsuarioRepository users,
                              MercadoPagoClient client, MercadoPagoConfig config) {
        this.payments = payments; this.users = users; this.client = client; this.config = config;
    }

    @Transactional
    public UUID start(UUID user, Plan plan) {
        requireCheckout();
        if (plan == null || !plan.isPremium()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return payments.saveAndFlush(new Pago(users.findById(user).orElseThrow(), plan)).getId();
    }

    @Transactional
    public String charge(UUID user, UUID order, Map<String, Object> form) {
        requireCheckout();
        Pago pago = payments.lockById(order).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!pago.getUsuario().getId().equals(user)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!pago.isPending()) return pago.getStatus();
        if (pago.getMercadoPagoId() != null) return apply(pago, client.get(pago.getMercadoPagoId()));
        if (!(form.get("token") instanceof String token) || token.isBlank() || token.length() > 256
                || !(form.get("payment_method_id") instanceof String method) || !method.matches("[a-zA-Z0-9_]{1,50}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Map<String, Object> body = new HashMap<>();
        body.put("token", token);
        body.put("payment_method_id", method);
        if (form.get("issuer_id") instanceof String issuer && issuer.matches("[0-9]{1,20}")) body.put("issuer_id", issuer);
        body.put("installments", 1);
        body.put("transaction_amount", BigDecimal.valueOf(pago.getAmountCents(), 2));
        body.put("description", "Mundo Manitas - " + pago.getPlan().getLabel());
        body.put("external_reference", pago.getId().toString());
        Map<String, Object> payer = new HashMap<>();
        payer.put("email", pago.getUsuario().getEmail());
        if (form.get("payer") instanceof Map<?, ?> input && input.get("identification") instanceof Map<?, ?> identification) {
            Object type = identification.get("type"), number = identification.get("number");
            if (type instanceof String t && t.matches("[A-Za-z]{1,20}") && number instanceof String n && n.matches("[A-Za-z0-9-]{1,30}"))
                payer.put("identification", Map.of("type", t, "number", n));
        }
        body.put("payer", payer);
        return apply(pago, client.create(pago.getId().toString(), body));
    }

    @Transactional
    public void notification(String id) {
        requireEnabled();
        JsonNode result = client.get(id);
        UUID reference;
        try { reference = UUID.fromString(result.path("external_reference").asText()); }
        catch (IllegalArgumentException e) { return; }
        payments.lockById(reference).ifPresent(p -> apply(p, result));
    }

    String apply(Pago pago, JsonNode result) {
        String id = result.path("id").asText();
        if (!id.matches("[0-9]{1,30}")
                || !pago.getId().toString().equals(result.path("external_reference").asText())
                || !config.collectorId().equals(result.path("collector_id").asText())
                || !"PEN".equals(result.path("currency_id").asText())
                || !result.path("transaction_amount").isNumber()
                || BigDecimal.valueOf(pago.getAmountCents(), 2).compareTo(result.path("transaction_amount").decimalValue()) != 0
                || (pago.getMercadoPagoId() != null && !id.equals(pago.getMercadoPagoId())))
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "El pago no coincide con la operación.");
        pago.setMercadoPagoId(id);
        String status = result.path("status").asText();
        if ("approved".equals(status) && pago.isPending()) {
            Usuario user = users.lockById(pago.getUsuario().getId()).orElseThrow();
            OffsetDateTime start = OffsetDateTime.now();
            if (user.getSubscriptionFin() != null && user.getSubscriptionFin().isAfter(start)) start = user.getSubscriptionFin();
            OffsetDateTime end = pago.getPlan() == Plan.ANNUAL ? start.plusYears(1) : start.plusMonths(1);
            user.activateSubscription(pago.getPlan(), end);
            pago.markPagado(end);
        } else if (("rejected".equals(status) || "cancelled".equals(status)) && pago.isPending()) {
            pago.markFailed();
        } else if ("refunded".equals(status) || "charged_back".equals(status)) {
            Usuario user = users.lockById(pago.getUsuario().getId()).orElseThrow();
            if (pago.getPeriodFin() != null && pago.getPeriodFin().equals(user.getSubscriptionFin())) user.expiraSubscription();
            pago.markRefunded();
        }
        return pago.getStatus();
    }

    private void requireEnabled() {
        if (!config.enabled()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Pagos no disponibles.");
    }

    private void requireCheckout() {
        if (!config.checkoutEnabled()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Pagos no disponibles.");
    }
}
