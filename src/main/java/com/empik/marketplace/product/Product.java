package com.empik.marketplace.product;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * A catalogue product, as returned by P31.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Product(
        @JsonProperty("product_sku") String productSku,
        @JsonProperty("product_title") String productTitle,
        @JsonProperty("product_brand") String productBrand,
        @JsonProperty("product_description") String productDescription,
        @JsonProperty("product_references") List<ProductReference> productReferences,
        @JsonProperty("category_code") String categoryCode,
        @JsonProperty("category_label") String categoryLabel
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
}
