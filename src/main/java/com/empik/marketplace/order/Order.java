package com.empik.marketplace.order;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * An order, as returned by OR11.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Order(
        @JsonProperty("order_id") String orderId,
        @JsonProperty("commercial_id") String commercialId,
        @JsonProperty("order_state") String orderState,
        @JsonProperty("order_state_reason_code") String orderStateReasonCode,
        @JsonProperty("created_date") OffsetDateTime createdDate,
        @JsonProperty("last_updated_date") OffsetDateTime lastUpdatedDate,
        @JsonProperty("acceptance_decision_date") OffsetDateTime acceptanceDecisionDate,
        @JsonProperty("shipping_deadline") OffsetDateTime shippingDeadline,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("total_price") BigDecimal totalPrice,
        @JsonProperty("shipping_price") BigDecimal shippingPrice,
        @JsonProperty("total_commission") BigDecimal totalCommission,
        @JsonProperty("currency_iso_code") String currencyIsoCode,
        @JsonProperty("shipping_type_code") String shippingTypeCode,
        @JsonProperty("shipping_carrier_code") String shippingCarrierCode,
        @JsonProperty("shipping_tracking") String shippingTracking,
        @JsonProperty("payment_type") String paymentType,
        @JsonProperty("has_customer_message") Boolean hasCustomerMessage,
        @JsonProperty("has_incident") Boolean hasIncident,
        @JsonProperty("can_cancel") Boolean canCancel,
        @JsonProperty("customer") Customer customer,
        @JsonProperty("order_lines") List<OrderLine> orderLines
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Customer(
            @JsonProperty("customer_id") String customerId,
            @JsonProperty("firstname") String firstname,
            @JsonProperty("lastname") String lastname,
            @JsonProperty("locale") String locale,
            @JsonProperty("billing_address") Address billingAddress,
            @JsonProperty("shipping_address") Address shippingAddress
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Address(
            @JsonProperty("firstname") String firstname,
            @JsonProperty("lastname") String lastname,
            @JsonProperty("company") String company,
            @JsonProperty("street_1") String street1,
            @JsonProperty("street_2") String street2,
            @JsonProperty("zip_code") String zipCode,
            @JsonProperty("city") String city,
            @JsonProperty("country") String country,
            @JsonProperty("country_iso_code") String countryIsoCode,
            @JsonProperty("phone") String phone
    ) {
    }
}
