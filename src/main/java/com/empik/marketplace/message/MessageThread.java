package com.empik.marketplace.message;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MessageThread(
        @JsonProperty("thread_id") String threadId,
        @JsonProperty("message_id") String messageId,
        @JsonProperty("date_created") Instant dateCreated,
        @JsonProperty("topic") String topic
) {
}
