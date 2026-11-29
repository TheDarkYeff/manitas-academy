package com.mundomanitas.api;

import java.util.List;

/**
 * Contrato único de los datos falsos que V12 sacó del catálogo.
 *
 * <p>Lo comparten la prueba de limpieza de plantillas y la prueba de fixtures:
 * si una lista se actualiza, la otra no puede quedarse desfasada.</p>
 */
public final class FakeDatosContract {

    private FakeDatosContract() {
    }

    /** Slugs de los seis cursos inventados que V12 borró. */
    public static final List<String> SLUGS = List.of(
            "python-desde-cero",
            "desarrollo-web-html-css",
            "redes-y-soporte-tecnico",
            "ciberseguridad-basica",
            "bases-de-datos-sql",
            "mantenimiento-de-hardware");

    /** Títulos de esos seis cursos. */
    public static final List<String> TITLES = List.of(
            "Python desde cero",
            "Desarrollo web con HTML y CSS",
            "Redes y soporte técnico",
            "Ciberseguridad básica",
            "Bases de datos con SQL",
            "Mantenimiento de hardware");

    /** Textos, nombres y rutas de imagen que no deben aparecer en el proyecto. */
    public static final List<String> TEXT = List.of(
            "Python desde cero",
            "Rosa Quispe",
            "Luis Mamani",
            "Katherine Salazar",
            "32 lecciones",
            "20 lecciones",
            "2 cursos gratuitos",
            "Los 6 cursos del catálogo",
            "100% de las clases",
            "100% con intérprete",
            "0 subtítulos automáticos",
            "3 revisiones antes de publicar",
            "/img/cursos/");
}
