package com.kishore.findit.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * One page of results plus the numbers the frontend needs to draw
 * "Page 2 of 7" and the Previous / Next buttons.
 *
 * page is 0-based: the first page is page 0.
 */
public record PagedResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalItems,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious
) {

    public static <T> PagedResponse<T> from(Page<?> page, List<T> items) {
        return new PagedResponse<>(
                items,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext(),
                page.hasPrevious());
    }
}
