package com.mundomanitas.api.controller;

import com.mundomanitas.api.dto.LoginRequest;
import com.mundomanitas.api.dto.LoginResponse;
import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Endpoint JSON de inicio de sesión.
 *
 * <p>El sitio inicia sesión con el formulario de Spring Security
 * ({@link AuthController#login}); este endpoint existe para clientes que
 * necesitan validar credenciales y recibir JSON. Se mantiene separado de
 * {@code AuthController} para no mezclar JSON con nombres de plantillas.</p>
 *
 * <p>Contrato:</p>
 * <ul>
 *   <li>200 → credenciales correctas.</li>
 *   <li>401 → correo inexistente, contraseña incorrecta o cuenta inactiva
 *       (mismo mensaje en los tres casos).</li>
 *   <li>400 → datos con formato inválido (lo resuelve {@code AuthExceptionHandler}).</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private final UsuarioService usuarioService;

    public AuthApiController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        Optional<Usuario> usuario = usuarioService.autenticar(request.email(), request.password());

        if (usuario.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse("Credenciales incorrectas", null));
        }

        return ResponseEntity.ok(new LoginResponse("Bienvenido de nuevo", usuario.get().getFullName()));
    }
}
