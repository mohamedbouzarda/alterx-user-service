package org.dxc.userservice.seedwork.query.pagination;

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