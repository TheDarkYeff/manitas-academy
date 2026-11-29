package com.mundomanitas.api.web;

import com.mundomanitas.api.FakeDatosContract;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Limpieza de datos falsos")
class FakeDatosCleanupTest {


    @Test
    @DisplayName("la migración nueva borra solo los seis cursos sembrados")
    void migrationDeletesSeededSlugs() throws IOException {
        String sql = read(Path.of("src", "main", "resources", "db", "migration",
                "V12__remove_seeded_courses.sql"));

        assertThat(sql).contains("delete from courses where slug in");
        FakeDatosContract.SLUGS.forEach(slug -> assertThat(sql).contains("'" + slug + "'"));
        assertThat(sql).doesNotContain("truncate");
        assertThat(count(sql, "delete from courses")).isEqualTo(1);
    }

    @Test
    @DisplayName("ninguna plantilla muestra cursos, personas o cifras inventadas")
    void templatesHaveNoFakeDatos() throws IOException {
        try (Stream<Path> paths = Files.walk(Path.of("src", "main", "resources", "templates"))) {
            List<Path> templates = paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".html"))
                    .toList();
            assertThat(templates).isNotEmpty();
            for (Path plantilla : templates) {
                String html = read(plantilla);
                FakeDatosContract.TEXT.forEach(text -> assertThat(html).as(plantilla.toString())
                        .doesNotContain(text));
            }
        }
    }

    @Test
    @DisplayName("la portada toma el curso destacado de PostgreSQL")
    void featuredCursoComesFromBase() throws IOException {
        String home = read(Path.of("src", "main", "resources", "templates", "index.html"));
        String controller = read(Path.of("src", "main", "java", "com", "mundomanitas",
                "api", "controller", "HomeController.java"));

        assertThat(home).contains("${featured");
        assertThat(controller).contains("model.addAttribute(\"featured\"");
        assertThat(controller).contains("Curso::isFree");
    }

    @Test
    @DisplayName("no quedan portadas de los cursos falsos ni referencias a ellas")
    void seededImagesAreGone() throws IOException {
        Path folder = Path.of("src", "main", "resources", "static", "img", "cursos");
        assertThat(Files.exists(folder)).isFalse();

        List<String> textFiles = List.of(".html", ".css", ".js", ".md", ".yml", ".properties");
        try (Stream<Path> paths = Files.walk(Path.of("src", "main", "resources"))) {
            List<Path> files = paths.filter(Files::isRegularFile)
                    .filter(path -> !path.startsWith(Path.of("src", "main", "resources", "db")))
                    .filter(path -> textFiles.stream().anyMatch(path.toString()::endsWith))
                    .toList();
            for (Path file : files) {
                assertThat(read(file)).as(file.toString()).doesNotContain("/img/cursos/");
            }
        }
    }

    @Test
    @DisplayName("el README no fija cantidades de cursos")
    void readmeHasNoFixedCounts() throws IOException {
        String readme = read(Path.of("README.md"));
        assertThat(readme).doesNotContain("2 cursos abiertos");
        assertThat(readme).doesNotContain("Los 6 cursos del catálogo");
    }

    private String read(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private int count(String text, String needle) {
        return text.split(needle, -1).length - 1;
    }
}
