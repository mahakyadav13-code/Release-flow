package com.miniarm.service;

import com.miniarm.dto.request.DeploymentRequestDTO;
import com.miniarm.dto.request.DeploymentStatusUpdateRequest;
import com.miniarm.dto.response.DeploymentResponseDTO;
import com.miniarm.dto.response.DeploymentStatsResponseDTO;
import com.miniarm.model.enums.DeploymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/** Business operations for {@link com.miniarm.model.DeploymentRequest}. */
public interface DeploymentService {

    DeploymentResponseDTO create(DeploymentRequestDTO request);

    DeploymentResponseDTO findById(UUID id);

    Page<DeploymentResponseDTO> list(UUID environmentId, DeploymentStatus status, Pageable pageable);

    DeploymentResponseDTO updateStatus(UUID id, DeploymentStatusUpdateRequest request);

    DeploymentResponseDTO rollback(UUID id);

    DeploymentStatsResponseDTO getStats();
}
