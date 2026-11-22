package com.mundomanitas.api.repository;

import com.mundomanitas.api.model.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Inscripciones de una cuenta. Se listan de la más reciente a la más vieja
 * para que el panel muestre primero lo último que abrió la persona.
 */
public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {

    List<Enrollment> findByUserIdOrderByEnrolledAtDesc(UUID userId);

    boolean existsByUserIdAndCourseSlug(UUID userId, String courseSlug);

    long countByUserId(UUID userId);
}
