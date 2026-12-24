package com.supportdesk.common.api;

import org.springframework.data.domain.Page;

import java.util.List;

/** Standard shape for every paginated list in the API. Pages are zero-based. */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
