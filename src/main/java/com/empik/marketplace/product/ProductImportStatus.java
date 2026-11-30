package com.empik.marketplace.product;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;

/**
 * Progress of a product import (P42). Products are created asynchronously and may need
 * operator approval before they appear in the catalogue.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductImportStatus(
        @JsonProperty("import_id") Long importId,
        @JsonProperty("import_status") String importStatus,
        @JsonProperty("reason_status") String reasonStatus,
        @JsonProperty("date_created") OffsetDateTime dateCreated,
        @JsonProperty("has_error_report") Boolean hasErrorReport,
        @JsonProperty("has_new_product_report") Boolean hasNewProductReport,
        @JsonProperty("has_transformation_error_report") Boolean hasTransformationErrorReport,
        @JsonProperty("transform_lines_read") Integer transformLinesRead,
        @JsonProperty("transform_lines_in_success") Integer transformLinesInSuccess,
        @JsonProperty("transform_lines_in_error") Integer transformLinesInError,
        @JsonProperty("transform_lines_with_warning") Integer transformLinesWithWarning
) {
}
