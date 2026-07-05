package com.miniarm.security;

import com.miniarm.security.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Extracts a Bearer token from the {@code Authorization} header on every request,
 * validates it, and populates the {@link SecurityContextHolder} with a
 * {@link UserPrincipal}-backed authentication. Anonymous requests pass through
 * unchanged so the security config can choose to permit or reject them.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String header = request.getHeader(HEADER);
        if (header == null || !header.startsWith(PREFIX)) {
            chain.doFilter(request, response);
            return;
        }

        String token = header.substring(PREFIX.length());
        try {
            Claims claims = jwtUtil.parse(token);
            if (!JwtUtil.TYPE_ACCESS.equals(claims.get(JwtUtil.CLAIM_TYPE))) {
                chain.doFilter(request, response);
                return;
            }
            String email = null;
            // We use sub=userId, so re-load by subject -> id. To keep the filter cheap we
            // resolve email via DB. (For high-throughput systems cache by sub.)
            UserDetails details = userDetailsService.loadUserByUsername(
                    // Use the email claim if present; else look up by id - here we keep email out
                    // of the claims set and resolve via the principal email lookup using sub == id.
                    resolveEmailFromClaims(claims));
            email = details.getUsername();

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Rejecting JWT: {}", ex.getMessage());
            SecurityContextHolder.clearContext();
        }
        chain.doFilter(request, response);
    }

    /**
     * Helper: claims carry {@code sub = userId}. We embed the email as a custom claim
     * to avoid an extra DB hit on every request.
     */
    private String resolveEmailFromClaims(Claims claims) {
        Object email = claims.get("email");
        if (email == null) {
            // fallback - shouldn't happen for tokens we issue, but kept defensive
            throw new JwtException("missing email claim");
        }
        return email.toString();
    }
}
