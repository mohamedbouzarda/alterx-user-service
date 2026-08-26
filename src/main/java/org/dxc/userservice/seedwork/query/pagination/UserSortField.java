package org.dxc.userservice.seedwork.query.pagination;

import org.dxc.userservice.seedwork.application.exceptions.BadRequestException;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Whitelist of fields clients are allowed to sort users by.
 *
 * <p>Mitigates CVE-2024-49203 (QueryDSL HQL injection through {@code orderBy}):
 * the raw {@code sortBy} request parameter must never reach {@code Sort}/QueryDSL
 * directly — it is resolved against this enum first, so only a known-safe JPA
 * property name is ever used to build the sort clause.
 */
public enum UserSortField {
    FIRST_NAME("firstName"),
    LAST_NAME("lastName"),
    EMAIL("email"),
    PHONE("phone"),
    STATUS("status"),
    TEAM_ID("teamId"),
    CREATED_AT("domainCreatedAt");

    private final String property;

    UserSortField(String property) {
        this.property = property;
    }

    /** The actual {@code UserJpaEntity} property name to sort by. */
    public String property() {
        return property;
    }

    /**
     * Resolves a client-supplied sort field name against this whitelist.
     *
     * @throws BadRequestException if the value does not match any allowed field
     */
    public static UserSortField fromParam(String raw) {
        if ("createdAt".equalsIgnoreCase(raw)) {
            return CREATED_AT;
        }
        for (UserSortField field : values()) {
            if (field.property.equalsIgnoreCase(raw)) {
                return field;
            }
        }
        throw new BadRequestException("Invalid sort field '" + raw + "'. Allowed values: " + allowedParams());
    }

    private static String allowedParams() {
        return Arrays.stream(values())
                .map(UserSortField::property)
                .collect(Collectors.joining(", "));
    }
}
