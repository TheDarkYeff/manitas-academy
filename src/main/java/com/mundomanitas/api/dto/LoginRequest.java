package com.mundomanitas.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos que llegan al endpoint de login.
 *
 * <p>El límite de 72 caracteres de la contraseña no es arbitrario: BCrypt solo
 * usa los primeros 72 bytes. Validarlo en el servidor evita sorpresas cuando
 * se registre la cuenta.</p>
 */
public record LoginRequest(

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        @Size(max = 254, message = "El correo es demasiado largo")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
        String password
) {
}
