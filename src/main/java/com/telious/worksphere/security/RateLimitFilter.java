package com.telious.worksphere.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simple per-IP rate limiter for the login endpoints. This throttles automated
 * credential-stuffing far faster than per-account lockout alone (an attacker
 * spraying many usernames from one IP is stopped here).
 *
 * <p>Implementation: an in-memory fixed one-minute window counter. Deliberately
 * dependency-free and easy to explain; a production/multi-instance deployment
 * would use a shared store (e.g. Redis + Bucket4j) instead - noted in docs.
 *
 * <p>Instantiated by {@code SecurityConfig} (not a {@code @Component}) so Spring
 * Boot does not auto-register it for every request.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    /** Only POSTs to these paths are counted. */
    private static final Set<String> LIMITED_PATHS = Set.of("/login", "/api/auth/login");

    private final int maxPerMinute;

    /** key = ip|epochMinute  ->  request count in that minute. */
    private final ConcurrentHashMap<String, AtomicInteger> counters = new ConcurrentHashMap<>();

    public RateLimitFilter(@Value("${worksphere.security.login-rate-limit-per-minute:10}") int maxPerMinute) {
        this.maxPerMinute = maxPerMinute;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        if ("POST".equalsIgnoreCase(request.getMethod())
                && LIMITED_PATHS.contains(request.getRequestURI())) {

            long minute = System.currentTimeMillis() / 60_000L;
            String key = clientIp(request) + "|" + minute;
            int count = counters.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();

            // Opportunistic cleanup so the map does not grow unbounded.
            if (counters.size() > 10_000) {
                counters.keySet().removeIf(k -> !k.endsWith("|" + minute));
            }

            if (count > maxPerMinute) {
                response.setStatus(429); // Too Many Requests
                response.setContentType("text/plain;charset=UTF-8");
                response.getWriter().write("Too many login attempts. Please wait a minute and try again.");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
