package com.miniarm.controller;

import com.miniarm.dto.request.EnvironmentRequest;
import com.miniarm.dto.request.EnvironmentStatusUpdateRequest;
import com.miniarm.dto.response.EnvironmentDTO;
import com.miniarm.model.enums.EnvironmentStatus;
import com.miniarm.model.enums.EnvironmentType;
import com.miniarm.service.EnvironmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Environment management endpoints. Tenant isolation is enforced inside the service;
 * role-based access is enforced here.
 *
 * <ul>
 *     <li>{@code ADMIN, DEVELOPER} can create / update / delete</li>
 *     <li>{@code ADMIN, DEVELOPER, VIEWER} can read</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/environments")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Environments", description = "DEV / STAGING / PROD targets")
public class EnvironmentController {

    private final EnvironmentService environmentService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER','VIEWER')")
    @Operation(summary = "List environments with optional type/status filters and pagination")
    public ResponseEntity<Page<EnvironmentDTO>> list(
            @RequestParam(required = false) EnvironmentType type,
            @RequestParam(required = false) EnvironmentStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(environmentService.list(type, status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER','VIEWER')")
    @Operation(summary = "Get a single environment by id")
    public ResponseEntity<EnvironmentDTO> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(environmentService.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
    @Operation(summary = "Create a new environment")
    public ResponseEntity<EnvironmentDTO> create(@Valid @RequestBody EnvironmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(environmentService.create(request));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
    @Operation(summary = "Update health status of an environment")
    public ResponseEntity<EnvironmentDTO> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody EnvironmentStatusUpdateRequest request) {
        return ResponseEntity.ok(environmentService.updateStatus(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete an environment (ADMIN only)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        environmentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
