package com.miniarm.model;

import com.miniarm.model.enums.DeploymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Duration;
import java.time.Instant;

/**
 * A single deployment attempt to a target {@link Environment}. Tracks lifecycle status,
 * commit reference, optional rollback linkage, and timing for duration / success-rate stats.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"organization", "environment", "triggeredBy"})
@Entity
@Table(
        name = "deployment_requests",
        indexes = {
                @Index(name = "idx_dep_org", columnList = "organization_id"),
                @Index(name = "idx_dep_env", columnList = "environment_id"),
                @Index(name = "idx_dep_status", columnList = "status"),
                @Index(name = "idx_dep_started", columnList = "started_at"),
                @Index(name = "idx_dep_org_status", columnList = "organization_id,status")
        }
)
public class DeploymentRequest extends BaseEntity {

    @NotBlank
    @Size(max = 120)
    @Column(name = "service_name", nullable = false, length = 120)
    private String serviceName;

    @NotBlank
    @Size(max = 60)
    @Column(name = "version", nullable = false, length = 60)
    private String version;

    @Size(max = 80)
    @Column(name = "commit_sha", length = 80)
    private String commitSha;

    @Size(max = 500)
    @Column(name = "notes", length = 500)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    @Builder.Default
    private DeploymentStatus status = DeploymentStatus.PENDING;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    /** Duration in milliseconds. Persisted to avoid recomputing for stats queries. */
    @Column(name = "duration_ms")
    private Long durationMs;

    /** Self-reference to the deployment that this one rolled back to (if any). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rollback_of_id",
            columnDefinition = "char(36)",
            foreignKey = @jakarta.persistence.ForeignKey(name = "fk_dep_rollback"))
    private DeploymentRequest rollbackOf;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false,
            columnDefinition = "char(36)",
            foreignKey = @jakarta.persistence.ForeignKey(name = "fk_dep_org"))
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "environment_id", nullable = false,
            columnDefinition = "char(36)",
            foreignKey = @jakarta.persistence.ForeignKey(name = "fk_dep_env"))
    private Environment environment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "triggered_by_user_id",
            columnDefinition = "char(36)",
            foreignKey = @jakarta.persistence.ForeignKey(name = "fk_dep_user"))
    private User triggeredBy;

    /**
     * Convenience: stamp completion time and persist duration. Call from service layer
     * inside the same transaction that flips the status to a terminal value.
     */
    public void markCompleted(Instant when) {
        this.completedAt = when;
        if (startedAt != null && when != null) {
            this.durationMs = Duration.between(startedAt, when).toMillis();
        }
    }
}
