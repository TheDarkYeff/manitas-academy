package com.mundomanitas.api.service;

import com.mundomanitas.api.config.MercadoPagoConfig;
import org.springframework.stereotype.Component;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class MercadoPagoSignature {
    private final MercadoPagoConfig config;
    public MercadoPagoSignature(MercadoPagoConfig config) { this.config = config; }

    public boolean valid(String id, String requestId, String signature) {
        if (id == null || !id.matches("[0-9]{1,30}") || requestId == null || requestId.isBlank()
                || signature == null || config.webhookSecret().isBlank()) return false;
        String timestamp = null, digest = null;
        for (String part : signature.split(",")) {
            String[] pair = part.trim().split("=", 2);
            if (pair.length == 2 && pair[0].equals("ts")) timestamp = pair[1];
            if (pair.length == 2 && pair[0].equals("v1")) digest = pair[1];
        }
        if (timestamp == null || !timestamp.matches("[0-9]{1,20}") || digest == null) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(config.webhookSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal(("id:" + id + ";request-id:" + requestId + ";ts:" + timestamp + ";").getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(expected, HexFormat.of().parseHex(digest));
        } catch (java.security.GeneralSecurityException | IllegalArgumentException e) { return false; }
    }
}
