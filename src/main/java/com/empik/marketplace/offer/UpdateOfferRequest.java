package com.empik.marketplace.offer;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record UpdateOfferRequest(
        @JsonProperty("offer_id") String offerId,
        @JsonProperty("shop_sku") String shopSku,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("quantity") Integer quantity,
        @JsonProperty("state_code") String stateCode,
        @JsonProperty("description") String description,
        @JsonProperty("active") Boolean active
) {
}
