package com.empik.marketplace.product;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductPage(
        @JsonProperty("products") List<Product> products,
        @JsonProperty("total_count") long totalCount
) {
}
