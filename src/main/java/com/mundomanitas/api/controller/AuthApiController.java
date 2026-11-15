package com.mundomanitas.api.controller;

import com.mundomanitas.api.dto.LoginRequest;
import com.mundomanitas.api.dto.LoginResponse;
import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.service.UsuarioService;
import jakarta.servlet.http.HttpSession;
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
 * <p>Se mantiene separado de {@link AuthController}, que devuelve las vistas
 * Thymeleaf: mezclar ambos en la misma clase hace que Spring interprete los
 * textos como nombres de plantilla.</p>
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

    /** Nombres de los atributos guardados en la sesión. */
    public static final String SESSION_USUARIO_ID = "usuarioId";
    public static final String SESSION_USUARIO_ROL = "usuarioRol";

    private final UsuarioService usuarioService;

    public AuthApiController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                               HttpSession session) {
        Optional<Usuario> usuario = usuarioService.autenticar(request.email(), request.password());

        if (usuario.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse("Credenciales incorrectas", null));
        }

        Usuario autenticado = usuario.get();

        // La sesión deja la puerta abierta para proteger rutas más adelante;
        // las páginas todavía son públicas porque SecurityConfig lo permite.
        session.setAttribute(SESSION_USUARIO_ID, autenticado.getId().toString());
        session.setAttribute(SESSION_USUARIO_ROL, autenticado.getRole());

        return ResponseEntity.ok(new LoginResponse("Bienvenido de nuevo", autenticado.getFullName()));
    }
}
