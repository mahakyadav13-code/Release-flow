package com.miniarm.model;

import com.miniarm.model.enums.OrganizationPlan;
import com.miniarm.model.enums.OrganizationStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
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
 * Tenant root. Every {@link User}, {@link Environment}, and {@link DeploymentRequest}
 * belongs to exactly one Organization. Organization isolation is enforced in the
 * service layer using the authenticated principal's organization id.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"users", "environments", "deployments"})
@Entity
@Table(
        name = "organizations",
        uniqueConstraints = {
                @jakarta.persistence.UniqueConstraint(name = "uk_org_slug", columnNames = "slug")
        },
        indexes = {
                @Index(name = "idx_org_status", columnList = "status"),
                @Index(name = "idx_org_slug", columnList = "slug")
        }
)
public class Organization extends BaseEntity {

    @NotBlank
    @Size(max = 120)
    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @NotBlank
    @Size(max = 64)
    @Column(name = "slug", nullable = false, length = 64)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(name = "plan", nullable = false, length = 24)
    @Builder.Default
    private OrganizationPlan plan = OrganizationPlan.FREE;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    @Builder.Default
    private OrganizationStatus status = OrganizationStatus.ACTIVE;

    @OneToMany(mappedBy = "organization", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<User> users = new HashSet<>();

    @OneToMany(mappedBy = "organization", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<Environment> environments = new HashSet<>();

    @OneToMany(mappedBy = "organization", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<DeploymentRequest> deployments = new HashSet<>();
}
