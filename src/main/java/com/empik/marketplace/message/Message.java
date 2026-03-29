package com.empik.marketplace.message;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Message(
        @JsonProperty("id") String id,
        @JsonProperty("thread_id") String threadId,
        @JsonProperty("body") String body,
        @JsonProperty("from") MessageParticipant from,
        @JsonProperty("to") List<MessageParticipant> to,
        @JsonProperty("date_created") Instant dateCreated,
        @JsonProperty("is_read") boolean read
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MessageParticipant(
            @JsonProperty("type") String type,
            @JsonProperty("display_name") String displayName
    ) {
    }
}
