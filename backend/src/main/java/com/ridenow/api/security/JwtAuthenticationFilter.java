package com.ridenow.api.security;

import java.io.IOException;
import java.time.Instant;
import java.util.Set;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ridenow.api.entity.AccountStatus;
import com.ridenow.api.repository.RevokedTokenRepository;
import com.ridenow.api.repository.UserRepository;
import com.ridenow.api.dto.ErrorResponse;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenService tokenService;
    private final UserRepository userRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(
        JwtTokenService tokenService,
        UserRepository userRepository,
        RevokedTokenRepository revokedTokenRepository,
        ObjectMapper objectMapper
    ) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Claims claims = tokenService.parse(authorization.substring(7).trim());
            String tokenId = claims.getId();
            Long userId = Long.valueOf(claims.getSubject());
            Instant expiresAt = claims.getExpiration().toInstant();
            if (tokenId == null || revokedTokenRepository.existsByTokenId(tokenId)) {
                writeUnauthorized(response);
                return;
            }

            var user = userRepository.findById(userId).orElse(null);
            if (user == null || user.getAccountStatus() != AccountStatus.ACTIVE) {
                writeUnauthorized(response);
                return;
            }

            Set<String> roles = user.getRoles().stream()
                .map(role -> role.getCode())
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
            RideNowPrincipal principal = new RideNowPrincipal(userId, user.getEmail(), roles, tokenId, expiresAt);
            var authentication = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (JwtException | IllegalArgumentException exception) {
            SecurityContextHolder.clearContext();
            writeUnauthorized(response);
        }
    }

    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ErrorResponse(
            Instant.now(),
            HttpServletResponse.SC_UNAUTHORIZED,
            "UNAUTHORIZED",
            "Bearer token is invalid, expired, or revoked.",
            null
        ));
    }
}
