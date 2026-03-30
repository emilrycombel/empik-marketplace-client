package com.empik.marketplace.product;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Product(
        @JsonProperty("sku") String sku,
        @JsonProperty("product_id") String productId,
        @JsonProperty("title") String title,
        @JsonProperty("description") String description,
        @JsonProperty("category_code") String categoryCode,
        @JsonProperty("ean") String ean,
        @JsonProperty("brand") String brand,
        @JsonProperty("active") boolean active,
        @JsonProperty("images") List<String> images
) {
}
