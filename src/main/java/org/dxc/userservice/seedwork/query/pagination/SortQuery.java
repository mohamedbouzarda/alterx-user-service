package org.dxc.userservice.seedwork.query.pagination;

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