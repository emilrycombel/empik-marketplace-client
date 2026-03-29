package com.empik.marketplace.offer;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OfferStockUpdate(
        @JsonProperty("shop_sku") String shopSku,
        @JsonProperty("quantity") int quantity
) {
}
