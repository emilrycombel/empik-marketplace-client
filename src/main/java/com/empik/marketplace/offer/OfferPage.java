package com.empik.marketplace.offer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OfferPage(
        @JsonProperty("offers") List<Offer> offers,
        @JsonProperty("total_count") long totalCount
) {
}
