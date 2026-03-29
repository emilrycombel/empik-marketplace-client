package com.empik.marketplace.order;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderLine(
        @JsonProperty("order_line_id") String orderLineId,
        @JsonProperty("offer_id") String offerId,
        @JsonProperty("offer_sku") String offerSku,
        @JsonProperty("product_title") String productTitle,
        @JsonProperty("quantity") int quantity,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("shipping_price") BigDecimal shippingPrice,
        @JsonProperty("commission_amount") BigDecimal commissionAmount,
        @JsonProperty("status") String status
) {
}
