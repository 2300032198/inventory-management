package com.stockflow.auth.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Defense-in-depth CSRF protection for cookie-based auth endpoints
 * (/api/v1/auth/refresh and /api/v1/auth/logout). When a browser sends an
 * Origin header, it must match an explicitly configured allowed origin.
 */
@Component
public class CookieOriginProtectionFilter extends OncePerRequestFilter {

    private final Set<String> allowedOrigins;

    public CookieOriginProtectionFilter(
            @Value("${CORS_ALLOWED_ORIGINS:http://localhost:5173,http://127.0.0.1:5173}") String originsCsv) {
        this.allowedOrigins = Arrays.stream(originsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getRequestURI();
        boolean isCookieEndpoint = HttpMethod.POST.matches(req.getMethod())
                && ("/api/v1/auth/refresh".equals(path) || "/api/v1/auth/logout".equals(path));
        if (isCookieEndpoint) {
            String origin = req.getHeader("Origin");
            if (origin != null && !origin.isBlank() && !allowedOrigins.contains(origin.trim())) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                res.getWriter().write("{\"status\":403,\"code\":\"CSRF_ORIGIN_REJECTED\",\"message\":\"Origin is not allowed for cookie-authenticated auth endpoints.\"}");
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
