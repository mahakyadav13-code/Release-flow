package com.miniarm.service.impl;

import com.miniarm.dto.request.CreateUserRequest;
import com.miniarm.dto.request.UpdateUserRoleRequest;
import com.miniarm.dto.request.UpdateUserStatusRequest;
import com.miniarm.dto.response.UserDTO;
import com.miniarm.exception.DuplicateResourceException;
import com.miniarm.exception.ResourceNotFoundException;
import com.miniarm.model.User;
import com.miniarm.model.enums.AuditAction;
import com.miniarm.model.enums.Role;
import com.miniarm.repository.UserRepository;
import com.miniarm.security.CurrentUserProvider;
import com.miniarm.service.UserService;
import com.miniarm.util.AuditLogger;
import com.miniarm.util.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Default {@link UserService}. All operations are scoped to the authenticated
 * caller's organization. Self-modification rules:
 * <ul>
 *     <li>Admins cannot demote or disable themselves (would lock them out).</li>
 *     <li>Admins cannot delete themselves.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogger auditLogger;

    @Override
    @Transactional(readOnly = true)
    public Page<UserDTO> list(Role role, Pageable pageable) {
        UUID orgId = currentUserProvider.requireCurrentOrganizationId();
        Page<User> page = role == null
                ? userRepository.findAllByOrganization_Id(orgId, pageable)
                : userRepository.findAllByOrganization_IdAndRole(orgId, role, pageable);
        return page.map(UserMapper::toDto);
    }

    @Override
    public UserDTO create(CreateUserRequest request) {
        User actor = currentUserProvider.requireCurrentUser();
        UUID orgId = actor.getOrganization().getId();

        if (userRepository.existsByEmailAndOrganization_Id(request.email(), orgId)) {
            throw new DuplicateResourceException(
                    "A user with email '" + request.email() + "' already exists in this organization");
        }

        User user = userRepository.save(User.builder()
                .fullName(request.fullName())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(request.role())
                .enabled(true)
                .organization(actor.getOrganization())
                .build());

        auditLogger.log(AuditAction.USER_CREATED, actor.getOrganization(), actor,
                "User", user.getId(),
                "{\"email\":\"" + request.email() + "\",\"role\":\"" + request.role() + "\"}", null);
        return UserMapper.toDto(user);
    }

    @Override
    public UserDTO updateRole(UUID id, UpdateUserRoleRequest request) {
        User actor = currentUserProvider.requireCurrentUser();
        User target = loadOwned(id, actor.getOrganization().getId());

        if (target.getId().equals(actor.getId()) && request.role() != Role.ADMIN) {
            throw new AccessDeniedException("You cannot demote yourself");
        }

        Role previous = target.getRole();
        target.setRole(request.role());
        target = userRepository.save(target);

        auditLogger.log(AuditAction.USER_UPDATED, actor.getOrganization(), actor,
                "User", target.getId(),
                "{\"from\":\"" + previous + "\",\"to\":\"" + request.role() + "\"}", null);
        return UserMapper.toDto(target);
    }

    @Override
    public UserDTO updateStatus(UUID id, UpdateUserStatusRequest request) {
        User actor = currentUserProvider.requireCurrentUser();
        User target = loadOwned(id, actor.getOrganization().getId());

        if (target.getId().equals(actor.getId()) && Boolean.FALSE.equals(request.enabled())) {
            throw new AccessDeniedException("You cannot deactivate yourself");
        }

        target.setEnabled(Boolean.TRUE.equals(request.enabled()));
        target = userRepository.save(target);

        auditLogger.log(AuditAction.USER_UPDATED, actor.getOrganization(), actor,
                "User", target.getId(),
                "{\"enabled\":" + target.isEnabled() + "}", null);
        return UserMapper.toDto(target);
    }

    @Override
    public void delete(UUID id) {
        User actor = currentUserProvider.requireCurrentUser();
        User target = loadOwned(id, actor.getOrganization().getId());

        if (target.getId().equals(actor.getId())) {
            throw new AccessDeniedException("You cannot delete yourself");
        }

        userRepository.delete(target);
        auditLogger.log(AuditAction.USER_DELETED, actor.getOrganization(), actor,
                "User", id);
    }

    private User loadOwned(UUID id, UUID orgId) {
        return userRepository.findByIdAndOrganization_Id(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }
}
