package org.dxc.userservice.seedwork.query.pagination;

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