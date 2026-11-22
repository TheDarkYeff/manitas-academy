package com.mundomanitas.api.service;

import com.mundomanitas.api.dto.MembershipPlan;
import com.mundomanitas.api.model.Course;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Los tres planes de la portada.
 *
 * <p>Los montos están acá y no en la plantilla, así el HTML no guarda precios.
 * El plan anual equivale a diez meses: S/ 29 × 12 = S/ 348, y se cobran
 * S/ 290. Cuando entre Stripe, cada plan suma su {@code price_id} y su enlace
 * de Checkout; hasta entonces los planes pagos se muestran como
 * "próximamente".</p>
 */
@Service
public class MembershipPlans {

    private static final int MONTHLY_PRICE = 29;
    private static final int ANNUAL_PRICE = 290;

    private final CourseCatalog catalog;

    public MembershipPlans(CourseCatalog catalog) {
        this.catalog = catalog;
    }

    /** Los planes en el orden en que se muestran: gratis, mensual, anual. */
    public List<MembershipPlan> all() {
        long free = catalog.all().stream().filter(Course::free).count();
        long total = catalog.all().size();
        long premium = total - free;
        int yearOfMonths = MONTHLY_PRICE * 12;

        return List.of(
                new MembershipPlan(
                        "gratis",
                        "Gratis",
                        "S/ 0",
                        "para siempre",
                        "Para probar sin tarjeta y quedarte con lo que te gusta.",
                        null,
                        false,
                        true,
                        List.of(
                                free + " cursos gratuitos del catálogo",
                                "Intérprete en LSP y subtítulos revisados",
                                "Tu progreso guardado"),
                        List.of(
                                premium + " cursos premium",
                                "Certificados al terminar")),

                new MembershipPlan(
                        "mensual",
                        "Mensual",
                        "S/ " + MONTHLY_PRICE,
                        "al mes",
                        "Todo el catálogo, mes a mes y sin permanencia.",
                        "Recomendado",
                        true,
                        false,
                        List.of(
                                "Los " + total + " cursos del catálogo",
                                "Certificados al terminar",
                                "Cursos nuevos sin costo extra",
                                "Cancelás cuando quieras"),
                        List.of(
                                "Descuento por pago anual")),

                new MembershipPlan(
                        "anual",
                        "Anual",
                        "S/ " + ANNUAL_PRICE,
                        "al año",
                        "Doce meses por el precio de diez.",
                        null,
                        false,
                        false,
                        List.of(
                                "Todo lo del plan mensual",
                                "2 meses gratis: S/ " + ANNUAL_PRICE
                                        + " en vez de S/ " + yearOfMonths,
                                "Precio fijo por 12 meses"),
                        List.of(
                                "Pago mes a mes"))
        );
    }
}
