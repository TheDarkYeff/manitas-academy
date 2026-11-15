package com.mundomanitas.api.dto;

/**
 * Respuesta del login.
 *
 * <p>Solo lleva el mensaje visible y el nombre de la persona. Nunca el hash,
 * el rol interno ni el identificador de la cuenta.</p>
 */
public record LoginResponse(String message, String fullName) {
}
