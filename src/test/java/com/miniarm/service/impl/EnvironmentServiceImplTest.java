package com.miniarm.service.impl;

import com.miniarm.dto.request.EnvironmentRequest;
import com.miniarm.dto.request.EnvironmentStatusUpdateRequest;
import com.miniarm.dto.response.EnvironmentDTO;
import com.miniarm.exception.DuplicateResourceException;
import com.miniarm.exception.ResourceNotFoundException;
import com.miniarm.exception.UnauthorizedEnvironmentAccessException;
import com.miniarm.model.Environment;
import com.miniarm.model.Organization;
import com.miniarm.model.User;
import com.miniarm.model.enums.EnvironmentStatus;
import com.miniarm.model.enums.EnvironmentType;
import com.miniarm.model.enums.Role;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnvironmentServiceImplTest {

    @Mock EnvironmentRepository environmentRepository;
    @Mock CurrentUserProvider currentUserProvider;
    @Mock AuditLogger auditLogger;

    @InjectMocks EnvironmentServiceImpl environmentService;

    Organization org;
    User actor;

    @BeforeEach
    void setUp() {
        org = TestFixtures.org();
        actor = TestFixtures.user(org, Role.ADMIN);
    }

    @Test
    void create_persists_new_environment_and_audits() {
        EnvironmentRequest req = new EnvironmentRequest(
                "staging", EnvironmentType.STAGING, EnvironmentStatus.HEALTHY, "https://staging.acme");

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(environmentRepository.existsByNameAndOrganization_Id("staging", org.getId())).thenReturn(false);
        when(environmentRepository.save(any(Environment.class))).thenAnswer(invocation -> {
            Environment e = invocation.getArgument(0);
            e.setId(UUID.randomUUID());
            return e;
        });

        EnvironmentDTO dto = environmentService.create(req);

        assertThat(dto.name()).isEqualTo("staging");
        assertThat(dto.type()).isEqualTo(EnvironmentType.STAGING);
        verify(auditLogger).log(any(), eq(org), eq(actor), eq("Environment"), any());
    }

    @Test
    void create_rejects_duplicate_name_within_org() {
        EnvironmentRequest req = new EnvironmentRequest(
                "dev", EnvironmentType.DEV, null, null);

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(environmentRepository.existsByNameAndOrganization_Id("dev", org.getId())).thenReturn(true);

        assertThatThrownBy(() -> environmentService.create(req))
                .isInstanceOf(DuplicateResourceException.class);
        verify(environmentRepository, never()).save(any());
    }

    @Test
    void updateStatus_changes_status_and_audits_transition() {
        Environment env = TestFixtures.environment(org);

        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(environmentRepository.findByIdAndOrganization_Id(env.getId(), org.getId()))
                .thenReturn(Optional.of(env));
        when(environmentRepository.save(any(Environment.class))).thenAnswer(i -> i.getArgument(0));

        EnvironmentDTO dto = environmentService.updateStatus(env.getId(),
                new EnvironmentStatusUpdateRequest(EnvironmentStatus.DEGRADED));

        assertThat(dto.status()).isEqualTo(EnvironmentStatus.DEGRADED);
        verify(auditLogger).log(any(), eq(org), eq(actor), eq("Environment"), eq(env.getId()), any(), any());
    }

    @Test
    void findById_throws_404_when_missing_anywhere() {
        UUID id = UUID.randomUUID();
        when(currentUserProvider.requireCurrentOrganizationId()).thenReturn(org.getId());
        when(environmentRepository.findByIdAndOrganization_Id(id, org.getId())).thenReturn(Optional.empty());
        when(environmentRepository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> environmentService.findById(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void findById_throws_403_when_belongs_to_other_tenant() {
        UUID id = UUID.randomUUID();
        when(currentUserProvider.requireCurrentOrganizationId()).thenReturn(org.getId());
        when(environmentRepository.findByIdAndOrganization_Id(id, org.getId())).thenReturn(Optional.empty());
        when(environmentRepository.existsById(id)).thenReturn(true);

        assertThatThrownBy(() -> environmentService.findById(id))
                .isInstanceOf(UnauthorizedEnvironmentAccessException.class);
    }

    @Test
    void list_filters_by_type_and_status_when_both_provided() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Environment> page = new PageImpl<>(List.of(TestFixtures.environment(org)));

        when(currentUserProvider.requireCurrentOrganizationId()).thenReturn(org.getId());
        when(environmentRepository.findAllByOrganization_IdAndTypeAndStatus(
                org.getId(), EnvironmentType.DEV, EnvironmentStatus.HEALTHY, pageable))
                .thenReturn(page);

        Page<EnvironmentDTO> result = environmentService.list(
                EnvironmentType.DEV, EnvironmentStatus.HEALTHY, pageable);

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void delete_removes_owned_environment_and_audits() {
        Environment env = TestFixtures.environment(org);
        when(currentUserProvider.requireCurrentUser()).thenReturn(actor);
        when(environmentRepository.findByIdAndOrganization_Id(env.getId(), org.getId()))
                .thenReturn(Optional.of(env));

        environmentService.delete(env.getId());

        verify(environmentRepository).delete(env);
        verify(auditLogger).log(any(), eq(org), eq(actor), eq("Environment"), eq(env.getId()));
    }
}
