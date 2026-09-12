package org.dxc.userservice.user.adapter.out.persistance.jpa.entities;

import jakarta.persistence.*;
import lombok.*;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.entity.BaseJpaEntity;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * JPA entity for the {@code users} table.
 *
 * <p>Pure infrastructure data holder — no business logic.
 * All business rules live in the {@link org.dxc.userservice.user.domain.entities.User}
 * aggregate in the domain layer. {@code UserMapper} is the only class allowed to
 * convert between {@code User} (domain) ↔ {@code UserJpaEntity} (infrastructure).
 *
 * <h3>Lombok usage</h3>
 * <p>Acceptable here — this class belongs to the infrastructure layer, not the domain.
 * {@code @NoArgsConstructor} satisfies the JPA spec requirement.
 * {@code @Builder} allows {@code UserMapper} to construct instances declaratively.
 *
 * <h3>Column length strategy</h3>
 * <p>All {@code length} values reference {@link DomainConstraints} — single source
 * of truth shared with Value Objects and Flyway migrations.
 *
 * <h3>Roles — @ElementCollection</h3>
 * <p>Stored in join table {@code user_roles}. No separate entity needed since roles
 * carry no additional metadata. EAGER loading is intentional — the User aggregate
 * always needs its roles for business rule evaluation.
 *
 */
@Entity
@SQLRestriction("deleted_at IS NULL")
@Table(
        name = "users",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_users_email", columnNames = "email"),
                @UniqueConstraint(name = "uq_users_external_auth_id", columnNames = "external_auth_id")
        },
        indexes = {
                @Index(name = "idx_users_email", columnList = "email"),
                @Index(name = "idx_users_external_auth_id", columnList = "external_auth_id"),
                @Index(name = "idx_users_status", columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
@Builder
@AllArgsConstructor
public class UserJpaEntity extends BaseJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "external_auth_id", nullable = false, unique = true)
    private String externalAuthId;

    @Column(name = "first_name", nullable = false,
            length = DomainConstraints.FIRST_NAME_MAX_LENGTH)
    private String firstName;

    @Column(name = "last_name", nullable = false,
            length = DomainConstraints.LAST_NAME_MAX_LENGTH)
    private String lastName;

    @Column(name = "email", nullable = false, unique = true,
            length = DomainConstraints.EMAIL_MAX_LENGTH)
    private String email;

    @Column(name = "phone", nullable = false,
            length = DomainConstraints.PHONE_MAX_LENGTH)
    private String phone;

    @Column(name = "birthday", nullable = false)
    private LocalDate birthday;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private UserStatus status;

    /**
     * Domain-level creation timestamp — distinct from {@code created_at} in
     * {@link BaseJpaEntity} which tracks the DB row insertion time.
     * Set once in {@code User} constructor and never changes.
     */
    @Column(name = "domain_created_at", nullable = false, updatable = false)
    private Instant domainCreatedAt;

    @Column(name = "team_id", nullable = true)
    private UUID teamId;

    /**
     * Roles stored in join table {@code user_roles} via {@code @ElementCollection}.
     * {@code @Builder.Default} ensures an empty {@link HashSet} is used when the
     * builder does not explicitly set roles — prevents NPE on save.
     */
    @Column(name = "deleted_at")
    private Instant deletedAt;

    /**
     * Object-storage key of the user's profile picture, or null if none is set.
     * Same storage mechanism as alterx-change-service's attachments — see
     * {@code S3CompatibleFileStorage}.
     */
    @Column(name = "profile_picture_path")
    private String profilePicturePath;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            uniqueConstraints = @UniqueConstraint(
                    name = "uq_user_roles_user_role",
                    columnNames = {"user_id", "role"}
            )
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    @Builder.Default
    private Set<UserRole> roles = new HashSet<>();
}