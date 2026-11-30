package com.mundomanitas.api.web;

import com.mundomanitas.api.security.AutenticadoUsuario;
import com.mundomanitas.api.service.admin.MonitorService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Marca las cuentas autenticadas que están usando la plataforma. Corre después
 * de Spring Security para que el usuario ya esté resuelto en el contexto.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class PresenciaFilter extends OncePerRequestFilter {

    private static final List<String> OMITIR = List.of(
            "/js/", "/css/", "/img/", "/uploads/", "/webjars/", "/actuator/",
            "/favicon.ico", "/error");

    private final MonitorService monitor;

    public PresenciaFilter(@Lazy MonitorService monitor) {
        this.monitor = monitor;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {
        if (debeRegistrar(request.getRequestURI())) {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof AutenticadoUsuario principal) {
                monitor.registrarPresencia(principal.getId());
            }
        }
        chain.doFilter(request, response);
    }

    private boolean debeRegistrar(String uri) {
        if (uri == null) return false;
        return OMITIR.stream().noneMatch(uri::startsWith);
    }
}