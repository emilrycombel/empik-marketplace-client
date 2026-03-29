package com.empik.marketplace.offer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Offer(
        @JsonProperty("offer_id") String offerId,
        @JsonProperty("product_sku") String productSku,
        @JsonProperty("product_id") String productId,
        @JsonProperty("shop_id") String shopId,
        @JsonProperty("shop_sku") String shopSku,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("quantity") int quantity,
        @JsonProperty("description") String description,
        @JsonProperty("state_code") String stateCode,
        @JsonProperty("active") boolean active,
        @JsonProperty("ean") String ean,
        @JsonProperty("product_title") String productTitle,
        @JsonProperty("date_created") Instant dateCreated,
        @JsonProperty("last_updated") Instant lastUpdated
) {
}
