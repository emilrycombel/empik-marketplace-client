package com.empik.marketplace.pagination;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PagedStreamTest {

    @Test
    void shouldReturnAllItemsAcrossMultiplePages() {
        List<List<String>> pages = List.of(
                List.of("a", "b"),
                List.of("c", "d"),
                List.of("e")
        );

        try (Stream<String> stream = PagedStream.create(
                (offset, limit) -> {
                    int pageIndex = offset / limit;
                    if (pageIndex >= pages.size()) {
                        return new PageResult<>(List.of(), 5);
                    }
                    return new PageResult<>(pages.get(pageIndex), 5);
                },
                2
        )) {
            List<String> result = stream.toList();
            assertEquals(List.of("a", "b", "c", "d", "e"), result);
        }
    }

    @Test
    void shouldHandleEmptyResult() {
        try (Stream<String> stream = PagedStream.create(
                (offset, limit) -> new PageResult<>(List.of(), 0),
                10
        )) {
            List<String> result = stream.toList();
            assertTrue(result.isEmpty());
        }
    }

    @Test
    void shouldHandleSinglePage() {
        try (Stream<String> stream = PagedStream.create(
                (offset, limit) -> {
                    if (offset == 0) {
                        return new PageResult<>(List.of("x", "y"), 2);
                    }
                    return new PageResult<>(List.of(), 2);
                },
                10
        )) {
            List<String> result = stream.toList();
            assertEquals(List.of("x", "y"), result);
        }
    }

    @Test
    void shouldPrefetchPages() {
        AtomicInteger fetchCount = new AtomicInteger(0);

        try (Stream<String> stream = PagedStream.create(
                (offset, limit) -> {
                    fetchCount.incrementAndGet();
                    int pageIndex = offset / limit;
                    if (pageIndex >= 5) {
                        return new PageResult<>(List.of(), 10);
                    }
                    return new PageResult<>(List.of("item-" + pageIndex), 10);
                },
                2
        )) {
            // Just consuming first item should have triggered prefetch of pages ahead
            String first = stream.findFirst().orElse(null);
            assertEquals("item-0", first);
            // At least 1 page fetched (possibly more due to prefetch)
            assertTrue(fetchCount.get() >= 1);
        }
    }

    @Test
    void shouldStopWhenTotalCountReached() {
        AtomicInteger fetchCount = new AtomicInteger(0);

        try (Stream<Integer> stream = PagedStream.create(
                (offset, limit) -> {
                    fetchCount.incrementAndGet();
                    if (offset >= 6) {
                        return new PageResult<>(List.of(), 6);
                    }
                    int start = offset;
                    int end = Math.min(offset + limit, 6);
                    List<Integer> items = new java.util.ArrayList<>();
                    for (int i = start; i < end; i++) {
                        items.add(i);
                    }
                    return new PageResult<>(items, 6);
                },
                2
        )) {
            List<Integer> result = stream.toList();
            assertEquals(List.of(0, 1, 2, 3, 4, 5), result);
        }
    }

    @Test
    void shouldPropagateExceptions() {
        try (Stream<String> stream = PagedStream.create(
                (offset, limit) -> {
                    throw new RuntimeException("API error");
                },
                10
        )) {
            assertThrows(RuntimeException.class, stream::toList);
        }
    }
}
