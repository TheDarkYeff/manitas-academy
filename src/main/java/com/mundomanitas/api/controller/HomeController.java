package com.mundomanitas.api.controller;

import com.mundomanitas.api.service.CourseCatalog;
import com.mundomanitas.api.service.MembershipPlans;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Página principal de la plataforma.
 */
@Controller
public class HomeController {

    private final CourseCatalog catalog;
    private final MembershipPlans plans;

    public HomeController(CourseCatalog catalog, MembershipPlans plans) {
        this.catalog = catalog;
        this.plans = plans;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("courses", catalog.all());
        model.addAttribute("plans", plans.all());
        return "index";
    }

    @GetMapping("/nosotros")
    public String about() {
        return "nosotros";
    }
}
