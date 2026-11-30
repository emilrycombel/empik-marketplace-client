package com.empik.marketplace.competition;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * An offer from any shop on a product, as returned by P11. Your own offers are included too;
 * compare {@link #shopId()} with your shop id to tell them apart.
 *
 * @param productSku   catalogue SKU of the product the offer belongs to
 * @param productTitle title of that product
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CompetitionOffer(
        @JsonProperty("offer_id") Long offerId,
        @JsonProperty("shop_id") Long shopId,
        @JsonProperty("shop_name") String shopName,
        @JsonProperty("shop_grade") BigDecimal shopGrade,
        @JsonProperty("nb_evaluation") Integer evaluationCount,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("total_price") BigDecimal totalPrice,
        @JsonProperty("min_shipping_price") BigDecimal minShippingPrice,
        @JsonProperty("currency_iso_code") String currencyIsoCode,
        @JsonProperty("quantity") Integer quantity,
        @JsonProperty("state_code") String stateCode,
        @JsonProperty("active") Boolean active,
        @JsonProperty("leadtime_to_ship") Integer leadtimeToShip,
        String productSku,
        String productTitle
) {

    CompetitionOffer withProduct(String sku, String title) {
        return new CompetitionOffer(offerId, shopId, shopName, shopGrade, evaluationCount, price, totalPrice,
                minShippingPrice, currencyIsoCode, quantity, stateCode, active, leadtimeToShip, sku, title);
    }
}
