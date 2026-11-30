package com.mundomanitas.api.controller;

import com.mundomanitas.api.config.MercadoPagoConfig;
import com.mundomanitas.api.model.Plan;
import com.mundomanitas.api.security.AutenticadoUsuario;
import com.mundomanitas.api.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController
public class MercadoPagoController {
    private final MercadoPagoService service;
    private final MercadoPagoConfig config;
    private final MercadoPagoSignature signature;
    public MercadoPagoController(MercadoPagoService service, MercadoPagoConfig config, MercadoPagoSignature signature) {
        this.service = service; this.config = config; this.signature = signature;
    }

    @PostMapping("/panel/facturacion/checkout")
    public Map<String, Object> start(@AuthenticationPrincipal AutenticadoUsuario user, @RequestParam Plan plan) {
        return Map.of("id", service.start(user.getId(), plan), "publicKey", config.publicKey(), "amount", plan.amountCents() / 100.0);
    }

    @PostMapping("/panel/facturacion/checkout/{id}")
    public Map<String, String> charge(@AuthenticationPrincipal AutenticadoUsuario user, @PathVariable UUID id,
                                       @RequestBody Map<String, Object> form) {
        return Map.of("status", service.charge(user.getId(), id, form));
    }

    @PostMapping("/webhooks/mercadopago")
    public void webhook(@RequestParam(name = "data.id", required = false) String id,
                        @RequestHeader(name = "x-request-id", required = false) String requestId,
                        @RequestHeader(name = "x-signature", required = false) String digest) {
        if (!signature.valid(id, requestId, digest)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        service.notification(id);
    }
}
