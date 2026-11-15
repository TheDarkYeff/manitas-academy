package com.mundomanitas.api.repository;

import com.mundomanitas.api.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Consultas sobre la tabla {@code users}.
 *
 * <p>El índice único del esquema es {@code ux_users_email on users (lower(email))},
 * así que la búsqueda que usa el login es {@link #findByEmailIgnoreCase(String)}:
 * {@code Ana@Mail.com} y {@code ana@mail.com} son la misma cuenta.</p>
 */
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByEmailIgnoreCase(String email);
}
