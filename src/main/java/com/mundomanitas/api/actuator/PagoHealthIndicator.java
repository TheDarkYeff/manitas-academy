package com.mundomanitas.api.actuator;

import com.mundomanitas.api.service.PagoService;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Informa si hay una pasarela de pago configurada.
 *
 * <p>El bean {@code payments} indica configuración local, no conectividad
 * ni validez remota de las credenciales.</p>
 */
@Component("payments")
public class PagoHealthIndicator implements HealthIndicator {

    private final PagoService payments;

    public PagoHealthIndicator(PagoService payments) {
        this.payments = payments;
    }

    @Override
    public Health health() {
        if (!payments.isEnabled()) {
            return Health.unknown()
                    .withDetail("configured", false)
                    .build();
        }
        return Health.up()
                .withDetail("configured", true)
                .build();
    }
}
