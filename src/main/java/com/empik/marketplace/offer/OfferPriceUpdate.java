package com.empik.marketplace.offer;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record OfferPriceUpdate(
        @JsonProperty("shop_sku") String shopSku,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("discount_price") BigDecimal discountPrice
) {
    public OfferPriceUpdate(String shopSku, BigDecimal price) {
        this(shopSku, price, null);
    }
}
