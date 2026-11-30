package com.mundomanitas.api.service;

import com.mundomanitas.api.model.Pago;
import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.repository.PagoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Historial y disponibilidad de Mercado Pago. La confirmación se procesa en
 * {@link MercadoPagoService} después de verificar el cargo con la pasarela.
 */
@Service
public class PagoServiceImpl implements PagoService {

    private final PagoRepository payments;
    private final com.mundomanitas.api.config.MercadoPagoConfig config;

    public PagoServiceImpl(PagoRepository payments, com.mundomanitas.api.config.MercadoPagoConfig config) {
        this.payments = payments;
        this.config = config;
    }

    @Override
    public boolean isEnabled() {
        return config.enabled();
    }

    @Override
    public boolean isCheckoutEnabled() {
        return config.checkoutEnabled();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Pago> history(Usuario usuario) {
        return payments.buscarPorUsuarioOrdenarPorFechaCreacionDesc(usuario);
    }
}
