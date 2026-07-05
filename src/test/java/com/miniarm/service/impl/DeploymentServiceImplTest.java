package com.miniarm.service.impl;

import com.miniarm.dto.request.DeploymentRequestDTO;
import com.miniarm.dto.request.DeploymentStatusUpdateRequest;
import com.miniarm.dto.response.DeploymentResponseDTO;
import com.miniarm.dto.response.DeploymentStatsResponseDTO;
import com.miniarm.exception.DeploymentNotFoundException;
import com.miniarm.exception.InvalidDeploymentStateException;
import com.miniarm.exception.ResourceNotFoundException;
import com.miniarm.exception.UnauthorizedEnvironmentAccessException;
import com.miniarm.model.DeploymentRequest;
import com.miniarm.model.Environment;
import com.miniarm.model.Organization;
import com.miniarm.model.User;
import com.miniarm.model.enums.DeploymentStatus;
import com.miniarm.model.enums.Role;
import com.miniarm.repository.DeploymentRepository;
import com.miniarm.repository.EnvironmentRepository;
import com.miniarm.security.CurrentUserProvider;
import com.miniarm.support.TestFixtures;
import com.miniarm.util.AuditLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeploymentServiceImplTest {

    @Mock DeploymentRepository deploymentRepository;
    @Mock EnvironmentRepository environmentRepository;
    @Mock CurrentUserProvider currentUserProvider;
    @Mock AuditLogger auditLogger;

    @InjectMocks DeploymentServiceImpl deploymentService;

    Organization org;
    User actor;
    Environment env;

    @BeforeEach
    void setUp() {
        org = TestFixtures.org();
        actor = TestFixtures.user(org, Role.DEVELOPER);
        env = TestFixtures.environment(org);
    }

    @Test
    void create_starts_a_pending_deployment_and_audits() {
        DeploymentRequestDTO req = new DeploymentRequestDTO(
                env.getId(), "orders-api", "1.0.0", "abc", "release notes");

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(environmentRepository.findByIdAndOrganization_Id(env.getId(), org.getId()))
                .thenReturn(Optional.of(env));
        when(deploymentRepository.save(any(DeploymentRequest.class))).thenAnswer(i -> {
            DeploymentRequest d = i.getArgument(0);
            d.setId(UUID.randomUUID());
            return d;
        });

        DeploymentResponseDTO dto = deploymentService.create(req);

        assertThat(dto.status()).isEqualTo(DeploymentStatus.PENDING);
        assertThat(dto.serviceName()).isEqualTo("orders-api");
        verify(auditLogger).log(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void create_rejects_environment_from_other_tenant() {
        DeploymentRequestDTO req = new DeploymentRequestDTO(
                env.getId(), "orders-api", "1.0.0", null, null);

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(environmentRepository.findByIdAndOrganization_Id(env.getId(), org.getId()))
                .thenReturn(Optional.empty());
        when(environmentRepository.existsById(env.getId())).thenReturn(true);

        assertThatThrownBy(() -> deploymentService.create(req))
                .isInstanceOf(UnauthorizedEnvironmentAccessException.class);
        verify(deploymentRepository, never()).save(any());
    }

    @Test
    void create_returns_404_when_environment_unknown() {
        DeploymentRequestDTO req = new DeploymentRequestDTO(
                env.getId(), "orders-api", "1.0.0", null, null);

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(environmentRepository.findByIdAndOrganization_Id(env.getId(), org.getId()))
                .thenReturn(Optional.empty());
        when(environmentRepository.existsById(env.getId())).thenReturn(false);

        assertThatThrownBy(() -> deploymentService.create(req))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateStatus_allows_PENDING_to_IN_PROGRESS() {
        DeploymentRequest dep = TestFixtures.deployment(org, env, actor, DeploymentStatus.PENDING);

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(deploymentRepository.findByIdAndOrganization_Id(dep.getId(), org.getId()))
                .thenReturn(Optional.of(dep));
        when(deploymentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        DeploymentResponseDTO dto = deploymentService.updateStatus(dep.getId(),
                new DeploymentStatusUpdateRequest(DeploymentStatus.IN_PROGRESS));

        assertThat(dto.status()).isEqualTo(DeploymentStatus.IN_PROGRESS);
    }

    @Test
    void updateStatus_marks_completion_on_terminal_states() {
        DeploymentRequest dep = TestFixtures.deployment(org, env, actor, DeploymentStatus.IN_PROGRESS);

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(deploymentRepository.findByIdAndOrganization_Id(dep.getId(), org.getId()))
                .thenReturn(Optional.of(dep));
        when(deploymentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        DeploymentResponseDTO dto = deploymentService.updateStatus(dep.getId(),
                new DeploymentStatusUpdateRequest(DeploymentStatus.SUCCESS));

        assertThat(dto.status()).isEqualTo(DeploymentStatus.SUCCESS);
        assertThat(dto.completedAt()).isNotNull();
        assertThat(dto.durationMs()).isNotNull();
    }

    @Test
    void updateStatus_rejects_illegal_transition_PENDING_to_SUCCESS() {
        DeploymentRequest dep = TestFixtures.deployment(org, env, actor, DeploymentStatus.PENDING);

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(deploymentRepository.findByIdAndOrganization_Id(dep.getId(), org.getId()))
                .thenReturn(Optional.of(dep));

        assertThatThrownBy(() -> deploymentService.updateStatus(dep.getId(),
                new DeploymentStatusUpdateRequest(DeploymentStatus.SUCCESS)))
                .isInstanceOf(InvalidDeploymentStateException.class)
                .hasMessageContaining("Illegal transition");
    }

    @Test
    void updateStatus_rejects_status_change_after_terminal() {
        DeploymentRequest dep = TestFixtures.deployment(org, env, actor, DeploymentStatus.SUCCESS);

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(deploymentRepository.findByIdAndOrganization_Id(dep.getId(), org.getId()))
                .thenReturn(Optional.of(dep));

        assertThatThrownBy(() -> deploymentService.updateStatus(dep.getId(),
                new DeploymentStatusUpdateRequest(DeploymentStatus.FAILED)))
                .isInstanceOf(InvalidDeploymentStateException.class)
                .hasMessageContaining("rollback endpoint");
    }

    @Test
    void rollback_creates_sibling_and_marks_original_rolled_back() {
        DeploymentRequest original = TestFixtures.deployment(org, env, actor, DeploymentStatus.SUCCESS);

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(deploymentRepository.findByIdAndOrganization_Id(original.getId(), org.getId()))
                .thenReturn(Optional.of(original));
        when(deploymentRepository.save(any(DeploymentRequest.class))).thenAnswer(i -> {
            DeploymentRequest d = i.getArgument(0);
            if (d.getId() == null) d.setId(UUID.randomUUID());
            return d;
        });

        DeploymentResponseDTO rollback = deploymentService.rollback(original.getId());

        assertThat(rollback.status()).isEqualTo(DeploymentStatus.SUCCESS);
        assertThat(rollback.rollbackOfId()).isEqualTo(original.getId());
        assertThat(original.getStatus()).isEqualTo(DeploymentStatus.ROLLED_BACK);
        // original save + rollback save = 2 saves
        verify(deploymentRepository, times(2)).save(any());
    }

    @Test
    void rollback_rejects_pending_deployments() {
        DeploymentRequest dep = TestFixtures.deployment(org, env, actor, DeploymentStatus.PENDING);

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(deploymentRepository.findByIdAndOrganization_Id(dep.getId(), org.getId()))
                .thenReturn(Optional.of(dep));

        assertThatThrownBy(() -> deploymentService.rollback(dep.getId()))
                .isInstanceOf(InvalidDeploymentStateException.class);
    }

    @Test
    void findById_throws_DeploymentNotFound_when_missing() {
        UUID id = UUID.randomUUID();
        when(currentUserProvider.requireCurrentOrganizationId()).thenReturn(org.getId());
        when(deploymentRepository.findByIdAndOrganization_Id(id, org.getId())).thenReturn(Optional.empty());
        when(deploymentRepository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> deploymentService.findById(id))
                .isInstanceOf(DeploymentNotFoundException.class);
    }

    @Test
    void getStats_aggregates_counts_rate_and_recent_failures() {
        when(currentUserProvider.requireCurrentOrganizationId()).thenReturn(org.getId());
        when(deploymentRepository.countByOrganization_Id(org.getId())).thenReturn(10L);
        when(deploymentRepository.findSuccessRate(org.getId())).thenReturn(0.8);
        when(deploymentRepository.findAverageDurationMs(org.getId())).thenReturn(1234.0);
        when(deploymentRepository.countByStatusGrouped(org.getId())).thenReturn(List.of(
                new Object[]{DeploymentStatus.SUCCESS, 8L},
                new Object[]{DeploymentStatus.FAILED, 2L}
        ));
        DeploymentRequest failed = TestFixtures.deployment(org, env, actor, DeploymentStatus.FAILED);
        when(deploymentRepository.findRecentFailures(eq(org.getId()), any(Pageable.class)))
                .thenReturn(List.of(failed));

        DeploymentStatsResponseDTO stats = deploymentService.getStats();

        assertThat(stats.total()).isEqualTo(10L);
        assertThat(stats.successRate()).isEqualTo(0.8);
        assertThat(stats.averageDurationMs()).isEqualTo(1234.0);
        assertThat(stats.countsByStatus()).containsEntry(DeploymentStatus.SUCCESS, 8L);
        assertThat(stats.countsByStatus()).containsEntry(DeploymentStatus.FAILED, 2L);
        assertThat(stats.recentFailures()).hasSize(1);
    }
}
