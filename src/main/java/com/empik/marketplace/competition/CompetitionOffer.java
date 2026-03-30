package com.empik.marketplace.competition;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CompetitionOffer(
        @JsonProperty("offer_id") String offerId,
        @JsonProperty("shop_id") String shopId,
        @JsonProperty("shop_name") String shopName,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("quantity") int quantity,
        @JsonProperty("state_code") String stateCode,
        @JsonProperty("product_sku") String productSku,
        @JsonProperty("ean") String ean,
        @JsonProperty("product_title") String productTitle,
        @JsonProperty("active") boolean active
) {
}
