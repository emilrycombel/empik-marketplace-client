package com.empik.marketplace.pagination;

import com.empik.marketplace.pagination.CursorPagedStream.Page;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CursorPagedStreamTest {

    @Test
    void followsTokensUntilTheLastPage() {
        var tokens = new ConcurrentLinkedQueue<String>();
        try (Stream<String> s = CursorPagedStream.create(token -> {
            tokens.add(String.valueOf(token));
            return switch (String.valueOf(token)) {
                case "null" -> new Page<>(List.of("a", "b"), "t1");
                case "t1" -> new Page<>(List.of("c"), "t2");
                default -> new Page<>(List.of("d"), null);
            };
        }, 2)) {
            assertThat(s.toList()).containsExactly("a", "b", "c", "d");
        }
        assertThat(tokens).containsExactly("null", "t1", "t2");
    }

    @Test
    void followsAnEmptyPageThatHasAToken() {
        try (Stream<String> s = CursorPagedStream.create(t -> t == null
                ? new Page<>(List.of(), "t1")
                : new Page<>(List.of("later"), null), 2)) {
            assertThat(s.toList()).containsExactly("later");
        }
    }

    @Test
    void stopsWhenThereIsNoNextToken() {
        try (Stream<String> s = CursorPagedStream.create(t -> new Page<>(List.of(), null), 2)) {
            assertThat(s.toList()).isEmpty();
        }
    }

    @Test
    void repeatedTokenIsReportedInsteadOfLooping() {
        try (Stream<String> s = CursorPagedStream.create(t -> new Page<>(List.of("x"), "same"), 2)) {
            assertThatThrownBy(s::toList).isInstanceOf(IllegalStateException.class).hasMessageContaining("same");
        }
    }

    @Test
    void errorsReachTheConsumer() {
        try (Stream<String> s = CursorPagedStream.create(t -> {
            throw new AssertionError("broken");
        }, 1)) {
            assertThatThrownBy(s::toList).isInstanceOf(AssertionError.class).hasMessage("broken");
        }
    }

    @Test
    void fetchesNothingUntilTraversed() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        Stream<String> s = CursorPagedStream.create(t -> {
            calls.incrementAndGet();
            return new Page<>(List.of("x"), null);
        }, 2);
        TimeUnit.MILLISECONDS.sleep(100);
        assertThat(calls).hasValue(0);
        s.close();
    }

    @Test
    void bufferAtMostPrefetchPagesAhead() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        try (Stream<Integer> s = CursorPagedStream.create(t -> {
            int n = calls.incrementAndGet();
            return new Page<>(List.of(n), "next");
        }, 2)) {
            var it = s.iterator();
            assertThat(it.next()).isEqualTo(1);
            TimeUnit.MILLISECONDS.sleep(300);
            // page 1 taken, two queued, one more fetched and waiting for room
            assertThat(calls.get()).isLessThanOrEqualTo(4);
        }
    }

    @Test
    void rethrowsFetcherErrors() {
        try (Stream<String> s = CursorPagedStream.create(t -> {
            if (t == null) {
                return new Page<>(List.of("a"), "t1");
            }
            throw new IllegalStateException("boom");
        }, 1)) {
            assertThatThrownBy(s::toList).isInstanceOf(IllegalStateException.class).hasMessage("boom");
        }
    }

    @Test
    void closingFromAnotherThreadReleasesWaitingConsumer() throws Exception {
        CountDownLatch blocked = new CountDownLatch(1);
        Stream<String> s = CursorPagedStream.create(t -> {
            blocked.countDown();
            try {
                Thread.sleep(10_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return new Page<>(List.of(), null);
        }, 1);
        CompletableFuture<List<String>> consumer = CompletableFuture.supplyAsync(s::toList);
        assertThat(blocked.await(2, TimeUnit.SECONDS)).isTrue();
        s.close();
        assertThat(consumer.get(2, TimeUnit.SECONDS)).isEmpty();
    }
}
