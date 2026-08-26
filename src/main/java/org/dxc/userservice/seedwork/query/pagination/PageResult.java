package org.dxc.userservice.seedwork.query.pagination;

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