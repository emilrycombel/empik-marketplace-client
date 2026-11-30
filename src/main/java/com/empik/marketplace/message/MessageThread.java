package com.empik.marketplace.message;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * An inbox thread (M10, M11). {@link #messages()} is only filled when messages were requested.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MessageThread(
        @JsonProperty("id") String id,
        @JsonProperty("topic") Topic topic,
        @JsonProperty("entities") List<Entity> entities,
        @JsonProperty("date_created") OffsetDateTime dateCreated,
        @JsonProperty("date_updated") OffsetDateTime dateUpdated,
        @JsonProperty("current_participants") List<Participant> currentParticipants,
        @JsonProperty("metadata") Metadata metadata,
        @JsonProperty("messages") List<Message> messages
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Topic(@JsonProperty("type") String type, @JsonProperty("value") String value) {
    }

    /** What the thread is about, e.g. type {@code MMP_ORDER} with the order id. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Entity(@JsonProperty("id") String id,
                         @JsonProperty("type") String type,
                         @JsonProperty("label") String label) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Participant(@JsonProperty("id") String id,
                              @JsonProperty("type") String type,
                              @JsonProperty("display_name") String displayName) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Metadata(@JsonProperty("total_count") Integer totalCount,
                           @JsonProperty("last_message_date") OffsetDateTime lastMessageDate,
                           @JsonProperty("last_sender") Participant lastSender,
                           @JsonProperty("shop_reply_needed_since") OffsetDateTime shopReplyNeededSince) {
    }
}
