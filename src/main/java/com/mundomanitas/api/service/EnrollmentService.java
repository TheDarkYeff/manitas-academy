package com.mundomanitas.api.service;

import com.mundomanitas.api.model.Course;
import com.mundomanitas.api.model.Enrollment;
import com.mundomanitas.api.model.User;
import com.mundomanitas.api.repository.EnrollmentRepository;
import com.mundomanitas.api.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Inscripciones a cursos.
 *
 * <p>Inscribirse es idempotente: repetir el envío no duplica la fila. Solo se
 * aceptan cursos gratuitos; los premium dependen de una membresía que todavía
 * no se puede comprar, y esa decisión se valida acá, no en el botón.</p>
 */
@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollments;
    private final UserRepository users;
    private final CourseCatalog catalog;

    public EnrollmentService(
            EnrollmentRepository enrollments,
            UserRepository users,
            CourseCatalog catalog
    ) {
        this.enrollments = enrollments;
        this.users = users;
        this.catalog = catalog;
    }

    /**
     * Inscribe a la persona en un curso gratuito. Si ya estaba inscripta, no
     * hace nada.
     */
    @Transactional
    public void enroll(UUID userId, Course course) {
        if (!course.free()) {
            throw new IllegalArgumentException(
                    "El curso " + course.slug() + " requiere membresía");
        }
        if (enrollments.existsByUserIdAndCourseSlug(userId, course.slug())) {
            return;
        }

        User user = users.getReferenceById(userId);
        try {
            enrollments.save(new Enrollment(user, course.slug()));
        } catch (DataIntegrityViolationException alreadyEnrolled) {
            // Dos envíos simultáneos: el índice único ya lo resolvió.
        }
    }

    /** Cursos en los que está inscripta la persona, del más reciente al más viejo. */
    @Transactional(readOnly = true)
    public List<Course> coursesOf(UUID userId) {
        return enrollments.findByUserIdOrderByEnrolledAtDesc(userId).stream()
                .map(Enrollment::getCourseSlug)
                .map(catalog::findBySlug)
                .flatMap(Optional::stream)
                .toList();
    }

    /** Cantidad de cursos en los que está inscripta la persona. */
    @Transactional(readOnly = true)
    public long countOf(UUID userId) {
        return enrollments.countByUserId(userId);
    }

    /** {@code true} si la persona ya está inscripta en ese curso. */
    @Transactional(readOnly = true)
    public boolean isEnrolled(UUID userId, String courseSlug) {
        return enrollments.existsByUserIdAndCourseSlug(userId, courseSlug);
    }
}
