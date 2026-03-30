package com.empik.marketplace.message;

import com.empik.marketplace.pagination.PageResult;
import com.empik.marketplace.pagination.PagedStream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.stream.Stream;

public class MessageClient {

    private static final Logger log = LogManager.getLogger(MessageClient.class);
    private final RestClient restClient;
    private final int defaultPageSize;

    public MessageClient(RestClient restClient, int defaultPageSize) {
        this.restClient = restClient;
        this.defaultPageSize = defaultPageSize;
    }

    public Stream<Message> list(String orderId) {
        log.debug("Listing messages for order: {}", orderId);
        return PagedStream.create(
                (offset, limit) -> fetchPage(orderId, offset, limit),
                defaultPageSize
        );
    }

    public MessageThread create(CreateMessageRequest request) {
        log.debug("Creating message for order: {}", request.orderId());
        return restClient.post()
                .uri("/orders/{orderId}/threads", request.orderId())
                .body(request)
                .retrieve()
                .body(MessageThread.class);
    }

    private PageResult<Message> fetchPage(String orderId, int offset, int limit) {
        var uriBuilder = UriComponentsBuilder.fromPath("/orders/{orderId}/messages")
                .queryParam("offset", offset)
                .queryParam("limit", limit);

        MessagePage page = restClient.get()
                .uri(uriBuilder.buildAndExpand(orderId).toUriString())
                .retrieve()
                .body(MessagePage.class);

        if (page == null) {
            return new PageResult<>(List.of(), 0);
        }
        return new PageResult<>(page.messages(), page.totalCount());
    }
}
