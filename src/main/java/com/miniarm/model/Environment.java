package com.miniarm.model;

import com.miniarm.model.enums.EnvironmentStatus;
import com.miniarm.model.enums.EnvironmentType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.HashSet;
import java.util.Set;

/**
 * A deployment target inside an organization (DEV / STAGING / PROD).
 * Health is reported via {@link EnvironmentStatus}. Names are unique per organization.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"organization", "deployments"})
@Entity
@Table(
        name = "environments",
        uniqueConstraints = {
                @jakarta.persistence.UniqueConstraint(
                        name = "uk_env_name_org",
                        columnNames = {"name", "organization_id"})
        },
        indexes = {
                @Index(name = "idx_env_org", columnList = "organization_id"),
                @Index(name = "idx_env_type", columnList = "type"),
                @Index(name = "idx_env_status", columnList = "status")
        }
)
public class Environment extends BaseEntity {

    @NotBlank
    @Size(max = 80)
    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 24)
    private EnvironmentType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    @Builder.Default
    private EnvironmentStatus status = EnvironmentStatus.HEALTHY;

    @Size(max = 255)
    @Column(name = "endpoint_url", length = 255)
    private String endpointUrl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false,
            columnDefinition = "char(36)",
            foreignKey = @jakarta.persistence.ForeignKey(name = "fk_env_org"))
    private Organization organization;

    @OneToMany(mappedBy = "environment", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<DeploymentRequest> deployments = new HashSet<>();
}
