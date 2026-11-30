package com.empik.marketplace.pagination;

/**
 * Loads one page of results.
 */
@FunctionalInterface
public interface PageFetcher<T> {

    /**
     * @param offset index of the first item to return
     * @param limit  maximum number of items to return
     */
    PageResult<T> fetch(long offset, int limit);
}
