package com.empik.marketplace.order;

import com.empik.marketplace.pagination.PageResult;
import com.empik.marketplace.pagination.PagedStream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.stream.Stream;

public class OrderClient {

    private static final Logger log = LogManager.getLogger(OrderClient.class);
    private final RestClient restClient;
    private final int defaultPageSize;

    public OrderClient(RestClient restClient, int defaultPageSize) {
        this.restClient = restClient;
        this.defaultPageSize = defaultPageSize;
    }

    public Stream<Order> list() {
        return list(new OrderFilter());
    }

    public Stream<Order> list(OrderFilter filter) {
        log.debug("Listing orders with filter");
        return PagedStream.create(
                (offset, limit) -> fetchPage(filter, offset, limit),
                defaultPageSize
        );
    }

    public Order get(String orderId) {
        log.debug("Fetching order: {}", orderId);
        return restClient.get()
                .uri("/orders/{orderId}", orderId)
                .retrieve()
                .body(Order.class);
    }

    private PageResult<Order> fetchPage(OrderFilter filter, int offset, int limit) {
        var uriBuilder = UriComponentsBuilder.fromPath("/orders")
                .queryParam("offset", offset)
                .queryParam("limit", limit)
                .queryParams(filter.toQueryParams());

        OrderPage page = restClient.get()
                .uri(uriBuilder.build().toUriString())
                .retrieve()
                .body(OrderPage.class);

        if (page == null) {
            return new PageResult<>(List.of(), 0);
        }
        return new PageResult<>(page.orders(), page.totalCount());
    }
}
