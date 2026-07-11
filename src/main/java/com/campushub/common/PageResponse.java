package com.campushub.common;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Stable API pagination response independent of Spring Data's internal JSON shape.
 *
 * @param content page content
 * @param page zero-based page index
 * @param size requested page size
 * @param totalElements total number of matching elements
 * @param totalPages total number of pages
 * @param first whether this is the first page
 * @param last whether this is the last page
 * @param <T> page item type
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    /**
     * Creates a response from a Spring Data page.
     *
     * @param page source page
     * @param <T> item type
     * @return stable page response
     */
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
