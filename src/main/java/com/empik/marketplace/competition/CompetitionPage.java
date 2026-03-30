package com.empik.marketplace.competition;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CompetitionPage(
        @JsonProperty("offers") List<CompetitionOffer> offers,
        @JsonProperty("total_count") long totalCount
) {
}
