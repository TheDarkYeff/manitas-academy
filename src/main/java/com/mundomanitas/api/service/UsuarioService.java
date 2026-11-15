package com.mundomanitas.api.service;

import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

/**
 * Reglas de negocio de las cuentas.
 *
 * <p>No conoce HTTP ni Thymeleaf: recibe datos y devuelve el usuario o nada.
 * La contraseña se compara con BCrypt porque en la base solo existe el hash.</p>
 */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Valida el correo y la contraseña contra la base de datos.
     *
     * <p>Devuelve {@link Optional#empty()} tanto si el correo no existe como si
     * la contraseña no coincide o la cuenta está desactivada. El controlador
     * responde lo mismo en los tres casos para no revelar qué cuentas existen.</p>
     */
    @Transactional(readOnly = true)
    public Optional<Usuario> autenticar(String email, String password) {
        if (email == null || password == null) {
            return Optional.empty();
        }

        String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);
        if (emailNormalizado.isEmpty() || password.isEmpty()) {
            return Optional.empty();
        }

        return usuarioRepository.findByEmailIgnoreCase(emailNormalizado)
                .filter(Usuario::isActive)
                .filter(usuario -> passwordEncoder.matches(password, usuario.getPassword()));
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPorEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }

        return usuarioRepository.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT));
    }
}
