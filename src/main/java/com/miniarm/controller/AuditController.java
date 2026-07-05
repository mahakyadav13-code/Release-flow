package com.miniarm.controller;

import com.miniarm.dto.response.AuditLogDTO;
import com.miniarm.model.enums.AuditAction;
import com.miniarm.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Read-only audit trail for the caller's organization. Filterable by {@link AuditAction}
 * and {@code user_id}. Restricted to {@code ADMIN} since audit data is sensitive.
 */
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Audit", description = "Tenant-scoped audit trail")
public class AuditController {

    private final AuditService auditService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Search audit log entries (ADMIN only)")
    public ResponseEntity<Page<AuditLogDTO>> search(
            @Parameter(description = "Filter by action") @RequestParam(name = "action", required = false) AuditAction action,
            @Parameter(description = "Filter by user id") @RequestParam(name = "user_id", required = false) UUID userId,
            @PageableDefault(size = 50, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(auditService.search(action, userId, pageable));
    }
}
