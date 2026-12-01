package com.empik.marketplace.pagination;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PagedStreamTest {

    private static PageFetcher<Long> numbers(long total, ConcurrentLinkedQueue<Long> offsets) {
        return (offset, limit) -> {
            offsets.add(offset);
            List<Long> items = LongStream.range(offset, Math.min(offset + limit, total)).boxed().toList();
            return new PageResult<>(items, total);
        };
    }

    @Test
    void readsAllPagesInOrder() {
        var offsets = new ConcurrentLinkedQueue<Long>();
        try (Stream<Long> s = PagedStream.create(numbers(7, offsets), new PagingOptions(2, 2))) {
            assertThat(s.toList()).containsExactly(0L, 1L, 2L, 3L, 4L, 5L, 6L);
        }
    }

    @Test
    void stopsAtTotalCountWithoutRequestingBeyondIt() {
        var offsets = new ConcurrentLinkedQueue<Long>();
        try (Stream<Long> s = PagedStream.create(numbers(6, offsets), new PagingOptions(2, 2))) {
            assertThat(s.count()).isEqualTo(6);
        }
        assertThat(offsets).containsExactlyInAnyOrder(0L, 2L, 4L);
    }

    @Test
    void emptyFirstPageGivesEmptyStream() {
        try (Stream<String> s = PagedStream.create((o, l) -> new PageResult<>(List.of(), 0), PagingOptions.DEFAULT)) {
            assertThat(s.toList()).isEmpty();
        }
    }

    @Test
    void stopsAtEmptyPageWhenTotalIsUnknown() {
        var offsets = new ConcurrentLinkedQueue<Long>();
        PageFetcher<Long> fetcher = (offset, limit) -> {
            offsets.add(offset);
            List<Long> items = offset < 4 ? List.of(offset, offset + 1) : List.of();
            return new PageResult<>(items, -1);
        };
        try (Stream<Long> s = PagedStream.create(fetcher, new PagingOptions(2, 1))) {
            assertThat(s.toList()).containsExactly(0L, 1L, 2L, 3L);
        }
    }

    @Test
    void fetchesNothingUntilTraversed() {
        AtomicInteger calls = new AtomicInteger();
        Stream<Long> s = PagedStream.create((o, l) -> {
            calls.incrementAndGet();
            return new PageResult<>(List.of(o), 10);
        }, new PagingOptions(1, 2));
        assertThat(calls).hasValue(0);
        s.close();
        assertThat(calls).hasValue(0);
    }

    @Test
    void keepsConfiguredNumberOfPagesAhead() throws Exception {
        var offsets = new ConcurrentLinkedQueue<Long>();
        try (Stream<Long> s = PagedStream.create(numbers(100, offsets), new PagingOptions(10, 2))) {
            var it = s.iterator();
            it.next(); // reading page 0: pages 1 and 2 are requested ahead
            TimeUnit.MILLISECONDS.sleep(200);
            assertThat(offsets).containsExactlyInAnyOrder(0L, 10L, 20L);
            for (int i = 1; i < 11; i++) {
                it.next(); // now reading page 1: page 3 is requested
            }
            TimeUnit.MILLISECONDS.sleep(200);
            assertThat(offsets).containsExactlyInAnyOrder(0L, 10L, 20L, 30L);
        }
    }

    @Test
    void rethrowsFetcherErrors() {
        Stream<Long> s = PagedStream.create((o, l) -> {
            if (o > 0) {
                throw new IllegalStateException("boom");
            }
            return new PageResult<>(List.of(0L), 5);
        }, new PagingOptions(1, 1));
        List<Long> seen = new ArrayList<>();
        try (s) {
            assertThatThrownBy(() -> s.forEach(seen::add)).isInstanceOf(IllegalStateException.class).hasMessage("boom");
        }
        assertThat(seen).containsExactly(0L);
    }

    @Test
    void closeInterruptsInFlightFetches() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch interrupted = new CountDownLatch(1);
        Stream<Long> s = PagedStream.create((o, l) -> {
            if (o == 0) {
                return new PageResult<>(List.of(0L), 10);
            }
            started.countDown();
            try {
                Thread.sleep(10_000);
            } catch (InterruptedException e) {
                interrupted.countDown();
            }
            return new PageResult<>(List.of(), 10);
        }, new PagingOptions(1, 1));
        var it = s.iterator();
        assertThat(it.next()).isZero();
        assertThat(started.await(2, TimeUnit.SECONDS)).isTrue();
        s.close();
        assertThat(interrupted.await(2, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    void closingFromAnotherThreadReleasesConsumerWaitingOnAPage() throws Exception {
        CountDownLatch waiting = new CountDownLatch(1);
        Stream<Long> s = PagedStream.create((o, l) -> {
            if (o == 0) {
                waiting.countDown();
            }
            try {
                Thread.sleep(10_000);
            } catch (InterruptedException e) {
                throw new IllegalStateException("interrupted");
            }
            return new PageResult<>(List.of(o), 10);
        }, new PagingOptions(1, 1));
        var consumer = java.util.concurrent.CompletableFuture.supplyAsync(s::toList);
        assertThat(waiting.await(2, TimeUnit.SECONDS)).isTrue();
        TimeUnit.MILLISECONDS.sleep(100);
        s.close();
        assertThat(consumer.get(2, TimeUnit.SECONDS)).isEmpty();
    }

    @Test
    void rejectsInvalidPagingOptions() {
        assertThatThrownBy(() -> new PagingOptions(0, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PagingOptions(101, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PagingOptions(10, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
