package com.miniarm.service.impl;

import com.miniarm.config.JwtProperties;
import com.miniarm.dto.request.LoginRequest;
import com.miniarm.dto.request.RefreshTokenRequest;
import com.miniarm.dto.request.RegisterRequest;
import com.miniarm.dto.response.AuthResponse;
import com.miniarm.exception.DuplicateResourceException;
import com.miniarm.model.Organization;
import com.miniarm.model.User;
import com.miniarm.model.enums.Role;
import com.miniarm.repository.OrganizationRepository;
import com.miniarm.repository.UserRepository;
import com.miniarm.security.JwtUtil;
import com.miniarm.support.TestFixtures;
import com.miniarm.util.AuditLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock OrganizationRepository organizationRepository;
    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthenticationManager authenticationManager;
    @Mock AuditLogger auditLogger;

    JwtUtil jwtUtil;
    AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        // Real JwtUtil so generated tokens can be parsed inside the same test.
        JwtProperties props = new JwtProperties(
                "cmVsZWFzZWZsb3ctand0LXRlc3Qtc2VjcmV0LWtleS1mb3ItdGVzdHMtb25seQ==",
                3600_000L, 86_400_000L, "releaseflow");
        jwtUtil = new JwtUtil(props);

        authService = new AuthServiceImpl(
                organizationRepository, userRepository, passwordEncoder,
                authenticationManager, jwtUtil, auditLogger);
    }

    @Test
    void register_creates_org_and_admin_user() {
        RegisterRequest req = new RegisterRequest(
                "Ada Lovelace", "ada@acme.test", "password123",
                "Acme", "acme");

        when(organizationRepository.existsBySlug("acme")).thenReturn(false);
        when(userRepository.existsByEmail("ada@acme.test")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$10$hash");

        Organization saved = TestFixtures.org();
        when(organizationRepository.save(any(Organization.class))).thenReturn(saved);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        User savedUser = TestFixtures.user(saved, Role.ADMIN);
        when(userRepository.save(userCaptor.capture())).thenReturn(savedUser);

        AuthResponse resp = authService.register(req);

        assertThat(resp.accessToken()).isNotBlank();
        assertThat(resp.refreshToken()).isNotBlank();
        assertThat(resp.role()).isEqualTo(Role.ADMIN);
        assertThat(resp.organizationSlug()).isEqualTo("acme");

        User candidate = userCaptor.getValue();
        assertThat(candidate.getRole()).isEqualTo(Role.ADMIN);
        assertThat(candidate.getPasswordHash()).isEqualTo("$2a$10$hash");
        verify(auditLogger, times(2)).log(any(), any(), any(), anyString(), any());
    }

    @Test
    void register_rejects_duplicate_slug() {
        RegisterRequest req = new RegisterRequest("X", "x@x.test", "password123", "Acme", "acme");
        when(organizationRepository.existsBySlug("acme")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("slug");
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_rejects_duplicate_email() {
        RegisterRequest req = new RegisterRequest("X", "x@x.test", "password123", "Acme", "acme");
        when(organizationRepository.existsBySlug("acme")).thenReturn(false);
        when(userRepository.existsByEmail("x@x.test")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Email");
        verify(organizationRepository, never()).save(any());
    }

    @Test
    void login_returns_tokens_for_valid_credentials() {
        Organization org = TestFixtures.org();
        User user = TestFixtures.user(org, Role.DEVELOPER);
        LoginRequest req = new LoginRequest(user.getEmail(), "password123");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken(user.getEmail(), null));
        when(userRepository.findByEmailWithOrganization(user.getEmail())).thenReturn(Optional.of(user));

        AuthResponse resp = authService.login(req);

        assertThat(resp.accessToken()).isNotBlank();
        assertThat(resp.role()).isEqualTo(Role.DEVELOPER);
        verify(auditLogger).log(any(), any(), any(), anyString(), any());
    }

    @Test
    void login_rejects_bad_password() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() ->
                authService.login(new LoginRequest("user@acme.test", "wrong-password")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_returns_new_tokens_for_valid_refresh_token() {
        Organization org = TestFixtures.org();
        User user = TestFixtures.user(org, Role.ADMIN);

        String refresh = jwtUtil.generateRefreshToken(user);

        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        AuthResponse resp = authService.refresh(new RefreshTokenRequest(refresh));

        assertThat(resp.accessToken()).isNotBlank();
        assertThat(resp.userId()).isEqualTo(user.getId());
    }

    @Test
    void refresh_rejects_access_token_passed_as_refresh() {
        Organization org = TestFixtures.org();
        User user = TestFixtures.user(org, Role.ADMIN);

        String accessToken = jwtUtil.generateAccessToken(user);

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest(accessToken)))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_rejects_garbage_token() {
        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("not.a.jwt")))
                .isInstanceOf(BadCredentialsException.class);
    }
}
