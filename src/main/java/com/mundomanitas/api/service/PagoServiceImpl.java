package com.mundomanitas.api.service;

import com.mundomanitas.api.model.Pago;
import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.repository.PagoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Servicio de pagos sin pasarela configurada.
 *
 * <p>Conserva el historial y el contrato {@link PagoService}; el alta de planes
 * queda desactivada hasta que se integre Culqi. El plan nunca se activa desde
 * acá: solo lo hace la confirmación de un cargo real.</p>
 */
@Service
public class PagoServiceImpl implements PagoService {

    private final PagoRepository payments;

    public PagoServiceImpl(PagoRepository payments) {
        this.payments = payments;
    }

    @Override
    public boolean isEnabled() {
        return false;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Pago> history(Usuario usuario) {
        return payments.buscarPorUsuarioOrdenarPorFechaCreacionDesc(usuario);
    }
}
