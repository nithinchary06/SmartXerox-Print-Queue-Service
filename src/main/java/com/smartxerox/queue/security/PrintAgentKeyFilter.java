package com.smartxerox.queue.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class PrintAgentKeyFilter extends OncePerRequestFilter {
    private final String key;
    public PrintAgentKeyFilter(String key) { this.key = key == null ? "" : key; }
    @Override protected boolean shouldNotFilter(HttpServletRequest request) { return !request.getRequestURI().startsWith("/api/v1/print-jobs/agent/"); }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                              FilterChain chain) throws ServletException, IOException {
        if (key.isBlank()) { response.setStatus(503); response.setContentType("application/json"); response.getWriter().write("{\"status\":503,\"message\":\"Print agent key is not configured\"}"); return; }
        String supplied = request.getHeader("X-Print-Agent-Key");
        boolean valid = supplied != null && MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8));
        if (!valid) { response.setStatus(401); response.setContentType("application/json"); response.getWriter().write("{\"status\":401,\"message\":\"Valid print agent key required\"}"); return; }
        chain.doFilter(request, response);
    }
}
