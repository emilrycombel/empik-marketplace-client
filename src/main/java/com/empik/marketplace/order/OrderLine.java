package com.empik.marketplace.order;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * One line of an {@link Order}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderLine(
        @JsonProperty("order_line_id") String orderLineId,
        @JsonProperty("order_line_index") Integer orderLineIndex,
        @JsonProperty("order_line_state") String orderLineState,
        @JsonProperty("offer_id") Long offerId,
        @JsonProperty("offer_sku") String offerSku,
        @JsonProperty("product_sku") String productSku,
        @JsonProperty("product_title") String productTitle,
        @JsonProperty("category_code") String categoryCode,
        @JsonProperty("quantity") Integer quantity,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("price_unit") BigDecimal priceUnit,
        @JsonProperty("total_price") BigDecimal totalPrice,
        @JsonProperty("shipping_price") BigDecimal shippingPrice,
        @JsonProperty("commission_fee") BigDecimal commissionFee,
        @JsonProperty("total_commission") BigDecimal totalCommission,
        @JsonProperty("created_date") OffsetDateTime createdDate,
        @JsonProperty("shipped_date") OffsetDateTime shippedDate
) {
}
