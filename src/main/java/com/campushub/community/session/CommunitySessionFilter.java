package com.campushub.community.session;

import com.campushub.common.ApiResponse;
import com.campushub.community.entity.AnonymousSession;
import com.campushub.exception.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

public class CommunitySessionFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Community-Session";

    private final CommunitySessionService communitySessionService;
    private final ObjectMapper objectMapper;

    public CommunitySessionFilter(CommunitySessionService communitySessionService, ObjectMapper objectMapper) {
        this.communitySessionService = communitySessionService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/v1/community");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String token = request.getHeader(HEADER_NAME);
        if (token == null || token.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            AnonymousSession session = communitySessionService.authenticate(token);
            CommunityPrincipal principal = new CommunityPrincipal(session.getId(), session.getPublicId(), session.getDisplayName(), session.getStatus());
            SecurityContextHolder.getContext().setAuthentication(new CommunityAuthenticationToken(principal));
            filterChain.doFilter(request, response);
        } catch (BusinessException exception) {
            SecurityContextHolder.clearContext();
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getWriter(), ApiResponse.error(exception.getMessage(), List.of(exception.getMessage())));
        }
    }
}
