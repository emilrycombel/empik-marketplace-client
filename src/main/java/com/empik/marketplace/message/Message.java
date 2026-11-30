package com.empik.marketplace.message;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * One message in a {@link MessageThread}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Message(
        @JsonProperty("id") String id,
        @JsonProperty("body") String body,
        @JsonProperty("date_created") OffsetDateTime dateCreated,
        @JsonProperty("from") Sender from,
        @JsonProperty("to") List<MessageThread.Participant> to,
        @JsonProperty("attachments") List<Attachment> attachments
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Sender(@JsonProperty("type") String type,
                         @JsonProperty("display_name") String displayName) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Attachment(@JsonProperty("id") String id,
                             @JsonProperty("name") String name,
                             @JsonProperty("size") Long size) {
    }
}
