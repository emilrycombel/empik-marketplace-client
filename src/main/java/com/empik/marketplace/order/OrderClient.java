package com.empik.marketplace.order;

import com.empik.marketplace.internal.Args;
import com.empik.marketplace.pagination.PageResult;
import com.empik.marketplace.pagination.PagedStream;
import com.empik.marketplace.pagination.PagingOptions;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Orders: OR11 (list orders).
 */
public class OrderClient {

    private static final Logger log = LogManager.getLogger(OrderClient.class);

    private final RestClient restClient;
    private final PagingOptions paging;

    public OrderClient(RestClient restClient, PagingOptions paging) {
        this.restClient = Args.notNull(restClient, "restClient");
        this.paging = paging == null ? PagingOptions.DEFAULT : paging;
    }

    /** All orders. Close the stream unless you read it to the end. */
    public Stream<Order> list() {
        return list(new OrderFilter());
    }

    /** Orders matching the filter (OR11). Close the stream unless you read it to the end. */
    public Stream<Order> list(OrderFilter filter) {
        Args.notNull(filter, "filter");
        var params = filter.toQueryParams();
        return PagedStream.create((offset, limit) -> {
            OrdersResponse page = restClient.get()
                    .uri(b -> b.path("/orders")
                            .queryParam("paginate", true)
                            .queryParam("offset", offset)
                            .queryParam("max", limit)
                            .queryParams(params)
                            .build())
                    .retrieve()
                    .body(OrdersResponse.class);
            return page == null ? PageResult.empty()
                    : new PageResult<>(page.orders(), page.totalCount() == null ? -1 : page.totalCount());
        }, paging);
    }

    /** One order by id (OR11 filtered by {@code order_ids}). */
    public Optional<Order> get(String orderId) {
        String id = Args.notBlank(orderId, "orderId");
        log.debug("Fetching order {}", id);
        var params = new OrderFilter().orderIds(List.of(id)).toQueryParams();
        OrdersResponse response = restClient.get()
                .uri(b -> b.path("/orders").queryParam("paginate", false).queryParams(params).build())
                .retrieve()
                .body(OrdersResponse.class);
        if (response == null || response.orders() == null) {
            return Optional.empty();
        }
        return response.orders().stream().filter(o -> id.equals(o.orderId())).findFirst();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OrdersResponse(@JsonProperty("orders") List<Order> orders,
                          @JsonProperty("total_count") Long totalCount) {
    }
}
