package com.supportdesk.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple per-address request limit on the public, abuse-prone endpoints (login, registration).
 * Fixed one-minute window kept in memory. Behind a reverse proxy, set server.forward-headers-strategy=native
 * so the real client address is used.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MILLIS = 60_000L;
    private static final Set<String> LIMITED_PATHS = Set.of("/api/auth/login", "/api/auth/register", "/api/companies");

    private static final class Window {
        long start;
        int count;
    }

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int maxRequestsPerMinute;
    private final SecurityErrorWriter errorWriter;

    public RateLimitFilter(int maxRequestsPerMinute, SecurityErrorWriter errorWriter) {
        this.maxRequestsPerMinute = maxRequestsPerMinute;
        this.errorWriter = errorWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !LIMITED_PATHS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long now = System.currentTimeMillis();
        String key = request.getRemoteAddr() + "|" + request.getRequestURI();

        Window window = windows.compute(key, (k, existing) -> {
            Window w = existing;
            if (w == null || now - w.start >= WINDOW_MILLIS) {
                w = new Window();
                w.start = now;
            }
            w.count++;
            return w;
        });

        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(e -> now - e.getValue().start >= WINDOW_MILLIS);
        }

        if (window.count > maxRequestsPerMinute) {
            response.setHeader("Retry-After", String.valueOf(Math.max(1, (WINDOW_MILLIS - (now - window.start)) / 1000)));
            errorWriter.writeError(response, HttpStatus.TOO_MANY_REQUESTS,
                    "Too many requests. Please wait a minute and try again.");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
