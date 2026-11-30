package com.mundomanitas.api.service;

import com.mundomanitas.api.model.Pago;
import com.mundomanitas.api.model.Usuario;

import java.util.List;

/**
 * Historial de cobros de la membresía.
 *
 * <p>Mercado Pago confirma los cargos en el servidor. Los botones de compra
 * solo se muestran cuando están configuradas las credenciales y la firma webhook.</p>
 */
public interface PagoService {

    /** Indica si hay una pasarela configurada y, por lo tanto, se puede cobrar. */
    boolean isEnabled();

    /** Indica si se puede cobrar, aunque falte la firma del webhook. */
    boolean isCheckoutEnabled();

    /** Movimientos del usuario, del más reciente al más antiguo. */
    List<Pago> history(Usuario usuario);
}
