package com.mundomanitas.api.service;

import com.mundomanitas.api.config.MercadoPagoConfig;
import org.junit.jupiter.api.Test;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import static org.assertj.core.api.Assertions.*;

class MercadoPagoSignatureTest {
    @Test void verifiesSignatureAndRejectsTampering() throws Exception {
        var validator = new MercadoPagoSignature(new MercadoPagoConfig("pk", "token", "secret", "1", "2"));
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String digest = HexFormat.of().formatHex(mac.doFinal("id:123;request-id:req;ts:123456;".getBytes(StandardCharsets.UTF_8)));
        assertThat(validator.valid("123", "req", "ts=123456,v1=" + digest)).isTrue();
        assertThat(validator.valid("124", "req", "ts=123456,v1=" + digest)).isFalse();
        assertThat(validator.valid("123", "other", "ts=123456,v1=" + digest)).isFalse();
        assertThat(validator.valid("123", "req", "ts=123456,v1=invalid")).isFalse();
        assertThat(validator.valid("123", "req", null)).isFalse();
    }
}
