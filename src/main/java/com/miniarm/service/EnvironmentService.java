package com.miniarm.service;

import com.miniarm.dto.request.EnvironmentRequest;
import com.miniarm.dto.request.EnvironmentStatusUpdateRequest;
import com.miniarm.dto.response.EnvironmentDTO;
import com.miniarm.model.enums.EnvironmentStatus;
import com.miniarm.model.enums.EnvironmentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/** Business operations for {@link com.miniarm.model.Environment}. */
public interface EnvironmentService {

    EnvironmentDTO create(EnvironmentRequest request);

    EnvironmentDTO updateStatus(UUID id, EnvironmentStatusUpdateRequest request);

    void delete(UUID id);

    EnvironmentDTO findById(UUID id);

    Page<EnvironmentDTO> list(EnvironmentType type, EnvironmentStatus status, Pageable pageable);
}
