package com.empik.marketplace.pagination;

/**
 * Paging settings shared by the domain clients.
 *
 * @param pageSize      items per request, 1 to {@value #MAX_PAGE_SIZE}
 * @param prefetchPages pages loaded ahead of the one being read, at least 1
 */
public record PagingOptions(int pageSize, int prefetchPages) {

    /** Largest {@code max} value Mirakl accepts. */
    public static final int MAX_PAGE_SIZE = 100;

    public static final PagingOptions DEFAULT = new PagingOptions(50, 2);

    public PagingOptions {
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("pageSize must be between 1 and " + MAX_PAGE_SIZE + ", was " + pageSize);
        }
        if (prefetchPages < 1) {
            throw new IllegalArgumentException("prefetchPages must be >= 1, was " + prefetchPages);
        }
    }
}
