package com.empik.marketplace.offer;

import com.empik.marketplace.internal.Args;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * One offer in an OF24 request.
 *
 * <p><strong>OF24 replaces the whole offer:</strong> fields left {@code null} are reset to their
 * defaults. To change only stock or price, use {@link OfferClient#updateStock} or
 * {@link OfferClient#updatePrice}, which send a partial update.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OfferUpsert(
        @JsonProperty("shop_sku") String shopSku,
        @JsonProperty("product_id") String productId,
        @JsonProperty("product_id_type") String productIdType,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("quantity") Integer quantity,
        @JsonProperty("state_code") String stateCode,
        @JsonProperty("description") String description,
        @JsonProperty("internal_description") String internalDescription,
        @JsonProperty("leadtime_to_ship") Integer leadtimeToShip,
        @JsonProperty("min_quantity_alert") Integer minQuantityAlert,
        @JsonProperty("logistic_class") String logisticClass,
        @JsonProperty("discount") Discount discount,
        @JsonProperty("available_started") OffsetDateTime availableStarted,
        @JsonProperty("available_ended") OffsetDateTime availableEnded,
        @JsonProperty("offer_additional_fields") List<AdditionalField> additionalFields,
        @JsonProperty("update_delete") String updateDelete
) {

    /** Condition code Mirakl uses for new items. */
    public static final String STATE_NEW = "11";

    public OfferUpsert {
        shopSku = Args.notBlank(shopSku, "shopSku");
        if (!"delete".equals(updateDelete)) {
            productId = Args.notBlank(productId, "productId");
            productIdType = Args.notBlank(productIdType, "productIdType");
            Args.notNegative(price, "price");
            Args.notNegative(Args.notNull(quantity, "quantity"), "quantity");
            stateCode = Args.notBlank(stateCode, "stateCode");
        }
        if (leadtimeToShip != null) {
            Args.notNegative(leadtimeToShip, "leadtimeToShip");
        }
        additionalFields = additionalFields == null ? null : List.copyOf(additionalFields);
    }

    /** Starts an offer for a product identified by EAN, in new condition. */
    public static Builder forEan(String shopSku, String ean, BigDecimal price, int quantity) {
        return new Builder(shopSku, ean, "EAN", price, quantity);
    }

    /** Starts an offer for a product identified by the given reference type (e.g. {@code SHOP_SKU}). */
    public static Builder forProduct(String shopSku, String productId, String productIdType,
                                     BigDecimal price, int quantity) {
        return new Builder(shopSku, productId, productIdType, price, quantity);
    }

    /** An OF24 entry that deletes the offer. */
    public static OfferUpsert delete(String shopSku) {
        return new OfferUpsert(shopSku, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, "delete");
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Discount(
            @JsonProperty("price") BigDecimal price,
            @JsonProperty("start_date") OffsetDateTime startDate,
            @JsonProperty("end_date") OffsetDateTime endDate
    ) {
        public Discount {
            Args.notNegative(price, "discount.price");
        }
    }

    public record AdditionalField(@JsonProperty("code") String code, @JsonProperty("value") String value) {
        public AdditionalField {
            code = Args.notBlank(code, "code");
        }
    }

    public static final class Builder {
        private final String shopSku;
        private final String productId;
        private final String productIdType;
        private final BigDecimal price;
        private final int quantity;
        private String stateCode = STATE_NEW;
        private String description;
        private String internalDescription;
        private Integer leadtimeToShip;
        private Integer minQuantityAlert;
        private String logisticClass;
        private Discount discount;
        private OffsetDateTime availableStarted;
        private OffsetDateTime availableEnded;
        private List<AdditionalField> additionalFields;

        private Builder(String shopSku, String productId, String productIdType, BigDecimal price, int quantity) {
            this.shopSku = shopSku;
            this.productId = productId;
            this.productIdType = productIdType;
            this.price = price;
            this.quantity = quantity;
        }

        public Builder stateCode(String stateCode) { this.stateCode = stateCode; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder internalDescription(String value) { this.internalDescription = value; return this; }
        public Builder leadtimeToShip(int days) { this.leadtimeToShip = Args.notNegative(days, "leadtimeToShip"); return this; }
        public Builder minQuantityAlert(int value) { this.minQuantityAlert = value; return this; }
        public Builder logisticClass(String value) { this.logisticClass = value; return this; }
        public Builder discount(Discount discount) { this.discount = discount; return this; }
        public Builder availableStarted(OffsetDateTime value) { this.availableStarted = value; return this; }
        public Builder availableEnded(OffsetDateTime value) { this.availableEnded = value; return this; }
        public Builder additionalFields(List<AdditionalField> fields) { this.additionalFields = fields; return this; }

        public OfferUpsert build() {
            return new OfferUpsert(shopSku, productId, productIdType, price, quantity, stateCode, description,
                    internalDescription, leadtimeToShip, minQuantityAlert, logisticClass, discount,
                    availableStarted, availableEnded, additionalFields, "update");
        }
    }
}
