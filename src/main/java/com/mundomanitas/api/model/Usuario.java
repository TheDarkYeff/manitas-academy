package com.mundomanitas.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Cuenta de la plataforma.
 *
 * <p>La tabla la crea Flyway en {@code V1__accounts.sql} y se llama {@code users}.
 * Por eso el nombre de la tabla y de la columna de la contraseña se declaran
 * explícitamente: el esquema es la fuente de verdad, no las anotaciones
 * (ver {@code ddl-auto: validate} en {@code application.yml}).</p>
 *
 * <p>El atributo {@code password} guarda el <strong>hash BCrypt</strong>, nunca
 * la contraseña en texto plano: en PostgreSQL la columna se llama
 * {@code password_hash}.</p>
 *
 * <p>El sitio inicia sesión con {@link com.mundomanitas.api.model.User} y
 * Spring Security; esta entidad es el modelo de lectura del endpoint JSON
 * {@code /api/auth/login}, que mantiene el contrato pedido en el curso. Si el
 * equipo prefiere un solo mapeo, se puede migrar ese endpoint a
 * {@code UserRepository}.</p>
 */
@Entity
@Table(name = "users")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String password;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String role = "STUDENT";

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private String locale = "es-PE";

    protected Usuario() {
        // Requerido por JPA.
    }

    public Usuario(String email, String passwordHash, String fullName, String role) {
        this.email = email;
        this.password = passwordHash;
        this.fullName = fullName;
        this.role = role;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }
}
