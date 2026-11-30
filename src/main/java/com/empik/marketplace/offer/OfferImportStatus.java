package com.empik.marketplace.offer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;

/**
 * Progress of an offer import (OF02). Imports run asynchronously after OF01/OF24 accept them.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OfferImportStatus(
        @JsonProperty("import_id") Long importId,
        @JsonProperty("status") String status,
        @JsonProperty("reason_status") String reasonStatus,
        @JsonProperty("mode") String mode,
        @JsonProperty("date_created") OffsetDateTime dateCreated,
        @JsonProperty("lines_read") Integer linesRead,
        @JsonProperty("lines_in_success") Integer linesInSuccess,
        @JsonProperty("lines_in_error") Integer linesInError,
        @JsonProperty("lines_in_pending") Integer linesInPending,
        @JsonProperty("offer_inserted") Integer offerInserted,
        @JsonProperty("offer_updated") Integer offerUpdated,
        @JsonProperty("offer_deleted") Integer offerDeleted,
        @JsonProperty("has_error_report") Boolean hasErrorReport
) {

    /** {@code true} once Mirakl has finished processing (successfully or not). */
    public boolean isFinished() {
        return "COMPLETE".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status);
    }
}
