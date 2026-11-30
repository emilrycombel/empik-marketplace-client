package com.empik.marketplace.offer;

import com.empik.marketplace.product.ProductReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * One of the shop's offers, as returned by OF21 and OF22.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Offer(
        @JsonProperty("offer_id") Long offerId,
        @JsonProperty("shop_sku") String shopSku,
        @JsonProperty("product_sku") String productSku,
        @JsonProperty("product_title") String productTitle,
        @JsonProperty("product_brand") String productBrand,
        @JsonProperty("product_references") List<ProductReference> productReferences,
        @JsonProperty("category_code") String categoryCode,
        @JsonProperty("category_label") String categoryLabel,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("total_price") BigDecimal totalPrice,
        @JsonProperty("quantity") Integer quantity,
        @JsonProperty("state_code") String stateCode,
        @JsonProperty("active") Boolean active,
        @JsonProperty("currency_iso_code") String currencyIsoCode,
        @JsonProperty("discount") Discount discount,
        @JsonProperty("description") String description,
        @JsonProperty("internal_description") String internalDescription,
        @JsonProperty("leadtime_to_ship") Integer leadtimeToShip,
        @JsonProperty("min_shipping_price") BigDecimal minShippingPrice,
        @JsonProperty("min_quantity_alert") Integer minQuantityAlert,
        @JsonProperty("inactivity_reasons") List<String> inactivityReasons,
        @JsonProperty("available_start_date") OffsetDateTime availableStartDate,
        @JsonProperty("available_end_date") OffsetDateTime availableEndDate
) {

    /** First EAN among the product references, or {@code null}. */
    public String ean() {
        if (productReferences == null) {
            return null;
        }
        return productReferences.stream()
                .filter(r -> "EAN".equalsIgnoreCase(r.referenceType()))
                .map(ProductReference::reference)
                .findFirst()
                .orElse(null);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Discount(
            @JsonProperty("price") BigDecimal price,
            @JsonProperty("origin_price") BigDecimal originPrice,
            @JsonProperty("discount_price") BigDecimal discountPrice,
            @JsonProperty("start_date") OffsetDateTime startDate,
            @JsonProperty("end_date") OffsetDateTime endDate
    ) {
    }
}
