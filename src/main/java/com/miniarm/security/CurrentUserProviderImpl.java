package com.miniarm.security;

import com.miniarm.model.User;
import com.miniarm.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Default {@link CurrentUserProvider}. Reads the authentication from
 * {@link SecurityContextHolder} and unwraps the {@link UserPrincipal}.
 */
@Component
@RequiredArgsConstructor
public class CurrentUserProviderImpl implements CurrentUserProvider {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public User requireCurrentUser() {
        UserPrincipal principal = currentPrincipal();
        // Re-fetch with the organization eagerly joined so detached LAZY fields don't blow up.
        return userRepository.findByEmailWithOrganization(principal.getUsername())
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Authenticated user not found"));
    }

    @Override
    public UUID requireCurrentOrganizationId() {
        return currentPrincipal().getOrganizationId();
    }

    private UserPrincipal currentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserPrincipal up)) {
            throw new AuthenticationCredentialsNotFoundException("No authenticated principal in context");
        }
        return up;
    }
}
