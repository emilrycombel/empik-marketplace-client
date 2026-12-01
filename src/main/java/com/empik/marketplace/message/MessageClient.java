package com.empik.marketplace.message;

import com.empik.marketplace.internal.Args;
import com.empik.marketplace.internal.Multipart;
import com.empik.marketplace.pagination.CursorPagedStream;
import com.empik.marketplace.pagination.PagingOptions;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Inbox messaging: M11 (list threads), M10 (get a thread), M12 (reply), OR43 (new thread on an order).
 */
public class MessageClient {

    private static final Logger log = LogManager.getLogger(MessageClient.class);

    private final RestClient restClient;
    private final PagingOptions paging;

    public MessageClient(RestClient restClient, PagingOptions paging) {
        this.restClient = Args.notNull(restClient, "restClient");
        this.paging = paging == null ? PagingOptions.DEFAULT : paging;
    }

    /** Inbox threads matching the filter (M11). Close the stream unless you read it to the end. */
    public Stream<MessageThread> listThreads(ThreadFilter filter) {
        Args.notNull(filter, "filter");
        var params = filter.toQueryParams();
        return CursorPagedStream.create(token -> {
            ThreadsResponse page = restClient.get()
                    .uri(b -> {
                        // With a page token Mirakl ignores every other parameter.
                        if (token != null) {
                            return b.path("/inbox/threads").queryParam("page_token", token).build();
                        }
                        return b.path("/inbox/threads")
                                .queryParam("limit", paging.pageSize())
                                .queryParams(params)
                                .build();
                    })
                    .retrieve()
                    .body(ThreadsResponse.class);
            return page == null ? new CursorPagedStream.Page<>(List.of(), null)
                    : new CursorPagedStream.Page<>(page.data(), page.nextPageToken());
        }, paging.prefetchPages());
    }

    /**
     * All messages on an order's threads, thread by thread. M11 may return only a thread's latest
     * messages, so a thread is re-read with M10 when its message count is higher than what M11
     * returned, or when M11 reports no count.
     * Close the stream unless you read it to the end.
     */
    public Stream<Message> list(String orderId) {
        String id = Args.notBlank(orderId, "orderId");
        log.debug("Listing messages for order {}", id);
        return listThreads(new ThreadFilter().orders(List.of(id)).withMessages(true))
                .map(this::complete)
                .flatMap(t -> t.messages() == null ? Stream.empty() : t.messages().stream());
    }

    private MessageThread complete(MessageThread thread) {
        int returned = thread.messages() == null ? 0 : thread.messages().size();
        Integer total = thread.metadata() == null ? null : thread.metadata().totalCount();
        // Without a count we cannot tell whether M11 cut the thread short, so read it in full.
        if (total == null || total > returned) {
            return getThread(thread.id());
        }
        return thread;
    }

    /** One thread with its messages (M10). */
    public MessageThread getThread(String threadId) {
        return restClient.get()
                .uri("/inbox/threads/{threadId}", Args.notBlank(threadId, "threadId"))
                .retrieve()
                .body(MessageThread.class);
    }

    /** Replies on an existing thread (M12). */
    public MessageSent reply(String threadId, String body, List<Recipient> to) {
        String id = Args.notBlank(threadId, "threadId");
        String text = Args.notBlank(body, "body");
        Args.notEmpty(to, "to");
        log.debug("Replying on thread {}", id);
        return restClient.post()
                .uri("/inbox/threads/{threadId}/message", id)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(Multipart.create().json("message_input", Map.of("body", text, "to", to)).build())
                .retrieve()
                .body(MessageSent.class);
    }

    /**
     * Starts a thread on an order (OR43).
     *
     * @param to recipient types, e.g. {@code CUSTOMER} and/or {@code OPERATOR}
     */
    public MessageSent createOrderThread(String orderId, String subject, String body, List<String> to) {
        String id = Args.notBlank(orderId, "orderId");
        Map<String, Object> input = Map.of(
                "topic", Map.of("type", "FREE_TEXT", "value", Args.notBlank(subject, "subject")),
                "body", Args.notBlank(body, "body"),
                "to", List.copyOf(Args.notEmpty(to, "to")));
        log.debug("Creating thread on order {}", id);
        return restClient.post()
                .uri("/orders/{orderId}/threads", id)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(Multipart.create().json("thread_input", input).build())
                .retrieve()
                .body(MessageSent.class);
    }

    /** Ids of a thread and message just created. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MessageSent(@JsonProperty("thread_id") String threadId,
                              @JsonProperty("message_id") String messageId) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ThreadsResponse(@JsonProperty("data") List<MessageThread> data,
                           @JsonProperty("next_page_token") String nextPageToken) {
    }
}
