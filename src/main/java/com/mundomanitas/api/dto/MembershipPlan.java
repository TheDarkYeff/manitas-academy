package com.mundomanitas.api.dto;

import java.util.List;

/**
 * Un plan de membresía tal como se muestra en la portada.
 *
 * <p>Los precios viven en {@link com.mundomanitas.api.service.MembershipPlans}
 * y no en la plantilla: cambiar S/ 29 por otro monto no toca el HTML.</p>
 *
 * @param key       identificador corto para los {@code id} del HTML
 * @param name      nombre visible del plan
 * @param price     monto con moneda ("S/ 29")
 * @param period    frecuencia ("al mes", "al año")
 * @param summary   una línea que explica para quién es
 * @param badge     rótulo de destacado, o {@code null}
 * @param featured  {@code true} si se pinta con el fondo negro
 * @param available {@code false} mientras el cobro no esté habilitado
 * @param includes  lo que el plan sí da
 * @param excludes  lo que el plan no da
 */
public record MembershipPlan(
        String key,
        String name,
        String price,
        String period,
        String summary,
        String badge,
        boolean featured,
        boolean available,
        List<String> includes,
        List<String> excludes
) {
}
