package com.mundomanitas.api.service;

import com.mundomanitas.api.model.Pago;
import com.mundomanitas.api.model.Usuario;

import java.util.List;

/**
 * Historial de cobros de la membresía.
 *
 * <p>El plan solo cambia cuando una pasarela confirma un cargo. Hoy no hay
 * ninguna integrada, así que {@link #isEnabled()} es {@code false} y no se
 * ofrecen botones de compra. La futura integración de Culqi implementará este
 * contrato sin tocar el controlador ni las plantillas.</p>
 */
public interface PagoService {

    /** Indica si hay una pasarela configurada y, por lo tanto, se puede cobrar. */
    boolean isEnabled();

    /** Movimientos del usuario, del más reciente al más antiguo. */
    List<Pago> history(Usuario usuario);
}
