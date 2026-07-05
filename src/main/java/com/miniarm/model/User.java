package com.miniarm.model;

import com.miniarm.model.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
/**
 * Application user. Belongs to a single {@link Organization} and has exactly one {@link Role}.
 * The combination (email, organization) is unique so the same email may exist in two tenants.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"passwordHash", "organization"})
@Entity
@Table(
        name = "users",
        uniqueConstraints = {
                @jakarta.persistence.UniqueConstraint(
                        name = "uk_user_email_org",
                        columnNames = {"email", "organization_id"})
        },
        indexes = {
                @Index(name = "idx_user_email", columnList = "email"),
                @Index(name = "idx_user_org", columnList = "organization_id"),
                @Index(name = "idx_user_role", columnList = "role")
        }
)
public class User extends BaseEntity {

    @NotBlank
    @Size(max = 80)
    @Column(name = "full_name", nullable = false, length = 80)
    private String fullName;

    @NotBlank
    @Email
    @Size(max = 160)
    @Column(name = "email", nullable = false, length = 160)
    private String email;

    /** BCrypt hash. Never returned to the client. */
    @NotBlank
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 24)
    @Builder.Default
    private Role role = Role.VIEWER;

    @Column(name = "enabled", nullable = false)
    @Builder.Default
    private boolean enabled = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false,
            columnDefinition = "char(36)",
            foreignKey = @jakarta.persistence.ForeignKey(name = "fk_user_org"))
    private Organization organization;
}
