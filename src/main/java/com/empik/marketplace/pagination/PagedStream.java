package com.empik.marketplace.pagination;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Offset-based pagination exposed as a lazy {@link Stream}.
 *
 * <p>Nothing is requested until the stream is traversed. Pages load in parallel on virtual
 * threads, and every time a page is taken one more is requested, so while a page is being read
 * {@code prefetchPages} further pages are loading or loaded. Pages requested before the
 * {@code total_count} was known are dropped if they turn out to lie past the end.
 *
 * <p>The stream ends at the first empty page, or once the offset reaches the {@code total_count}
 * reported by the API. Errors from the API are rethrown to the consumer instead of ending the
 * stream silently.
 */
public final class PagedStream<T> {

    private static final Logger log = LogManager.getLogger(PagedStream.class);

    private final PageFetcher<T> fetcher;
    private final int pageSize;
    private final int prefetchPages;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final Deque<Pending<T>> pending = new ArrayDeque<>();
    private volatile boolean closed;
    /** The page the consumer is waiting for; guarded by {@code pending}. */
    private CompletableFuture<PageResult<T>> active;

    private PagedStream(PageFetcher<T> fetcher, int pageSize, int prefetchPages) {
        this.fetcher = fetcher;
        this.pageSize = pageSize;
        this.prefetchPages = Math.max(1, prefetchPages);
    }

    /**
     * Creates a lazy stream over all pages.
     *
     * <p>The returned stream <strong>must be closed</strong> (for example with try-with-resources)
     * unless it is read to the end: closing cancels in-flight page requests and stops the
     * prefetch threads.
     *
     * <pre>{@code
     * try (Stream<Offer> offers = client.offers().list(new OfferFilter())) {
     *     offers.filter(Offer::active).forEach(System.out::println);
     * }
     * }</pre>
     *
     * @param fetcher loads a single page given an offset and limit
     * @param options page size and number of pages to load ahead
     */
    public static <T> Stream<T> create(PageFetcher<T> fetcher, PagingOptions options) {
        if (fetcher == null) {
            throw new IllegalArgumentException("fetcher must not be null");
        }
        PagingOptions opts = options == null ? PagingOptions.DEFAULT : options;
        PagedStream<T> paged = new PagedStream<>(fetcher, opts.pageSize(), opts.prefetchPages());
        Spliterator<T> spliterator = Spliterators.spliteratorUnknownSize(
                paged.new PrefetchingIterator(), Spliterator.ORDERED | Spliterator.NONNULL);
        return StreamSupport.stream(spliterator, false).onClose(paged::close);
    }

    private record Pending<T>(long offset, CompletableFuture<PageResult<T>> future) {
    }

    private void close() {
        closed = true;
        synchronized (pending) {
            pending.forEach(p -> p.future().cancel(true));
            pending.clear();
            if (active != null) {
                active.cancel(true);
                active = null;
            }
            executor.shutdownNow();
        }
    }

    private final class PrefetchingIterator implements Iterator<T> {

        private Iterator<T> current = List.<T>of().iterator();
        private long nextOffset;
        private long totalCount = -1;
        private boolean started;
        private boolean finished;

        @Override
        public boolean hasNext() {
            while (!current.hasNext()) {
                if (finished || closed) {
                    return false;
                }
                if (!started) {
                    started = true;
                    // The current page plus all but one of the pages ahead; taking a page requests one more.
                    request(prefetchPages);
                }
                if (!loadNextPage()) {
                    finished = true;
                    shutdown();
                    return false;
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

        private boolean loadNextPage() {
            Pending<T> next;
            synchronized (pending) {
                if (closed) {
                    return false;
                }
                next = pending.pollFirst();
                if (next == null) {
                    return false;
                }
                if (totalCount >= 0 && next.offset() >= totalCount) {
                    // Requested before the total was known and lies past the end.
                    next.future().cancel(true);
                    return false;
                }
                active = next.future();
            }
            PageResult<T> page;
            try {
                page = next.future().join();
            } catch (CancellationException e) {
                return false;
            } catch (CompletionException e) {
                finished = true;
                if (closed) {
                    // Closing interrupted the fetch; end quietly rather than report it.
                    return false;
                }
                shutdown();
                if (e.getCause() instanceof RuntimeException re) {
                    throw re;
                }
                throw new IllegalStateException("Failed to fetch page", e.getCause());
            }
            synchronized (pending) {
                active = null;
            }
            if (page.totalCount() >= 0) {
                totalCount = page.totalCount();
            }
            if (page.items().isEmpty()) {
                return false;
            }
            current = page.items().iterator();
            // Keep the same number of pages ahead of the one now being read.
            request(1);
            return true;
        }

        private void request(int pages) {
            for (int i = 0; i < pages; i++) {
                if (totalCount >= 0 && nextOffset >= totalCount) {
                    return;
                }
                // Check, submit and register under the lock close() and shutdown() hold while they
                // stop the executor, so a closed executor never receives a page request.
                synchronized (pending) {
                    if (closed || executor.isShutdown()) {
                        return;
                    }
                    long offset = nextOffset;
                    nextOffset += pageSize;
                    CompletableFuture<PageResult<T>> future = CompletableFuture.supplyAsync(() -> {
                        log.debug("Fetching page offset={} limit={}", offset, pageSize);
                        return fetcher.fetch(offset, pageSize);
                    }, executor);
                    pending.addLast(new Pending<>(offset, future));
                }
            }
        }

        private void shutdown() {
            synchronized (pending) {
                pending.forEach(p -> p.future().cancel(true));
                pending.clear();
                executor.shutdown();
            }
        }
    }
}
