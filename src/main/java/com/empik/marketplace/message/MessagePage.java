package com.empik.marketplace.message;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MessagePage(
        @JsonProperty("messages") List<Message> messages,
        @JsonProperty("total_count") long totalCount
) {
}
