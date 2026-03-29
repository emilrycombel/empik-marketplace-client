package com.empik.marketplace.order;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Order(
        @JsonProperty("order_id") String orderId,
        @JsonProperty("commercial_id") String commercialId,
        @JsonProperty("status") String status,
        @JsonProperty("created_date") Instant createdDate,
        @JsonProperty("last_updated_date") Instant lastUpdatedDate,
        @JsonProperty("total_price") BigDecimal totalPrice,
        @JsonProperty("total_commission") BigDecimal totalCommission,
        @JsonProperty("shipping_price") BigDecimal shippingPrice,
        @JsonProperty("currency_iso_code") String currencyIsoCode,
        @JsonProperty("customer_id") String customerId,
        @JsonProperty("order_lines") List<OrderLine> orderLines
) {
}
