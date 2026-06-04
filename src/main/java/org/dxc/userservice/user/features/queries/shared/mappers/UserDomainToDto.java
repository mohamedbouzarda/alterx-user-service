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