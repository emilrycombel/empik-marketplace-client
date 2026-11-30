package com.empik.marketplace.pagination;

import java.util.List;

/**
 * One page of results.
 *
 * @param items      the page's items, never {@code null}
 * @param totalCount total number of matching items, or {@code -1} when the API does not report it
 */
public record PageResult<T>(List<T> items, long totalCount) {

    public PageResult {
        items = items == null ? List.of() : List.copyOf(items);
    }

    public static <T> PageResult<T> empty() {
        return new PageResult<>(List.of(), 0);
    }
}
