package com.empik.marketplace.pagination;

@FunctionalInterface
public interface PageFetcher<T> {

    PageResult<T> fetch(int offset, int limit);
}
