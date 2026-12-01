package com.empik.marketplace.product;

import com.empik.marketplace.internal.Args;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A product identifier such as an EAN, as used in Mirakl's {@code product_references} parameter.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductReference(
        @JsonProperty("reference_type") String referenceType,
        @JsonProperty("reference") String reference
) {

    public ProductReference {
        referenceType = Args.notBlank(referenceType, "referenceType");
        reference = Args.notBlank(reference, "reference");
    }

    public static ProductReference ean(String ean) {
        return new ProductReference("EAN", ean);
    }

    /** Query-parameter form, {@code TYPE|value}. */
    public String toParam() {
        return referenceType + "|" + reference;
    }
}
