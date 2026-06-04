
### FILE: src/main/java/org/dxc/userservice/shared/adapter/in/web/advisor/GlobalExceptionHandler.java
```java
package org.dxc.userservice.shared.adapter.in.web.advisor;

import jakarta.validation.ConstraintViolationException;
import org.dxc.userservice.shared.application.exceptions.AbstractApplicationException;
import org.dxc.userservice.shared.domain.exceptions.AbstractDomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

/**
 * Global exception handler for the User Service REST layer.
 *
 * <p>Intercepts all exceptions thrown by controllers and handlers, and maps
 * them to a consistent {@link ErrorResponse} JSON body. No controller or
 * handler should ever return an error response directly.
 *
 * <h3>Exception hierarchy and HTTP mapping</h3>
 * <ul>
 *   <li>{@link AbstractApplicationException} → dynamic status from {@code getHttpStatus()}
 *       (404, 409, 403, etc.)</li>
 *   <li>{@link AbstractDomainException} → 422 Unprocessable Entity (broken business invariant)</li>
 *   <li>{@link MethodArgumentNotValidException} → 400 Bad Request (Bean Validation failure
 *       on {@code @RequestBody})</li>
 *   <li>{@link ConstraintViolationException} → 400 Bad Request (Bean Validation failure
 *       on {@code @RequestParam} / {@code @PathVariable})</li>
 *   <li>{@link AccessDeniedException} → 403 Forbidden (Spring Security method security)</li>
 *   <li>{@link Exception} → 500 Internal Server Error (unexpected errors — always logged)</li>
 * </ul>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ── Application exceptions (404, 409, 403, …) ────────────────────────────

    @ExceptionHandler(AbstractApplicationException.class)
    public ResponseEntity<ErrorResponse> handleApplicationException(AbstractApplicationException ex) {
        log.warn("Application exception: {}", ex.getMessage());
        return ResponseEntity
                .status(ex.getHttpStatus())
                .body(ErrorResponse.of(ex.getHttpStatus(), ex.getMessage()));
    }

    // ── Domain exceptions (422 — broken business invariant) ──────────────────

    @ExceptionHandler(AbstractDomainException.class)
    public ResponseEntity<ErrorResponse> handleDomainException(AbstractDomainException ex) {
        log.warn("Domain invariant violated: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ErrorResponse.of(422, ex.getMessage()));
    }

    // ── Bean Validation — @RequestBody (@Valid) ───────────────────────────────

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException ex) {
        List<String> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .toList();

        log.warn("Validation failed: {}", errors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(400, "Validation failed", errors));
    }

    // ── Bean Validation — @RequestParam / @PathVariable ──────────────────────

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        List<String> errors = ex.getConstraintViolations()
                .stream()
                .map(cv -> cv.getPropertyPath() + ": " + cv.getMessage())
                .toList();

        log.warn("Constraint violation: {}", errors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(400, "Constraint violation", errors));
    }

    // ── Spring Security — method-level @RolesAllowed ──────────────────────────

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.of(403, "Access denied."));
    }

    // ── Catch-all — unexpected errors ─────────────────────────────────────────

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        // Always log the full stack trace for unexpected errors
        log.error("Unexpected error", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(500, "An unexpected error occurred. Please try again later."));
    }

    // ── Error response body ───────────────────────────────────────────────────

    /**
     * Uniform error response body returned for all error scenarios.
     *
     * <p>The {@code errors} field is included only when there are field-level
     * validation failures; it is omitted (null) for single-message errors.
     *
     * @param status    HTTP status code
     * @param message   human-readable summary of the error
     * @param errors    optional list of field-level validation errors
     * @param timestamp UTC instant when the error occurred
     */
    public record ErrorResponse(
            int status,
            String message,
            List<String> errors,
            Instant timestamp
    ) {
        static ErrorResponse of(int status, String message) {
            return new ErrorResponse(status, message, null, Instant.now());
        }

        static ErrorResponse of(int status, String message, List<String> errors) {
            return new ErrorResponse(status, message, errors, Instant.now());
        }
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/config/ApplicationLayerScannerConfig.java
```java
package org.dxc.userservice.shared.adapter.out.config;

import org.dxc.userservice.shared.application.ports.in.IQueryHandler;
import org.dxc.userservice.shared.application.ports.in.IReturnCommandHandler;
import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

@Configuration
@ComponentScan(
        basePackages = "org.dxc.userservice",
        includeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {IVoidCommandHandler.class, IReturnCommandHandler.class, IQueryHandler.class}
        )
)
public class ApplicationLayerScannerConfig {
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/config/AuditorAwareConfig.java
```java
package org.dxc.userservice.shared.adapter.out.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;

/**
 * Provides the current auditor (user identity) to Spring Data JPA Auditing.
 *
 * <p>Populates the {@code created_by} and {@code updated_by} columns in
 * {@link org.dxc.userservice.shared.adapter.out.persistence.jpa.entities.BaseJpaEntity}
 * automatically on every INSERT and UPDATE.
 *
 * <p>The auditor is extracted from the JWT {@code sub} claim (the subject UUID
 * assigned by the identity provider). If no authentication is present
 * (e.g. during scheduled jobs or tests), {@code Optional.empty()} is returned
 * and the column is left null — which is acceptable for system-initiated operations.
 */
@Configuration
public class AuditorAwareConfig {

    @Bean
    public AuditorAware<String> auditorProvider() {
        return () -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) return Optional.empty();
            Object principal = auth.getPrincipal();
            if (principal instanceof Jwt jwt) return Optional.ofNullable(jwt.getSubject());
            return Optional.empty();
        };
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/config/SecurityConfig.java
```java
package org.dxc.userservice.shared.adapter.out.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Spring Security configuration for the User Service.
 *
 * <h3>JWT Resource Server</h3>
 * <p>Every request must carry a valid Bearer token issued by the identity
 * provider. Spring validates the token signature against the JWKS endpoint
 * discovered from {@code KEYCLOAK_ISSUER_URI} (configured in application.yml).
 *
 * <h3>Role extraction</h3>
 * <p>Roles are extracted from the {@code realm_access.roles} claim in the JWT.
 * Each role is prefixed with {@code ROLE_} so Spring Security's
 * {@code @RolesAllowed} works without additional configuration.
 * Example: Keycloak role {@code ADMIN} → authority {@code ROLE_ADMIN}.
 *
 * <h3>Session policy</h3>
 * <p>STATELESS — no session, no cookie. Every request is independently
 * authenticated via its JWT token. This is mandatory for microservices.
 *
 * <h3>Public endpoints</h3>
 * <p>Actuator health and Swagger UI are publicly accessible for monitoring
 * and documentation. All other endpoints require authentication.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(jsr250Enabled = true) // enables @RolesAllowed
public class SecurityConfig {

    private static final String[] PUBLIC_ENDPOINTS = {
            "/actuator/health",
            "/actuator/info",
            "/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    /**
     * Converts JWT claims to Spring Security authorities.
     *
     * <p>Reads the {@code realm_access.roles} claim from the Keycloak JWT
     * and maps each role to a {@link SimpleGrantedAuthority} with the
     * {@code ROLE_} prefix required by Spring Security's {@code @RolesAllowed}.
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
            if (realmAccess == null || !realmAccess.containsKey("roles")) return List.of();

            @SuppressWarnings("unchecked")
            Collection<String> roles = (Collection<String>) realmAccess.get("roles");

            return roles.stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .map(a -> (org.springframework.security.core.GrantedAuthority) a)
                    .toList();
        });
        return converter;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/persistence/jpa/entities/BaseJpaEntity.java
```java
package org.dxc.userservice.shared.adapter.out.persistence.jpa.entities;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

/**
 * Base class for all JPA entities in the User Service.
 *
 * <p>Provides automatic auditing of the four BaseClass fields from the
 * class diagram: {@code created_at}, {@code updated_at}, {@code created_by},
 * {@code updated_by}.
 *
 * <p>Populated automatically by Spring Data JPA Auditing, enabled via
 * {@code @EnableJpaAuditing} on {@code UserServiceApplication}.
 * {@code created_by} / {@code updated_by} are populated by {@code AuditorAwareConfig}
 * which extracts the subject claim from the current JWT security context.
 *
 * <p>{@code @MappedSuperclass} — Hibernate maps these fields to the columns
 * of the concrete entity's table. No separate table is created for BaseJpaEntity.
 *
 * <p>{@code updatable = false} on {@code createdAt} and {@code createdBy}
 * ensures they are written once at INSERT time and never overwritten by UPDATE.
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseJpaEntity {

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by")
    private String updatedBy;

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/persistence/jpa/entities/UserJpaEntity.java
```java
package org.dxc.userservice.shared.adapter.out.persistence.jpa.entities;

import jakarta.persistence.*;
import lombok.*;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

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
 * <h3>externalAuthId — nullable at INSERT</h3>
 * <p>Set to null when the user row is first saved, then updated in the same
 * transaction immediately after the identity provider call succeeds.
 */
@Entity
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

    /**
     * Subject UUID assigned by the external identity provider.
     * Nullable at INSERT — populated in the same transaction after IdP call succeeds.
     */
    @Column(name = "external_auth_id", unique = true)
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

    /**
     * Roles stored in join table {@code user_roles} via {@code @ElementCollection}.
     * {@code @Builder.Default} ensures an empty {@link HashSet} is used when the
     * builder does not explicitly set roles — prevents NPE on save.
     */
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
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/persistence/jpa/mapper/IUserMapper.java
```java
package org.dxc.userservice.shared.adapter.out.persistence.jpa.mapper;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.valueobjects.*;
import org.mapstruct.*;

/**
 * MapStruct mapper — converts between the {@link User} domain aggregate
 * and the {@link UserJpaEntity} JPA entity.
 *
 * <p>This is the ONLY class allowed to cross the domain ↔ infrastructure boundary
 * for the User aggregate. No other class may directly construct a {@link UserJpaEntity}
 * from a {@link User} or vice versa.
 *
 * <h3>Why BaseJpaEntity fields are not declared here</h3>
 * <p>Lombok {@code @Builder} does not include inherited fields from {@code BaseJpaEntity}
 * in the generated builder. Those fields ({@code createdAt}, {@code updatedAt},
 * {@code createdBy}, {@code updatedBy}) are populated automatically by Spring Data JPA
 * Auditing — they must never be set manually via the mapper.
 */
@Mapper(componentModel = "spring")
public interface IUserMapper {

    // =========================================================================
    // Domain → JPA  (write adapter — save)
    // =========================================================================

    @Mapping(target = "id", source = "id")
    @Mapping(target = "externalAuthId", source = "externalAuthId", qualifiedByName = "externalAuthIdToString")
    @Mapping(target = "firstName", source = "firstName", qualifiedByName = "firstNameToString")
    @Mapping(target = "lastName", source = "lastName", qualifiedByName = "lastNameToString")
    @Mapping(target = "email", source = "email", qualifiedByName = "emailToString")
    @Mapping(target = "phone", source = "phone", qualifiedByName = "phoneToString")
    @Mapping(target = "birthday", source = "birthday", qualifiedByName = "birthdayToLocalDate")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "roles", source = "roles")
    @Mapping(target = "domainCreatedAt", source = "createdAt")
    UserJpaEntity toJpaEntity(User user);

    // =========================================================================
    // JPA → Domain  (read adapter — load)
    // =========================================================================

    /**
     * Reconstitutes a {@link User} aggregate from a {@link UserJpaEntity}.
     * Delegates to {@code User.reconstitute(...)} — never uses reflection
     * or bypasses the aggregate's factory method.
     * No domain events are raised during reconstitution.
     */
    default User toDomain(UserJpaEntity entity) {
        return User.reconstitute(
                entity.getId(),
                entity.getExternalAuthId() != null
                        ? ExternalAuthId.of(entity.getExternalAuthId())
                        : null,
                FirstName.of(entity.getFirstName()),
                LastName.of(entity.getLastName()),
                Email.of(entity.getEmail()),
                PhoneNumber.of(entity.getPhone()),
                Birthday.of(entity.getBirthday()),
                entity.getStatus(),
                entity.getRoles(),
                entity.getDomainCreatedAt()
        );
    }

    // =========================================================================
    // Value Object unwrappers — Domain → String / primitive
    // =========================================================================

    @Named("externalAuthIdToString")
    default String externalAuthIdToString(ExternalAuthId id) {
        return id != null ? id.value() : null;
    }

    @Named("firstNameToString")
    default String firstNameToString(FirstName firstName) {
        return firstName != null ? firstName.value() : null;
    }

    @Named("lastNameToString")
    default String lastNameToString(LastName lastName) {
        return lastName != null ? lastName.value() : null;
    }

    @Named("emailToString")
    default String emailToString(Email email) {
        return email != null ? email.value() : null;
    }

    @Named("phoneToString")
    default String phoneToString(PhoneNumber phone) {
        return phone != null ? phone.value() : null;
    }

    @Named("birthdayToLocalDate")
    default java.time.LocalDate birthdayToLocalDate(Birthday birthday) {
        return birthday != null ? birthday.value() : null;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/persistence/jpa/outbox/IJpaOutboxRepository.java
```java
package org.dxc.userservice.shared.adapter.out.persistence.jpa.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Spring Data repository for the {@code outbox_events} table.
 * Used exclusively by {@link JpaOutboxRepositoryAdapter}.
 */
public interface IJpaOutboxRepository extends JpaRepository<OutboxJpaEntity, UUID> {

    /**
     * Returns unpublished events ordered by occurrence time (oldest first).
     * The LIMIT is enforced by Spring Data via {@code Pageable} — we use a
     * raw query here for simplicity since batch size is small and controlled.
     */
    @Query("""
            SELECT o FROM OutboxJpaEntity o
            WHERE o.published = false
            ORDER BY o.occurredOn ASC
            LIMIT :limit
            """)
    List<OutboxJpaEntity> findUnpublished(@Param("limit") int limit);

    /**
     * Marks a single event as published in one UPDATE statement.
     * Called by {@code KafkaOutboxPublisher} after a successful Kafka send.
     */
    @Modifying
    @Query("""
            UPDATE OutboxJpaEntity o
            SET o.published = true, o.publishedAt = :publishedAt
            WHERE o.id = :id
            """)
    void markPublished(@Param("id") UUID id, @Param("publishedAt") Instant publishedAt);
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/persistence/jpa/outbox/JpaOutboxRepositoryAdapter.java
```java
package org.dxc.userservice.shared.adapter.out.persistence.jpa.outbox;

import org.dxc.userservice.shared.application.ports.out.IOutboxRepository;
import org.dxc.userservice.shared.application.ports.out.OutboxEvent;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Infrastructure adapter implementing {@link IOutboxRepository}.
 *
 * <p>Translates between the application-layer {@link OutboxEvent} record
 * and the JPA {@link OutboxJpaEntity}. No domain knowledge here — pure
 * infrastructure plumbing.
 *
 * <p>{@code save()} is called inside the same transaction as the business
 * operation — this atomicity is the core guarantee of the Outbox Pattern.
 * If the business operation rolls back, the outbox row rolls back too.
 */
@Repository
public class JpaOutboxRepositoryAdapter implements IOutboxRepository {

    private final IJpaOutboxRepository jpaRepository;

    public JpaOutboxRepositoryAdapter(IJpaOutboxRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(OutboxEvent event) {
        jpaRepository.save(OutboxJpaEntity.builder()
                .id(event.id())
                .eventType(event.eventType())
                .aggregateId(event.aggregateId().toString())
                .payload(event.payload())
                .occurredOn(event.occurredOn())
                .published(false)
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutboxEvent> findUnpublished(int limit) {
        return jpaRepository.findUnpublished(limit)
                .stream()
                .map(e -> new OutboxEvent(
                        e.getId(),
                        e.getEventType(),
                        e.getAggregateId(),
                        e.getPayload(),
                        e.getOccurredOn()))
                .toList();
    }

    @Override
    @Transactional
    public void markPublished(UUID eventId) {
        jpaRepository.markPublished(eventId, Instant.now());
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/persistence/jpa/outbox/OutboxJpaEntity.java
```java
package org.dxc.userservice.shared.adapter.out.persistence.jpa.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code outbox_events} table.
 *
 * <p>Does NOT extend {@link org.dxc.userservice.shared.adapter.out.persistence.jpa.entities.BaseJpaEntity}
 * — outbox rows are never audited and have no created_by/updated_by semantics.
 * Their lifecycle is driven by the Outbox Pattern scheduler, not user actions.
 *
 * <p>{@code published} starts as {@code false} at INSERT time.
 * {@code KafkaOutboxPublisher} sets it to {@code true} after a successful Kafka send.
 */
@Entity
@Table(name = "outbox_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OutboxJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "event_type", nullable = false, length = 255)
    private String eventType;

    @Column(name = "aggregate_id", nullable = false, length = 255)
    private String aggregateId;

    // JSON-serialized Integration Event payload
    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "occurred_on", nullable = false)
    private Instant occurredOn;

    @Column(name = "published", nullable = false)
    @Builder.Default
    private boolean published = false;

    @Column(name = "published_at")
    private Instant publishedAt;
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/persistence/jpa/predicates/UserPredicateBuilder.java
```java
package org.dxc.userservice.shared.adapter.out.persistence.jpa.predicates;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Predicate;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.entities.QUserJpaEntity;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

/**
 * Builds type-safe QueryDSL predicates for dynamic User filtering.
 *
 * <p>Used by the {@code FilterUsers} read adapter to compose WHERE clauses
 * from optional filter parameters without string concatenation or reflection.
 * Each filter condition is only added if the corresponding parameter is non-null.
 *
 * <p>{@link QUserJpaEntity} is the APT-generated Q-class for {@link
 * org.dxc.userservice.shared.adapter.out.persistence.jpa.entities.UserJpaEntity}.
 * It is generated at compile time by the QueryDSL annotation processor
 * configured in {@code pom.xml}.
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * Predicate predicate = UserPredicateBuilder.builder()
 *     .firstName("Fatima")
 *     .status(UserStatus.ACTIVE)
 *     .role(UserRole.CHANGE_LEAD)
 *     .build();
 * repository.findAll(predicate, pageable);
 * }</pre>
 */
public final class UserPredicateBuilder {

    private static final QUserJpaEntity USER = QUserJpaEntity.userJpaEntity;

    private final BooleanBuilder builder = new BooleanBuilder();

    private UserPredicateBuilder() {
    }

    public static UserPredicateBuilder builder() {
        return new UserPredicateBuilder();
    }

    /**
     * Filters by first name — case-insensitive contains.
     */
    public UserPredicateBuilder firstName(String firstName) {
        if (firstName != null && !firstName.isBlank())
            builder.and(USER.firstName.containsIgnoreCase(firstName.strip()));
        return this;
    }

    /**
     * Filters by last name — case-insensitive contains.
     */
    public UserPredicateBuilder lastName(String lastName) {
        if (lastName != null && !lastName.isBlank())
            builder.and(USER.lastName.containsIgnoreCase(lastName.strip()));
        return this;
    }

    /**
     * Filters by email — case-insensitive contains.
     * Useful for partial email search (e.g. searching by domain).
     */
    public UserPredicateBuilder email(String email) {
        if (email != null && !email.isBlank())
            builder.and(USER.email.containsIgnoreCase(email.strip()));
        return this;
    }

    /**
     * Filters by exact account status.
     */
    public UserPredicateBuilder status(UserStatus status) {
        if (status != null)
            builder.and(USER.status.eq(status));
        return this;
    }

    /**
     * Filters by role membership — returns users who hold the given role.
     */
    public UserPredicateBuilder role(UserRole role) {
        if (role != null)
            builder.and(USER.roles.contains(role));
        return this;
    }

    /**
     * Builds the final predicate. Returns {@code null} if no conditions were added,
     * which causes QueryDSL to return all rows (equivalent to no WHERE clause).
     */
    public Predicate build() {
        return builder.hasValue() ? builder.getValue() : null;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/persistence/jpa/reads/UserReadJpaRepositoryAdapter.java
```java
package org.dxc.userservice.shared.adapter.out.persistence.jpa.reads;

import com.querydsl.core.types.Predicate;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.predicates.UserPredicateBuilder;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.filter_users.application.port.out.IFilterUsersReadModel;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.out.IGetUsersByRoleReadModel;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Shared JPA read adapter — implements all user query read models.
 *
 * <p>Following Yassin's pattern: one adapter per bounded context that
 * implements multiple read model interfaces. Avoids creating a separate
 * adapter class per query slice.
 *
 * <p>Implements:
 * <ul>
 *   <li>{@link IGetUsersByRoleReadModel} — paginated users by role</li>
 *   <li>{@link IFilterUsersReadModel}    — dynamic filtering via QueryDSL</li>
 * </ul>
 */
@Repository
@Transactional(readOnly = true)
public class UserReadJpaRepositoryAdapter
        implements IGetUsersByRoleReadModel, IFilterUsersReadModel {

    private final IUserJpaRepository jpaRepository;

    public UserReadJpaRepositoryAdapter(IUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    // ── IGetUsersByRoleReadModel ───────────────────────────────────────────────

    @Override
    public Page<IUserSummaryProjection> findByRole(UserRole role,
                                                   UserStatus status,
                                                   PageQuery pageQuery) {
        Pageable pageable = toPageable(pageQuery);
        return status != null
                ? jpaRepository.findSummariesByRoleAndStatus(role, status, pageable)
                : jpaRepository.findSummariesByRole(role, pageable);
    }

    // ── IFilterUsersReadModel ─────────────────────────────────────────────────

    @Override
    public Page<IUserSummaryProjection> filter(UserFilter filter, PageQuery pageQuery) {
        Pageable pageable = toPageable(pageQuery);

        Predicate predicate = UserPredicateBuilder.builder()
                .firstName(filter.firstName())
                .lastName(filter.lastName())
                .email(filter.email())
                .status(filter.status())
                .role(filter.role())
                .build();

        if (predicate == null) {
            // No filters — return all users as summary projections
            List<UUID> ids = jpaRepository.findAll(pageable)
                    .map(e -> e.getId())
                    .toList();
            return jpaRepository.findSummariesByIds(ids, pageable);
        }

        // Two-phase query: first get matching IDs via QueryDSL predicate,
        // then fetch projections for those IDs — avoids N+1 on roles collection.
        List<UUID> matchingIds = jpaRepository.findAll(predicate, pageable)
                .map(e -> e.getId())
                .toList();

        return jpaRepository.findSummariesByIds(matchingIds, pageable);
    }

    // ── Shared helper ─────────────────────────────────────────────────────────

    private Pageable toPageable(PageQuery pageQuery) {
        if (pageQuery.sort() == null)
            return PageRequest.of(pageQuery.page(), pageQuery.size());

        Sort sort = pageQuery.sort().isAscending()
                ? Sort.by(pageQuery.sort().field()).ascending()
                : Sort.by(pageQuery.sort().field()).descending();

        return PageRequest.of(pageQuery.page(), pageQuery.size(), sort);
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/persistence/jpa/repositories/IUserJpaRepository.java
```java
package org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.querydsl.QuerydslPredicateExecutor;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for the {@code users} table.
 * Never used directly by application handlers —
 * all access goes through write and read adapters.
 */
public interface IUserJpaRepository
        extends JpaRepository<UserJpaEntity, UUID>,
        QuerydslPredicateExecutor<UserJpaEntity> {

    // ── Write-side lookups ────────────────────────────────────────────────────

    Optional<UserJpaEntity> findByEmail(String email);

    Optional<UserJpaEntity> findByExternalAuthId(String externalAuthId);

    boolean existsByEmail(String email);

    // ── Read-side — role queries with projections ─────────────────────────────

    @Query("""
            SELECT u.id              AS id,
                   u.firstName       AS firstName,
                   u.lastName        AS lastName,
                   u.email           AS email,
                   u.phone           AS phone,
                   u.status          AS status,
                   u.domainCreatedAt AS createdAt
            FROM UserJpaEntity u JOIN u.roles r
            WHERE r = :role
            """)
    Page<IUserSummaryProjection> findSummariesByRole(
            @Param("role") UserRole role,
            Pageable pageable);

    @Query("""
            SELECT u.id              AS id,
                   u.firstName       AS firstName,
                   u.lastName        AS lastName,
                   u.email           AS email,
                   u.phone           AS phone,
                   u.status          AS status,
                   u.domainCreatedAt AS createdAt
            FROM UserJpaEntity u JOIN u.roles r
            WHERE r = :role AND u.status = :status
            """)
    Page<IUserSummaryProjection> findSummariesByRoleAndStatus(
            @Param("role")   UserRole role,
            @Param("status") UserStatus status,
            Pageable pageable);

    // ── Read-side — filter query with projections (used by FilterUsers) ───────

    @Query("""
            SELECT u.id              AS id,
                   u.firstName       AS firstName,
                   u.lastName        AS lastName,
                   u.email           AS email,
                   u.phone           AS phone,
                   u.status          AS status,
                   u.domainCreatedAt AS createdAt
            FROM UserJpaEntity u
            WHERE u.id IN :ids
            """)
    Page<IUserSummaryProjection> findSummariesByIds(
            @Param("ids") List<UUID> ids,
            Pageable pageable);
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/persistence/jpa/transactions/TransactionalDecoratorProcessor.java
```java
package org.dxc.userservice.shared.adapter.out.persistence.jpa.transactions;

import org.aopalliance.intercept.MethodInterceptor;
import org.dxc.userservice.shared.application.ports.in.IReturnCommandHandler;
import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Wraps every command handler in a transactional AOP proxy.
 *
 * <p>Uses Spring's {@link ProxyFactory} which preserves ALL interfaces of the
 * original bean — allowing injection by specific sub-interfaces like
 * {@code ICreateUserHandler} in addition to the generic {@code IReturnCommandHandler}.
 */
@Component
public class TransactionalDecoratorProcessor implements BeanPostProcessor {

    private final TransactionTemplate transactionTemplate;

    public TransactionalDecoratorProcessor(TransactionTemplate transactionTemplate) {
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (!(bean instanceof IReturnCommandHandler<?, ?>) && !(bean instanceof IVoidCommandHandler<?>))
            return bean;

        ProxyFactory factory = new ProxyFactory(bean);
        factory.addAdvice((MethodInterceptor) invocation -> {
            if (!"handle".equals(invocation.getMethod().getName()))
                return invocation.proceed();

            return transactionTemplate.execute(status -> {
                try {
                    return invocation.proceed();
                } catch (RuntimeException | Error e) {
                    throw e;
                } catch (Throwable e) {
                    throw new RuntimeException("Unexpected error in transactional proxy", e);
                }
            });
        });

        return factory.getProxy();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/adapter/out/persistence/jpa/writes/UserWriteJpaRepositoryAdapter.java

```java
package org.dxc.userservice.shared.adapter.out.persistence.jpa.writes;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.mapper.UserMapperr;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Infrastructure adapter — write side of {@link IUserRepository}.
 *
 * <p>Used exclusively by command handlers. Query handlers use
 * feature-specific read adapters for lightweight projections.
 *
 * <p>{@code @Repository} enables Spring's exception translation —
 * JDBC/JPA exceptions are wrapped into {@code DataAccessException}
 * so domain code never sees vendor-specific exceptions.
 *
 * <p>{@code @Transactional} at class level applies to all write methods.
 * Read methods declare {@code readOnly = true} to signal the DB that
 * no dirty-checking is needed — improves performance.
 */
@Repository
@Transactional
public class UserWriteJpaRepositoryAdapter implements IUserRepository {

    private final IUserJpaRepository jpaRepository;
    private final UserMapper userMapper;

    public UserWriteJpaRepositoryAdapter(IUserJpaRepository jpaRepository,
                                         UserMapper userMapper) {
        this.jpaRepository = jpaRepository;
        this.userMapper = userMapper;
    }

    /**
     * Persists the User aggregate — handles both INSERT and UPDATE.
     * JPA's {@code save()} delegates to {@code persist()} for new entities
     * and {@code merge()} for existing ones, determined by the ID presence.
     */
    @Override
    public void save(User user) {
        jpaRepository.save(userMapper.toJpaEntity(user));
    }

    /**
     * Loads the full User aggregate by internal UUID.
     * Used by command handlers that need to mutate the aggregate state.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<User> findById(UUID id) {
        return jpaRepository.findById(id)
                .map(userMapper::toDomain);
    }

    /**
     * Loads the full User aggregate by email address.
     * Used during CreateUser to enforce email uniqueness before calling the IdP.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(Email email) {
        return jpaRepository.findByEmail(email.value())
                .map(userMapper::toDomain);
    }

    /**
     * Loads the full User aggregate by IdP subject UUID.
     * Used when correlating inbound IdP events or external system calls.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByExternalAuthId(ExternalAuthId externalAuthId) {
        return jpaRepository.findByExternalAuthId(externalAuthId.value())
                .map(userMapper::toDomain);
    }

    /**
     * Fast existence check by email — avoids loading the full aggregate.
     * Used by CreateUserHandler before calling the IdP.
     */
    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(Email email) {
        return jpaRepository.existsByEmail(email.value());
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/application/exceptions/AbstractApplicationException.java
```java
package org.dxc.userservice.shared.application.exceptions;

/**
 * Base class for all application-layer exceptions in the User Service.
 *
 * <p>Every concrete exception must implement {@link #getHttpStatus()} so that
 * the {@code GlobalExceptionHandler} can map it to the correct HTTP response
 * code without any instanceof checks or switch statements.
 *
 * <p>Extends {@link RuntimeException} — callers are never forced to catch
 * application exceptions; they propagate up to the exception handler naturally.
 */
public abstract class AbstractApplicationException extends RuntimeException {

    protected AbstractApplicationException(String message) {
        super(message);
    }

    protected AbstractApplicationException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Returns the HTTP status code this exception maps to.
     * Used by {@code GlobalExceptionHandler} to build the error response.
     *
     * @return an HTTP status code (e.g. 404, 409, 403)
     */
    public abstract int getHttpStatus();
}
```

### FILE: src/main/java/org/dxc/userservice/shared/application/exceptions/DuplicateResourceException.java
```java
package org.dxc.userservice.shared.application.exceptions;

/**
 * Thrown when attempting to create a resource that already exists.
 * Maps to HTTP 409 Conflict.
 *
 * <p>Typical triggers in the User Service:
 * <ul>
 *   <li>Creating a user with an email address already registered</li>
 *   <li>Assigning a Keycloak role that is already active for this user</li>
 * </ul>
 *
 * <p>Usage:
 * <pre>{@code
 * if (userRepository.existsByEmail(email)) {
 *     throw new DuplicateResourceException("User", email);
 * }
 * }</pre>
 */
public class DuplicateResourceException extends AbstractApplicationException {

    public DuplicateResourceException(String resourceName, Object info) {
        super(String.format("%s with info=[ %s ] already exists.", resourceName, info));
    }

    public DuplicateResourceException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 409;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/application/exceptions/ForbiddenAccessException.java
```java
package org.dxc.userservice.shared.application.exceptions;

/**
 * Thrown when an authenticated user attempts an action they are not
 * authorized to perform on a specific resource.
 * Maps to HTTP 403 Forbidden.
 *
 * <p>This is distinct from 401 Unauthorized (unauthenticated request),
 * which is handled by Spring Security before reaching the application layer.
 * This exception fires AFTER authentication succeeds but a business rule
 * denies the operation — e.g. an Admin trying to modify another Admin's account.
 *
 * <p>Usage:
 * <pre>{@code
 * if (!requesterId.equals(targetUser.getId())) {
 *     throw new ForbiddenAccessException("update", "User");
 * }
 * }</pre>
 */
public class ForbiddenAccessException extends AbstractApplicationException {

    public ForbiddenAccessException(String action, String resource) {
        super(String.format("You are not authorized to perform [%s] on this [%s].", action, resource));
    }

    public ForbiddenAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public int getHttpStatus() {
        return 403;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/application/exceptions/ResourceNotFoundException.java
```java
package org.dxc.userservice.shared.application.exceptions;

/**
 * Thrown when a requested resource does not exist in the system.
 * Maps to HTTP 404 Not Found.
 *
 * <p>Usage:
 * <pre>{@code
 * userRepository.findById(id)
 *     .orElseThrow(() -> new ResourceNotFoundException("User", id));
 * }</pre>
 */
public class ResourceNotFoundException extends AbstractApplicationException {

    public ResourceNotFoundException(String resourceName, Object resourceId) {
        super(String.format("%s with id=[ %s ] was not found.", resourceName, resourceId.toString()));
    }

    public ResourceNotFoundException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 404;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/application/ports/in/IQueryHandler.java
```java
package org.dxc.userservice.shared.application.ports.in;

/**
 * Input port for queries (read-only operations).
 *
 * <p>Implemented by all query handlers — e.g. GetUserById, FilterUsers,
 * GetUsersByRole. Queries never modify state and are NOT wrapped in a
 * write transaction by {@code TransactionalDecoratorProcessor}.
 *
 * <p>Read adapters (JPA projections) may open their own read-only
 * transactions independently.
 *
 * @param <R> the return type (e.g. {@code UserResponse}, {@code PageResult<UserSummary>})
 * @param <Q> the query type carrying the filter/pagination parameters
 */
public interface IQueryHandler<R, Q> {
    R handle(Q query);
}
```

### FILE: src/main/java/org/dxc/userservice/shared/application/ports/in/IReturnCommandHandler.java
```java
package org.dxc.userservice.shared.application.ports.in;

/**
 * Input port for commands that return a value.
 *
 * <p>Implemented by command handlers that perform a state-changing operation
 * AND return a result to the caller — e.g. CreateUser returning the newly
 * created user's UUID.
 *
 * <p>Like {@link IVoidCommandHandler}, every bean implementing this interface
 * is wrapped in a transactional proxy by {@code TransactionalDecoratorProcessor}.
 * Handlers must NOT declare {@code @Transactional} themselves.
 *
 * @param <R> the return type
 * @param <C> the command type
 */
public interface IReturnCommandHandler<R, C> {
    R handle(C command);
}
```

### FILE: src/main/java/org/dxc/userservice/shared/application/ports/in/IVoidCommandHandler.java
```java
package org.dxc.userservice.shared.application.ports.in;

/**
 * Input port for commands that return nothing (void).
 *
 * <p>Implemented by all command handlers that perform a state-changing
 * operation without returning a value — e.g. CreateUser, AssignRole,
 * DeactivateUser.
 *
 * <p>The {@code TransactionalDecoratorProcessor} wraps every bean implementing
 * this interface in a transactional proxy at startup. Handlers must NOT
 * declare {@code @Transactional} themselves.
 *
 * @param <C> the command type carried by this handler
 */
public interface IVoidCommandHandler<C> {
    void handle(C command);
}
```

### FILE: src/main/java/org/dxc/userservice/shared/application/ports/out/IEventPublisher.java
```java
package org.dxc.userservice.shared.application.ports.out;

import org.dxc.userservice.shared.domain.events.IDomainEvent;

import java.util.List;

/**
 * Output port: dispatches domain events to the Outbox table.
 *
 * <p>The application layer (Handler) calls this after every successful command:
 * <pre>{@code
 *   userRepository.save(user);
 *   eventPublisher.publishAll(user.pullDomainEvents());
 * }</pre>
 *
 * <p>The infrastructure implementation ({@code OutboxEventPublisher}) maps each
 * {@link IDomainEvent} to its corresponding Integration Event and writes it to
 * the {@code outbox_events} table inside the same DB transaction.
 * A separate scheduled job ({@code KafkaOutboxPublisher}) then picks up
 * unpublished rows and sends them to Kafka.
 *
 * <p>This port lives in the application layer — it has no Kafka dependency.
 * The domain remains completely decoupled from the message broker.
 */
public interface IEventPublisher {
    void publishAll(List<IDomainEvent> events);
}
```

### FILE: src/main/java/org/dxc/userservice/shared/application/ports/out/IOutboxRepository.java
```java
package org.dxc.userservice.shared.application.ports.out;

import java.util.List;
import java.util.UUID;

/**
 * Output port for the Outbox Pattern.
 *
 * <p>The application layer uses this port to write domain events to the
 * {@code outbox_events} table atomically within the same database transaction
 * as the business operation. This guarantees that an event is never lost even
 * if Kafka is temporarily unavailable.
 *
 * <p>The infrastructure implementation is {@code JpaOutboxRepositoryAdapter}.
 * The {@code KafkaOutboxPublisher} scheduled job reads unpublished rows via
 * {@link #findUnpublished(int)} and marks them as published via
 * {@link #markPublished(UUID)} after a successful Kafka send.
 *
 * <h3>At-least-once delivery guarantee</h3>
 * <p>If the Kafka send succeeds but {@code markPublished} fails (e.g. DB crash),
 * the event will be re-sent on the next scheduler run. Consumers must be
 * idempotent and use the {@code eventId} UUID to deduplicate.
 */
public interface IOutboxRepository {

    /**
     * Persists a new outbox event row. Called inside the same transaction
     * as the business operation — never called standalone.
     *
     * @param event the event to persist (never null)
     */
    void save(OutboxEvent event);

    /**
     * Returns up to {@code limit} unpublished outbox events, ordered by
     * {@code occurred_on} ascending (oldest first).
     *
     * @param limit maximum number of rows to return
     * @return list of unpublished events (never null, may be empty)
     */
    List<OutboxEvent> findUnpublished(int limit);

    /**
     * Marks the event with the given {@code eventId} as successfully published
     * to Kafka. Sets {@code published = true} and {@code published_at = now()}.
     *
     * @param eventId the UUID of the event to mark as published
     */
    void markPublished(UUID eventId);
}
```

### FILE: src/main/java/org/dxc/userservice/shared/application/ports/out/OutboxEvent.java
```java
package org.dxc.userservice.shared.application.ports.out;

import java.time.Instant;
import java.util.UUID;

/**
 * Immutable data transfer object representing a single row in the
 * {@code outbox_events} table.
 *
 * <p>This record is the contract between the application layer
 * ({@link IOutboxRepository}) and the infrastructure layer (JPA adapter).
 * It carries no JPA annotations — it belongs to the application layer.
 *
 * @param id           unique event ID — used as the outbox row PK (idempotency)
 * @param eventType    simple class name of the Integration Event
 *                     (e.g. {@code "UserCreatedIntegrationEvent"})
 * @param aggregateId  ID of the Aggregate Root that raised the event — typed
 *                     as {@code Object} to stay agnostic of the concrete ID type
 * @param payload      JSON-serialized Integration Event payload
 * @param occurredOn   UTC instant when the business operation occurred
 */
public record OutboxEvent(
        UUID id,
        String eventType,
        Object aggregateId,
        String payload,
        Instant occurredOn
) {}
```

### FILE: src/main/java/org/dxc/userservice/shared/domain/entities/AggregateRoot.java
```java
package org.dxc.userservice.shared.domain.entities;

import org.dxc.userservice.shared.domain.events.IDomainEvent;

import java.util.*;

/**
 * Base class for all Aggregate Roots in the User bounded context.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Hold the aggregate's identity (typed via generic ID)</li>
 *   <li>Accumulate domain events raised during a business operation</li>
 *   <li>Expose {@link #pullDomainEvents()} so the application layer can
 *       dispatch events to the Outbox after each command</li>
 * </ul>
 *
 * <h3>Design constraints</h3>
 * <ul>
 *   <li><strong>No Spring</strong> — this class must remain framework-free.
 *       It belongs to the domain layer, which has zero infrastructure dependencies.</li>
 *   <li><strong>No Lombok</strong> — same reason. Getters are hand-written.</li>
 *   <li><strong>LinkedHashMap</strong> — events are keyed by their {@code eventId} (UUID)
 *       to guarantee uniqueness and preserve insertion order. Using a Map instead of a List
 *       prevents the same event from being raised twice in a single command execution.</li>
 * </ul>
 *
 * <h3>Event lifecycle (per command)</h3>
 * <pre>
 *   1. Domain method (e.g. User.create()) calls raiseDomainEvents(new UserCreatedEvent(...))
 *   2. Handler calls eventPublisher.publishAll(user.pullDomainEvents())
 *   3. pullDomainEvents() returns a snapshot and clears the internal map
 *   4. OutboxEventPublisher writes each event to the outbox_events table
 * </pre>
 *
 * @param <ID> the type of the aggregate's primary identifier (e.g. {@code UUID})
 */
public abstract class AggregateRoot<ID> {

    protected final ID id;
    private final Map<UUID, IDomainEvent> domainEvents;

    protected AggregateRoot(ID id) {
        this.id = id;
        this.domainEvents = new LinkedHashMap<>();
    }

    public ID getId() {
        return id;
    }

    /**
     * Returns an immutable snapshot of all accumulated domain events,
     * then clears the internal event store.
     *
     * <p>Called by the application layer (Handler) after a successful command
     * to forward events to {@code IEventPublisher → OutboxEventPublisher}.
     * The snapshot is immutable to prevent accidental mutation after the pull.
     *
     * @return ordered, immutable list of domain events (may be empty)
     */
    public List<IDomainEvent> pullDomainEvents() {
        List<IDomainEvent> snapshot = List.copyOf(domainEvents.values());
        clearDomainEvents();
        return snapshot;
    }

    /**
     * Raises one or more domain events within the current business operation.
     * Duplicate events (same {@code eventId}) are silently ignored — the first
     * registration wins, preserving insertion order.
     *
     * @param events one or more domain events to accumulate
     */
    public void raiseDomainEvents(IDomainEvent... events) {
        Arrays.stream(events)
                .forEach(event -> this.domainEvents.put(event.getEventId(), event));
    }

    /**
     * Returns the domain event registered under the given {@code eventId}, if present.
     * Useful for inspecting internal state during unit tests.
     *
     * @param eventId the UUID of the event to look up
     * @return an {@link Optional} containing the event, or empty if not found
     */
    public Optional<IDomainEvent> getDomainEventById(UUID eventId) {
        return Optional.ofNullable(domainEvents.get(eventId));
    }

    /**
     * Removes a single domain event by its {@code eventId}.
     * Useful when a subsequent business rule cancels a previously raised event
     * within the same command execution.
     *
     * @param eventId the UUID of the event to remove
     */
    public void removeDomainEventById(UUID eventId) {
        domainEvents.remove(eventId);
    }

    /**
     * Removes the given domain events from the internal store.
     *
     * @param events the events to remove
     */
    public void removeDomainEvents(IDomainEvent... events) {
        Arrays.stream(events)
                .forEach(event -> this.domainEvents.remove(event.getEventId()));
    }

    /**
     * Returns {@code true} if an event with the given {@code eventId}
     * has already been raised in the current command execution.
     *
     * @param eventId the UUID to check
     * @return {@code true} if the event is present, {@code false} otherwise
     */
    public boolean containsDomainEvent(UUID eventId) {
        return domainEvents.containsKey(eventId);
    }

    /**
     * Clears all accumulated domain events.
     * Called internally by {@link #pullDomainEvents()} after snapshotting.
     */
    public void clearDomainEvents() {
        domainEvents.clear();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/domain/events/AbstractDomainEvent.java
```java
package org.dxc.userservice.shared.domain.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Convenience base class for all domain events in the User bounded context.
 *
 * <p>Provides auto-generated {@code eventId} and stores {@code occurredOn} and
 * {@code aggregateRootId}. Concrete events extend this class and add their own
 * business-specific fields via a constructor.
 *
 * <h3>Why auto-generate eventId here?</h3>
 * <p>Each event instance represents one unique fact that happened in the system.
 * Generating the UUID at construction time guarantees uniqueness without requiring
 * the caller to provide it. The Outbox table uses this ID as its primary key,
 * which also provides idempotency — replaying the same in-memory event object
 * cannot insert a duplicate row.
 *
 * <h3>No framework, no Lombok</h3>
 * <p>This class belongs to the domain layer and must remain 100% framework-free.
 * All fields are set in the constructor; no setters exist.
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * public final class UserCreatedEvent extends AbstractDomainEvent {
 *
 *     private final String email;
 *
 *     public UserCreatedEvent(UUID userId, String email, Instant occurredOn) {
 *         super(userId, occurredOn);
 *         this.email = email;
 *     }
 *
 *     public String getEmail() { return email; }
 * }
 * }</pre>
 */
public abstract class AbstractDomainEvent implements IDomainEvent {

    private final UUID eventId = UUID.randomUUID();
    private final Object aggregateRootId;
    private final Instant occurredOn;

    /**
     * @param aggregateRootId the ID of the Aggregate Root that raised this event (never null)
     * @param occurredOn      the UTC instant at which the business operation occurred (never null)
     */
    protected AbstractDomainEvent(Object aggregateRootId, Instant occurredOn) {
        this.aggregateRootId = aggregateRootId;
        this.occurredOn = occurredOn;
    }

    @Override
    public UUID getEventId() {
        return eventId;
    }

    @Override
    public Instant getOccurredOn() {
        return occurredOn;
    }

    @Override
    public Object getAggregateRootId() {
        return aggregateRootId;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/domain/events/IDomainEvent.java
```java
package org.dxc.userservice.shared.domain.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Marker interface for all domain events in the User bounded context.
 *
 * <p>Design constraints:
 * <ul>
 *   <li>Deliberately kept as an interface — no abstract class, no framework coupling,
 *       no {@code Serializable} requirement.</li>
 *   <li>The domain layer owns this interface. Infrastructure layers (Kafka, Outbox)
 *       depend on it, never the other way around.</li>
 *   <li>{@code aggregateRootId} is typed {@code Object} to remain agnostic of the
 *       concrete ID type (UUID, String, etc.) used by each aggregate.</li>
 * </ul>
 *
 * <p>All concrete domain events extend {@link AbstractDomainEvent} rather than
 * implementing this interface directly.
 */
public interface IDomainEvent {

    /**
     * Unique identifier of this specific event instance.
     * Generated at construction time — never reused across retries.
     *
     * @return a non-null, unique UUID
     */
    UUID getEventId();

    /**
     * The wall-clock instant at which the business operation occurred.
     * Always stored as UTC — never use {@code LocalDateTime} here.
     *
     * @return a non-null {@link Instant}
     */
    Instant getOccurredOn();

    /**
     * The ID of the Aggregate Root that raised this event.
     * Typed as {@code Object} to avoid coupling this interface to a specific ID type.
     * Callers cast to the appropriate type (e.g. {@code UUID}) when needed.
     *
     * @return the aggregate's identifier (never null)
     */
    Object getAggregateRootId();
}
```

### FILE: src/main/java/org/dxc/userservice/shared/domain/exceptions/AbstractDomainException.java
```java
package org.dxc.userservice.shared.domain.exceptions;

/**
 * Base class for all domain-layer exceptions in the User bounded context.
 *
 * <p>Domain exceptions represent violated business invariants — they are thrown
 * inside Aggregate Roots and Value Objects when business rules are broken.
 * They are framework-free and carry no HTTP status: the application layer
 * catches them and re-throws as {@code AbstractApplicationException} if needed,
 * or the {@code GlobalExceptionHandler} maps them directly to 422.
 *
 * <p>Examples: trying to activate an already-active user, assigning a role
 * to a deactivated account, providing an invalid email format.
 */
public abstract class AbstractDomainException extends RuntimeException {

    protected AbstractDomainException(String message) {
        super(message);
    }

    protected AbstractDomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/domain/exceptions/InvalidEntityStateTransitionException.java
```java
package org.dxc.userservice.shared.domain.exceptions;

/**
 * Thrown when a state-transition method is called on an entity
 * that is not in the required state.
 *
 * <p>Maps to HTTP 422 Unprocessable Entity.
 *
 * <p>Examples in the User domain:
 * <ul>
 *   <li>Activating a user who is already active</li>
 *   <li>Assigning a role to a deactivated account</li>
 *   <li>Deactivating a user who is already inactive</li>
 * </ul>
 */
public final class InvalidEntityStateTransitionException extends AbstractDomainException {

    public InvalidEntityStateTransitionException(String message) {
        super(message);
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/domain/exceptions/InvalidValueObjectException.java
```java
package org.dxc.userservice.shared.domain.exceptions;

/**
 * Thrown when a Value Object is constructed with an invalid or null value.
 *
 * <p>Maps to HTTP 422 Unprocessable Entity — the request was syntactically
 * valid but semantically rejected by the domain model.
 *
 * <p>Examples: blank email, invalid phone format, future birthday.
 */
public final class InvalidValueObjectException extends AbstractDomainException {

    public InvalidValueObjectException(String message) {
        super(message);
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/domain/valueobjects/ValueObject.java
```java
package org.dxc.userservice.shared.domain.valueobjects;

import java.util.Objects;

/**
 * Base class for all Value Objects in the User bounded context.
 *
 * <p>Value Objects are defined by their value, not their identity.
 * Two Value Objects are equal if and only if all their equality components
 * are equal — no ID comparison, no reference equality.
 *
 * <p>Subclasses must implement {@link #getEqualityComponents()} and return
 * every field that participates in equality. No Lombok, no framework.
 *
 * <h3>Immutability contract</h3>
 * <p>All Value Object fields must be {@code final}. Value Objects must never
 * expose setters. Modification means creating a new instance.
 *
 * <h3>Example</h3>
 * <pre>{@code
 * public final class Email extends ValueObject {
 *     private final String value;
 *
 *     private Email(String value) { this.value = value; }
 *
 *     public static Email of(String raw) {
 *         // validate...
 *         return new Email(normalized);
 *     }
 *
 *     @Override
 *     protected Object[] getEqualityComponents() { return new Object[]{value}; }
 * }
 * }</pre>
 */
public abstract class ValueObject {

    /**
     * Returns the fields that define equality for this Value Object.
     * All returned values participate in {@link #equals(Object)} and {@link #hashCode()}.
     *
     * @return a non-null array of equality components (may contain nulls for optional fields)
     */
    protected abstract Object[] getEqualityComponents();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ValueObject that = (ValueObject) o;
        return Objects.deepEquals(this.getEqualityComponents(), that.getEqualityComponents());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getEqualityComponents());
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/query/pagination/PageQuery.java
```java
package org.dxc.userservice.shared.query.pagination;

/**
 * Carries pagination parameters passed by the client.
 * Used as a base for all paginated query objects.
 *
 * @param page zero-based page index (0 = first page)
 * @param size number of elements per page (max enforced at controller level)
 * @param sort optional sort specification
 */
public record PageQuery(
        int page,
        int size,
        SortQuery sort
) {
    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    public static PageQuery of(Integer page, Integer size, SortQuery sort) {
        int p = (page == null || page < 0) ? DEFAULT_PAGE : page;
        int s = (size == null || size < 1) ? DEFAULT_SIZE
                : (size > MAX_SIZE) ? MAX_SIZE
                : size;
        return new PageQuery(p, s, sort);
    }

    public static PageQuery defaultPage() {
        return new PageQuery(DEFAULT_PAGE, DEFAULT_SIZE, null);
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/query/pagination/PageResponse.java
```java
package org.dxc.userservice.shared.query.pagination;

import java.util.List;

/**
 * HTTP response body for all paginated endpoints.
 *
 * <p>Serialized to JSON by Spring MVC. Returned by controllers
 * after mapping a {@link PageResult} from the handler.
 *
 * @param <T> the type of items in this page
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
    public static <T> PageResponse<T> from(PageResult<T> result) {
        return new PageResponse<>(
                result.content(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages(),
                result.page() >= result.totalPages() - 1
        );
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/query/pagination/PageResult.java
```java
package org.dxc.userservice.shared.query.pagination;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Generic wrapper for a paginated result set.
 *
 * <p>Returned by query handlers to the controller layer.
 * The controller maps it to {@link PageResponse} for the HTTP response body.
 *
 * @param <T> the type of items in this page
 */
public record PageResult<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    /**
     * Builds a {@code PageResult} from a Spring Data {@link Page}.
     * The mapping function converts each JPA projection/entity to the desired type.
     *
     * @param springPage Spring Data page (never null)
     * @param mapper     function to convert each element
     * @param <S>        source type from Spring Data
     * @param <T>        target type for the handler
     */
    public static <S, T> PageResult<T> from(Page<S> springPage, Function<S, T> mapper) {
        return new PageResult<>(
                springPage.getContent().stream().map(mapper).toList(),
                springPage.getNumber(),
                springPage.getSize(),
                springPage.getTotalElements(),
                springPage.getTotalPages()
        );
    }

    public static <T> PageResult<T> from(Page<T> springPage) {
        return new PageResult<>(
                springPage.getContent(),
                springPage.getNumber(),
                springPage.getSize(),
                springPage.getTotalElements(),
                springPage.getTotalPages()
        );
    }
}
```

### FILE: src/main/java/org/dxc/userservice/shared/query/pagination/SortQuery.java
```java
package org.dxc.userservice.shared.query.pagination;

/**
 * Carries sort parameters for paginated queries.
 *
 * @param field     the field name to sort by (e.g. "firstName", "createdAt")
 * @param direction sort direction — "ASC" or "DESC" (case-insensitive)
 */
public record SortQuery(
        String field,
        String direction
) {
    public static SortQuery of(String field, String direction) {
        return new SortQuery(field, direction == null ? "ASC" : direction.toUpperCase());
    }

    public boolean isAscending() {
        return !"DESC".equalsIgnoreCase(direction);
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/identity/IIdentityProviderPort.java
```java
package org.dxc.userservice.user.adapter.out.identity;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;

/**
 * Output port — contract for identity provider operations.
 *
 * <p>The application layer depends on this interface, never on the
 * concrete implementation. Swapping the identity provider means
 * providing a new implementation — zero changes to handlers or domain.
 */
public interface IIdentityProviderPort {

    ExternalAuthId createUser(FirstName firstName, LastName lastName,
                              Email email, String temporaryPassword);

    void enableUser(ExternalAuthId externalAuthId);

    void disableUser(ExternalAuthId externalAuthId);

    void assignRole(ExternalAuthId externalAuthId, UserRole role);

    void revokeRole(ExternalAuthId externalAuthId, UserRole role);

    void updateProfile(ExternalAuthId externalAuthId, FirstName firstName, LastName lastName);

    /**
     * Resets the user's password to a new temporary one.
     * The identity provider forces the user to change it on next login.
     *
     * @param externalAuthId    the IdP subject UUID
     * @param temporaryPassword the new temporary password
     */
    void resetPassword(ExternalAuthId externalAuthId, String temporaryPassword);

    /**
     * Permanently deletes the user account from the identity provider.
     * Called by DeleteUserHandler after soft-deleting in the DB.
     *
     * @param externalAuthId the IdP subject UUID
     */
    void deleteUser(ExternalAuthId externalAuthId);
}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/identity/KeycloakAdminConfig.java
```java
package org.dxc.userservice.user.adapter.out.identity;

import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the Keycloak Admin Client bean.
 *
 * <p>All values are injected from environment variables — never hardcoded.
 * In Docker, these are set in {@code docker-compose.yml} under the
 * user-service service's {@code environment} section.
 *
 * <p>Required environment variables:
 * <pre>
 *   KEYCLOAK_BASE_URL           → e.g. http://keycloak:8080
 *   KEYCLOAK_REALM              → e.g. singularity
 *   KEYCLOAK_ADMIN_CLIENT_ID    → e.g. user-service-admin
 *   KEYCLOAK_ADMIN_CLIENT_SECRET → the client secret from Keycloak console
 * </pre>
 *
 * <p>The {@link Keycloak} client is a singleton — it manages its own
 * token lifecycle (auto-refresh before expiry). Do not create multiple
 * instances in the same application context.
 */
@Configuration
class KeycloakAdminConfig {

    @Value("${KEYCLOAK_BASE_URL}")
    private String baseUrl;

    @Value("${KEYCLOAK_REALM}")
    private String realm;

    @Value("${KEYCLOAK_ADMIN_CLIENT_ID}")
    private String clientId;

    @Value("${KEYCLOAK_ADMIN_CLIENT_SECRET}")
    private String clientSecret;

    @Bean
    Keycloak keycloakAdminClient() {
        return KeycloakBuilder.builder()
                .serverUrl(baseUrl)
                .realm(realm)
                .clientId(clientId)
                .clientSecret(clientSecret)
                .grantType("client_credentials")
                .build();
    }

    String getRealm() {
        return realm;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/identity/KeycloakIdentityProviderAdapter.java
```java
package org.dxc.userservice.user.adapter.out.identity;

import jakarta.ws.rs.core.Response;
import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Keycloak implementation of {@link IIdentityProviderPort}.
 *
 * <p>This is the ONLY class in the codebase that knows about Keycloak.
 * Replacing the IdP means replacing only this class and {@link KeycloakAdminConfig}.
 */
@Component
public class KeycloakIdentityProviderAdapter implements IIdentityProviderPort {

    private static final Logger log = LoggerFactory.getLogger(KeycloakIdentityProviderAdapter.class);

    private final Keycloak keycloak;
    private final KeycloakAdminConfig config;

    public KeycloakIdentityProviderAdapter(Keycloak keycloak, KeycloakAdminConfig config) {
        this.keycloak = keycloak;
        this.config = config;
    }

    @Override
    public ExternalAuthId createUser(FirstName firstName, LastName lastName,
                                     Email email, String temporaryPassword) {
        UserRepresentation user = new UserRepresentation();
        user.setUsername(email.value());
        user.setEmail(email.value());
        user.setFirstName(firstName.value());
        user.setLastName(lastName.value());
        user.setEnabled(true);
        user.setEmailVerified(false);
        user.setCredentials(List.of(buildCredential(temporaryPassword)));

        try (Response response = realm().users().create(user)) {
            if (response.getStatus() == 409)
                throw new DuplicateResourceException(
                        "User with email [" + email.value() + "] already exists in the identity provider.");
            if (response.getStatus() != 201)
                throw new IllegalStateException(
                        "Identity provider returned status [" + response.getStatus() + "].");

            String location = response.getHeaderString("Location");
            String keycloakId = location.substring(location.lastIndexOf('/') + 1);
            log.info("User [{}] created in identity provider with subject [{}]", email.value(), keycloakId);
            return ExternalAuthId.of(keycloakId);
        }
    }

    @Override
    public void enableUser(ExternalAuthId externalAuthId) {
        updateEnabled(externalAuthId, true);
        log.info("User [{}] enabled in identity provider", externalAuthId.value());
    }

    @Override
    public void disableUser(ExternalAuthId externalAuthId) {
        updateEnabled(externalAuthId, false);
        log.info("User [{}] disabled in identity provider", externalAuthId.value());
    }

    @Override
    public void assignRole(ExternalAuthId externalAuthId, UserRole role) {
        realm().users().get(externalAuthId.value()).roles().realmLevel().add(List.of(findRole(role)));
        log.info("Role [{}] assigned to user [{}]", role.name(), externalAuthId.value());
    }

    @Override
    public void revokeRole(ExternalAuthId externalAuthId, UserRole role) {
        realm().users().get(externalAuthId.value()).roles().realmLevel().remove(List.of(findRole(role)));
        log.info("Role [{}] revoked from user [{}]", role.name(), externalAuthId.value());
    }

    @Override
    public void updateProfile(ExternalAuthId externalAuthId, FirstName firstName, LastName lastName) {
        UserRepresentation user = new UserRepresentation();
        user.setFirstName(firstName.value());
        user.setLastName(lastName.value());
        realm().users().get(externalAuthId.value()).update(user);
        log.info("Profile updated for user [{}]", externalAuthId.value());
    }

    @Override
    public void resetPassword(ExternalAuthId externalAuthId, String temporaryPassword) {
        realm().users().get(externalAuthId.value())
                .resetPassword(buildCredential(temporaryPassword));
        log.info("Password reset for user [{}]", externalAuthId.value());
    }

    @Override
    public void deleteUser(ExternalAuthId externalAuthId) {
        realm().users().get(externalAuthId.value()).remove();
        log.info("User [{}] deleted from identity provider", externalAuthId.value());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private RealmResource realm() {
        return keycloak.realm(config.getRealm());
    }

    private void updateEnabled(ExternalAuthId externalAuthId, boolean enabled) {
        UserRepresentation user = new UserRepresentation();
        user.setEnabled(enabled);
        realm().users().get(externalAuthId.value()).update(user);
    }

    private RoleRepresentation findRole(UserRole role) {
        RoleRepresentation roleRep = realm().roles().get(role.name()).toRepresentation();
        if (roleRep == null)
            throw new ResourceNotFoundException("Role [" + role.name() + "] not found in identity provider.");
        return roleRep;
    }

    private CredentialRepresentation buildCredential(String temporaryPassword) {
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(temporaryPassword);
        credential.setTemporary(true);
        return credential;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/messaging/integration/events/RoleAssignedIntegrationEvent.java
```java
package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a role is assigned to a User.
 * Consumed by: Audit Service.
 */
public record RoleAssignedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        String  role,
        Instant occurredOn
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/messaging/integration/events/RoleRevokedIntegrationEvent.java
```java
package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a role is revoked from a User.
 * Consumed by: Audit Service.
 */
public record RoleRevokedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        String  role,
        Instant occurredOn
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/messaging/integration/events/UserActivatedIntegrationEvent.java
```java
package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User account is activated.
 * Consumed by: Notification Service, Audit Service.
 */
public record UserActivatedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        Instant occurredOn
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/messaging/integration/events/UserCreatedIntegrationEvent.java
```java
package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a new User is created.
 * Consumed by: Notification Service (welcome email), Audit Service.
 *
 * <p>Only primitives and standard Java types — no Value Objects, no domain enums.
 * This guarantees consumers can deserialize without depending on the User Service domain.
 */
public record UserCreatedIntegrationEvent(
        UUID    userId,
        String  firstName,
        String  lastName,
        String  email,
        String  phone,
        LocalDate birthday,
        Instant occurredOn
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/messaging/integration/events/UserDeactivatedIntegrationEvent.java
```java
package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User account is deactivated.
 * Consumed by: Notification Service, Audit Service.
 */
public record UserDeactivatedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        Instant occurredOn
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/messaging/integration/events/UserDeletedIntegrationEvent.java
```java
package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User is soft-deleted.
 * Consumed by: Audit Service.
 */
public record UserDeletedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        Instant occurredOn
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/messaging/integration/events/UserUpdatedIntegrationEvent.java
```java
package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User's profile is updated.
 * Consumed by: Audit Service.
 */
public record UserUpdatedIntegrationEvent(
        UUID      userId,
        String    firstName,
        String    lastName,
        String    phone,
        LocalDate birthday,
        Instant   occurredOn
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/messaging/integration/mapper/DomainEventToIntegrationEventMapper.java
```java
package org.dxc.userservice.user.adapter.out.messaging.integration.mapper;

import org.dxc.userservice.user.adapter.out.messaging.integration.events.*;
import org.dxc.userservice.user.domain.events.*;
import org.mapstruct.Mapper;
import org.mapstruct.Named;

import java.util.UUID;

/**
 * MapStruct mapper — converts domain events to integration events.
 *
 * <p>Domain events carry Value Objects (Email, FirstName, etc.).
 * Integration events carry only primitives (String, UUID, Instant).
 * The {@code @Named} unwrap methods handle the conversion explicitly.
 *
 * <p>This mapper is the boundary between the domain layer and Kafka.
 * Nothing outside this mapper should know about both types simultaneously.
 */
@Mapper(componentModel = "spring")
public interface DomainEventToIntegrationEventMapper {

    default UserCreatedIntegrationEvent toIntegration(UserCreatedEvent event) {
        return new UserCreatedIntegrationEvent(
                (java.util.UUID) event.getAggregateRootId(),
                event.getFirstName().value(),
                event.getLastName().value(),
                event.getEmail().value(),
                event.getPhone().value(),
                event.getBirthday().value(),
                event.getOccurredOn()
        );
    }

    default UserUpdatedIntegrationEvent toIntegration(UserUpdatedEvent event) {
        return new UserUpdatedIntegrationEvent(
                (java.util.UUID) event.getAggregateRootId(),
                event.getFirstName().value(),
                event.getLastName().value(),
                event.getPhone().value(),
                event.getBirthday().value(),
                event.getOccurredOn()
        );
    }

    default UserActivatedIntegrationEvent toIntegration(UserActivatedEvent event) {
        return new UserActivatedIntegrationEvent(
                (java.util.UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getOccurredOn()
        );
    }

    default UserDeactivatedIntegrationEvent toIntegration(UserDeactivatedEvent event) {
        return new UserDeactivatedIntegrationEvent(
                (java.util.UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getOccurredOn()
        );
    }

    default UserDeletedIntegrationEvent toIntegration(UserDeletedEvent event) {
        return new UserDeletedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getOccurredOn()
        );
    }

    default RoleAssignedIntegrationEvent toIntegration(RoleAssignedEvent event) {
        return new RoleAssignedIntegrationEvent(
                (java.util.UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getRole().name(),
                event.getOccurredOn()
        );
    }

    default RoleRevokedIntegrationEvent toIntegration(RoleRevokedEvent event) {
        return new RoleRevokedIntegrationEvent(
                (java.util.UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getRole().name(),
                event.getOccurredOn()
        );
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/messaging/producer/KafkaOutboxPublisher.java
```java
package org.dxc.userservice.user.adapter.out.messaging.producer;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.dxc.userservice.shared.application.ports.out.IOutboxRepository;
import org.dxc.userservice.shared.application.ports.out.OutboxEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Scheduled job — polls unpublished outbox rows and sends them to Kafka.
 *
 * <p>Runs every 5 seconds. ShedLock ensures only one instance runs at a time
 * in a multi-pod deployment — prevents duplicate Kafka messages when multiple
 * instances of the User Service are running simultaneously.
 *
 * <h3>At-least-once delivery</h3>
 * <p>If the Kafka send succeeds but {@code markPublished} fails (e.g. DB crash),
 * the event will be re-sent on the next run. Consumers must be idempotent and
 * deduplicate using the {@code eventId} UUID in the message key.
 *
 * <h3>Batch size</h3>
 * <p>Processes up to {@code outbox.batch-size} events per run (default: 50).
 * Keeps latency low and prevents memory pressure on large backlogs.
 */
@Component
public class KafkaOutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaOutboxPublisher.class);

    private final IOutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${kafka.topics.user-created}")
    private String userCreatedTopic;

    @Value("${kafka.topics.user-updated}")
    private String userUpdatedTopic;

    @Value("${kafka.topics.user-activated}")
    private String userActivatedTopic;

    @Value("${kafka.topics.user-deactivated}")
    private String userDeactivatedTopic;

    @Value("${kafka.topics.user-deleted}")
    private String userDeletedTopic;

    @Value("${kafka.topics.role-assigned}")
    private String roleAssignedTopic;

    @Value("${kafka.topics.role-revoked}")
    private String roleRevokedTopic;

    @Value("${outbox.batch-size:50}")
    private int batchSize;

    public KafkaOutboxPublisher(IOutboxRepository outboxRepository,
                                KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelayString = "${outbox.polling-interval-ms:5000}")
    @SchedulerLock(name = "KafkaOutboxPublisher", lockAtMostFor = "30s", lockAtLeastFor = "5s")
    public void publishPendingEvents() {
        List<OutboxEvent> pending = outboxRepository.findUnpublished(batchSize);
        if (pending.isEmpty()) return;

        log.debug("Publishing {} outbox events to Kafka", pending.size());

        for (OutboxEvent event : pending) {
            try {
                String topic = resolveTopic(event.eventType());
                if (topic == null) {
                    log.warn("No topic mapping for event type: {}", event.eventType());
                    continue;
                }

                // Key = aggregateId — guarantees ordering per aggregate in Kafka partitions
                kafkaTemplate.send(topic, event.aggregateId().toString(), event.payload())
                        .thenAccept(result -> {
                            outboxRepository.markPublished(event.id());
                            log.debug("Published event [{}] to topic [{}]", event.id(), topic);
                        })
                        .exceptionally(ex -> {
                            log.error("Failed to publish event [{}] to Kafka: {}",
                                    event.id(), ex.getMessage());
                            return null;
                        });

            } catch (Exception e) {
                log.error("Unexpected error publishing outbox event [{}]: {}",
                        event.id(), e.getMessage(), e);
            }
        }
    }

    private String resolveTopic(String eventType) {
        return switch (eventType) {
            case "UserCreatedIntegrationEvent" -> userCreatedTopic;
            case "UserUpdatedIntegrationEvent" -> userUpdatedTopic;
            case "UserActivatedIntegrationEvent" -> userActivatedTopic;
            case "UserDeactivatedIntegrationEvent" -> userDeactivatedTopic;
            case "UserDeletedIntegrationEvent" -> userDeletedTopic;
            case "RoleAssignedIntegrationEvent" -> roleAssignedTopic;
            case "RoleRevokedIntegrationEvent" -> roleRevokedTopic;
            default -> null;
        };
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/adapter/out/messaging/producer/OutboxEventPublisher.java
```java
package org.dxc.userservice.user.adapter.out.messaging.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.shared.application.ports.out.IOutboxRepository;
import org.dxc.userservice.shared.application.ports.out.OutboxEvent;
import org.dxc.userservice.shared.domain.events.IDomainEvent;
import org.dxc.userservice.user.adapter.out.messaging.integration.mapper.DomainEventToIntegrationEventMapper;
import org.dxc.userservice.user.domain.events.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Infrastructure implementation of {@link IEventPublisher}.
 *
 * <p>Called by command handlers after every successful business operation:
 * <pre>
 *   userRepository.save(user);
 *   eventPublisher.publishAll(user.pullDomainEvents());
 * </pre>
 *
 * <p>For each domain event:
 * <ol>
 *   <li>Maps it to the corresponding Integration Event (primitives only)</li>
 *   <li>Serializes it to JSON via Jackson</li>
 *   <li>Writes an {@link OutboxEvent} row to the DB via {@link IOutboxRepository}</li>
 * </ol>
 *
 * <p>All of this happens inside the same transaction as the business operation
 * (managed by {@code TransactionalDecoratorProcessor}). If the transaction
 * rolls back, the outbox row rolls back too — no phantom events.
 *
 * <p>The actual Kafka send is done later by {@link KafkaOutboxPublisher} (scheduled).
 */
@Component
public class OutboxEventPublisher implements IEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxEventPublisher.class);

    private final IOutboxRepository outboxRepository;
    private final DomainEventToIntegrationEventMapper mapper;
    private final ObjectMapper objectMapper;

    public OutboxEventPublisher(IOutboxRepository outboxRepository,
                                DomainEventToIntegrationEventMapper mapper,
                                ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.mapper = mapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishAll(List<IDomainEvent> events) {
        events.forEach(this::publish);
    }

    private void publish(IDomainEvent event) {
        try {
            Object integrationEvent = toIntegrationEvent(event);
            if (integrationEvent == null) {
                log.warn("No integration event mapping found for domain event: {}",
                        event.getClass().getSimpleName());
                return;
            }

            String payload = objectMapper.writeValueAsString(integrationEvent);

            outboxRepository.save(new OutboxEvent(
                    event.getEventId(),
                    integrationEvent.getClass().getSimpleName(),
                    event.getAggregateRootId(),
                    payload,
                    event.getOccurredOn()
            ));

        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to serialize integration event for: "
                            + event.getClass().getSimpleName(), e);
        }
    }

    /**
     * Routes each domain event to its corresponding mapper method.
     * Returns {@code null} for unknown event types (logged as warning).
     */
    private Object toIntegrationEvent(IDomainEvent event) {
        return switch (event) {
            case UserCreatedEvent e -> mapper.toIntegration(e);
            case UserUpdatedEvent e -> mapper.toIntegration(e);
            case UserActivatedEvent e -> mapper.toIntegration(e);
            case UserDeactivatedEvent e -> mapper.toIntegration(e);
            case UserDeletedEvent e -> mapper.toIntegration(e);
            case RoleAssignedEvent e -> mapper.toIntegration(e);
            case RoleRevokedEvent e -> mapper.toIntegration(e);
            default -> null;
        };
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/constraint/DomainConstraints.java
```java
package org.dxc.userservice.user.domain.constraint;

/**
 * Centralizes all domain-level validation constraints for the User bounded context.
 *
 * <p>These constants are the single source of truth for length limits and
 * validation messages. They are shared between:
 * <ul>
 *   <li>Value Objects (domain validation)</li>
 *   <li>Request DTOs ({@code @Size} annotations at the web layer)</li>
 *   <li>JPA entities ({@code length} attribute on {@code @Column})</li>
 *   <li>Flyway SQL migrations (VARCHAR lengths)</li>
 * </ul>
 *
 * <p>Never hardcode a length or message string anywhere else.
 * Changing a constraint here propagates automatically to all layers.
 */
public final class DomainConstraints {

    private DomainConstraints() { /* constants class */ }

    // ── First Name ────────────────────────────────────────────────────────────
    public static final int FIRST_NAME_MAX_LENGTH = 100;
    public static final String FIRST_NAME_BLANK_MESSAGE =
            "First name must not be blank.";
    public static final String FIRST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE =
            "First name must not exceed " + FIRST_NAME_MAX_LENGTH + " characters.";

    // ── Last Name ─────────────────────────────────────────────────────────────
    public static final int LAST_NAME_MAX_LENGTH = 100;
    public static final String LAST_NAME_BLANK_MESSAGE =
            "Last name must not be blank.";
    public static final String LAST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE =
            "Last name must not exceed " + LAST_NAME_MAX_LENGTH + " characters.";

    // ── Email ─────────────────────────────────────────────────────────────────
    public static final int EMAIL_MAX_LENGTH = 255;
    public static final String EMAIL_BLANK_MESSAGE =
            "Email must not be blank.";
    public static final String EMAIL_INVALID_FORMAT_MESSAGE =
            "Email format is invalid.";
    public static final String EMAIL_MAX_LENGTH_EXCEEDED_MESSAGE =
            "Email must not exceed " + EMAIL_MAX_LENGTH + " characters.";

    // ── Phone Number ──────────────────────────────────────────────────────────
    public static final int PHONE_MAX_LENGTH = 20;
    public static final String PHONE_BLANK_MESSAGE =
            "Phone number must not be blank.";
    public static final String PHONE_INVALID_FORMAT_MESSAGE =
            "Phone number format is invalid. Expected E.164 format (e.g. +212600000000).";
    public static final String PHONE_MAX_LENGTH_EXCEEDED_MESSAGE =
            "Phone number must not exceed " + PHONE_MAX_LENGTH + " characters.";

    // ── Birthday ──────────────────────────────────────────────────────────────
    public static final int MINIMUM_AGE_YEARS = 18;
    public static final String BIRTHDAY_NULL_MESSAGE =
            "Birthday must not be null.";
    public static final String BIRTHDAY_FUTURE_MESSAGE =
            "Birthday must be in the past.";
    public static final String BIRTHDAY_MINIMUM_AGE_MESSAGE =
            "User must be at least " + MINIMUM_AGE_YEARS + " years old.";
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/entities/User.java
```java
package org.dxc.userservice.user.domain.entities;

import org.dxc.userservice.shared.domain.entities.AggregateRoot;
import org.dxc.userservice.shared.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.events.*;
import org.dxc.userservice.user.domain.valueobjects.*;

import java.time.Instant;
import java.util.*;

/**
 * Aggregate Root for the User bounded context.
 *
 * <p>Invariants enforced here:
 * <ul>
 *   <li>Email is immutable once set — changing it requires a dedicated admin operation
 *       that is out of scope for v1.</li>
 *   <li>Status transitions follow a strict FSM enforced by {@code requireStatus}.</li>
 *   <li>A role cannot be assigned twice — the domain rejects duplicate assignments.</li>
 *   <li>A role cannot be revoked if the user does not hold it.</li>
 *   <li>Domain events are accumulated internally and pulled atomically via
 *       {@link #pullDomainEvents()} after each command.</li>
 *   <li>No Spring, no Lombok, no Jakarta annotations — this class is 100% framework-free.</li>
 * </ul>
 *
 * <h3>Construction</h3>
 * <p>New users are created via the Step Builder returned by {@link #createUserBuilder()}.
 * The Step Builder enforces at compile time that all mandatory fields are provided
 * before {@code build()} can be called. Reconstitution from persistence is done
 * via {@link #reconstitute(UUID, ExternalAuthId, FirstName, LastName, Email, PhoneNumber,
 * Birthday, UserStatus, Set, Instant)}.
 *
 * <h3>Keycloak synchronization</h3>
 * <p>The domain does NOT call Keycloak directly. Instead, it raises domain events
 * ({@link UserCreatedEvent}, {@link RoleAssignedEvent}, etc.) that are picked up by
 * the application layer. The Handler is responsible for calling the Keycloak adapter
 * BEFORE saving the aggregate to ensure consistency.
 */
public final class User extends AggregateRoot<UUID> {

    // ── Identity — immutable ──────────────────────────────────────────────────
    private final Email email;
    private final Instant createdAt;

    // ── Keycloak link — set once after Keycloak registration ─────────────────
    private ExternalAuthId externalAuthId;

    // ── Mutable state — domain-method access only, no public setters ──────────
    private FirstName firstName;
    private LastName lastName;
    private Birthday birthday;
    private PhoneNumber phone;
    private UserStatus status;

    // ── Roles — managed via assignRole / revokeRole ───────────────────────────
    private final Set<UserRole> roles;

    // =========================================================================
    // Constructors — private, only accessed via static factory methods
    // =========================================================================

    /**
     * Creation constructor — called by the Step Builder.
     * Generates a new UUID, sets status to ACTIVE, stamps createdAt.
     * Raises {@link UserCreatedEvent}.
     */
    private User(FirstName firstName,
                 LastName lastName,
                 Email email,
                 PhoneNumber phone,
                 Birthday birthday) {
        super(UUID.randomUUID());
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.birthday = birthday;
        this.status = UserStatus.ACTIVE;
        this.roles = new HashSet<>();
        this.createdAt = Instant.now();

        raiseDomainEvents(new UserCreatedEvent(
                this.id,
                this.firstName,
                this.lastName,
                this.email,
                this.phone,
                this.birthday,
                this.createdAt));
    }

    /**
     * Reconstitution constructor — called exclusively by the infrastructure mapper.
     * Restores full aggregate state from persistence. No events are raised.
     */
    private User(UUID id,
                 ExternalAuthId externalAuthId,
                 FirstName firstName,
                 LastName lastName,
                 Email email,
                 PhoneNumber phone,
                 Birthday birthday,
                 UserStatus status,
                 Set<UserRole> roles,
                 Instant createdAt) {
        super(id);
        this.externalAuthId = externalAuthId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.birthday = birthday;
        this.status = status;
        this.roles = new HashSet<>(roles);
        this.createdAt = createdAt;
    }

    // =========================================================================
    // Static factory methods
    // =========================================================================

    /**
     * Entry point for creating a new User.
     * Returns the first Step of the Step Builder — compile-time enforcement
     * of all mandatory fields before {@code build()} is reachable.
     *
     * <p>Usage:
     * <pre>{@code
     * User user = User.createUserBuilder()
     *     .firstName(FirstName.of("Fatima"))
     *     .lastName(LastName.of("Zahrae"))
     *     .email(Email.of("fatima@example.com"))
     *     .phone(PhoneNumber.of("+212600000000"))
     *     .birthday(Birthday.of(LocalDate.of(1995, 3, 15)))
     *     .build();
     * }</pre>
     */
    public static FirstNameStep createUserBuilder() {
        return new CreateUserSteps();
    }

    /**
     * Reconstitutes a User from its persisted state.
     * Called exclusively by the JPA mapper — never by domain or application code.
     * No domain events are raised during reconstitution.
     */
    public static User reconstitute(UUID id,
                                    ExternalAuthId externalAuthId,
                                    FirstName firstName,
                                    LastName lastName,
                                    Email email,
                                    PhoneNumber phone,
                                    Birthday birthday,
                                    UserStatus status,
                                    Set<UserRole> roles,
                                    Instant createdAt) {
        return new User(id, externalAuthId, firstName, lastName, email,
                phone, birthday, status, roles, createdAt);
    }

    // =========================================================================
    // Domain operations — lifecycle
    // =========================================================================

    /**
     * Links the Keycloak subject UUID to this user after successful Keycloak registration.
     * Called by the application layer (CreateUserHandler) immediately after the Keycloak
     * adapter creates the account.
     *
     * @param externalAuthId the Keycloak subject UUID returned by the Admin API
     * @throws InvalidEntityStateTransitionException if externalAuthId is already set
     */
    public void linkExternalAuthId(ExternalAuthId externalAuthId) {
        if (this.externalAuthId != null)
            throw new InvalidEntityStateTransitionException(
                    "Keycloak ID is already linked for user [" + this.id + "]. Cannot overwrite.");
        this.externalAuthId = externalAuthId;
    }

    /**
     * Activates an inactive user account.
     * Raises {@link UserActivatedEvent} — the adapter listens and enables
     * the Keycloak account.
     *
     * @throws InvalidEntityStateTransitionException if user is already ACTIVE
     */
    public void activate() {
        requireStatus("activate", UserStatus.INACTIVE);
        this.status = UserStatus.ACTIVE;
        raiseDomainEvents(new UserActivatedEvent(this.id, this.externalAuthId, Instant.now()));
    }

    /**
     * Deactivates an active user account.
     * Raises {@link UserDeactivatedEvent} — the adapter listens and disables
     * the Keycloak account so the user cannot authenticate.
     *
     * @throws InvalidEntityStateTransitionException if user is already INACTIVE
     */
    public void deactivate() {
        requireStatus("deactivate", UserStatus.ACTIVE);
        this.status = UserStatus.INACTIVE;
        raiseDomainEvents(new UserDeactivatedEvent(this.id, this.externalAuthId, Instant.now()));
    }

    /**
     * Soft-deletes the user account.
     * Status transitions to DELETED — the row is kept for audit trail.
     * Raises {@link UserDeletedEvent}.
     *
     * @throws InvalidEntityStateTransitionException if user is already DELETED
     */
    public void delete() {
        if (this.status == UserStatus.DELETED)
            throw new InvalidEntityStateTransitionException(
                    "User [" + this.id + "] is already DELETED.");
        this.status = UserStatus.DELETED;
        raiseDomainEvents(new UserDeletedEvent(this.id, this.externalAuthId, Instant.now()));
    }

    // =========================================================================
    // Domain operations — profile update
    // =========================================================================

    /**
     * Updates the user's mutable profile fields.
     * Email is intentionally excluded — it is immutable in v1.
     * Only non-null arguments are applied — null means "no change".
     *
     * @param newFirstName updated first name, or null to keep current
     * @param newLastName  updated last name, or null to keep current
     * @param newPhone     updated phone number, or null to keep current
     * @param newBirthday  updated birthday, or null to keep current
     */
    public void updateProfile(FirstName newFirstName,
                              LastName newLastName,
                              PhoneNumber newPhone,
                              Birthday newBirthday) {
        if (newFirstName != null) this.firstName = newFirstName;
        if (newLastName != null) this.lastName = newLastName;
        if (newPhone != null) this.phone = newPhone;
        if (newBirthday != null) this.birthday = newBirthday;

        raiseDomainEvents(new UserUpdatedEvent(
                this.id,
                this.firstName,
                this.lastName,
                this.phone,
                this.birthday,
                Instant.now()));
    }

    // =========================================================================
    // Domain operations — role management
    // =========================================================================

    /**
     * Assigns a Keycloak realm role to this user.
     * Raises {@link RoleAssignedEvent} — the adapter calls the Keycloak Admin API
     * to synchronize the role assignment in the realm.
     *
     * @param role the role to assign
     * @throws InvalidEntityStateTransitionException if the user already holds this role,
     *                                               or if the account is INACTIVE
     */
    public void assignRole(UserRole role) {
        requireStatus("assignRole", UserStatus.ACTIVE);
        if (roles.contains(role))
            throw new InvalidEntityStateTransitionException(
                    "User [" + this.id + "] already holds role [" + role + "].");
        roles.add(role);
        raiseDomainEvents(new RoleAssignedEvent(this.id, this.externalAuthId, role, Instant.now()));
    }

    /**
     * Revokes a Keycloak realm role from this user.
     * Raises {@link RoleRevokedEvent} — the adapter calls the Keycloak Admin API
     * to synchronize the revocation in the realm.
     *
     * @param role the role to revoke
     * @throws InvalidEntityStateTransitionException if the user does not hold this role
     */
    public void revokeRole(UserRole role) {
        if (!roles.contains(role))
            throw new InvalidEntityStateTransitionException(
                    "User [" + this.id + "] does not hold role [" + role + "]. Cannot revoke.");
        roles.remove(role);
        raiseDomainEvents(new RoleRevokedEvent(this.id, this.externalAuthId, role, Instant.now()));
    }

    // =========================================================================
    // Guards
    // =========================================================================

    private void requireStatus(String operation, UserStatus required) {
        if (this.status != required)
            throw new InvalidEntityStateTransitionException(
                    "Operation [" + operation + "] requires status [" + required
                            + "] but current status is [" + this.status + "].");
    }

    // =========================================================================
    // Getters — read-only access, no setters
    // =========================================================================

    public UUID getId() {
        return id;
    }

    public ExternalAuthId getExternalAuthId() {
        return externalAuthId;
    }

    public FirstName getFirstName() {
        return firstName;
    }

    public LastName getLastName() {
        return lastName;
    }

    public Email getEmail() {
        return email;
    }

    public PhoneNumber getPhone() {
        return phone;
    }

    public Birthday getBirthday() {
        return birthday;
    }

    public UserStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns an unmodifiable view of the user's roles.
     * Mutations must go through {@link #assignRole} / {@link #revokeRole}.
     */
    public Set<UserRole> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    public boolean hasRole(UserRole role) {
        return roles.contains(role);
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    // =========================================================================
    // Step Builder — compile-time enforcement of all mandatory fields
    // =========================================================================

    public interface FirstNameStep {
        LastNameStep firstName(FirstName firstName);
    }

    public interface LastNameStep {
        EmailStep lastName(LastName lastName);
    }

    public interface EmailStep {
        PhoneStep email(Email email);
    }

    public interface PhoneStep {
        BirthdayStep phone(PhoneNumber phone);
    }

    public interface BirthdayStep {
        TerminalStep birthday(Birthday birthday);
    }

    public interface TerminalStep {
        User build();
    }

    public static final class CreateUserSteps
            implements FirstNameStep, LastNameStep, EmailStep, PhoneStep, BirthdayStep, TerminalStep {

        private FirstName firstName;
        private LastName lastName;
        private Email email;
        private PhoneNumber phone;
        private Birthday birthday;

        @Override
        public LastNameStep firstName(FirstName firstName) {
            this.firstName = firstName;
            return this;
        }

        @Override
        public EmailStep lastName(LastName lastName) {
            this.lastName = lastName;
            return this;
        }

        @Override
        public PhoneStep email(Email email) {
            this.email = email;
            return this;
        }

        @Override
        public BirthdayStep phone(PhoneNumber phone) {
            this.phone = phone;
            return this;
        }

        @Override
        public TerminalStep birthday(Birthday birthday) {
            this.birthday = birthday;
            return this;
        }

        @Override
        public User build() {
            return new User(firstName, lastName, email, phone, birthday);
        }
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/enums/UserRole.java
```java
package org.dxc.userservice.user.domain.enums;

/**
 * Represents the available Keycloak realm roles in the Singularity platform.
 *
 * <p>These roles map 1-to-1 to Keycloak realm roles. When a role is assigned or
 * revoked via the User Service, the Keycloak Admin Client synchronizes the change
 * in the realm so that JWT tokens issued after the change carry the updated roles.
 *
 * <p>Role capabilities:
 * <ul>
 *   <li>{@code ADMIN}            — full platform administration (user management, config)</li>
 *   <li>{@code CHANGE_LEAD}      — owns and drives Changes through their lifecycle</li>
 *   <li>{@code TEAM_LEAD}        — reviews and executes Actions assigned to their team</li>
 *   <li>{@code SUPPLIER_MANAGER} — reviews submitted Changes and records approval decisions</li>
 *   <li>{@code CHANGE_MANAGER}   — oversight role: monitors all changes across the platform</li>
 *   <li>{@code INCIDENT_MANAGER} — manages Incidents and links them to Changes</li>
 * </ul>
 *
 * <p>A user may hold multiple roles simultaneously (e.g. CHANGE_LEAD + TEAM_LEAD).
 * Role combinations are not restricted at the domain level — business policy is
 * enforced by the Admin assigning roles via the API.
 */
public enum UserRole {
    ADMIN,
    CHANGE_LEAD,
    TEAM_LEAD,
    SUPPLIER_MANAGER,
    CHANGE_MANAGER,
    INCIDENT_MANAGER
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/enums/UserStatus.java
```java
package org.dxc.userservice.user.domain.enums;

/**
 * Represents the lifecycle status of a User account.
 *
 * <p>State machine:
 * <pre>
 *   ACTIVE ──► INACTIVE
 *     ▲            │
 *     └────────────┘
 * </pre>
 *
 * <ul>
 *   <li>{@code ACTIVE}   — the user can authenticate and perform operations.</li>
 *   <li>{@code INACTIVE} — the user account is disabled. The Keycloak account
 *   <li>{@code DELETED} — the user account is disabled. The Keycloak account
 *       is also disabled synchronously. The user cannot log in until reactivated.</li>
 * </ul>
 */
public enum UserStatus {
    ACTIVE,
    INACTIVE,
    DELETED
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/events/RoleAssignedEvent.java
```java
package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a Keycloak realm role is assigned to a User.
 * The Keycloak adapter listens and calls the Admin API to synchronize.
 * Consumed by: Outbox → Kafka → Audit Service.
 */
public final class RoleAssignedEvent extends AbstractDomainEvent {

    private final ExternalAuthId externalAuthId;
    private final UserRole role;

    public RoleAssignedEvent(UUID userId, ExternalAuthId externalAuthId, UserRole role, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
        this.role = role;
    }

    public ExternalAuthId getExternalAuthId() { return externalAuthId; }
    public UserRole getRole()         { return role; }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/events/RoleRevokedEvent.java
```java
package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a Keycloak realm role is revoked from a User.
 * The Keycloak adapter listens and calls the Admin API to synchronize.
 * Consumed by: Outbox → Kafka → Audit Service.
 */
public final class RoleRevokedEvent extends AbstractDomainEvent {

    private final ExternalAuthId externalAuthId;
    private final UserRole role;

    public RoleRevokedEvent(UUID userId, ExternalAuthId externalAuthId, UserRole role, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
        this.role = role;
    }

    public ExternalAuthId getExternalAuthId() { return externalAuthId; }
    public UserRole getRole()         { return role; }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/events/UserActivatedEvent.java
```java
package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a User account is re-activated.
 * The Keycloak adapter listens and re-enables the Keycloak account.
 * Consumed by: Outbox → Kafka → Notification Service, Audit Service.
 */
public final class UserActivatedEvent extends AbstractDomainEvent {

    private final ExternalAuthId externalAuthId;

    public UserActivatedEvent(UUID userId, ExternalAuthId externalAuthId, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
    }

    public ExternalAuthId getExternalAuthId() { return externalAuthId; }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/events/UserCreatedEvent.java
```java
package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a new User account is created.
 * Consumed by: Outbox → Kafka → Notification Service (welcome email).
 *
 * Carries all fields needed by UserCreatedIntegrationEvent so the
 * IntegrationEventMapper can map without accessing the aggregate again.
 */
public final class UserCreatedEvent extends AbstractDomainEvent {

    private final FirstName firstName;
    private final LastName lastName;
    private final Email email;
    private final PhoneNumber phone;
    private final Birthday birthday;

    public UserCreatedEvent(UUID userId, FirstName firstName, LastName lastName,
                            Email email, PhoneNumber phone, Birthday birthday,
                            Instant occurredOn) {
        super(userId, occurredOn);
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.birthday = birthday;
    }

    public FirstName getFirstName() { return firstName; }
    public LastName getLastName()   { return lastName; }
    public Email getEmail()         { return email; }
    public PhoneNumber getPhone()   { return phone; }
    public Birthday getBirthday()   { return birthday; }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/events/UserDeactivatedEvent.java
```java
package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a User account is deactivated.
 * The Keycloak adapter listens and disables the Keycloak account
 * so the user cannot authenticate until reactivated.
 * Consumed by: Outbox → Kafka → Notification Service, Audit Service.
 */
public final class UserDeactivatedEvent extends AbstractDomainEvent {

    private final ExternalAuthId externalAuthId;

    public UserDeactivatedEvent(UUID userId, ExternalAuthId externalAuthId, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
    }

    public ExternalAuthId getExternalAuthId() { return externalAuthId; }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/events/UserDeletedEvent.java
```java
package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a User account is soft-deleted.
 * Consumed by: Outbox → Kafka → Audit Service.
 */
public final class UserDeletedEvent extends AbstractDomainEvent {

    private final ExternalAuthId externalAuthId;

    public UserDeletedEvent(UUID userId, ExternalAuthId externalAuthId, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
    }

    public ExternalAuthId getExternalAuthId() { return externalAuthId; }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/events/UserUpdatedEvent.java
```java
package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a User's profile fields are updated.
 * Consumed by: Outbox → Kafka → Audit Service.
 */
public final class UserUpdatedEvent extends AbstractDomainEvent {

    private final FirstName firstName;
    private final LastName lastName;
    private final PhoneNumber phone;
    private final Birthday birthday;

    public UserUpdatedEvent(UUID userId, FirstName firstName, LastName lastName,
                            PhoneNumber phone, Birthday birthday, Instant occurredOn) {
        super(userId, occurredOn);
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
        this.birthday = birthday;
    }

    public FirstName getFirstName() { return firstName; }
    public LastName getLastName()   { return lastName; }
    public PhoneNumber getPhone()   { return phone; }
    public Birthday getBirthday()   { return birthday; }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/repository/IUserRepository.java
```java
package org.dxc.userservice.user.domain.repository;

import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.util.Optional;
import java.util.UUID;

/**
 * Output port: persistence contract for the User aggregate.
 *
 * <p>This interface belongs to the domain layer — it defines WHAT persistence
 * operations the application needs, without specifying HOW they are implemented.
 * The infrastructure implementation is {@code UserWriteJpaRepositoryAdapter}.
 *
 * <p>Read operations (filtering, pagination, projections) are intentionally
 * excluded here. Following the CQRS pattern, reads go through dedicated
 * Read Model ports defined per query feature
 * (e.g. {@code IGetUserByIdReadModel}, {@code IFilterUsersReadModel}).
 * This keeps the write model lean and avoids mixing command and query concerns.
 *
 * <h3>Transaction contract</h3>
 * <p>All methods are called from within a transaction managed by
 * {@code TransactionalDecoratorProcessor}. Implementations must NOT
 * open their own transactions.
 */
public interface IUserRepository {

    /**
     * Persists a new User aggregate or updates an existing one.
     * Handles both creation and updates — the infrastructure layer
     * delegates to {@code save()} on the JPA repository.
     *
     * @param user the User aggregate to persist (never null)
     */
    void save(User user);

    /**
     * Returns the User aggregate for the given internal UUID, if it exists.
     * Used by command handlers that need to load and mutate the aggregate.
     *
     * @param id the internal UUID of the user
     * @return an {@link Optional} containing the aggregate, or empty if not found
     */
    Optional<User> findById(UUID id);

    /**
     * Returns the User aggregate for the given email address, if it exists.
     * Used during user creation to enforce email uniqueness before calling
     * the identity provider.
     *
     * @param email the validated email Value Object
     * @return an {@link Optional} containing the aggregate, or empty if not found
     */
    Optional<User> findByEmail(Email email);

    /**
     * Returns the User aggregate linked to the given identity provider subject ID.
     * Used when processing inbound IdP events or correlating with external systems.
     *
     * @param externalAuthId the IdP subject UUID
     * @return an {@link Optional} containing the aggregate, or empty if not found
     */
    Optional<User> findByExternalAuthId(ExternalAuthId externalAuthId);

    /**
     * Returns {@code true} if a user with the given email already exists.
     * Used as a fast existence check before calling the identity provider —
     * cheaper than {@link #findByEmail(Email)} since it avoids loading the full aggregate.
     *
     * @param email the validated email Value Object
     * @return {@code true} if a user with this email exists, {@code false} otherwise
     */
    boolean existsByEmail(Email email);
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/valueobjects/Birthday.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.shared.domain.valueobjects.ValueObject;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

import java.time.LocalDate;
import java.time.Period;

/**
 * Value Object representing a user's date of birth.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null</li>
 *   <li>Must be in the past (not today, not a future date)</li>
 *   <li>User must be at least {@link DomainConstraints#MINIMUM_AGE_YEARS} years old</li>
 * </ul>
 *
 * <p>Stored as {@link LocalDate} — time zone is irrelevant for a date of birth.
 * The minimum age check uses {@link Period#between(LocalDate, LocalDate)} to
 * handle leap years correctly.
 */
public final class Birthday extends ValueObject {

    private final LocalDate value;

    private Birthday(LocalDate value) {
        this.value = value;
    }

    /**
     * Creates a validated {@code Birthday} from a {@link LocalDate}.
     *
     * @param date the date of birth
     * @return an immutable, validated {@code Birthday}
     * @throws InvalidValueObjectException if date is null, in the future,
     *                                     or violates the minimum age constraint
     */
    public static Birthday of(LocalDate date) {
        if (date == null)
            throw new InvalidValueObjectException(DomainConstraints.BIRTHDAY_NULL_MESSAGE);

        LocalDate today = LocalDate.now();

        if (!date.isBefore(today))
            throw new InvalidValueObjectException(DomainConstraints.BIRTHDAY_FUTURE_MESSAGE);

        int age = Period.between(date, today).getYears();
        if (age < DomainConstraints.MINIMUM_AGE_YEARS)
            throw new InvalidValueObjectException(DomainConstraints.BIRTHDAY_MINIMUM_AGE_MESSAGE);

        return new Birthday(date);
    }

    public LocalDate value() {
        return value;
    }

    /**
     * Returns the user's current age in full years.
     *
     * @return age in years (always &ge; {@link DomainConstraints#MINIMUM_AGE_YEARS})
     */
    public int age() {
        return Period.between(value, LocalDate.now()).getYears();
    }

    @Override
    protected Object[] getEqualityComponents() {
        return new Object[]{value};
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/valueobjects/Email.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.shared.domain.valueobjects.ValueObject;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

import java.util.regex.Pattern;

/**
 * Value Object representing a validated, normalized email address.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null and not blank</li>
 *   <li>Does not exceed {@link DomainConstraints#EMAIL_MAX_LENGTH} characters</li>
 *   <li>Matches the RFC 5322 simplified pattern (local@domain.tld)</li>
 * </ul>
 *
 * <p>Stored in lowercase — email addresses are case-insensitive by RFC spec.
 * Normalization happens once here so the rest of the system never deals with
 * mixed-case duplicates.
 */
public final class Email extends ValueObject {

    /**
     * Simplified RFC 5322 pattern. Compiled once at class load — never inside a method.
     * Covers the vast majority of real-world email addresses without being overly strict.
     */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$");

    private final String value;

    private Email(String value) {
        this.value = value;
    }

    /**
     * Creates a validated, normalized {@code Email} from a raw string.
     *
     * @param raw the raw email input from the client (may have leading/trailing whitespace)
     * @return a normalized, immutable {@code Email}
     * @throws InvalidValueObjectException if the value is null, blank, too long, or malformed
     */
    public static Email of(String raw) {
        if (raw == null || raw.isBlank())
            throw new InvalidValueObjectException(DomainConstraints.EMAIL_BLANK_MESSAGE);

        String normalized = raw.strip().toLowerCase();

        if (normalized.length() > DomainConstraints.EMAIL_MAX_LENGTH)
            throw new InvalidValueObjectException(DomainConstraints.EMAIL_MAX_LENGTH_EXCEEDED_MESSAGE);

        if (!EMAIL_PATTERN.matcher(normalized).matches())
            throw new InvalidValueObjectException(DomainConstraints.EMAIL_INVALID_FORMAT_MESSAGE);

        return new Email(normalized);
    }

    public String value() {
        return value;
    }

    @Override
    protected Object[] getEqualityComponents() {
        return new Object[]{value};
    }

    @Override
    public String toString() {
        return value;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/valueobjects/ExternalAuthId.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.shared.domain.valueobjects.ValueObject;

import java.util.UUID;

/**
 * Value Object representing the subject UUID assigned by the external
 * identity provider (IdP) when a user account is created.
 *
 * <p>The domain deliberately knows nothing about WHICH identity provider
 * is used — Keycloak, Auth0, Okta, Azure AD, etc. are all infrastructure
 * concerns. This Value Object stores the opaque identifier returned by
 * whichever IdP is currently configured behind {@code IIdentityProviderPort}.
 *
 * <p>This means the entire domain and application layer can remain unchanged
 * if the IdP is swapped — only the adapter implementation changes.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null and not blank</li>
 *   <li>Must be a valid UUID string — all major IdPs use UUIDs as subject IDs</li>
 * </ul>
 */
public final class ExternalAuthId extends ValueObject {

    private final String value;

    private ExternalAuthId(String value) {
        this.value = value;
    }

    /**
     * Creates an {@code ExternalAuthId} from the raw subject string
     * returned by the identity provider.
     *
     * @param raw the IdP subject UUID string (e.g. "a1b2c3d4-e5f6-...")
     * @return an immutable {@code ExternalAuthId}
     * @throws InvalidValueObjectException if the value is null, blank, or not a valid UUID
     */
    public static ExternalAuthId of(String raw) {
        if (raw == null || raw.isBlank())
            throw new InvalidValueObjectException("External auth ID must not be blank.");

        String normalized = raw.strip();

        try {
            UUID.fromString(normalized);
        } catch (IllegalArgumentException e) {
            throw new InvalidValueObjectException(
                    "External auth ID must be a valid UUID, got: [" + normalized + "].");
        }

        return new ExternalAuthId(normalized);
    }

    public String value() {
        return value;
    }

    @Override
    protected Object[] getEqualityComponents() {
        return new Object[]{value};
    }

    @Override
    public String toString() {
        return value;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/valueobjects/FirstName.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.shared.domain.valueobjects.ValueObject;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

/**
 * Value Object representing a user's first name.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null and not blank after stripping</li>
 *   <li>Does not exceed {@link DomainConstraints#FIRST_NAME_MAX_LENGTH} characters</li>
 * </ul>
 *
 * <p>Leading/trailing whitespace is stripped. Internal whitespace is preserved
 * to support names like "JeanClaude" or "Mary Ann".
 */
public final class FirstName extends ValueObject {

    private final String value;

    private FirstName(String value) {
        this.value = value;
    }

    /**
     * Creates a validated {@code FirstName} from a raw string.
     *
     * @param raw the raw first name input
     * @return an immutable, validated {@code FirstName}
     * @throws InvalidValueObjectException if the value is null, blank, or too long
     */
    public static FirstName of(String raw) {
        if (raw == null || raw.isBlank())
            throw new InvalidValueObjectException(DomainConstraints.FIRST_NAME_BLANK_MESSAGE);

        String normalized = raw.strip();

        if (normalized.length() > DomainConstraints.FIRST_NAME_MAX_LENGTH)
            throw new InvalidValueObjectException(DomainConstraints.FIRST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE);

        return new FirstName(normalized);
    }

    public String value() {
        return value;
    }

    @Override
    protected Object[] getEqualityComponents() {
        return new Object[]{value};
    }

    @Override
    public String toString() {
        return value;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/valueobjects/LastName.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.shared.domain.valueobjects.ValueObject;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

/**
 * Value Object representing a user's last name.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null and not blank after stripping</li>
 *   <li>Does not exceed {@link DomainConstraints#LAST_NAME_MAX_LENGTH} characters</li>
 * </ul>
 *
 * <p>Leading/trailing whitespace is stripped. Internal whitespace is preserved
 * to support compound last names like "Ben Ali" or "El Fassi".
 */
public final class LastName extends ValueObject {

    private final String value;

    private LastName(String value) {
        this.value = value;
    }

    /**
     * Creates a validated {@code LastName} from a raw string.
     *
     * @param raw the raw last name input
     * @return an immutable, validated {@code LastName}
     * @throws InvalidValueObjectException if the value is null, blank, or too long
     */
    public static LastName of(String raw) {
        if (raw == null || raw.isBlank())
            throw new InvalidValueObjectException(DomainConstraints.LAST_NAME_BLANK_MESSAGE);

        String normalized = raw.strip();

        if (normalized.length() > DomainConstraints.LAST_NAME_MAX_LENGTH)
            throw new InvalidValueObjectException(DomainConstraints.LAST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE);

        return new LastName(normalized);
    }

    public String value() {
        return value;
    }

    @Override
    protected Object[] getEqualityComponents() {
        return new Object[]{value};
    }

    @Override
    public String toString() {
        return value;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/domain/valueobjects/PhoneNumber.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.shared.domain.valueobjects.ValueObject;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

import java.util.regex.Pattern;

/**
 * Value Object representing a validated phone number in E.164 format.
 *
 * <p>E.164 is the international standard for phone numbers:
 * {@code +[country code][subscriber number]} — e.g. {@code +212600123456}.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null and not blank</li>
 *   <li>Does not exceed {@link DomainConstraints#PHONE_MAX_LENGTH} characters</li>
 *   <li>Matches the E.164 pattern: starts with {@code +}, followed by 7–14 digits</li>
 * </ul>
 *
 * <p>Whitespace is stripped before validation. The {@code +} prefix is mandatory —
 * local formats (e.g. {@code 0600123456}) are rejected to enforce consistency
 * across all user records regardless of country.
 */
public final class PhoneNumber extends ValueObject {

    /**
     * E.164 pattern: '+' followed by 7 to 14 digits.
     * Compiled once at class load time.
     */
    private static final Pattern E164_PATTERN =
            Pattern.compile("^\\+[1-9]\\d{6,14}$");

    private final String value;

    private PhoneNumber(String value) {
        this.value = value;
    }

    /**
     * Creates a validated {@code PhoneNumber} from a raw string.
     *
     * @param raw the raw phone input (e.g. "+212 600 123 456" or "+212600123456")
     * @return an immutable, validated {@code PhoneNumber}
     * @throws InvalidValueObjectException if the value is null, blank, too long, or not E.164
     */
    public static PhoneNumber of(String raw) {
        if (raw == null || raw.isBlank())
            throw new InvalidValueObjectException(DomainConstraints.PHONE_BLANK_MESSAGE);

        // Remove internal spaces so "+212 600 123 456" becomes "+212600123456"
        String normalized = raw.strip().replaceAll("\\s", "");

        if (normalized.length() > DomainConstraints.PHONE_MAX_LENGTH)
            throw new InvalidValueObjectException(DomainConstraints.PHONE_MAX_LENGTH_EXCEEDED_MESSAGE);

        if (!E164_PATTERN.matcher(normalized).matches())
            throw new InvalidValueObjectException(DomainConstraints.PHONE_INVALID_FORMAT_MESSAGE);

        return new PhoneNumber(normalized);
    }

    public String value() {
        return value;
    }

    @Override
    protected Object[] getEqualityComponents() {
        return new Object[]{value};
    }

    @Override
    public String toString() {
        return value;
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/activate_user/adapter/in/web/ActivateUserController.java
```java
package org.dxc.userservice.user.features.commands.activate_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.commands.activate_user.application.ActivateUserCommand;
import org.dxc.userservice.user.features.commands.activate_user.application.port.in.IActivateUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the ActivateUser use case.
 * PATCH /api/v1/users/{id}/activate — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class ActivateUserController {

    private final IActivateUserHandler handler;

    public ActivateUserController(IActivateUserHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Activate a user account",
            description = "Transitions the user status from INACTIVE to ACTIVE " +
                    "and re-enables the account in the identity provider.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User activated successfully"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User is already ACTIVE"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PatchMapping("/{id}/activate")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> activateUser(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new ActivateUserCommand(id, UUID.fromString(jwt.getSubject())));
        return ResponseEntity.noContent().build();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/activate_user/application/port/in/IActivateUserHandler.java
```java
package org.dxc.userservice.user.features.commands.activate_user.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.activate_user.application.ActivateUserCommand;

/**
 * Input port for the ActivateUser use case.
 */
public interface IActivateUserHandler extends IVoidCommandHandler<ActivateUserCommand> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/activate_user/application/ActivateUserCommand.java
```java
package org.dxc.userservice.user.features.commands.activate_user.application;

import java.util.UUID;

/**
 * Command for the ActivateUser use case.
 *
 * @param userId      the internal UUID of the user to activate
 * @param requesterId the UUID of the Admin performing the action (from JWT)
 */
public record ActivateUserCommand(UUID userId, UUID requesterId) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/activate_user/application/ActivateUserHandler.java
```java
package org.dxc.userservice.user.features.commands.activate_user.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.activate_user.application.port.in.IActivateUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the ActivateUser use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Activate via domain method — raises UserActivatedEvent,
 *       throws if already ACTIVE</li>
 *   <li>Persist the updated aggregate</li>
 *   <li>Enable the account in the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 */
public class ActivateUserHandler implements IActivateUserHandler {

    private static final Logger log = LoggerFactory.getLogger(ActivateUserHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public ActivateUserHandler(IUserRepository userRepository,
                               IIdentityProviderPort identityProviderPort,
                               IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(ActivateUserCommand command) {
        log.info("Activating user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        user.activate();
        userRepository.save(user);

        identityProviderPort.enableUser(user.getExternalAuthId());
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] activated successfully", command.userId());
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/assign_role/adapter/in/web/AssignRoleController.java
```java
package org.dxc.userservice.user.features.commands.assign_role.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import org.dxc.userservice.user.features.commands.assign_role.application.AssignRoleCommand;
import org.dxc.userservice.user.features.commands.assign_role.application.port.in.IAssignRoleHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the AssignRole use case.
 * POST /api/v1/users/{id}/roles — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class AssignRoleController {

    private final IAssignRoleHandler handler;

    public AssignRoleController(IAssignRoleHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Assign a role to a user",
            description = "Assigns a realm role to the user in the system and the identity provider. " +
                    "The role will appear in JWT tokens issued after this call.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Role assigned successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid role value"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User already holds this role or is INACTIVE"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PostMapping("/{id}/roles")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> assignRole(
            @PathVariable UUID id,
            @Valid @RequestBody AssignRoleRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new AssignRoleCommand(id, request.role(), UUID.fromString(jwt.getSubject())));
        return ResponseEntity.noContent().build();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/assign_role/adapter/in/web/AssignRoleRequest.java
```java
package org.dxc.userservice.user.features.commands.assign_role.adapter.in.web;

import jakarta.validation.constraints.NotNull;
import org.dxc.userservice.user.domain.enums.UserRole;

/**
 * HTTP request body for POST /api/v1/users/{id}/roles.
 */
public record AssignRoleRequest(
        @NotNull(message = "Role is required.")
        UserRole role
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/assign_role/application/port/in/IAssignRoleHandler.java
```java
package org.dxc.userservice.user.features.commands.assign_role.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.assign_role.application.AssignRoleCommand;

/**
 * Input port for the AssignRole use case.
 */
public interface IAssignRoleHandler extends IVoidCommandHandler<AssignRoleCommand> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/assign_role/application/AssignRoleCommand.java
```java
package org.dxc.userservice.user.features.commands.assign_role.application;

import org.dxc.userservice.user.domain.enums.UserRole;

import java.util.UUID;

/**
 * Command for the AssignRole use case.
 *
 * @param userId      the internal UUID of the target user
 * @param role        the role to assign
 * @param requesterId the UUID of the Admin performing the action (from JWT)
 */
public record AssignRoleCommand(UUID userId, UserRole role, UUID requesterId) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/assign_role/application/AssignRoleHandler.java
```java
package org.dxc.userservice.user.features.commands.assign_role.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.assign_role.application.port.in.IAssignRoleHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the AssignRole use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Assign role via domain method — raises RoleAssignedEvent,
 *       throws if user already holds the role or is INACTIVE</li>
 *   <li>Persist the updated aggregate</li>
 *   <li>Sync role assignment to the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 */
public class AssignRoleHandler implements IAssignRoleHandler {

    private static final Logger log = LoggerFactory.getLogger(AssignRoleHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public AssignRoleHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(AssignRoleCommand command) {
        log.info("Assigning role [{}] to user [{}]", command.role(), command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        user.assignRole(command.role());
        userRepository.save(user);

        identityProviderPort.assignRole(user.getExternalAuthId(), command.role());
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("Role [{}] assigned to user [{}] successfully", command.role(), command.userId());
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/create_user/adapter/in/web/CreateUserController.java
```java
package org.dxc.userservice.user.features.commands.create_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import org.dxc.userservice.user.domain.valueobjects.*;
import org.dxc.userservice.user.features.commands.create_user.application.CreateUserCommand;
import org.dxc.userservice.user.features.commands.create_user.application.port.in.ICreateUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

/**
 * REST controller for the CreateUser use case.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Deserialize and validate the HTTP request body</li>
 *   <li>Extract the requester identity from the JWT</li>
 *   <li>Map raw strings to Value Objects (triggers domain validation)</li>
 *   <li>Build and dispatch the {@link CreateUserCommand}</li>
 *   <li>Return 201 Created with a Location header pointing to the new resource</li>
 * </ul>
 *
 * <p>Only ADMINs can create users — enforced by {@code @RolesAllowed("ADMIN")}.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class CreateUserController {

    private final ICreateUserHandler handler;

    public CreateUserController(ICreateUserHandler handler) {
        this.handler = handler;
    }

    @Operation(
            summary = "Create a new user",
            description = "Creates a new user account in the system and the identity provider. " +
                    "A temporary password is generated and set in Keycloak — " +
                    "the user must change it on first login. Restricted to ADMIN role."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User created successfully — Location header contains the new user URI"),
            @ApiResponse(responseCode = "400", description = "Invalid request body — validation failed"),
            @ApiResponse(responseCode = "409", description = "A user with this email already exists"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PostMapping
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> createUser(
            @Valid @RequestBody CreateUserRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID requesterId = UUID.fromString(jwt.getSubject());

        CreateUserCommand command = new CreateUserCommand(
                requesterId,
                FirstName.of(request.firstName()),
                LastName.of(request.lastName()),
                Email.of(request.email()),
                PhoneNumber.of(request.phone()),
                Birthday.of(request.birthday()),
                UUID.randomUUID().toString() // temporary password — never from client
        );

        UUID createdId = handler.handle(command);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdId)
                .toUri();

        return ResponseEntity.created(location).build();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/create_user/adapter/in/web/CreateUserRequest.java
```java
package org.dxc.userservice.user.features.commands.create_user.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

import java.time.LocalDate;

/**
 * HTTP request body for POST /api/v1/users.
 *
 * <p>Bean Validation annotations provide a first layer of validation
 * at the web boundary (syntactic). The second layer (semantic) happens
 * inside Value Object factory methods in the domain.
 *
 * <p>Using {@code DomainConstraints} constants for {@code @Size} max values
 * ensures the web layer and domain layer are always aligned.
 */
public record CreateUserRequest(

        @NotBlank(message = "First name is required.")
        @Size(max = DomainConstraints.FIRST_NAME_MAX_LENGTH,
                message = "First name must not exceed "
                        + DomainConstraints.FIRST_NAME_MAX_LENGTH + " characters.")
        String firstName,

        @NotBlank(message = "Last name is required.")
        @Size(max = DomainConstraints.LAST_NAME_MAX_LENGTH,
                message = "Last name must not exceed "
                        + DomainConstraints.LAST_NAME_MAX_LENGTH + " characters.")
        String lastName,

        @NotBlank(message = "Email is required.")
        @Size(max = DomainConstraints.EMAIL_MAX_LENGTH,
                message = "Email must not exceed "
                        + DomainConstraints.EMAIL_MAX_LENGTH + " characters.")
        String email,

        @NotBlank(message = "Phone number is required.")
        @Size(max = DomainConstraints.PHONE_MAX_LENGTH,
                message = "Phone number must not exceed "
                        + DomainConstraints.PHONE_MAX_LENGTH + " characters.")
        String phone,

        @NotNull(message = "Birthday is required.")
        @Past(message = "Birthday must be in the past.")
        LocalDate birthday
) {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/create_user/application/port/in/ICreateUserHandler.java
```java
package org.dxc.userservice.user.features.commands.create_user.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IReturnCommandHandler;
import org.dxc.userservice.user.features.commands.create_user.application.CreateUserCommand;

import java.util.UUID;

/**
 * Input port for the CreateUser use case.
 * <p>Returns the newly created user's internal UUID so the controller
 * can build the Location header in the 201 Created response.
 *
 * <p>Extends {@link IReturnCommandHandler} — wrapped in a transactional
 * proxy by {@code TransactionalDecoratorProcessor} at startup.
 */
public interface ICreateUserHandler
        extends IReturnCommandHandler<UUID, CreateUserCommand> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/create_user/application/CreateUserCommand.java
```java
package org.dxc.userservice.user.features.commands.create_user.application;

import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;

import java.util.UUID;

/**
 * Command carrying validated input for the CreateUser use case.
 *
 * <p>All fields are Value Objects — validation already happened at the
 * controller level when constructing them. The handler receives a
 * semantically valid command and focuses solely on orchestration.
 *
 * <p>{@code requesterId} is the UUID of the authenticated Admin performing
 * the action, extracted from the JWT subject claim. Used for audit purposes.
 *
 * <p>{@code temporaryPassword} is generated by the controller
 * (UUID.randomUUID().toString()) and passed to the identity provider.
 * It is never stored in the database.
 */
public record CreateUserCommand(
        UUID requesterId,
        FirstName firstName,
        LastName lastName,
        Email email,
        PhoneNumber phone,
        Birthday birthday,
        String temporaryPassword
) {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/create_user/application/CreateUserHandler.java
```java
package org.dxc.userservice.user.features.commands.create_user.application;

import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.features.commands.create_user.application.port.in.ICreateUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Handler for the CreateUser use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Check email uniqueness in the DB — fast fail before calling the IdP</li>
 *   <li>Build the User aggregate via Step Builder — raises UserCreatedEvent internally</li>
 *   <li>Persist the User (without externalAuthId yet)</li>
 *   <li>Create the account in the identity provider — returns ExternalAuthId</li>
 *   <li>Link the ExternalAuthId to the aggregate and persist again</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 *
 * <h3>No Spring annotations</h3>
 * <p>No {@code @Service}, no {@code @Transactional} — registered as a bean
 * by {@code ApplicationLayerScannerConfig} and wrapped in a transaction
 * by {@code TransactionalDecoratorProcessor}.
 *
 * <h3>Why persist twice?</h3>
 * <p>The User row must exist in the DB before calling the IdP so that if the
 * IdP call fails, the transaction rolls back cleanly — no orphan user in the DB.
 * After the IdP call succeeds, we update the same row with the ExternalAuthId.
 * Both saves happen in the same transaction.
 */
public class CreateUserHandler implements ICreateUserHandler {

    private static final Logger log = LoggerFactory.getLogger(CreateUserHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public CreateUserHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public UUID handle(CreateUserCommand command) {
        log.info("Creating user with email [{}]", command.email().value());

        // 1. Email uniqueness check — cheaper than calling the IdP
        if (userRepository.existsByEmail(command.email())) {
            throw new DuplicateResourceException("User", command.email().value());
        }

        // 2. Build the aggregate via Step Builder — raises UserCreatedEvent
        User user = User.createUserBuilder()
                .firstName(command.firstName())
                .lastName(command.lastName())
                .email(command.email())
                .phone(command.phone())
                .birthday(command.birthday())
                .build();

        // 3. Persist without externalAuthId — same transaction, rolls back if IdP fails
        userRepository.save(user);

        // 4. Create account in identity provider
        ExternalAuthId externalAuthId = identityProviderPort.createUser(
                command.firstName(),
                command.lastName(),
                command.email(),
                command.temporaryPassword()
        );

        // 5. Link ExternalAuthId and persist again
        user.linkExternalAuthId(externalAuthId);
        userRepository.save(user);

        // 6. Publish domain events to Outbox (same transaction)
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] created successfully with externalAuthId [{}]",
                user.getId(), externalAuthId.value());

        return user.getId();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/deactivate_user/adapter/in/web/DeactivateUserController.java
```java
package org.dxc.userservice.user.features.commands.deactivate_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.commands.deactivate_user.application.DeactivateUserCommand;
import org.dxc.userservice.user.features.commands.deactivate_user.application.port.in.IDeactivateUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the DeactivateUser use case.
 * PATCH /api/v1/users/{id}/deactivate — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class DeactivateUserController {

    private final IDeactivateUserHandler handler;

    public DeactivateUserController(IDeactivateUserHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Deactivate a user account",
            description = "Transitions the user status from ACTIVE to INACTIVE " +
                    "and disables the account in the identity provider. " +
                    "The user cannot authenticate until reactivated.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User deactivated successfully"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User is already INACTIVE"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PatchMapping("/{id}/deactivate")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> deactivateUser(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new DeactivateUserCommand(id, UUID.fromString(jwt.getSubject())));
        return ResponseEntity.noContent().build();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/deactivate_user/application/port/in/IDeactivateUserHandler.java
```java
package org.dxc.userservice.user.features.commands.deactivate_user.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.deactivate_user.application.DeactivateUserCommand;

/**
 * Input port for the DeactivateUser use case.
 */
public interface IDeactivateUserHandler extends IVoidCommandHandler<DeactivateUserCommand> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/deactivate_user/application/DeactivateUserCommand.java
```java
package org.dxc.userservice.user.features.commands.deactivate_user.application;

import java.util.UUID;

/**
 * Command for the DeactivateUser use case.
 *
 * @param userId      the internal UUID of the user to deactivate
 * @param requesterId the UUID of the Admin performing the action (from JWT)
 */
public record DeactivateUserCommand(UUID userId, UUID requesterId) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/deactivate_user/application/DeactivateUserHandler.java
```java
package org.dxc.userservice.user.features.commands.deactivate_user.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.deactivate_user.application.port.in.IDeactivateUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the DeactivateUser use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Deactivate via domain method — raises UserDeactivatedEvent,
 *       throws if already INACTIVE</li>
 *   <li>Persist the updated aggregate</li>
 *   <li>Disable the account in the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 */
public class DeactivateUserHandler implements IDeactivateUserHandler {

    private static final Logger log = LoggerFactory.getLogger(DeactivateUserHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public DeactivateUserHandler(IUserRepository userRepository,
                                 IIdentityProviderPort identityProviderPort,
                                 IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(DeactivateUserCommand command) {
        log.info("Deactivating user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        user.deactivate();
        userRepository.save(user);

        identityProviderPort.disableUser(user.getExternalAuthId());
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] deactivated successfully", command.userId());
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/delete_user/adapter/in/web/DeleteUserController.java
```java
package org.dxc.userservice.user.features.commands.delete_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.commands.delete_user.application.DeleteUserCommand;
import org.dxc.userservice.user.features.commands.delete_user.application.port.in.IDeleteUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the DeleteUser use case.
 * DELETE /api/v1/users/{id} — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class DeleteUserController {

    private final IDeleteUserHandler handler;

    public DeleteUserController(IDeleteUserHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Delete a user",
            description = "Soft-deletes the user in the DB (status → DELETED) and permanently " +
                    "removes the account from the identity provider. The data is retained " +
                    "for audit trail.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User deleted successfully"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User is already DELETED"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @DeleteMapping("/{id}")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> deleteUser(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new DeleteUserCommand(id, UUID.fromString(jwt.getSubject())));
        return ResponseEntity.noContent().build();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/delete_user/application/port/in/IDeleteUserHandler.java
```java
package org.dxc.userservice.user.features.commands.delete_user.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.delete_user.application.DeleteUserCommand;

/**
 * Input port for the DeleteUser use case.
 */
public interface IDeleteUserHandler extends IVoidCommandHandler<DeleteUserCommand> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/delete_user/application/DeleteUserCommand.java
```java
package org.dxc.userservice.user.features.commands.delete_user.application;

import java.util.UUID;

/**
 * Command for the DeleteUser use case.
 *
 * @param userId      the internal UUID of the user to delete
 * @param requesterId the UUID of the Admin performing the action (from JWT)
 */
public record DeleteUserCommand(UUID userId, UUID requesterId) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/delete_user/application/DeleteUserHandler.java
```java
package org.dxc.userservice.user.features.commands.delete_user.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.delete_user.application.port.in.IDeleteUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the DeleteUser use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Mark as DELETED via domain method — raises UserDeletedEvent</li>
 *   <li>Persist the soft-deleted aggregate</li>
 *   <li>Delete the account from the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 *
 * <p>Soft delete — the user row is kept in the DB for audit trail.
 * Status transitions to DELETED, Keycloak account is permanently removed.
 */
public class DeleteUserHandler implements IDeleteUserHandler {

    private static final Logger log = LoggerFactory.getLogger(DeleteUserHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public DeleteUserHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(DeleteUserCommand command) {
        log.info("Deleting user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        user.delete();
        userRepository.save(user);

        identityProviderPort.deleteUser(user.getExternalAuthId());
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] deleted successfully", command.userId());
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/reset_password/adapter/in/web/ResetPasswordController.java
```java
package org.dxc.userservice.user.features.commands.reset_password.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.commands.reset_password.application.ResetPasswordCommand;
import org.dxc.userservice.user.features.commands.reset_password.application.port.in.IResetPasswordHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the ResetPassword use case.
 * POST /api/v1/users/{id}/reset-password — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class ResetPasswordController {

    private final IResetPasswordHandler handler;

    public ResetPasswordController(IResetPasswordHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Reset a user's password",
            description = "Generates a new temporary password and sets it in the identity provider. " +
                    "The user must change it on next login. Only works on ACTIVE accounts.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Password reset successfully"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User is INACTIVE — cannot reset password"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PostMapping("/{id}/reset-password")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> resetPassword(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new ResetPasswordCommand(id, UUID.fromString(jwt.getSubject())));
        return ResponseEntity.noContent().build();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/reset_password/application/port/in/IResetPasswordHandler.java
```java
package org.dxc.userservice.user.features.commands.reset_password.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.reset_password.application.ResetPasswordCommand;

/**
 * Input port for the ResetPassword use case.
 */
public interface IResetPasswordHandler extends IVoidCommandHandler<ResetPasswordCommand> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/reset_password/application/ResetPasswordCommand.java
```java
package org.dxc.userservice.user.features.commands.reset_password.application;

import java.util.UUID;

/**
 * Command for the ResetPassword use case.
 *
 * <p>No password field — a new temporary password is generated by the controller.
 * The identity provider forces the user to change it on next login.
 *
 * @param userId      the internal UUID of the target user
 * @param requesterId the UUID of the Admin performing the action (from JWT)
 */
public record ResetPasswordCommand(UUID userId, UUID requesterId) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/reset_password/application/ResetPasswordHandler.java
```java
package org.dxc.userservice.user.features.commands.reset_password.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.reset_password.application.port.in.IResetPasswordHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the ResetPassword use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Verify the account is ACTIVE — no reset on inactive accounts</li>
 *   <li>Generate a new temporary password</li>
 *   <li>Send the new password to the identity provider</li>
 * </ol>
 *
 * <p>No domain event is raised — password reset is a purely technical
 * operation with no business significance in the domain model.
 * No DB change either — the password lives only in the identity provider.
 */
public class ResetPasswordHandler implements IResetPasswordHandler {

    private static final Logger log = LoggerFactory.getLogger(ResetPasswordHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;

    public ResetPasswordHandler(IUserRepository userRepository,
                                IIdentityProviderPort identityProviderPort) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
    }

    @Override
    public void handle(ResetPasswordCommand command) {
        log.info("Resetting password for user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        // Only active users can have their password reset
        if (!user.isActive()) {
            throw new org.dxc.userservice.shared.domain.exceptions
                    .InvalidEntityStateTransitionException(
                    "Cannot reset password for an INACTIVE user [" + command.userId() + "].");
        }

        String newTemporaryPassword = java.util.UUID.randomUUID().toString();

        identityProviderPort.resetPassword(user.getExternalAuthId(), newTemporaryPassword);

        log.info("Password reset successfully for user [{}]", command.userId());
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/revoke_role/adapter/in/web/RevokeRoleController.java
```java
package org.dxc.userservice.user.features.commands.revoke_role.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.commands.revoke_role.application.RevokeRoleCommand;
import org.dxc.userservice.user.features.commands.revoke_role.application.port.in.IRevokeRoleHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the RevokeRole use case.
 * DELETE /api/v1/users/{id}/roles/{role} — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class RevokeRoleController {

    private final IRevokeRoleHandler handler;

    public RevokeRoleController(IRevokeRoleHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Revoke a role from a user",
            description = "Revokes a realm role from the user in the system and the identity provider. " +
                    "The role will be absent from JWT tokens issued after this call.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Role revoked successfully"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User does not hold this role"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @DeleteMapping("/{id}/roles/{role}")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> revokeRole(
            @PathVariable UUID id,
            @PathVariable UserRole role,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new RevokeRoleCommand(id, role, UUID.fromString(jwt.getSubject())));
        return ResponseEntity.noContent().build();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/revoke_role/application/port/in/IRevokeRoleHandler.java
```java
package org.dxc.userservice.user.features.commands.revoke_role.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.revoke_role.application.RevokeRoleCommand;

/**
 * Input port for the RevokeRole use case.
 */
public interface IRevokeRoleHandler extends IVoidCommandHandler<RevokeRoleCommand> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/revoke_role/application/RevokeRoleCommand.java
```java
package org.dxc.userservice.user.features.commands.revoke_role.application;

import org.dxc.userservice.user.domain.enums.UserRole;

import java.util.UUID;

/**
 * Command for the RevokeRole use case.
 *
 * @param userId      the internal UUID of the target user
 * @param role        the role to revoke
 * @param requesterId the UUID of the Admin performing the action (from JWT)
 */
public record RevokeRoleCommand(UUID userId, UserRole role, UUID requesterId) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/revoke_role/application/RevokeRoleHandler.java
```java
package org.dxc.userservice.user.features.commands.revoke_role.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.revoke_role.application.port.in.IRevokeRoleHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the RevokeRole use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Revoke role via domain method — raises RoleRevokedEvent,
 *       throws if user does not hold the role</li>
 *   <li>Persist the updated aggregate</li>
 *   <li>Sync role revocation to the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 */
public class RevokeRoleHandler implements IRevokeRoleHandler {

    private static final Logger log = LoggerFactory.getLogger(RevokeRoleHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public RevokeRoleHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(RevokeRoleCommand command) {
        log.info("Revoking role [{}] from user [{}]", command.role(), command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        user.revokeRole(command.role());
        userRepository.save(user);

        identityProviderPort.revokeRole(user.getExternalAuthId(), command.role());
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("Role [{}] revoked from user [{}] successfully", command.role(), command.userId());
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/update_user/adapter/in/web/UpdateUserController.java
```java
package org.dxc.userservice.user.features.commands.update_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.features.commands.update_user.application.UpdateUserCommand;
import org.dxc.userservice.user.features.commands.update_user.application.port.in.IUpdateUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the UpdateUser use case.
 *
 * <p>PATCH semantics — only provided fields are updated.
 * Null fields in the request body are ignored by the handler.
 * Restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class UpdateUserController {

    private final IUpdateUserHandler handler;

    public UpdateUserController(IUpdateUserHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Update a user's profile",
            description = "Updates mutable profile fields. All fields are optional — " +
                    "only provided fields are updated. Email is immutable.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User updated successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PutMapping("/{id}")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UpdateUserCommand command = new UpdateUserCommand(
                id,
                UUID.fromString(jwt.getSubject()),
                request.firstName() != null ? FirstName.of(request.firstName()) : null,
                request.lastName() != null ? LastName.of(request.lastName()) : null,
                request.phone() != null ? PhoneNumber.of(request.phone()) : null,
                request.birthday() != null ? Birthday.of(request.birthday()) : null
        );

        handler.handle(command);

        return ResponseEntity.noContent().build();
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/update_user/adapter/in/web/UpdateUserRequest.java
```java
package org.dxc.userservice.user.features.commands.update_user.adapter.in.web;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

import java.time.LocalDate;

/**
 * HTTP request body for PUT /api/v1/users/{id}.
 *
 * <p>All fields are optional — null means "no change".
 * At least one field should be non-null (validated at controller level).
 * Email is intentionally excluded — immutable in v1.
 */
public record UpdateUserRequest(

        @Size(max = DomainConstraints.FIRST_NAME_MAX_LENGTH,
                message = "First name must not exceed "
                        + DomainConstraints.FIRST_NAME_MAX_LENGTH + " characters.")
        String firstName,

        @Size(max = DomainConstraints.LAST_NAME_MAX_LENGTH,
                message = "Last name must not exceed "
                        + DomainConstraints.LAST_NAME_MAX_LENGTH + " characters.")
        String lastName,

        @Size(max = DomainConstraints.PHONE_MAX_LENGTH,
                message = "Phone number must not exceed "
                        + DomainConstraints.PHONE_MAX_LENGTH + " characters.")
        String phone,

        @Past(message = "Birthday must be in the past.")
        LocalDate birthday
) {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/update_user/application/port/in/IUpdateUserHandler.java
```java
package org.dxc.userservice.user.features.commands.update_user.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.update_user.application.UpdateUserCommand;

/**
 * Input port for the UpdateUser use case.
 * Extends {@link IVoidCommandHandler} — no return value needed.
 */
public interface IUpdateUserHandler extends IVoidCommandHandler<UpdateUserCommand> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/update_user/application/UpdateUserCommand.java
```java
package org.dxc.userservice.user.features.commands.update_user.application;

import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;

import java.util.UUID;

/**
 * Command carrying validated input for the UpdateUser use case.
 *
 * <p>All Value Object fields are nullable — null means "no change".
 * Only non-null fields are applied by the aggregate's {@code updateProfile()} method.
 * Email is intentionally excluded — it is immutable in v1.
 *
 * <p>{@code requesterId} is extracted from the JWT subject claim
 * and used for authorization and audit purposes.
 */
public record UpdateUserCommand(
        UUID userId,
        UUID requesterId,
        FirstName firstName,
        LastName lastName,
        PhoneNumber phone,
        Birthday birthday
) {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/commands/update_user/application/UpdateUserHandler.java
```java
package org.dxc.userservice.user.features.commands.update_user.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.update_user.application.port.in.IUpdateUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the UpdateUser use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate by ID — fail fast if not found</li>
 *   <li>Apply profile changes via {@code updateProfile()} — raises UserUpdatedEvent</li>
 *   <li>Persist the updated aggregate</li>
 *   <li>Sync name changes to the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 *
 * <p>No {@code @Service}, no {@code @Transactional} — managed by
 * {@code ApplicationLayerScannerConfig} and {@code TransactionalDecoratorProcessor}.
 */
public class UpdateUserHandler implements IUpdateUserHandler {

    private static final Logger log = LoggerFactory.getLogger(UpdateUserHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public UpdateUserHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(UpdateUserCommand command) {
        log.info("Updating user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        // Apply changes — only non-null fields are updated
        user.updateProfile(
                command.firstName(),
                command.lastName(),
                command.phone(),
                command.birthday()
        );

        userRepository.save(user);

        // Sync name to identity provider if first or last name changed
        if (command.firstName() != null || command.lastName() != null) {
            identityProviderPort.updateProfile(
                    user.getExternalAuthId(),
                    user.getFirstName(),
                    user.getLastName()
            );
        }

        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] updated successfully", command.userId());
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/filter_users/adapter/in/web/FilterUsersController.java
```java
package org.dxc.userservice.user.features.queries.filter_users.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.shared.query.pagination.PageResponse;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.shared.query.pagination.SortQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.filter_users.application.FilterUsersQuery;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.filter_users.application.port.in.IFilterUsersHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for the FilterUsers use case.
 * GET /api/v1/users — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class FilterUsersController {

    private final IFilterUsersHandler handler;

    public FilterUsersController(IFilterUsersHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Filter users",
            description = "Returns a paginated list of users matching the given filters. " +
                    "All filter parameters are optional.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of users returned"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @GetMapping
    @RolesAllowed("ADMIN")
    public ResponseEntity<PageResponse<UserSummaryResponse>> filterUsers(
            @RequestParam(required = false) String firstName,
            @RequestParam(required = false) String lastName,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) UserRole role,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir) {

        PageResult<UserSummaryResponse> result = handler.handle(new FilterUsersQuery(
                new UserFilter(firstName, lastName, email, status, role),
                PageQuery.of(page, size, SortQuery.of(sortBy, sortDir))
        ));

        return ResponseEntity.ok(PageResponse.from(result));
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/filter_users/application/port/in/IFilterUsersHandler.java
```java
package org.dxc.userservice.user.features.queries.filter_users.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IQueryHandler;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.features.queries.filter_users.application.FilterUsersQuery;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;

/**
 * Input port for the FilterUsers use case.
 */
public interface IFilterUsersHandler
        extends IQueryHandler<PageResult<UserSummaryResponse>, FilterUsersQuery> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/filter_users/application/port/out/IFilterUsersReadModel.java
```java
package org.dxc.userservice.user.features.queries.filter_users.application.port.out;

import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;

/**
 * Output port — read model for the FilterUsers use case.
 * Implemented by {@code UserReadJpaRepositoryAdapter}.
 */
public interface IFilterUsersReadModel {
    Page<IUserSummaryProjection> filter(UserFilter filter, PageQuery pageQuery);
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/filter_users/application/FilterUsersHandler.java
```java
package org.dxc.userservice.user.features.queries.filter_users.application;

import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.features.queries.filter_users.application.port.in.IFilterUsersHandler;
import org.dxc.userservice.user.features.queries.filter_users.application.port.out.IFilterUsersReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;

/**
 * Handler for the FilterUsers use case.
 *
 * <p>Delegates entirely to the read model — no domain aggregate loaded.
 * Maps JPA projections to DTOs via the static {@link UserDomainToDto} mapper.
 */
public class FilterUsersHandler implements IFilterUsersHandler {

    private final IFilterUsersReadModel readModel;

    public FilterUsersHandler(IFilterUsersReadModel readModel) {
        this.readModel = readModel;
    }

    @Override
    public PageResult<UserSummaryResponse> handle(FilterUsersQuery query) {
        return PageResult.from(
                readModel.filter(query.filter(), query.pageQuery()),
                UserDomainToDto::toSummaryResponse
        );
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/filter_users/application/FilterUsersQuery.java
```java
package org.dxc.userservice.user.features.queries.filter_users.application;

import org.dxc.userservice.shared.query.pagination.PageQuery;

/**
 * Query carrying filter and pagination parameters for FilterUsers.
 *
 * @param filter    the filter criteria (all fields optional)
 * @param pageQuery pagination and sort parameters
 */
public record FilterUsersQuery(
        UserFilter filter,
        PageQuery  pageQuery
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/filter_users/application/UserFilter.java
```java
package org.dxc.userservice.user.features.queries.filter_users.application;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

/**
 * Filter parameters for the FilterUsers use case.
 * All fields are optional — null means "no filter on this field".
 *
 * <p>Pure application record — no framework dependency.
 * Translated to a QueryDSL predicate by {@code UserPredicateBuilder}
 * in the infrastructure adapter.
 */
public record UserFilter(
        String     firstName,
        String     lastName,
        String     email,
        UserStatus status,
        UserRole   role
) {
    public static UserFilter empty() {
        return new UserFilter(null, null, null, null, null);
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_users_by_role/adapter/in/web/GetUsersByRoleController.java
```java
package org.dxc.userservice.user.features.queries.get_users_by_role.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.shared.query.pagination.PageResponse;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.shared.query.pagination.SortQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.GetUsersByRoleQuery;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.in.IGetUsersByRoleHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for the GetUsersByRole use case.
 * GET /api/v1/users/by-role/{role} — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class GetUsersByRoleController {

    private final IGetUsersByRoleHandler handler;

    public GetUsersByRoleController(IGetUsersByRoleHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Get users by role",
            description = "Returns a paginated list of users holding the given role. " +
                    "Optionally filter by status.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of users returned"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @GetMapping("/by-role/{role}")
    @RolesAllowed("ADMIN")
    public ResponseEntity<PageResponse<UserSummaryResponse>> getUsersByRole(
            @PathVariable UserRole role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir) {

        PageResult<UserSummaryResponse> result = handler.handle(new GetUsersByRoleQuery(
                role,
                status,
                PageQuery.of(page, size, SortQuery.of(sortBy, sortDir))
        ));

        return ResponseEntity.ok(PageResponse.from(result));
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_users_by_role/application/port/in/IGetUsersByRoleHandler.java
```java
package org.dxc.userservice.user.features.queries.get_users_by_role.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IQueryHandler;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.GetUsersByRoleQuery;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;

/**
 * Input port for the GetUsersByRole use case.
 */
public interface IGetUsersByRoleHandler
        extends IQueryHandler<PageResult<UserSummaryResponse>, GetUsersByRoleQuery> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_users_by_role/application/port/out/IGetUsersByRoleReadModel.java
```java
package org.dxc.userservice.user.features.queries.get_users_by_role.application.port.out;

import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;

/**
 * Output port — read model for the GetUsersByRole use case.
 * Returns a Spring Data {@link Page} so the handler can use
 * {@code PageResult.from(page, mapper)} directly.
 */
public interface IGetUsersByRoleReadModel {
    Page<IUserSummaryProjection> findByRole(UserRole role, UserStatus status, PageQuery pageQuery);
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_users_by_role/application/GetUsersByRoleHandler.java
```java
package org.dxc.userservice.user.features.queries.get_users_by_role.application;

import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.in.IGetUsersByRoleHandler;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.out.IGetUsersByRoleReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;

/**
 * Handler for the GetUsersByRole use case.
 *
 * <p>Delegates to a read model — no domain aggregate loaded.
 * Maps projections to DTOs via {@link UserDomainToDto}.
 */
public class GetUsersByRoleHandler implements IGetUsersByRoleHandler {

    private final IGetUsersByRoleReadModel readModel;

    public GetUsersByRoleHandler(IGetUsersByRoleReadModel readModel) {
        this.readModel = readModel;
    }

    @Override
    public PageResult<UserSummaryResponse> handle(GetUsersByRoleQuery query) {
        return PageResult.from(
                readModel.findByRole(query.role(), query.status(), query.pageQuery()),
                UserDomainToDto::toSummaryResponse
        );
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_users_by_role/application/GetUsersByRoleQuery.java
```java
package org.dxc.userservice.user.features.queries.get_users_by_role.application;

import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

/**
 * Query carrying filter and pagination parameters for GetUsersByRole.
 *
 * @param role      the role to filter by (required)
 * @param status    optional status filter — null means all statuses
 * @param pageQuery pagination and sort parameters
 */
public record GetUsersByRoleQuery(
        UserRole  role,
        UserStatus status,
        PageQuery pageQuery
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_user_by_email/adapter/in/web/GetUserByEmailController.java
```java
package org.dxc.userservice.user.features.queries.get_user_by_email.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.constraints.Email;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.GetUserByEmailQuery;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.port.in.IGetUserByEmailHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for the GetUserByEmail use case.
 * GET /api/v1/users/by-email?email=... — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
@Validated
public class GetUserByEmailController {

    private final IGetUserByEmailHandler handler;

    public GetUserByEmailController(IGetUserByEmailHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Get a user by email",
            description = "Returns the full user profile for the given email address.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User found"),
            @ApiResponse(responseCode = "400", description = "Invalid email format"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @GetMapping("/by-email")
    @RolesAllowed("ADMIN")
    public ResponseEntity<UserDetailResponse> getUserByEmail(
            @RequestParam @Email(message = "Invalid email format.") String email) {

        return ResponseEntity.ok(handler.handle(new GetUserByEmailQuery(email)));
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_user_by_email/application/port/in/IGetUserByEmailHandler.java
```java
package org.dxc.userservice.user.features.queries.get_user_by_email.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IQueryHandler;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.GetUserByEmailQuery;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;

/**
 * Input port for the GetUserByEmail use case.
 */
public interface IGetUserByEmailHandler
        extends IQueryHandler<UserDetailResponse, GetUserByEmailQuery> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_user_by_email/application/GetUserByEmailHandler.java
```java
package org.dxc.userservice.user.features.queries.get_user_by_email.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.port.in.IGetUserByEmailHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;

/**
 * Handler for the GetUserByEmail use case.
 *
 * <p>Constructs an {@link Email} Value Object from the raw query string —
 * this validates and normalizes the email before hitting the DB.
 * If the email format is invalid, {@code Email.of()} throws
 * {@code InvalidValueObjectException} which maps to 422.
 */
public class GetUserByEmailHandler implements IGetUserByEmailHandler {

    private final IUserRepository userRepository;

    public GetUserByEmailHandler(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetailResponse handle(GetUserByEmailQuery query) {
        Email email = Email.of(query.email());

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", query.email()));

        return UserDomainToDto.toDetailResponse(user);
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_user_by_email/application/GetUserByEmailQuery.java
```java
package org.dxc.userservice.user.features.queries.get_user_by_email.application;

/**
 * Query carrying the email address of the user to retrieve.
 *
 * @param email the raw email string from the request parameter
 */
public record GetUserByEmailQuery(String email) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_user_by_id/adapter/in/web/GetUserByIdController.java
```java
package org.dxc.userservice.user.features.queries.get_user_by_id.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.GetUserByIdQuery;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.in.IGetUserByIdHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the GetUserById use case.
 * GET /api/v1/users/{id} — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class GetUserByIdController {

    private final IGetUserByIdHandler handler;

    public GetUserByIdController(IGetUserByIdHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Get a user by ID",
            description = "Returns the full user profile including roles.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User found"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @GetMapping("/{id}")
    @RolesAllowed("ADMIN")
    public ResponseEntity<UserDetailResponse> getUserById(@PathVariable UUID id) {
        return ResponseEntity.ok(handler.handle(new GetUserByIdQuery(id)));
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_user_by_id/application/port/in/IGetUserByIdHandler.java
```java
package org.dxc.userservice.user.features.queries.get_user_by_id.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IQueryHandler;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.GetUserByIdQuery;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;

/**
 * Input port for the GetUserById use case.
 */
public interface IGetUserByIdHandler
        extends IQueryHandler<UserDetailResponse, GetUserByIdQuery> {
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_user_by_id/application/GetUserByIdHandler.java
```java
package org.dxc.userservice.user.features.queries.get_user_by_id.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.in.IGetUserByIdHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;

/**
 * Handler for the GetUserById use case.
 *
 * <p>Loads the full User aggregate via {@link IUserRepository} — same repository
 * used by command handlers. No separate read model needed for a single-entity
 * detail query.
 *
 * <p>Maps the domain aggregate to {@link UserDetailResponse} via the
 * static mapper {@link UserDomainToDto} — no MapStruct, no Spring bean.
 */
public class GetUserByIdHandler implements IGetUserByIdHandler {

    private final IUserRepository userRepository;

    public GetUserByIdHandler(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetailResponse handle(GetUserByIdQuery query) {
        User user = userRepository.findById(query.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", query.userId()));

        return UserDomainToDto.toDetailResponse(user);
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/get_user_by_id/application/GetUserByIdQuery.java
```java
package org.dxc.userservice.user.features.queries.get_user_by_id.application;

import java.util.UUID;

/**
 * Query carrying the ID of the user to retrieve.
 *
 * @param userId the internal UUID of the target user
 */
public record GetUserByIdQuery(UUID userId) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/shared/dto/UserDetailResponse.java
```java
package org.dxc.userservice.user.features.queries.shared.dto;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * Full user response DTO. Returned by:
 *   GET /api/v1/users/{id}
 *
 * Contains all user fields including roles.
 * Used for detailed views (admin panel, user profile page).
 */
public record UserDetailResponse(
        UUID          id,
        String        externalAuthId,
        String        firstName,
        String        lastName,
        String        email,
        String        phone,
        LocalDate     birthday,
        UserStatus    status,
        Set<UserRole> roles,
        Instant       createdAt
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/shared/dto/UserSummaryResponse.java
```java
package org.dxc.userservice.user.features.queries.shared.dto;

import org.dxc.userservice.user.domain.enums.UserStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Lean user response DTO. Returned by paginated list endpoints:
 *   GET /api/v1/users (FilterUsers)
 *   GET /api/v1/users/by-role/{role} (GetUsersByRole)
 *
 * No roles collection — avoids loading the full object graph on lists.
 * Role information is available via GET /api/v1/users/{id} when needed.
 */
public record UserSummaryResponse(
        UUID       id,
        String     firstName,
        String     lastName,
        String     email,
        String     phone,
        UserStatus status,
        Instant    createdAt
) {}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/shared/mappers/UserDomainToDto.java
```java
package org.dxc.userservice.user.features.queries.shared.mappers;

import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;

/**
 * Static mapper — converts domain aggregates and JPA projections to query DTOs.
 *
 * <p>Intentionally not a Spring bean and not MapStruct — following Yassin's
 * pattern of a pure static utility class for query-side mappings.
 * No framework dependency, trivially testable.
 */
public class UserDomainToDto {

    private UserDomainToDto() { /* static utility class */ }

    // ── From domain aggregate (detail endpoints) ──────────────────────────────

    public static UserDetailResponse toDetailResponse(User user) {
        return new UserDetailResponse(
                user.getId(),
                user.getExternalAuthId() != null ? user.getExternalAuthId().value() : null,
                user.getFirstName().value(),
                user.getLastName().value(),
                user.getEmail().value(),
                user.getPhone().value(),
                user.getBirthday().value(),
                user.getStatus(),
                user.getRoles(),
                user.getCreatedAt()
        );
    }

    // ── From JPA projection (list endpoints) ─────────────────────────────────

    public static UserSummaryResponse toSummaryResponse(IUserSummaryProjection projection) {
        return new UserSummaryResponse(
                projection.getId(),
                projection.getFirstName(),
                projection.getLastName(),
                projection.getEmail(),
                projection.getPhone(),
                projection.getStatus(),
                projection.getCreatedAt()
        );
    }
}
```

### FILE: src/main/java/org/dxc/userservice/user/features/queries/shared/projections/IUserSummaryProjection.java
```java
package org.dxc.userservice.user.features.queries.shared.projections;

import org.dxc.userservice.user.domain.enums.UserStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Spring Data JPA interface projection for paginated user lists.
 *
 * <p>Used by {@code IUserJpaRepository} queries that return lists of users
 * (FilterUsers, GetUsersByRole). Avoids loading the full {@code UserJpaEntity}
 * with its EAGER {@code roles} collection — only the columns the UI needs
 * are fetched from the DB.
 *
 * <p>Spring Data generates a proxy at runtime that maps each getter to the
 * corresponding JPQL alias. Column aliases in queries must match getter names
 * exactly (camelCase → AS alias mapping).
 *
 * <p>This projection is shared across multiple query features — it lives in
 * {@code features/queries/shared/} to avoid duplication.
 */
public interface IUserSummaryProjection {
    UUID getId();

    String getFirstName();

    String getLastName();

    String getEmail();

    String getPhone();

    UserStatus getStatus();

    Instant getCreatedAt();
}
```

### FILE: src/main/java/org/dxc/userservice/UserServiceApplication.java
```java
package org.dxc.userservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableFeignClients
@EnableJpaAuditing
@EnableScheduling
public class UserServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(UserServiceApplication.class, args);
	}
}
```

### FILE: src/main/resources/db.migration/V1__create_users_table.sql
```sql
-- =============================================================================
-- V1 — Initial schema for the User Service
-- =============================================================================
-- Tables created:
--   users        → main User aggregate table
--   user_roles   → join table for User roles (ElementCollection)
--   outbox_events → Outbox Pattern table for Kafka event publishing
-- =============================================================================

-- ── users ─────────────────────────────────────────────────────────────────────
CREATE TABLE users (
    -- Internal identity — UUID generated by the domain aggregate
                       id                  UUID            NOT NULL,

    -- Identity provider subject UUID (e.g. Keycloak subclaim).
    -- Nullable at INSERT: set in the same transaction after IdP registration succeeds.
                       external_auth_id    VARCHAR(255)    NULL,

    -- Profile fields — lengths mirror DomainConstraints.java
                       first_name          VARCHAR(100)    NOT NULL,
                       last_name           VARCHAR(100)    NOT NULL,
                       email               VARCHAR(255)    NOT NULL,
                       phone               VARCHAR(20)     NOT NULL,
                       birthday            DATE            NOT NULL,

    -- Lifecycle
                       status              VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE',

    -- Domain-level creation timestamp (set once by User aggregate constructor)
                       domain_created_at   TIMESTAMPTZ     NOT NULL,

    -- Audit fields — populated by Spring Data JPA Auditing (BaseJpaEntity)
                       created_at          TIMESTAMPTZ     NOT NULL,
                       updated_at          TIMESTAMPTZ     NOT NULL,
                       created_by          VARCHAR(255)    NULL,
                       updated_by          VARCHAR(255)    NULL,

                       CONSTRAINT pk_users PRIMARY KEY (id),
                       CONSTRAINT uq_users_email           UNIQUE (email),
                       CONSTRAINT uq_users_external_auth_id UNIQUE (external_auth_id),
                       CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

-- Indexes for the most frequent lookup patterns
CREATE INDEX idx_users_email            ON users (email);
CREATE INDEX idx_users_external_auth_id ON users (external_auth_id);
CREATE INDEX idx_users_status           ON users (status);

-- ── user_roles ────────────────────────────────────────────────────────────────
-- Stores the Set<UserRole> ElementCollection from UserJpaEntity.
-- One row per (user, role) pair — duplicates prevented by the unique constraint.
CREATE TABLE user_roles (
                            user_id     UUID            NOT NULL,
                            role        VARCHAR(30)     NOT NULL,

                            CONSTRAINT pk_user_roles            PRIMARY KEY (user_id, role),
                            CONSTRAINT fk_user_roles_user_id    FOREIGN KEY (user_id)
                                REFERENCES users (id)
                                ON DELETE CASCADE,
                            CONSTRAINT chk_user_roles_role CHECK (role IN (
                                                                           'ADMIN',
                                                                           'CHANGE_LEAD',
                                                                           'TEAM_LEAD',
                                                                           'SUPPLIER_MANAGER',
                                                                           'CHANGE_MANAGER',
                                                                           'INCIDENT_MANAGER'
                                ))
);

-- ── outbox_events ─────────────────────────────────────────────────────────────
-- Outbox Pattern: events are written here atomically with the business operation.
-- A scheduled job (KafkaOutboxPublisher) polls unpublished rows and sends to Kafka.
-- The event_id is the IDomainEvent.eventId — guarantees idempotency on replay.
CREATE TABLE outbox_events (
                               id              UUID            NOT NULL,
                               event_type      VARCHAR(255)    NOT NULL,
                               aggregate_id    VARCHAR(255)    NOT NULL,
                               payload         TEXT            NOT NULL,
                               occurred_on     TIMESTAMPTZ     NOT NULL,
                               published       BOOLEAN         NOT NULL DEFAULT FALSE,
                               published_at    TIMESTAMPTZ     NULL,

                               CONSTRAINT pk_outbox_events PRIMARY KEY (id)
);

-- Partial index on unpublished rows — the polling job only reads unpublished events.
-- Much faster than a full table scan as the table grows.
CREATE INDEX idx_outbox_events_unpublished
    ON outbox_events (occurred_on ASC)
    WHERE published = FALSE;
```

### FILE: src/main/resources/db.migration/V2__add_deleted_status.sql
```sql
-- V2__add_deleted_status.sql
ALTER TABLE users
DROP CONSTRAINT chk_users_status;

ALTER TABLE users
    ADD CONSTRAINT chk_users_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'DELETED'));
```

### FILE: src/main/resources/application.yml
```yaml
server:
  port: 8082

spring:
  application:
    name: user-service

  cloud:
    config:
      enabled: false
  config:
    import: "optional:configserver:"

  datasource:
    url: ${SPRING_DATASOURCE_URL}
    username: ${SPRING_DATASOURCE_USERNAME}
    password: ${SPRING_DATASOURCE_PASSWORD}
    driver-class-name: org.postgresql.Driver
    hikari:
      maximum-pool-size: 10
      minimum-idle: 2
      connection-timeout: 30000
      idle-timeout: 600000
      max-lifetime: 1800000

  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
    open-in-view: false
    properties:
      hibernate:
        format_sql: true
        dialect: org.hibernate.dialect.PostgreSQLDialect
        jdbc:
          batch_size: 25

  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: false

  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS}
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
      acks: all
      retries: 3
      properties:
        enable.idempotence: true
        max.in.flight.requests.per.connection: 1
    consumer:
      group-id: user-service
      auto-offset-reset: earliest
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer
      properties:
        spring.json.trusted.packages: "org.dxc.*"

  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${KEYCLOAK_ISSUER_URI}

eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_SERVER_URL:http://localhost:8761/eureka}
    fetch-registry: true
    register-with-eureka: true
  instance:
    prefer-ip-address: true
    instance-id: ${spring.application.name}:${spring.application.instance_id:${random.value}}

feign:
  client:
    config:
      default:
        connect-timeout: 3000
        read-timeout: 5000
        logger-level: BASIC

resilience4j:
  circuitbreaker:
    instances:
      org-service:
        sliding-window-size: 10
        failure-rate-threshold: 50
        wait-duration-in-open-state: 10s
        permitted-number-of-calls-in-half-open-state: 3
        automatic-transition-from-open-to-half-open-enabled: true
  retry:
    instances:
      org-service:
        max-attempts: 3
        wait-duration: 500ms
  ratelimiter:
    instances:
      org-service:
        limit-for-period: 100
        limit-refresh-period: 1s
        timeout-duration: 0

management:
  endpoints:
    web:
      exposure:
        include: health, info, prometheus, metrics
  endpoint:
    health:
      show-details: when-authorized
  metrics:
    export:
      prometheus:
        enabled: true
  tracing:
    sampling:
      probability: 1.0

kafka:
  topics:
    user-created: user.created
    user-updated: user.updated
    user-activated: user.activated
    user-deactivated: user.deactivated
    role-assigned: user.role.assigned
    role-revoked: user.role.revoked
    user-deleted: user.deleted

outbox:
  batch-size: 50
  polling-interval-ms: 5000

springdoc:
  api-docs:
    path: /api-docs
  swagger-ui:
    path: /swagger-ui.html
    tags-sorter: alpha
    operations-sorter: alpha
  show-actuator: false

logging:
  level:
    root: INFO
    org.dxc.userservice: INFO
    org.springframework.security: WARN
    org.hibernate.SQL: WARN
```

### FILE: src/test/java/org/dxc/userservice/user/domain/entities/UserTest.java
```java
package org.dxc.userservice.user.domain.entities;

import org.dxc.userservice.shared.domain.events.IDomainEvent;
import org.dxc.userservice.shared.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.events.*;
import org.dxc.userservice.user.domain.valueobjects.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("User Aggregate Root")
class UserTest {

    // ── Shared fixtures ───────────────────────────────────────────────────────

    private static final FirstName FIRST_NAME = FirstName.of("Fatima");
    private static final LastName LAST_NAME = LastName.of("Zahrae");
    private static final Email EMAIL = Email.of("fatima@example.com");
    private static final PhoneNumber PHONE = PhoneNumber.of("+212600000000");
    private static final Birthday BIRTHDAY = Birthday.of(LocalDate.of(1995, 3, 15));
    private static final ExternalAuthId EXT_ID = ExternalAuthId.of(UUID.randomUUID().toString());

    private static User buildActiveUser() {
        return User.createUserBuilder()
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .email(EMAIL)
                .phone(PHONE)
                .birthday(BIRTHDAY)
                .build();
    }

    private static User reconstituteActiveUser() {
        return User.reconstitute(
                UUID.randomUUID(), EXT_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                UserStatus.ACTIVE, Set.of(), Instant.now());
    }

    private static User reconstituteInactiveUser() {
        return User.reconstitute(
                UUID.randomUUID(), EXT_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                UserStatus.INACTIVE, Set.of(), Instant.now());
    }

    // =========================================================================
    // createUserBuilder
    // =========================================================================

    @Nested
    @DisplayName("createUserBuilder().build() — construction")
    class WhenUserIsCreatedViaBuilder {

        private User sut;

        @BeforeEach
        void setUp() {
            sut = buildActiveUser();
        }

        @Test
        @DisplayName("should generate a non-null UUID as the user identifier")
        void should_generate_a_non_null_uuid_as_the_user_identifier() {
            assertThat(sut.getId()).isNotNull();
        }

        @Test
        @DisplayName("should set status to ACTIVE upon creation")
        void should_set_status_to_active_upon_creation() {
            assertThat(sut.getStatus()).isEqualTo(UserStatus.ACTIVE);
        }

        @Test
        @DisplayName("should leave externalAuthId null until explicitly linked")
        void should_leave_external_auth_id_null_until_explicitly_linked() {
            assertThat(sut.getExternalAuthId()).isNull();
        }

        @Test
        @DisplayName("should initialize roles as an empty set")
        void should_initialize_roles_as_an_empty_set() {
            assertThat(sut.getRoles()).isEmpty();
        }

        @Test
        @DisplayName("should stamp a non-null createdAt instant")
        void should_stamp_a_non_null_created_at_instant() {
            assertThat(sut.getCreatedAt()).isNotNull();
        }

        @Test
        @DisplayName("should raise exactly one UserCreatedEvent with correct payload")
        void should_raise_exactly_one_user_created_event_with_correct_payload() {
            List<IDomainEvent> events = sut.pullDomainEvents();

            assertThat(events).hasSize(1);
            UserCreatedEvent event = (UserCreatedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getEmail()).isEqualTo(EMAIL);
            assertThat(event.getFirstName()).isEqualTo(FIRST_NAME);
            assertThat(event.getLastName()).isEqualTo(LAST_NAME);
            assertThat(event.getPhone()).isEqualTo(PHONE);
            assertThat(event.getBirthday()).isEqualTo(BIRTHDAY);
        }
    }

    // =========================================================================
    // reconstitute
    // =========================================================================

    @Nested
    @DisplayName("reconstitute() — restoration from persistence")
    class WhenUserIsReconstituted {

        @Test
        @DisplayName("should restore all fields exactly as provided without raising any domain events")
        void should_restore_all_fields_exactly_as_provided_without_raising_any_domain_events() {
            UUID id = UUID.randomUUID();
            Instant created = Instant.now();

            User sut = User.reconstitute(id, EXT_ID, FIRST_NAME, LAST_NAME,
                    EMAIL, PHONE, BIRTHDAY, UserStatus.INACTIVE, Set.of(UserRole.ADMIN), created);

            assertThat(sut.getId()).isEqualTo(id);
            assertThat(sut.getExternalAuthId()).isEqualTo(EXT_ID);
            assertThat(sut.getStatus()).isEqualTo(UserStatus.INACTIVE);
            assertThat(sut.getRoles()).containsExactly(UserRole.ADMIN);
            assertThat(sut.getCreatedAt()).isEqualTo(created);
            assertThat(sut.pullDomainEvents()).isEmpty();
        }
    }

    // =========================================================================
    // linkExternalAuthId
    // =========================================================================

    @Nested
    @DisplayName("linkExternalAuthId()")
    class WhenLinkExternalAuthId {

        @Test
        @DisplayName("should link the Keycloak ID when externalAuthId is currently null")
        void should_link_keycloak_id_when_external_auth_id_is_currently_null() {
            User sut = buildActiveUser();
            sut.pullDomainEvents(); // clear creation event

            ExternalAuthId newId = ExternalAuthId.of(UUID.randomUUID().toString());
            sut.linkExternalAuthId(newId);

            assertThat(sut.getExternalAuthId()).isEqualTo(newId);
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when externalAuthId is already set")
        void should_throw_when_external_auth_id_is_already_set() {
            User sut = reconstituteActiveUser(); // already has EXT_ID linked
            ExternalAuthId another = ExternalAuthId.of(UUID.randomUUID().toString());

            assertThatThrownBy(() -> sut.linkExternalAuthId(another))
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("Keycloak ID is already linked");
        }
    }

    // =========================================================================
    // activate
    // =========================================================================

    @Nested
    @DisplayName("activate()")
    class WhenActivate {

        @Test
        @DisplayName("should transition status from INACTIVE to ACTIVE and raise UserActivatedEvent")
        void should_transition_to_active_and_raise_user_activated_event_when_user_is_inactive() {
            User sut = reconstituteInactiveUser();

            sut.activate();

            assertThat(sut.getStatus()).isEqualTo(UserStatus.ACTIVE);
            List<IDomainEvent> events = sut.pullDomainEvents();
            assertThat(events).hasSize(1);
            UserActivatedEvent event = (UserActivatedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getExternalAuthId()).isEqualTo(EXT_ID);
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when user is already ACTIVE")
        void should_throw_when_user_is_already_active() {
            User sut = reconstituteActiveUser();

            assertThatThrownBy(sut::activate)
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("activate");
        }
    }

    // =========================================================================
    // deactivate
    // =========================================================================

    @Nested
    @DisplayName("deactivate()")
    class WhenDeactivate {

        @Test
        @DisplayName("should transition status from ACTIVE to INACTIVE and raise UserDeactivatedEvent")
        void should_transition_to_inactive_and_raise_user_deactivated_event_when_user_is_active() {
            User sut = reconstituteActiveUser();

            sut.deactivate();

            assertThat(sut.getStatus()).isEqualTo(UserStatus.INACTIVE);
            List<IDomainEvent> events = sut.pullDomainEvents();
            assertThat(events).hasSize(1);
            UserDeactivatedEvent event = (UserDeactivatedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getExternalAuthId()).isEqualTo(EXT_ID);
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when user is already INACTIVE")
        void should_throw_when_user_is_already_inactive() {
            User sut = reconstituteInactiveUser();

            assertThatThrownBy(sut::deactivate)
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("deactivate");
        }
    }

    // =========================================================================
    // updateProfile
    // =========================================================================

    @Nested
    @DisplayName("updateProfile()")
    class WhenUpdateProfile {

        @Test
        @DisplayName("should update only non-null fields and raise UserUpdatedEvent with the resulting state")
        void should_update_only_non_null_fields_and_raise_user_updated_event() {
            User sut = reconstituteActiveUser();
            FirstName newFirstName = FirstName.of("Nadia");
            PhoneNumber newPhone = PhoneNumber.of("+212700000001");

            sut.updateProfile(newFirstName, null, newPhone, null);

            assertThat(sut.getFirstName()).isEqualTo(newFirstName);
            assertThat(sut.getLastName()).isEqualTo(LAST_NAME);   // unchanged
            assertThat(sut.getPhone()).isEqualTo(newPhone);
            assertThat(sut.getBirthday()).isEqualTo(BIRTHDAY);    // unchanged

            List<IDomainEvent> events = sut.pullDomainEvents();
            assertThat(events).hasSize(1);
            UserUpdatedEvent event = (UserUpdatedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getFirstName()).isEqualTo(newFirstName);
            assertThat(event.getLastName()).isEqualTo(LAST_NAME);
            assertThat(event.getPhone()).isEqualTo(newPhone);
            assertThat(event.getBirthday()).isEqualTo(BIRTHDAY);
        }

        @Test
        @DisplayName("should leave all fields unchanged and still raise UserUpdatedEvent when all arguments are null")
        void should_leave_all_fields_unchanged_and_raise_user_updated_event_when_all_args_are_null() {
            User sut = reconstituteActiveUser();

            sut.updateProfile(null, null, null, null);

            assertThat(sut.getFirstName()).isEqualTo(FIRST_NAME);
            assertThat(sut.getLastName()).isEqualTo(LAST_NAME);
            assertThat(sut.getPhone()).isEqualTo(PHONE);
            assertThat(sut.getBirthday()).isEqualTo(BIRTHDAY);
            assertThat(sut.pullDomainEvents()).hasSize(1)
                    .first().isInstanceOf(UserUpdatedEvent.class);
        }

        @Test
        @DisplayName("should update all fields when all arguments are non-null")
        void should_update_all_fields_when_all_arguments_are_non_null() {
            User sut = reconstituteActiveUser();
            FirstName newFirst = FirstName.of("Khadija");
            LastName newLast = LastName.of("El Alami");
            PhoneNumber newPhone = PhoneNumber.of("+33612345678");
            Birthday newBirthday = Birthday.of(LocalDate.of(1998, 7, 20));

            sut.updateProfile(newFirst, newLast, newPhone, newBirthday);

            assertThat(sut.getFirstName()).isEqualTo(newFirst);
            assertThat(sut.getLastName()).isEqualTo(newLast);
            assertThat(sut.getPhone()).isEqualTo(newPhone);
            assertThat(sut.getBirthday()).isEqualTo(newBirthday);
        }
    }

    // =========================================================================
    // assignRole
    // =========================================================================

    @Nested
    @DisplayName("assignRole()")
    class WhenAssignRole {

        @Test
        @DisplayName("should add the role to the set and raise RoleAssignedEvent when user is ACTIVE and does not hold the role")
        void should_add_role_and_raise_role_assigned_event_when_active_and_role_is_new() {
            User sut = reconstituteActiveUser();

            sut.assignRole(UserRole.ADMIN);

            assertThat(sut.getRoles()).containsExactly(UserRole.ADMIN);
            List<IDomainEvent> events = sut.pullDomainEvents();
            assertThat(events).hasSize(1);
            RoleAssignedEvent event = (RoleAssignedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getRole()).isEqualTo(UserRole.ADMIN);
            assertThat(event.getExternalAuthId()).isEqualTo(EXT_ID);
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when user already holds the role")
        void should_throw_when_user_already_holds_the_role() {
            User sut = User.reconstitute(
                    UUID.randomUUID(), EXT_ID, FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                    UserStatus.ACTIVE, Set.of(UserRole.ADMIN), Instant.now());

            assertThatThrownBy(() -> sut.assignRole(UserRole.ADMIN))
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("already holds role");
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when user is INACTIVE")
        void should_throw_when_user_is_inactive() {
            User sut = reconstituteInactiveUser();

            assertThatThrownBy(() -> sut.assignRole(UserRole.CHANGE_LEAD))
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("assignRole");
        }
    }

    // =========================================================================
    // revokeRole
    // =========================================================================

    @Nested
    @DisplayName("revokeRole()")
    class WhenRevokeRole {

        @Test
        @DisplayName("should remove the role and raise RoleRevokedEvent when user holds the role")
        void should_remove_role_and_raise_role_revoked_event_when_user_holds_the_role() {
            User sut = User.reconstitute(
                    UUID.randomUUID(), EXT_ID, FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                    UserStatus.ACTIVE, Set.of(UserRole.TEAM_LEAD), Instant.now());

            sut.revokeRole(UserRole.TEAM_LEAD);

            assertThat(sut.getRoles()).doesNotContain(UserRole.TEAM_LEAD);
            List<IDomainEvent> events = sut.pullDomainEvents();
            assertThat(events).hasSize(1);
            RoleRevokedEvent event = (RoleRevokedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getRole()).isEqualTo(UserRole.TEAM_LEAD);
            assertThat(event.getExternalAuthId()).isEqualTo(EXT_ID);
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when user does not hold the role")
        void should_throw_when_user_does_not_hold_the_role() {
            User sut = reconstituteActiveUser(); // no roles assigned

            assertThatThrownBy(() -> sut.revokeRole(UserRole.ADMIN))
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("does not hold role");
        }
    }

    // =========================================================================
    // pullDomainEvents
    // =========================================================================

    @Nested
    @DisplayName("pullDomainEvents()")
    class WhenPullDomainEvents {

        @Test
        @DisplayName("should return all accumulated events from multiple operations in order")
        void should_return_all_accumulated_events_from_multiple_operations_in_order() {
            User sut = reconstituteInactiveUser();
            sut.activate();
            sut.assignRole(UserRole.ADMIN);
            sut.updateProfile(FirstName.of("Houda"), null, null, null);

            List<IDomainEvent> events = sut.pullDomainEvents();

            assertThat(events).hasSize(3);
            assertThat(events.get(0)).isInstanceOf(UserActivatedEvent.class);
            assertThat(events.get(1)).isInstanceOf(RoleAssignedEvent.class);
            assertThat(events.get(2)).isInstanceOf(UserUpdatedEvent.class);
        }

        @Test
        @DisplayName("should return an empty list on a second pull — events are cleared after first pull")
        void should_return_empty_list_on_second_pull_after_events_are_cleared() {
            User sut = reconstituteInactiveUser();
            sut.activate();

            sut.pullDomainEvents(); // first pull — clears the store

            assertThat(sut.pullDomainEvents()).isEmpty();
        }

        @Test
        @DisplayName("should return an empty list when no domain operations were performed")
        void should_return_empty_list_when_no_domain_operations_were_performed() {
            User sut = reconstituteActiveUser();

            assertThat(sut.pullDomainEvents()).isEmpty();
        }
    }
}
```

### FILE: src/test/java/org/dxc/userservice/user/domain/valueobjects/BirthdayTest.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Birthday Value Object")
class BirthdayTest {

    @Nested
    @DisplayName("Birthday.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create Birthday when date is in the past and user is older than 18 years")
        void should_create_birthday_when_date_is_in_the_past_and_user_is_older_than_18() {
            LocalDate date = LocalDate.now().minusYears(25);
            Birthday sut = Birthday.of(date);

            assertThat(sut.value()).isEqualTo(date);
        }

        @Test
        @DisplayName("should create Birthday when user turns exactly 18 years old today")
        void should_create_birthday_when_user_turns_exactly_18_years_old_today() {
            LocalDate eighteenthBirthday = LocalDate.now().minusYears(DomainConstraints.MINIMUM_AGE_YEARS);
            Birthday sut = Birthday.of(eighteenthBirthday);

            assertThat(sut.age()).isEqualTo(DomainConstraints.MINIMUM_AGE_YEARS);
        }

        @Test
        @DisplayName("should return correct age in years for a known birthday")
        void should_return_correct_age_in_years_for_a_known_birthday() {
            LocalDate date = LocalDate.now().minusYears(30);
            Birthday sut = Birthday.of(date);

            assertThat(sut.age()).isEqualTo(30);
        }

        @Test
        @DisplayName("should consider two Birthdays equal when they hold the same date")
        void should_consider_two_birthdays_equal_when_they_hold_the_same_date() {
            LocalDate date = LocalDate.of(1990, 6, 15);
            Birthday sut = Birthday.of(date);
            Birthday other = Birthday.of(date);

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }
    }

    @Nested
    @DisplayName("Birthday.of() — null rejection")
    class WhenInputIsNull {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> Birthday.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.BIRTHDAY_NULL_MESSAGE);
        }
    }

    @Nested
    @DisplayName("Birthday.of() — future date rejection")
    class WhenInputIsNotInThePast {

        @Test
        @DisplayName("should throw InvalidValueObjectException when date is today")
        void should_throw_when_date_is_today() {
            assertThatThrownBy(() -> Birthday.of(LocalDate.now()))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.BIRTHDAY_FUTURE_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when date is in the future")
        void should_throw_when_date_is_in_the_future() {
            LocalDate tomorrow = LocalDate.now().plusDays(1);

            assertThatThrownBy(() -> Birthday.of(tomorrow))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.BIRTHDAY_FUTURE_MESSAGE);
        }
    }

    @Nested
    @DisplayName("Birthday.of() — minimum age rejection")
    class WhenUserIsTooYoung {

        @Test
        @DisplayName("should throw InvalidValueObjectException when user is one day short of 18 years old")
        void should_throw_when_user_is_one_day_short_of_18_years_old() {
            // born one day after the 18-years-ago cutoff → age = 17 years 364 days
            LocalDate oneDayShortOf18 = LocalDate.now()
                    .minusYears(DomainConstraints.MINIMUM_AGE_YEARS)
                    .plusDays(1);

            assertThatThrownBy(() -> Birthday.of(oneDayShortOf18))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.BIRTHDAY_MINIMUM_AGE_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when user is clearly under 18")
        void should_throw_when_user_is_clearly_under_18() {
            LocalDate fiveYearsAgo = LocalDate.now().minusYears(5);

            assertThatThrownBy(() -> Birthday.of(fiveYearsAgo))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.BIRTHDAY_MINIMUM_AGE_MESSAGE);
        }
    }
}
```

### FILE: src/test/java/org/dxc/userservice/user/domain/valueobjects/EmailTest.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Email Value Object")
class EmailTest {

    @Nested
    @DisplayName("Email.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create Email and normalize to lowercase when input is valid mixed-case")
        void should_create_email_and_normalize_to_lowercase_when_input_is_valid_mixed_case() {
            Email sut = Email.of("Fatima.Zahrae@Example.COM");

            assertThat(sut.value()).isEqualTo("fatima.zahrae@example.com");
        }

        @Test
        @DisplayName("should strip leading and trailing whitespace when input has surrounding spaces")
        void should_strip_leading_and_trailing_whitespace_when_input_has_surrounding_spaces() {
            Email sut = Email.of("  user@example.com  ");

            assertThat(sut.value()).isEqualTo("user@example.com");
        }

        @Test
        @DisplayName("should consider two Emails equal when they have the same normalized value")
        void should_consider_two_emails_equal_when_they_have_the_same_normalized_value() {
            Email sut = Email.of("ALICE@EXAMPLE.COM");
            Email other = Email.of("alice@example.com");

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }

        @Test
        @DisplayName("should accept email at exactly the max length boundary")
        void should_accept_email_at_exactly_the_max_length_boundary() {
            // local part padded to reach exactly 255 chars
            String local = "a".repeat(243);
            String raw = local + "@example.com"; // 243 + 12 = 255
            Email sut = Email.of(raw);

            assertThat(sut.value()).hasSize(DomainConstraints.EMAIL_MAX_LENGTH);
        }

        @Test
        @DisplayName("should accept email with plus-sign addressing")
        void should_accept_email_with_plus_sign_addressing() {
            Email sut = Email.of("user+tag@example.org");

            assertThat(sut.value()).isEqualTo("user+tag@example.org");
        }
    }

    @Nested
    @DisplayName("Email.of() — null and blank rejection")
    class WhenInputIsNullOrBlank {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> Email.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is empty string")
        void should_throw_when_input_is_empty_string() {
            assertThatThrownBy(() -> Email.of(""))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is whitespace only")
        void should_throw_when_input_is_whitespace_only() {
            assertThatThrownBy(() -> Email.of("   "))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_BLANK_MESSAGE);
        }
    }

    @Nested
    @DisplayName("Email.of() — length rejection")
    class WhenInputExceedsMaxLength {

        @Test
        @DisplayName("should throw InvalidValueObjectException when email exceeds 255 characters")
        void should_throw_when_email_exceeds_255_characters() {
            String local = "a".repeat(244);
            String tooLong = local + "@example.com"; // 244 + 12 = 256 chars

            assertThatThrownBy(() -> Email.of(tooLong))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_MAX_LENGTH_EXCEEDED_MESSAGE);
        }
    }

    @Nested
    @DisplayName("Email.of() — format rejection")
    class WhenInputHasInvalidFormat {

        @Test
        @DisplayName("should throw InvalidValueObjectException when email has no at-sign")
        void should_throw_when_email_has_no_at_sign() {
            assertThatThrownBy(() -> Email.of("notanemail.com"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when email has no domain")
        void should_throw_when_email_has_no_domain() {
            assertThatThrownBy(() -> Email.of("user@"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when email has no TLD")
        void should_throw_when_email_has_no_tld() {
            assertThatThrownBy(() -> Email.of("user@domain"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when local part is missing before at-sign")
        void should_throw_when_local_part_is_missing_before_at_sign() {
            assertThatThrownBy(() -> Email.of("@example.com"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_INVALID_FORMAT_MESSAGE);
        }
    }
}
```

### FILE: src/test/java/org/dxc/userservice/user/domain/valueobjects/ExternalAuthIdTest.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ExternalAuthId Value Object")
class ExternalAuthIdTest {

    private static final String VALID_UUID = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";

    @Nested
    @DisplayName("ExternalAuthId.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create ExternalAuthId when input is a valid UUID string")
        void should_create_external_auth_id_when_input_is_a_valid_uuid_string() {
            ExternalAuthId sut = ExternalAuthId.of(VALID_UUID);

            assertThat(sut.value()).isEqualTo(VALID_UUID);
        }

        @Test
        @DisplayName("should strip surrounding whitespace before validating the UUID")
        void should_strip_surrounding_whitespace_before_validating_the_uuid() {
            ExternalAuthId sut = ExternalAuthId.of("  " + VALID_UUID + "  ");

            assertThat(sut.value()).isEqualTo(VALID_UUID);
        }

        @Test
        @DisplayName("should accept any random UUID produced by UUID.randomUUID()")
        void should_accept_any_random_uuid_produced_by_uuid_random_uuid() {
            String freshUuid = UUID.randomUUID().toString();
            ExternalAuthId sut = ExternalAuthId.of(freshUuid);

            assertThat(sut.value()).isEqualTo(freshUuid);
        }

        @Test
        @DisplayName("should consider two ExternalAuthIds equal when they hold the same UUID string")
        void should_consider_two_external_auth_ids_equal_when_they_hold_the_same_uuid_string() {
            ExternalAuthId sut = ExternalAuthId.of(VALID_UUID);
            ExternalAuthId other = ExternalAuthId.of(VALID_UUID);

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }
    }

    @Nested
    @DisplayName("ExternalAuthId.of() — null and blank rejection")
    class WhenInputIsNullOrBlank {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> ExternalAuthId.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage("External auth ID must not be blank.");
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is empty string")
        void should_throw_when_input_is_empty_string() {
            assertThatThrownBy(() -> ExternalAuthId.of(""))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage("External auth ID must not be blank.");
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is whitespace only")
        void should_throw_when_input_is_whitespace_only() {
            assertThatThrownBy(() -> ExternalAuthId.of("   "))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage("External auth ID must not be blank.");
        }
    }

    @Nested
    @DisplayName("ExternalAuthId.of() — invalid UUID format rejection")
    class WhenInputIsNotAValidUuid {

        @Test
        @DisplayName("should throw InvalidValueObjectException and include the rejected value when input is not a UUID")
        void should_throw_and_include_rejected_value_when_input_is_not_a_uuid() {
            String notAUuid = "not-a-uuid";

            assertThatThrownBy(() -> ExternalAuthId.of(notAUuid))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage("External auth ID must be a valid UUID, got: [" + notAUuid + "].");
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is a UUID with one segment missing")
        void should_throw_when_input_is_a_uuid_with_one_segment_missing() {
            String malformed = "a1b2c3d4-e5f6-7890-abcd"; // missing last segment

            assertThatThrownBy(() -> ExternalAuthId.of(malformed))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage("External auth ID must be a valid UUID, got: [" + malformed + "].");
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is a plain integer string")
        void should_throw_when_input_is_a_plain_integer_string() {
            assertThatThrownBy(() -> ExternalAuthId.of("12345"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessageContaining("External auth ID must be a valid UUID");
        }
    }
}
```

### FILE: src/test/java/org/dxc/userservice/user/domain/valueobjects/FirstNameTest.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("FirstName Value Object")
class FirstNameTest {

    @Nested
    @DisplayName("FirstName.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create FirstName with stripped value when input has surrounding whitespace")
        void should_create_first_name_with_stripped_value_when_input_has_surrounding_whitespace() {
            FirstName sut = FirstName.of("  Fatima  ");

            assertThat(sut.value()).isEqualTo("Fatima");
        }

        @Test
        @DisplayName("should preserve internal whitespace when name has multiple words")
        void should_preserve_internal_whitespace_when_name_has_multiple_words() {
            FirstName sut = FirstName.of("Mary Ann");

            assertThat(sut.value()).isEqualTo("Mary Ann");
        }

        @Test
        @DisplayName("should accept first name at exactly 100 characters")
        void should_accept_first_name_at_exactly_100_characters() {
            String raw = "A".repeat(DomainConstraints.FIRST_NAME_MAX_LENGTH);
            FirstName sut = FirstName.of(raw);

            assertThat(sut.value()).hasSize(DomainConstraints.FIRST_NAME_MAX_LENGTH);
        }

        @Test
        @DisplayName("should consider two FirstNames equal when they hold the same value")
        void should_consider_two_first_names_equal_when_they_hold_the_same_value() {
            FirstName sut = FirstName.of("  Karim  ");
            FirstName other = FirstName.of("Karim");

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }
    }

    @Nested
    @DisplayName("FirstName.of() — null and blank rejection")
    class WhenInputIsNullOrBlank {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> FirstName.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.FIRST_NAME_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is empty string")
        void should_throw_when_input_is_empty_string() {
            assertThatThrownBy(() -> FirstName.of(""))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.FIRST_NAME_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is whitespace only")
        void should_throw_when_input_is_whitespace_only() {
            assertThatThrownBy(() -> FirstName.of("   "))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.FIRST_NAME_BLANK_MESSAGE);
        }
    }

    @Nested
    @DisplayName("FirstName.of() — length rejection")
    class WhenInputExceedsMaxLength {

        @Test
        @DisplayName("should throw InvalidValueObjectException when name exceeds 100 characters")
        void should_throw_when_name_exceeds_100_characters() {
            String tooLong = "A".repeat(DomainConstraints.FIRST_NAME_MAX_LENGTH + 1);

            assertThatThrownBy(() -> FirstName.of(tooLong))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.FIRST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE);
        }
    }
}
```

### FILE: src/test/java/org/dxc/userservice/user/domain/valueobjects/LastNameTest.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("LastName Value Object")
class LastNameTest {

    @Nested
    @DisplayName("LastName.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create LastName with stripped value when input has surrounding whitespace")
        void should_create_last_name_with_stripped_value_when_input_has_surrounding_whitespace() {
            LastName sut = LastName.of("  Zahrae  ");

            assertThat(sut.value()).isEqualTo("Zahrae");
        }

        @Test
        @DisplayName("should preserve internal whitespace when compound last name has multiple words")
        void should_preserve_internal_whitespace_when_compound_last_name_has_multiple_words() {
            LastName sut = LastName.of("Ben Ali");

            assertThat(sut.value()).isEqualTo("Ben Ali");
        }

        @Test
        @DisplayName("should accept last name at exactly 100 characters")
        void should_accept_last_name_at_exactly_100_characters() {
            String raw = "Z".repeat(DomainConstraints.LAST_NAME_MAX_LENGTH);
            LastName sut = LastName.of(raw);

            assertThat(sut.value()).hasSize(DomainConstraints.LAST_NAME_MAX_LENGTH);
        }

        @Test
        @DisplayName("should consider two LastNames equal when they hold the same stripped value")
        void should_consider_two_last_names_equal_when_they_hold_the_same_stripped_value() {
            LastName sut = LastName.of("  El Fassi  ");
            LastName other = LastName.of("El Fassi");

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }
    }

    @Nested
    @DisplayName("LastName.of() — null and blank rejection")
    class WhenInputIsNullOrBlank {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> LastName.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.LAST_NAME_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is empty string")
        void should_throw_when_input_is_empty_string() {
            assertThatThrownBy(() -> LastName.of(""))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.LAST_NAME_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is whitespace only")
        void should_throw_when_input_is_whitespace_only() {
            assertThatThrownBy(() -> LastName.of("   "))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.LAST_NAME_BLANK_MESSAGE);
        }
    }

    @Nested
    @DisplayName("LastName.of() — length rejection")
    class WhenInputExceedsMaxLength {

        @Test
        @DisplayName("should throw InvalidValueObjectException when name exceeds 100 characters")
        void should_throw_when_name_exceeds_100_characters() {
            String tooLong = "Z".repeat(DomainConstraints.LAST_NAME_MAX_LENGTH + 1);

            assertThatThrownBy(() -> LastName.of(tooLong))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.LAST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE);
        }
    }
}
```

### FILE: src/test/java/org/dxc/userservice/user/domain/valueobjects/PhoneNumberTest.java
```java
package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("PhoneNumber Value Object")
class PhoneNumberTest {

    @Nested
    @DisplayName("PhoneNumber.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create PhoneNumber and strip internal spaces when input uses spaced E.164 format")
        void should_create_phone_number_and_strip_internal_spaces_when_input_uses_spaced_e164_format() {
            PhoneNumber sut = PhoneNumber.of("+212 600 123 456");

            assertThat(sut.value()).isEqualTo("+212600123456");
        }

        @Test
        @DisplayName("should accept compact E.164 phone number without modification")
        void should_accept_compact_e164_phone_number_without_modification() {
            PhoneNumber sut = PhoneNumber.of("+212600000000");

            assertThat(sut.value()).isEqualTo("+212600000000");
        }

        @Test
        @DisplayName("should accept E.164 number at the minimum length boundary of 8 characters")
        void should_accept_e164_number_at_the_minimum_length_boundary() {
            // + then 7 digits = 8 chars — minimum valid E.164
            PhoneNumber sut = PhoneNumber.of("+1234567");

            assertThat(sut.value()).isEqualTo("+1234567");
        }

        @Test
        @DisplayName("should consider two PhoneNumbers equal when they normalize to the same value")
        void should_consider_two_phone_numbers_equal_when_they_normalize_to_the_same_value() {
            PhoneNumber sut = PhoneNumber.of("+212 600 000 000");
            PhoneNumber other = PhoneNumber.of("+212600000000");

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }
    }

    @Nested
    @DisplayName("PhoneNumber.of() — null and blank rejection")
    class WhenInputIsNullOrBlank {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> PhoneNumber.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is empty string")
        void should_throw_when_input_is_empty_string() {
            assertThatThrownBy(() -> PhoneNumber.of(""))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is whitespace only")
        void should_throw_when_input_is_whitespace_only() {
            assertThatThrownBy(() -> PhoneNumber.of("   "))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_BLANK_MESSAGE);
        }
    }

    @Nested
    @DisplayName("PhoneNumber.of() — length rejection")
    class WhenInputExceedsMaxLength {

        @Test
        @DisplayName("should throw InvalidValueObjectException when phone number after space-stripping exceeds 20 characters")
        void should_throw_when_phone_number_after_stripping_exceeds_20_characters() {
            // 21 chars after removing spaces: +1 + 19 digits
            String tooLong = "+1234567890123456789 0"; // after strip/space-removal = 22 chars

            assertThatThrownBy(() -> PhoneNumber.of(tooLong))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_MAX_LENGTH_EXCEEDED_MESSAGE);
        }
    }

    @Nested
    @DisplayName("PhoneNumber.of() — format rejection")
    class WhenInputHasInvalidFormat {

        @Test
        @DisplayName("should throw InvalidValueObjectException when phone number does not start with plus sign")
        void should_throw_when_phone_does_not_start_with_plus_sign() {
            assertThatThrownBy(() -> PhoneNumber.of("0600123456"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when phone number starts with plus-zero")
        void should_throw_when_phone_starts_with_plus_zero() {
            assertThatThrownBy(() -> PhoneNumber.of("+0123456789"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when phone number has fewer than 7 digits after the plus sign")
        void should_throw_when_phone_has_fewer_than_7_digits_after_plus() {
            // +1 + 5 digits = 7 chars total — too short (min is 8 chars)
            assertThatThrownBy(() -> PhoneNumber.of("+123456"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when phone number contains letters")
        void should_throw_when_phone_contains_letters() {
            assertThatThrownBy(() -> PhoneNumber.of("+33ABCDEFGH"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_INVALID_FORMAT_MESSAGE);
        }
    }
}
```

### FILE: src/test/java/org/dxc/userservice/UserServiceApplicationTests.java
```java
package org.dxc.userservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;


class UserServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}

```

### FILE: src/test/resources/application.yml
```yaml
spring:
application:
name: user-service-test

# Testcontainers replaces the real datasource URL at runtime
datasource:
url: jdbc:postgresql://localhost:5432/test
username: test
password: test
driver-class-name: org.postgresql.Driver

jpa:
hibernate:
ddl-auto: validate
show-sql: true
open-in-view: false
properties:
hibernate:
dialect: org.hibernate.dialect.PostgreSQLDialect

flyway:
enabled: true
locations: classpath:db/migration

# Disable Kafka auto-configuration in unit tests
kafka:
bootstrap-servers: localhost:9092
consumer:
auto-offset-reset: earliest

# Disable Config Server
cloud:
config:
enabled: false
config:
import: "optional:configserver:"

# Disable Security for tests ? use @WithMockUser or jwt() in each test
security:
oauth2:
resourceserver:
jwt:
issuer-uri: http://localhost:8080/realms/test

# Disable Eureka in tests
eureka:
client:
enabled: false
register-with-eureka: false
fetch-registry: false

# Kafka topics ? still needed for KafkaOutboxPublisher bean to start
kafka:
topics:
user-created: user.created
user-updated: user.updated
user-activated: user.activated
user-deactivated: user.deactivated
role-assigned: user.role.assigned
role-revoked: user.role.revoked
user-deleted: user.deleted

outbox:
batch-size: 50
polling-interval-ms: 5000

# Disable external IdP calls in tests ? mock IIdentityProviderPort
KEYCLOAK_BASE_URL: http://localhost:8080
KEYCLOAK_REALM: test
KEYCLOAK_ADMIN_CLIENT_ID: test-client
KEYCLOAK_ADMIN_CLIENT_SECRET: test-secret

logging:
level:
root: WARN
org.dxc.userservice: DEBUG
org.hibernate.SQL: DEBUG
org.flywaydb: INFO
```

### FILE: .gitignore
```
HELP.md

# Maven
target/
!**/src/main/**/target/
!**/src/test/**/target/

### STS ###
.apt_generated
.classpath
.factorypath
.project
.settings
.springBeans
.sts4-cache

### IntelliJ ###
.idea/
*.iws
*.iml
*.ipr

### NetBeans ###
/nbproject/private/
/nbbuild/
/dist/
/nbdist/
/.nb-gradle/
build/
!**/src/main/**/build/
!**/src/test/**/build/

### VS Code ###
.vscode/

# OS files
.DS_Store
Thumbs.db

# Logs
*.logs i n g u l a r i t y _ c o n t e x t . m d 
 
 
```

### FILE: .gitlab-ci.yml
```yaml
default:
  image: maven:3.9.9-eclipse-temurin-21
  # Reuse Maven local repository between pipeline runs to avoid re-downloading dependencies
  cache:
    key:
      files:
        - pom.xml
    paths:
      - .m2/repository
  before_script:
    - export MAVEN_OPTS="-Dmaven.repo.local=.m2/repository"

stages:
  - build
  - test

# ── Global variables ──────────────────────────────────────────────────────────
variables:
  # Required for Testcontainers to reach the Docker daemon in dind mode
  DOCKER_HOST: "tcp://docker:2376"
  DOCKER_TLS_CERTDIR: "/certs"
  DOCKER_TLS_VERIFY: "1"
  DOCKER_CERT_PATH: "/certs/client"
  TESTCONTAINERS_HOST_OVERRIDE: "docker"
  # Disable Ryuk (Testcontainers cleanup daemon) — unreliable in dind environments
  TESTCONTAINERS_RYUK_DISABLED: "true"

# ── STAGE 1 : BUILD ──────────────────────────────────────────────────────────
# Runs on every push to f_branch and main
build:
  stage: build
  script:
    - mvn clean package -DskipTests --batch-mode --no-transfer-progress
  artifacts:
    paths:
      - target/*.jar
    expire_in: 1 hour

# ── STAGE 2a : UNIT TESTS ────────────────────────────────────────────────────
# No Docker needed — pure Java tests with Mockito.
# Runs on every push (f_branch and main) for fast feedback.
unit-tests:
  stage: test
  script:
    - >
      mvn test
      --batch-mode
      --no-transfer-progress
      -Dtest="**/*Test"
      -DfailIfNoTests=false
  artifacts:
    when: always
    reports:
      junit:
        - target/surefire-reports/TEST-*.xml
    expire_in: 1 week

# ── STAGE 2b : INTEGRATION TESTS (Testcontainers + PostgreSQL) ───────────────
# Docker-in-Docker required: Testcontainers spins up a real PostgreSQL container.
# Runs only on main and on Merge Requests targeting main.
integration-tests:
  stage: test
  services:
    - name: docker:26-dind
      alias: docker
      command: [ "--tls=true" ]
  variables:
    SPRING_PROFILES_ACTIVE: "test"
    # Dummy values — Spring requires these to start, but Testcontainers
    # replaces the actual datasource URL at runtime with its own container.
    SPRING_DATASOURCE_URL: "jdbc:postgresql://ignored/ignored"
    SPRING_DATASOURCE_USERNAME: "ignored"
    SPRING_DATASOURCE_PASSWORD: "ignored"
    KAFKA_BOOTSTRAP_SERVERS: "localhost:9092"
    KEYCLOAK_ISSUER_URI: "http://localhost:8080/realms/test"
    EUREKA_SERVER_URL: "http://localhost:8761/eureka"
  script:
    - >
      mvn verify
      --batch-mode
      --no-transfer-progress
      -Dtest="**/*IT,**/*IntegrationTest"
      -DfailIfNoTests=false
      -Dsurefire.failIfNoSpecifiedTests=false
  artifacts:
    when: always
    reports:
      junit:
        - target/failsafe-reports/TEST-*.xml
    expire_in: 1 week
  rules:
    - if: '$CI_COMMIT_BRANCH == "main"'
    - if: '$CI_PIPELINE_SOURCE == "merge_request_event" && $CI_MERGE_REQUEST_TARGET_BRANCH_NAME == "main"'
```

### FILE: pom.xml
```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
		 xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
		 xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         https://maven.apache.org/xsd/maven-4.0.0.xsd">

	<modelVersion>4.0.0</modelVersion>

	<!-- ================================================================
         Parent — Spring Boot BOM gère la majorité des versions
         ================================================================ -->
	<parent>
		<groupId>org.springframework.boot</groupId>
		<artifactId>spring-boot-starter-parent</artifactId>
		<version>3.5.14</version>
		<relativePath/>
	</parent>

	<!-- ================================================================
         Coordinates
         ================================================================ -->
	<groupId>org.dxc</groupId>
	<artifactId>user-service</artifactId>
	<version>0.0.1-SNAPSHOT</version>
	<name>user-service</name>
	<description>User Identity Service — DDD / CQRS / Hexagonal Architecture</description>

	<!-- ================================================================
         Properties — centralise toutes les versions ici
         ================================================================ -->
	<properties>
		<java.version>21</java.version>
		<kotlin.version>1.9.25</kotlin.version>
		<spring-cloud.version>2025.0.0</spring-cloud.version>

		<!-- Code generation -->
		<mapstruct.version>1.6.3</mapstruct.version>
		<lombok.version>1.18.36</lombok.version>
		<lombok-mapstruct-binding.version>0.2.0</lombok-mapstruct-binding.version>
		<querydsl.version>5.1.0</querydsl.version>

		<!-- Infrastructure -->
		<minio.version>8.5.9</minio.version>
		<shedlock.version>5.13.0</shedlock.version>

		<!--
            Keycloak Admin Client — versionnement INDÉPENDANT du serveur Keycloak.
            Ne pas confondre avec la version du serveur (ex: 26.x).
            Dernière version stable disponible sur Maven Central : 26.0.9
        -->
		<keycloak.version>26.0.9</keycloak.version>
	</properties>

	<!-- ================================================================
         Dependencies
         ================================================================ -->
	<dependencies>

		<!-- ─── Web ───────────────────────────────────────────────── -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-web</artifactId>
		</dependency>

		<!-- ─── Security — JWT bearer token (Keycloak realm) ──────── -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
		</dependency>

		<!-- ─── Validation ────────────────────────────────────────── -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-validation</artifactId>
		</dependency>

		<!-- ─── Persistence ───────────────────────────────────────── -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-data-jpa</artifactId>
		</dependency>
		<dependency>
			<groupId>org.postgresql</groupId>
			<artifactId>postgresql</artifactId>
			<scope>runtime</scope>
		</dependency>
		<!-- QueryDSL — prédicats typés pour les queries filtrées -->
		<dependency>
			<groupId>com.querydsl</groupId>
			<artifactId>querydsl-jpa</artifactId>
			<version>${querydsl.version}</version>
			<classifier>jakarta</classifier>
		</dependency>

		<!-- ─── Migrations DB ─────────────────────────────────────── -->
		<dependency>
			<groupId>org.flywaydb</groupId>
			<artifactId>flyway-core</artifactId>
		</dependency>
		<dependency>
			<groupId>org.flywaydb</groupId>
			<artifactId>flyway-database-postgresql</artifactId>
		</dependency>

		<!-- ─── Messaging (Kafka + Outbox Pattern) ────────────────── -->
		<dependency>
			<groupId>org.springframework.kafka</groupId>
			<artifactId>spring-kafka</artifactId>
		</dependency>

		<!-- ─── Observabilité ─────────────────────────────────────── -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-actuator</artifactId>
		</dependency>
		<dependency>
			<groupId>io.micrometer</groupId>
			<artifactId>micrometer-registry-prometheus</artifactId>
			<scope>runtime</scope>
		</dependency>

		<!-- ─── OpenAPI / Swagger UI ──────────────────────────────── -->
		<dependency>
			<groupId>org.springdoc</groupId>
			<artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
			<version>2.8.16</version>
		</dependency>

		<!-- ─── Spring Cloud ──────────────────────────────────────── -->
		<!-- Circuit breaker + retry + rate limiter (Resilience4j) -->
		<dependency>
			<groupId>org.springframework.cloud</groupId>
			<artifactId>spring-cloud-starter-circuitbreaker-resilience4j</artifactId>
		</dependency>
		<!-- Config Server client -->
		<dependency>
			<groupId>org.springframework.cloud</groupId>
			<artifactId>spring-cloud-starter-config</artifactId>
		</dependency>
		<!-- Service discovery (Eureka) -->
		<dependency>
			<groupId>org.springframework.cloud</groupId>
			<artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
		</dependency>
		<!-- Feign — appel REST déclaratif vers les autres services -->
		<dependency>
			<groupId>org.springframework.cloud</groupId>
			<artifactId>spring-cloud-starter-openfeign</artifactId>
		</dependency>

		<!-- ─── Keycloak Admin Client ─────────────────────────────── -->
		<!--
            Permet de piloter Keycloak depuis le User Service :
            création d'utilisateurs, assignation de rôles, gestion des
            passwords. L'exclusion de resteasy évite les conflits car
            Spring Boot utilise le HTTP client de Jackson/OkHttp.
        -->
		<dependency>
			<groupId>org.keycloak</groupId>
			<artifactId>keycloak-admin-client</artifactId>
			<version>${keycloak.version}</version>
			<exclusions>
				<exclusion>
					<groupId>org.jboss.resteasy</groupId>
					<artifactId>resteasy-client</artifactId>
				</exclusion>
				<exclusion>
					<groupId>org.jboss.resteasy</groupId>
					<artifactId>resteasy-multipart-provider</artifactId>
				</exclusion>
			</exclusions>
		</dependency>
		<!--
            Le keycloak-admin-client utilise Jakarta RESTEasy en interne.
            On fournit le client JAX-RS standard pour éviter les conflits
            avec l'implémentation RESTEasy de JBoss.
        -->
		<!--
            RESTEasy 6.2.x — aligné sur ce que keycloak-admin-client:26.0.9 utilise en interne.
            6.2.x est la branche Jakarta EE 10, compatible Spring Boot 3.x.
        -->
		<dependency>
			<groupId>org.jboss.resteasy</groupId>
			<artifactId>resteasy-core</artifactId>
			<version>6.2.12.Final</version>
		</dependency>
		<dependency>
			<groupId>org.jboss.resteasy</groupId>
			<artifactId>resteasy-client</artifactId>
			<version>6.2.12.Final</version>
		</dependency>
		<dependency>
			<groupId>org.jboss.resteasy</groupId>
			<artifactId>resteasy-jackson2-provider</artifactId>
			<version>6.2.12.Final</version>
		</dependency>

		<!-- ─── Stockage fichiers (MinIO) ─────────────────────────── -->
		<dependency>
			<groupId>io.minio</groupId>
			<artifactId>minio</artifactId>
			<version>${minio.version}</version>
		</dependency>

		<!-- ─── ShedLock — unicité des scheduled jobs en cluster ──── -->
		<dependency>
			<groupId>net.javacrumbs.shedlock</groupId>
			<artifactId>shedlock-spring</artifactId>
			<version>${shedlock.version}</version>
		</dependency>
		<dependency>
			<groupId>net.javacrumbs.shedlock</groupId>
			<artifactId>shedlock-provider-jdbc-template</artifactId>
			<version>${shedlock.version}</version>
		</dependency>

		<!-- ─── Code generation — Lombok + MapStruct ─────────────── -->
		<dependency>
			<groupId>org.projectlombok</groupId>
			<artifactId>lombok</artifactId>
			<optional>true</optional>
		</dependency>
		<dependency>
			<groupId>org.mapstruct</groupId>
			<artifactId>mapstruct</artifactId>
			<version>${mapstruct.version}</version>
		</dependency>

		<!-- ─── Tests ─────────────────────────────────────────────── -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-test</artifactId>
			<scope>test</scope>
		</dependency>
		<dependency>
			<groupId>org.springframework.kafka</groupId>
			<artifactId>spring-kafka-test</artifactId>
			<scope>test</scope>
		</dependency>
		<dependency>
			<groupId>org.springframework.security</groupId>
			<artifactId>spring-security-test</artifactId>
			<scope>test</scope>
		</dependency>
		<!-- Testcontainers — PostgreSQL en intégration -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-testcontainers</artifactId>
			<scope>test</scope>
		</dependency>
		<dependency>
			<groupId>org.testcontainers</groupId>
			<artifactId>postgresql</artifactId>
			<scope>test</scope>
		</dependency>
		<dependency>
			<groupId>org.testcontainers</groupId>
			<artifactId>junit-jupiter</artifactId>
			<scope>test</scope>
		</dependency>

	</dependencies>

	<!-- ================================================================
         Spring Cloud BOM — aligne toutes les versions cloud entre elles
         ================================================================ -->
	<dependencyManagement>
		<dependencies>
			<dependency>
				<groupId>org.springframework.cloud</groupId>
				<artifactId>spring-cloud-dependencies</artifactId>
				<version>${spring-cloud.version}</version>
				<type>pom</type>
				<scope>import</scope>
			</dependency>
		</dependencies>
	</dependencyManagement>

	<!-- ================================================================
         Build plugins
         ================================================================ -->
	<build>
		<plugins>

			<!-- Spring Boot packaging -->
			<plugin>
				<groupId>org.springframework.boot</groupId>
				<artifactId>spring-boot-maven-plugin</artifactId>
				<configuration>
					<!-- Lombok est compile-only, on l'exclut du fat jar -->
					<excludes>
						<exclude>
							<groupId>org.projectlombok</groupId>
							<artifactId>lombok</artifactId>
						</exclude>
					</excludes>
				</configuration>
			</plugin>

			<!--
                Compiler plugin — configuration critique pour Lombok + MapStruct.
                L'ordre des annotationProcessorPaths est IMPORTANT :
                1. lombok doit tourner AVANT mapstruct (sinon MapStruct ne voit
                   pas les getters/setters générés par Lombok)
                2. lombok-mapstruct-binding garantit cet ordre
                3. querydsl-apt génère les classes Q* pour les prédicats typés
            -->
			<plugin>
				<groupId>org.apache.maven.plugins</groupId>
				<artifactId>maven-compiler-plugin</artifactId>
				<configuration>
					<source>${java.version}</source>
					<target>${java.version}</target>
					<annotationProcessorPaths>
						<!-- 1. Lombok en premier -->
						<path>
							<groupId>org.projectlombok</groupId>
							<artifactId>lombok</artifactId>
						</path>
						<!-- 2. Binding qui force l'ordre Lombok → MapStruct -->
						<path>
							<groupId>org.projectlombok</groupId>
							<artifactId>lombok-mapstruct-binding</artifactId>
							<version>${lombok-mapstruct-binding.version}</version>
						</path>
						<!-- 3. MapStruct en second -->
						<path>
							<groupId>org.mapstruct</groupId>
							<artifactId>mapstruct-processor</artifactId>
							<version>${mapstruct.version}</version>
						</path>
						<!-- 4. JPA API pour que QueryDSL comprenne @Entity -->
						<path>
							<groupId>jakarta.persistence</groupId>
							<artifactId>jakarta.persistence-api</artifactId>
							<version>3.1.0</version>
						</path>
						<!-- 5. QueryDSL APT — génère QUser, QUserJpaEntity, etc. -->
						<path>
							<groupId>com.querydsl</groupId>
							<artifactId>querydsl-apt</artifactId>
							<version>${querydsl.version}</version>
							<classifier>jakarta</classifier>
						</path>
					</annotationProcessorPaths>
				</configuration>
			</plugin>

		</plugins>
	</build>

</project>
```
