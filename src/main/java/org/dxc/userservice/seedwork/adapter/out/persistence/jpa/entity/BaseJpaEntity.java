package org.dxc.userservice.seedwork.adapter.out.persistence.jpa.entity;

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