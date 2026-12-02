package com.factorypulse.audit.filter;

import com.factorypulse.audit.service.AuditService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class AuditTrailFilter extends OncePerRequestFilter {

    private final AuditService auditService;

    public AuditTrailFilter(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        long start = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            String path = request.getRequestURI();
            String method = request.getMethod();
            boolean auditPath = path.startsWith("/api/") && !path.startsWith("/api-docs");
            boolean mutating = !"GET".equalsIgnoreCase(method) && !"OPTIONS".equalsIgnoreCase(method);
            boolean login = "/api/auth/login".equals(path);
            if (auditPath && (mutating || login)) {
                long duration = System.currentTimeMillis() - start;
                auditService.recordRequest("HTTP_" + method.toUpperCase(),
                        method + " " + path + " -> " + response.getStatus(),
                        method, path, response.getStatus(), duration);
            }
        }
    }
}
