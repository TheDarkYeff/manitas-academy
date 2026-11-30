package com.mundomanitas.api.service.admin;

import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** La cuenta se crea una vez; la clave se sincroniza con ADMIN_PASSWORD. */
@DisplayName("Bootstrap de la cuenta administradora")
class AdminBootstrapServiceTest {

    private final UsuarioRepository users = mock(UsuarioRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final AdminBootstrapService service = new AdminBootstrapServiceImpl(users, encoder);

    @Test
    @DisplayName("crea el admin con el correo normalizado y la clave cifrada")
    void createsAdminWhenMissing() {
        when(users.buscarPorEmailIgnorandoMayusculas("admin@damianprint.com")).thenReturn(Optional.empty());
        when(encoder.encode("Clave12345!")).thenReturn("hash-bcrypt");

        service.ensureAdmin(" ADMIN@DamianPrint.com ", "Clave12345!");

        ArgumentCaptor<Usuario> saved = ArgumentCaptor.forClass(Usuario.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@damianprint.com");
        assertThat(saved.getValue().getContrasenaHash()).isEqualTo("hash-bcrypt");
        assertThat(saved.getValue().getNombreCompleto()).isEqualTo("Administrador");
        assertThat(saved.getValue().getRol()).isEqualTo("ADMIN");
        assertThat(saved.getValue().isActivo()).isTrue();
    }

    @Test
    @DisplayName("promueve una cuenta existente y sincroniza su clave desde ADMIN_PASSWORD")
    void promotesExistingEstudiante() {
        Usuario existing = new Usuario("admin@damianprint.com", "hash-viejo", "Administrador");
        when(users.buscarPorEmailIgnorandoMayusculas("admin@damianprint.com")).thenReturn(Optional.of(existing));
        when(encoder.matches("Clave12345!", "hash-viejo")).thenReturn(false);
        when(encoder.encode("Clave12345!")).thenReturn("hash-nuevo");

        service.ensureAdmin("admin@damianprint.com", "Clave12345!");

        verify(users).save(existing);
        assertThat(existing.getRol()).isEqualTo("ADMIN");
        assertThat(existing.getContrasenaHash()).isEqualTo("hash-nuevo");
    }

    @Test
    @DisplayName("no toca una cuenta administradora cuya clave ya coincide")
    void leavesExistingAdminUntouched() {
        Usuario existing = new Usuario("admin@damianprint.com", "hash-viejo", "Administrador");
        existing.changeRol("ADMIN");
        when(users.buscarPorEmailIgnorandoMayusculas("admin@damianprint.com")).thenReturn(Optional.of(existing));
        when(encoder.matches("OtraClave123!", "hash-viejo")).thenReturn(true);

        service.ensureAdmin("admin@damianprint.com", "OtraClave123!");

        verify(users, never()).save(any(Usuario.class));
        assertThat(existing.getContrasenaHash()).isEqualTo("hash-viejo");
    }

    @Test
    @DisplayName("rechaza una contraseña vacía antes de tocar la base")
    void rejectsBlankContrasena() {
        assertThatThrownBy(() -> service.ensureAdmin("admin@damianprint.com", "   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La contraseña del administrador no puede estar vacía.");
        verifyNoInteractions(users, encoder);
    }

    @Test
    @DisplayName("rechaza un correo vacío antes de tocar la base")
    void rejectsBlankEmail() {
        assertThatThrownBy(() -> service.ensureAdmin("  ", "Clave12345!"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El correo del administrador no puede estar vacío.");
        verifyNoInteractions(users, encoder);
    }

}
