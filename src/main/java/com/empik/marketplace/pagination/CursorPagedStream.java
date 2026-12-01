package com.empik.marketplace.pagination;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Token-based ("seek") pagination exposed as a lazy {@link Stream}, used by Mirakl's inbox APIs.
 *
 * <p>Each page needs the previous page's token, so pages are loaded one after another by a single
 * virtual thread that stays up to {@code prefetchPages} pages ahead of the consumer. Loading starts
 * on the first traversal. The stream ends when a page has no next token; a page without items but
 * with a token is skipped. A token repeated by the server is reported as an error instead of
 * looping. Close the stream (or read it to the end) to stop the loader.
 */
public final class CursorPagedStream<T> {

    private static final Logger log = LogManager.getLogger(CursorPagedStream.class);
    private static final long CLOSE_CHECK_MS = 100;

    /** One page and the token of the next, or {@code null} on the last page. */
    public record Page<T>(List<T> items, String nextPageToken) {
        public Page {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }

    private sealed interface Signal<T> {
        record Items<T>(List<T> items) implements Signal<T> {
        }

        record Failure<T>(Throwable error) implements Signal<T> {
        }

        record End<T>() implements Signal<T> {
        }
    }

    private final Function<String, Page<T>> fetcher;
    private final BlockingQueue<Signal<T>> queue;
    private volatile boolean closed;
    private Thread producer;

    private CursorPagedStream(Function<String, Page<T>> fetcher, int prefetchPages) {
        this.fetcher = fetcher;
        this.queue = new ArrayBlockingQueue<>(Math.max(1, prefetchPages));
    }

    /**
     * @param fetcher       loads a page; receives {@code null} for the first page, then the previous page's token
     * @param prefetchPages pages loaded ahead of the consumer
     */
    public static <T> Stream<T> create(Function<String, Page<T>> fetcher, int prefetchPages) {
        if (fetcher == null) {
            throw new IllegalArgumentException("fetcher must not be null");
        }
        CursorPagedStream<T> paged = new CursorPagedStream<>(fetcher, prefetchPages);
        Spliterator<T> spliterator = Spliterators.spliteratorUnknownSize(
                paged.new QueueIterator(), Spliterator.ORDERED | Spliterator.NONNULL);
        return StreamSupport.stream(spliterator, false).onClose(paged::close);
    }

    private synchronized void start() {
        if (producer == null && !closed) {
            producer = Thread.ofVirtual().name("mirakl-paginator").start(this::produce);
        }
    }

    private void produce() {
        String token = null;
        Set<String> seen = new HashSet<>();
        try {
            while (!closed) {
                Page<T> page = fetcher.apply(token);
                if (page == null) {
                    queue.put(new Signal.End<>());
                    return;
                }
                if (!page.items().isEmpty()) {
                    queue.put(new Signal.Items<>(page.items()));
                }
                // The token decides whether more pages exist; an empty page with a token is followed.
                String next = page.nextPageToken();
                if (next == null || next.isBlank()) {
                    queue.put(new Signal.End<>());
                    return;
                }
                if (!seen.add(next)) {
                    throw new IllegalStateException("Mirakl returned an already used page token: " + next);
                }
                token = next;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable e) {
            log.debug("Page fetch failed", e);
            try {
                queue.put(new Signal.Failure<>(e));
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private synchronized void close() {
        closed = true;
        if (producer != null) {
            producer.interrupt();
        }
        queue.clear();
    }

    private final class QueueIterator implements Iterator<T> {

        private Iterator<T> current = List.<T>of().iterator();
        private boolean finished;

        @Override
        public boolean hasNext() {
            while (!current.hasNext()) {
                if (finished || closed) {
                    return false;
                }
                start();
                Signal<T> signal;
                try {
                    signal = queue.poll(CLOSE_CHECK_MS, TimeUnit.MILLISECONDS);
                } catch (InterruptedException e) {
                    finished = true;
                    close();
                    Thread.currentThread().interrupt();
                    return false;
                }
                switch (signal) {
                    case null -> {
                        // nothing yet; loop to re-check for close
                    }
                    case Signal.Items<T> items -> current = items.items().iterator();
                    case Signal.Failure<T> failure -> {
                        finished = true;
                        Throwable error = failure.error();
                        if (error instanceof RuntimeException re) throw re;
                        if (error instanceof Error err) throw err;
                        throw new IllegalStateException("Page fetch failed", error);
                    }
                    case Signal.End<T> end -> finished = true;
                }
            }
            return true;
        }

        @Override
        public T next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            return current.next();
        }
    }
}
