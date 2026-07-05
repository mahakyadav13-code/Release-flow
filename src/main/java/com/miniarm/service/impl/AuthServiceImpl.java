package com.miniarm.service.impl;

import com.miniarm.dto.request.LoginRequest;
import com.miniarm.dto.request.RefreshTokenRequest;
import com.miniarm.dto.request.RegisterRequest;
import com.miniarm.dto.response.AuthResponse;
import com.miniarm.exception.DuplicateResourceException;
import com.miniarm.model.Organization;
import com.miniarm.model.User;
import com.miniarm.model.enums.AuditAction;
import com.miniarm.model.enums.OrganizationPlan;
import com.miniarm.model.enums.OrganizationStatus;
import com.miniarm.model.enums.Role;
import com.miniarm.repository.OrganizationRepository;
import com.miniarm.repository.UserRepository;
import com.miniarm.security.JwtUtil;
import com.miniarm.service.AuthService;
import com.miniarm.util.AuditLogger;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Default {@link AuthService}. Registration creates a new {@link Organization} and an
 * {@code ADMIN} user inside it (atomic). Login goes through Spring's
 * {@link AuthenticationManager} so password rules and account-status flags are honored.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements AuthService {

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final AuditLogger auditLogger;

    @Override
    public AuthResponse register(RegisterRequest request) {
        if (organizationRepository.existsBySlug(request.organizationSlug())) {
            throw new DuplicateResourceException(
                    "Organization slug already taken: " + request.organizationSlug());
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email already registered: " + request.email());
        }

        Organization org = organizationRepository.save(Organization.builder()
                .name(request.organizationName())
                .slug(request.organizationSlug())
                .plan(OrganizationPlan.FREE)
                .status(OrganizationStatus.ACTIVE)
                .build());

        User user = userRepository.save(User.builder()
                .fullName(request.fullName())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.ADMIN)
                .enabled(true)
                .organization(org)
                .build());

        auditLogger.log(AuditAction.ORGANIZATION_CREATED, org, user, "Organization", org.getId());
        auditLogger.log(AuditAction.USER_REGISTERED, org, user, "User", user.getId());

        return buildAuthResponse(user);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        } catch (Exception ex) {
            // Spring already differentiates DisabledException etc.; we fold into BadCredentials
            // for the API to avoid leaking which failed.
            throw new BadCredentialsException("Invalid email or password");
        }

        User user = userRepository.findByEmailWithOrganization(request.email())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        auditLogger.log(AuditAction.USER_LOGGED_IN, user.getOrganization(), user, "User", user.getId());
        return buildAuthResponse(user);
    }

    @Override
    public AuthResponse refresh(RefreshTokenRequest request) {
        Claims claims;
        try {
            claims = jwtUtil.parse(request.refreshToken());
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BadCredentialsException("Invalid or expired refresh token");
        }
        if (!JwtUtil.TYPE_REFRESH.equals(claims.get(JwtUtil.CLAIM_TYPE))) {
            throw new BadCredentialsException("Token is not a refresh token");
        }
        UUID userId = UUID.fromString(claims.getSubject());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("User not found"));
        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        String access = jwtUtil.generateAccessToken(user);
        String refresh = jwtUtil.generateRefreshToken(user);
        return new AuthResponse(
                access,
                refresh,
                "Bearer",
                jwtUtil.getAccessTokenExpirationSeconds(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getOrganization().getId(),
                user.getOrganization().getSlug()
        );
    }
}
