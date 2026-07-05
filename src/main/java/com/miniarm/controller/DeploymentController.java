package com.miniarm.controller;

import com.miniarm.dto.request.DeploymentRequestDTO;
import com.miniarm.dto.request.DeploymentStatusUpdateRequest;
import com.miniarm.dto.response.DeploymentResponseDTO;
import com.miniarm.dto.response.DeploymentStatsResponseDTO;
import com.miniarm.model.enums.DeploymentStatus;
import com.miniarm.service.DeploymentService;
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
 * Deployment management endpoints.
 *
 * <ul>
 *     <li>{@code ADMIN, DEVELOPER} can trigger deployments, change status, and roll back.</li>
 *     <li>{@code VIEWER} can list, get one, and read stats.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/deployments")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Deployments", description = "Trigger, observe, and roll back deployments")
public class DeploymentController {

    private final DeploymentService deploymentService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
    @Operation(summary = "Trigger a new deployment")
    public ResponseEntity<DeploymentResponseDTO> create(@Valid @RequestBody DeploymentRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(deploymentService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER','VIEWER')")
    @Operation(summary = "List deployments with optional environment/status filters, pagination, and sorting")
    public ResponseEntity<Page<DeploymentResponseDTO>> list(
            @RequestParam(required = false) UUID environmentId,
            @RequestParam(required = false) DeploymentStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(deploymentService.list(environmentId, status, pageable));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER','VIEWER')")
    @Operation(summary = "Aggregate stats: success rate, average duration, recent failures, counts by status")
    public ResponseEntity<DeploymentStatsResponseDTO> stats() {
        return ResponseEntity.ok(deploymentService.getStats());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER','VIEWER')")
    @Operation(summary = "Fetch a single deployment by id")
    public ResponseEntity<DeploymentResponseDTO> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(deploymentService.findById(id));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
    @Operation(summary = "Transition a deployment to the next lifecycle status")
    public ResponseEntity<DeploymentResponseDTO> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody DeploymentStatusUpdateRequest request) {
        return ResponseEntity.ok(deploymentService.updateStatus(id, request));
    }

    @PostMapping("/{id}/rollback")
    @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
    @Operation(summary = "Roll back a SUCCESS or FAILED deployment; creates a sibling rollback record")
    public ResponseEntity<DeploymentResponseDTO> rollback(@PathVariable UUID id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(deploymentService.rollback(id));
    }
}
