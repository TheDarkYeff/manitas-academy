package com.mundomanitas.api.dto;

import java.util.Map;

/**
 * Error en formato JSON para la API.
 *
 * @param message mensaje general para mostrar en pantalla
 * @param fields  errores por campo (vacío si el problema no es de validación)
 */
public record ApiError(String message, Map<String, String> fields) {
}
