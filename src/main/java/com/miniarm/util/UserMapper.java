package com.miniarm.util;

import com.miniarm.dto.response.UserDTO;
import com.miniarm.model.User;

/** Stateless mapper from {@link User} entity to {@link UserDTO}. */
public final class UserMapper {

    private UserMapper() {}

    public static UserDTO toDto(User user) {
        if (user == null) return null;
        return new UserDTO(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled(),
                user.getOrganization() != null ? user.getOrganization().getId() : null,
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
