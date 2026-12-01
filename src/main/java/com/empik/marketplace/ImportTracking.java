package com.empik.marketplace;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Returned when Mirakl accepts an asynchronous import; use the id to check its status.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ImportTracking(@JsonProperty("import_id") long importId) {
}
