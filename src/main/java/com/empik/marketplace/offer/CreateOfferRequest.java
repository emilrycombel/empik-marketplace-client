package com.empik.marketplace.offer;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record CreateOfferRequest(
        @JsonProperty("product_id") String productId,
        @JsonProperty("shop_sku") String shopSku,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("quantity") int quantity,
        @JsonProperty("state_code") String stateCode,
        @JsonProperty("description") String description,
        @JsonProperty("ean") String ean
) {
}
