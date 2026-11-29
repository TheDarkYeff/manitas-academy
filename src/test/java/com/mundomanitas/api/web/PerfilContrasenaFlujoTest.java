package com.mundomanitas.api.web;

import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.repository.UsuarioRepository;
import com.mundomanitas.api.security.AutenticadoUsuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.MethodParameter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** El cambio de contraseña del perfil debe persistir y servir para entrar. */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@Transactional
@DisplayName("Cambio de contraseña desde el perfil del estudiante")
class PerfilContrasenaFlujoTest {

    private static final String CLAVE_ANTERIOR = "ClaveAnterior123!";
    private static final String CLAVE_NUEVA = "ClaveNueva456!";

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository users;
    @Autowired private PasswordEncoder encoder;
    @Autowired private WebApplicationContext context;

    private RequestMappingHandlerAdapter adapter;
    private List<HandlerMethodArgumentResolver> originalResolvers;
    private Usuario estudiante;

    @BeforeEach
    void setUp() {
        // El advice global pide `Authentication`; con los filtros apagados hay
        // que resolverlo igual que en el arranque real de la aplicación.
        adapter = context.getBean(RequestMappingHandlerAdapter.class);
        originalResolvers = adapter.getArgumentResolvers();
        List<HandlerMethodArgumentResolver> resolvers = new ArrayList<>(originalResolvers);
        resolvers.add(0, new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return Authentication.class.isAssignableFrom(parameter.getParameterType());
            }

            @Override
            public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer container,
                                          NativeWebRequest request, WebDataBinderFactory binderFactory) {
                return SecurityContextHolder.getContext().getAuthentication();
            }
        });
        adapter.setArgumentResolvers(resolvers);

        estudiante = users.save(new Usuario(
                "cambio-clave-" + UUID.randomUUID() + "@test.local",
                encoder.encode(CLAVE_ANTERIOR),
                "Estudiante de prueba"));
        AutenticadoUsuario principal = new AutenticadoUsuario(estudiante);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                principal, "sin-clave", principal.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        adapter.setArgumentResolvers(originalResolvers);
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("envía los nombres del HTML, guarda la clave nueva y descarta la anterior")
    void cambiaContrasenaYPersiste() throws Exception {
        String html = mvc.perform(get("/panel/perfil"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        mvc.perform(post("/panel/perfil/contrasena")
                        .param(nombreCampo(html, "currentPassword"), CLAVE_ANTERIOR)
                        .param(nombreCampo(html, "newPassword"), CLAVE_NUEVA)
                        .param(nombreCampo(html, "confirmPassword"), CLAVE_NUEVA))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/panel/perfil#contrasena"))
                .andExpect(flash().attribute("panelOk", "Tu contraseña se actualizó."));

        String hash = users.findById(estudiante.getId()).orElseThrow().getContrasenaHash();
        assertThat(encoder.matches(CLAVE_NUEVA, hash)).isTrue();
        assertThat(encoder.matches(CLAVE_ANTERIOR, hash)).isFalse();
    }

    @Test
    @DisplayName("una contraseña actual incorrecta se muestra como error sin romper la página")
    void contrasenaActualIncorrectaMuestraError() throws Exception {
        mvc.perform(post("/panel/perfil/contrasena")
                        .param("actualContrasena", "ClaveEquivocada123!")
                        .param("newContrasena", CLAVE_NUEVA)
                        .param("confirmContrasena", CLAVE_NUEVA))
                .andExpect(status().isOk())
                .andExpect(view().name("student/perfil"))
                .andExpect(model().attributeHasFieldErrorCode(
                        "contrasenaFormulario", "actualContrasena", "wrong"));
    }

    @Test
    @DisplayName("una confirmación distinta se muestra como error y no guarda el cambio")
    void confirmacionDistintaMuestraError() throws Exception {
        mvc.perform(post("/panel/perfil/contrasena")
                        .param("actualContrasena", CLAVE_ANTERIOR)
                        .param("newContrasena", CLAVE_NUEVA)
                        .param("confirmContrasena", "OtraClave789!"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/perfil"))
                .andExpect(model().attributeHasFieldErrorCode(
                        "contrasenaFormulario", "confirmContrasena", "mismatch"));

        String hash = users.findById(estudiante.getId()).orElseThrow().getContrasenaHash();
        assertThat(encoder.matches(CLAVE_ANTERIOR, hash)).isTrue();
    }

    private String nombreCampo(String html, String id) {
        Matcher matcher = Pattern.compile("id=\"" + Pattern.quote(id) + "\"[^>]*name=\"([^\"]+)\"")
                .matcher(html);
        assertThat(matcher.find()).as("el campo %s debe existir en el formulario", id).isTrue();
        return matcher.group(1);
    }
}
