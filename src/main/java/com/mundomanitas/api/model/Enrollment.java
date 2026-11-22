package com.mundomanitas.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Inscripción de una persona a un curso.
 *
 * <p>La tabla la crea Flyway en {@code V2__enrollments.sql}. El curso se
 * guarda por {@code slug} porque el catálogo todavía vive en Java; el día que
 * pase a PostgreSQL, ese slug se reemplaza por una clave foránea.</p>
 */
@Entity
@Table(name = "enrollments")
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "course_slug", nullable = false)
    private String courseSlug;

    @Column(name = "enrolled_at", insertable = false, updatable = false)
    private OffsetDateTime enrolledAt;

    /** Constructor vacío que exige JPA. */
    protected Enrollment() {
    }

    public Enrollment(User user, String courseSlug) {
        this.user = user;
        this.courseSlug = courseSlug;
    }

    public UUID getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getCourseSlug() {
        return courseSlug;
    }

    public OffsetDateTime getEnrolledAt() {
        return enrolledAt;
    }
}
