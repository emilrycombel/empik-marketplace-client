package com.empik.marketplace.product;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

public record CreateProductRequest(
        @JsonProperty("sku") String sku,
        @JsonProperty("title") String title,
        @JsonProperty("description") String description,
        @JsonProperty("category_code") String categoryCode,
        @JsonProperty("ean") String ean,
        @JsonProperty("brand") String brand,
        @JsonProperty("images") List<String> images,
        @JsonProperty("attributes") Map<String, String> attributes
) {
}
