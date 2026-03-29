package com.empik.marketplace.message;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record CreateMessageRequest(
        @JsonProperty("order_id") String orderId,
        @JsonProperty("body") String body,
        @JsonProperty("to") List<String> to,
        @JsonProperty("topic") String topic,
        @JsonProperty("subject") String subject
) {
}
