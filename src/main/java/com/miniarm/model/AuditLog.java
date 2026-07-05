package com.miniarm.model;

import com.miniarm.model.enums.AuditAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * Append-only audit record. Written by {@code AuditLogger} from service-layer hooks.
 * {@code targetType} / {@code targetId} are loose references so we don't add a FK
 * for every possible aggregate; {@code metadata} stores a JSON snippet for context.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"organization", "user"})
@Entity
@Table(
        name = "audit_logs",
        indexes = {
                @Index(name = "idx_audit_org", columnList = "organization_id"),
                @Index(name = "idx_audit_user", columnList = "user_id"),
                @Index(name = "idx_audit_action", columnList = "action"),
                @Index(name = "idx_audit_target", columnList = "target_type,target_id"),
                @Index(name = "idx_audit_org_action", columnList = "organization_id,action")
        }
)
public class AuditLog extends BaseEntity {

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 40)
    private AuditAction action;

    @Size(max = 60)
    @Column(name = "target_type", length = 60)
    private String targetType;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "target_id", length = 36, columnDefinition = "char(36)")
    private UUID targetId;

    @Size(max = 1000)
    @Column(name = "metadata", length = 1000)
    private String metadata;

    @Size(max = 45)
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id",
            columnDefinition = "char(36)",
            foreignKey = @jakarta.persistence.ForeignKey(name = "fk_audit_org"))
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id",
            columnDefinition = "char(36)",
            foreignKey = @jakarta.persistence.ForeignKey(name = "fk_audit_user"))
    private User user;
}
