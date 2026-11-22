package com.mundomanitas.api.controller;

import com.mundomanitas.api.model.Course;
import com.mundomanitas.api.security.AuthenticatedUser;
import com.mundomanitas.api.service.EnrollmentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/**
 * Panel de la persona autenticada.
 *
 * <p>Es la entrada a la plataforma y vive separado del sitio público: usa
 * {@code fragments/app-layout} en vez de la cabecera de marketing. El acceso
 * lo exige {@link com.mundomanitas.api.config.SecurityConfig}; acá se cargan
 * los cursos en los que la persona ya está inscripta.</p>
 */
@Controller
public class PanelController {

    private final EnrollmentService enrollments;

    public PanelController(EnrollmentService enrollments) {
        this.enrollments = enrollments;
    }

    @GetMapping("/panel")
    public String panel(
            @AuthenticationPrincipal AuthenticatedUser account,
            Model model
    ) {
        List<Course> myCourses = account == null
                ? List.of()
                : enrollments.coursesOf(account.getId());

        model.addAttribute("myCourses", myCourses);
        model.addAttribute("myCoursesCount", myCourses.size());
        return "panel";
    }
}
