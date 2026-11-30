package com.mundomanitas.api.service;

import com.mundomanitas.api.model.Inscripcion;
import com.mundomanitas.api.model.Usuario;
import com.mundomanitas.api.repository.InscripcionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cierra un curso automáticamente cuando la persona terminó todo su contenido:
 * clases vistas y ejercicios realizados. No depende de un botón manual.
 */
@Service
public class CursoFinalizacionService {

    private static final Logger log = LoggerFactory.getLogger(CursoFinalizacionService.class);

    private final InscripcionRepository enrollments;
    private final CursoContenidoService contenido;
    private final NotificacionService notifications;
    private final CertificadoEmisorService certificates;

    public CursoFinalizacionService(
            InscripcionRepository enrollments,
            CursoContenidoService contenido,
            NotificacionService notifications,
            CertificadoEmisorService certificates
    ) {
        this.enrollments = enrollments;
        this.contenido = contenido;
        this.notifications = notifications;
        this.certificates = certificates;
    }

    /**
     * Completa la matrícula si todos los ítems visibles del temario ya están
     * vistos y el curso sigue publicado. Devuelve {@code true} solo la primera
     * vez que lo cierra.
     */
    @Transactional
    public boolean completarSiTermino(Usuario usuario, String slug) {
        if (usuario == null || slug == null || slug.isBlank()) return false;

        Inscripcion inscripcion = enrollments.buscarPorUsuarioAndCursoSlug(usuario, slug)
                .orElse(null);
        if (inscripcion == null || inscripcion.isFinalizado()) return false;
        if (inscripcion.getCurso() == null
                || !"PUBLICADO".equals(inscripcion.getCurso().getEstado())) {
            return false;
        }

        CursoContenidoService.Esquema esquema = contenido.esquema(
                inscripcion.getCurso().getId(), inscripcion.getId(), usuario, false);
        if (esquema.totalItems() == 0 || esquema.doneItems() < esquema.totalItems()) {
            return false;
        }

        inscripcion.complete();
        enrollments.save(inscripcion);
        notifications.notify(
                usuario,
                NotificacionService.COMPLETION,
                "Terminaste un curso",
                "Completaste todas las clases y ejercicios de «"
                        + inscripcion.getCurso().getTitulo() + "».",
                "/panel/certificados"
        );
        certificates.issueFor(inscripcion);
        log.info("Curso cerrado automáticamente usuario={} curso={}", usuario.getId(), slug);
        return true;
    }
}
