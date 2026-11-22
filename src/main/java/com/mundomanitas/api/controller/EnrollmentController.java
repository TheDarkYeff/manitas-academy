package com.mundomanitas.api.controller;

import com.mundomanitas.api.model.Course;
import com.mundomanitas.api.security.AuthenticatedUser;
import com.mundomanitas.api.service.CourseCatalog;
import com.mundomanitas.api.service.EnrollmentService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;

/**
 * Inscripción a un curso desde su ficha.
 *
 * <p>Es un {@code POST} con token CSRF, no un enlace: la acción escribe en la
 * base. Si el curso es premium, no se inscribe a nadie y se devuelve a la
 * portada, a la sección de planes.</p>
 */
@Controller
public class EnrollmentController {

    private final CourseCatalog catalog;
    private final EnrollmentService enrollments;

    public EnrollmentController(CourseCatalog catalog, EnrollmentService enrollments) {
        this.catalog = catalog;
        this.enrollments = enrollments;
    }

    @PostMapping("/cursos/{slug}/inscribirme")
    public String enroll(
            @PathVariable String slug,
            @AuthenticationPrincipal AuthenticatedUser account,
            RedirectAttributes redirect
    ) {
        Course course = catalog.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Curso no encontrado"));

        if (account == null) {
            return "redirect:/login";
        }

        if (!course.free()) {
            redirect.addFlashAttribute("membershipRequired", course.title());
            return "redirect:/#membresia";
        }

        enrollments.enroll(account.getId(), course);
        redirect.addFlashAttribute("enrolledCourse", course.title());
        return "redirect:/panel";
    }
}
