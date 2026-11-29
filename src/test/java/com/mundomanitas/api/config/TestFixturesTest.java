package com.mundomanitas.api.config;

import com.mundomanitas.api.model.Curso;
import com.mundomanitas.api.model.Inscripcion;
import com.mundomanitas.api.model.Plan;
import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.repository.ContenidoItemRepository;
import com.mundomanitas.api.repository.CursoRepository;
import com.mundomanitas.api.repository.InscripcionRepository;
import com.mundomanitas.api.repository.ItemProgresoRepository;
import com.mundomanitas.api.repository.LeccionProgresoRepository;
import com.mundomanitas.api.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifica que el perfil de test deja una base determinista y distinta de la de la app. */
@SpringBootTest
@Transactional
@DisplayName("Fixtures del perfil de prueba")
class TestFixturesTest {

    private static final String EMAIL = "luisfernandocastrodamian8@gmail.com";

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    @Autowired
    private UsuarioRepository users;

    @Autowired
    private CursoRepository courses;

    @Autowired
    private InscripcionRepository inscripciones;

    @Autowired
    private ContenidoItemRepository items;

    @Autowired
    private LeccionProgresoRepository lecciones;

    @Autowired
    private ItemProgresoRepository avanceItems;

    @Test
    @DisplayName("siembra los datos que esperan las pruebas de render sin tocar la base de la aplicación")
    void siembraLosDatosQueEsperanLasPruebas() {
        assertThat(datasourceUrl).contains("mundo_manitas_test");

        Usuario usuario = users.buscarPorEmailIgnorandoMayusculas(EMAIL).orElseThrow();
        assertThat(usuario.getRol()).isEqualTo("STUDENT");
        assertThat(usuario.getPlan()).isEqualTo(Plan.MONTHLY);

        Curso python = courses.buscarPorSlug("python").orElseThrow();
        Curso redes = courses.buscarPorSlug("redes").orElseThrow();
        assertThat(python.getEstado()).isEqualTo("PUBLICADO");
        assertThat(redes.getEstado()).isEqualTo("PUBLICADO");
        assertThat(python.getTitulo()).doesNotContain("Python desde cero", "Redes Neuronales");
        assertThat(redes.getTitulo()).doesNotContain("Python desde cero", "Redes Neuronales");

        Inscripcion inscripcion = inscripciones.buscarPorUsuarioAndCursoSlug(usuario, "redes").orElseThrow();
        assertThat(items.contarPorCursoId(redes.getId())).isEqualTo(7);
        assertThat(lecciones.contarPorInscripcionId(inscripcion.getId())).isZero();
        assertThat(avanceItems.contarPorInscripcionId(inscripcion.getId())).isZero();
    }
}
