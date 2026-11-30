package com.empik.marketplace.category;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A category in the marketplace hierarchy (H11).
 *
 * @param parentCode {@code null} or empty for top-level categories
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Category(
        @JsonProperty("code") String code,
        @JsonProperty("label") String label,
        @JsonProperty("level") Integer level,
        @JsonProperty("parent_code") String parentCode
) {
}
