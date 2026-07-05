package com.miniarm.service;

import com.miniarm.dto.request.CreateUserRequest;
import com.miniarm.dto.request.UpdateUserRoleRequest;
import com.miniarm.dto.request.UpdateUserStatusRequest;
import com.miniarm.dto.response.UserDTO;
import com.miniarm.model.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/** Tenant-scoped user (team member) management. */
public interface UserService {

    Page<UserDTO> list(Role role, Pageable pageable);

    UserDTO create(CreateUserRequest request);

    UserDTO updateRole(UUID id, UpdateUserRoleRequest request);

    UserDTO updateStatus(UUID id, UpdateUserStatusRequest request);

    void delete(UUID id);
}
