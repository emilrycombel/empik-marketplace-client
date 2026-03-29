package com.empik.marketplace.order;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderPage(
        @JsonProperty("orders") List<Order> orders,
        @JsonProperty("total_count") long totalCount
) {
}
