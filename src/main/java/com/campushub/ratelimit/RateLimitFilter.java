package com.campushub.ratelimit;

import com.campushub.common.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Applies configured rate limits to abuse-sensitive endpoints.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProperties properties;
    private final RateLimitService rateLimitService;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(RateLimitProperties properties, RateLimitService rateLimitService, ObjectMapper objectMapper) {
        this.properties = properties;
        this.rateLimitService = rateLimitService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String policyName = policyName(request);
        if (!properties.isEnabled() || policyName == null) {
            filterChain.doFilter(request, response);
            return;
        }

        RateLimitPolicy policy = properties.policy(policyName);
        RateLimitResult result = rateLimitService.consume(bucketKey(request, policyName), policy);
        response.setHeader("X-RateLimit-Limit", String.valueOf(policy.capacity()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remaining()));
        if (!result.allowed()) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(result.retryAfterSeconds()));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getWriter(), ApiResponse.error("Rate limit exceeded", List.of("RATE_LIMIT_EXCEEDED")));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String policyName(HttpServletRequest request) {
        String method = request.getMethod().toUpperCase(Locale.ROOT);
        String path = request.getRequestURI();
        if ("POST".equals(method) && (path.equals("/auth/login") || path.equals("/auth/refresh") || path.equals("/auth/logout"))) {
            return "auth";
        }
        if ("POST".equals(method) && path.equals("/api/v1/notes/upload")) {
            return "upload";
        }
        if ("POST".equals(method) && path.equals("/api/v1/community/sessions")) {
            return "community-session";
        }
        if ("POST".equals(method) && path.equals("/api/v1/community/sessions/rotate")) {
            return "community-session";
        }
        if (("POST".equals(method) || "PATCH".equals(method) || "DELETE".equals(method)) && path.matches("^/api/v1/community/posts/?[^/]*/comments/?$")) {
            return "community-comment";
        }
        if (("POST".equals(method) || "PATCH".equals(method) || "DELETE".equals(method)) && path.startsWith("/api/v1/community/comments")) {
            return "community-comment";
        }
        if ("POST".equals(method) && path.matches("^/api/v1/community/posts/[^/]+/votes$")) {
            return "community-vote";
        }
        if ("POST".equals(method) && path.equals("/api/v1/community/reports")) {
            return "community-report";
        }
        if (List.of("POST", "PATCH", "DELETE").contains(method) && path.startsWith("/api/v1/community/posts")) {
            return "community-post";
        }
        if (List.of("POST", "PUT", "PATCH", "DELETE").contains(method)
                && (path.startsWith("/api/v1/notes")
                || path.startsWith("/api/v1/events")
                || path.startsWith("/api/v1/marketplace")
                || path.startsWith("/api/v1/reviews")
                || path.startsWith("/api/v1/reports")
                || path.startsWith("/api/v1/placement")
                || path.matches("^/api/v1/professors/\\d+/reviews$"))) {
            return "write";
        }
        return null;
    }

    private String bucketKey(HttpServletRequest request, String policyName) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String actor = authentication != null && authentication.isAuthenticated() && authentication.getName() != null
                ? "user:" + authentication.getName().toLowerCase(Locale.ROOT)
                : "anon:" + clientIp(request);
        return policyName + ":" + actor;
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
