package com.empik.marketplace.message;

import com.empik.marketplace.internal.Args;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Filters for M11 (list inbox threads). All criteria are optional.
 */
public class ThreadFilter {

    private String entityType;
    private List<String> entityIds;
    private OffsetDateTime updatedSince;
    private boolean withMessages;

    /** Threads about these orders. */
    public ThreadFilter orders(List<String> orderIds) {
        List<String> ids = List.copyOf(Args.notEmpty(orderIds, "orderIds"));
        this.entityType = "MMP_ORDER";
        this.entityIds = ids;
        return this;
    }

    /** Threads about these offers. */
    public ThreadFilter offers(List<String> offerIds) {
        List<String> ids = List.copyOf(Args.notEmpty(offerIds, "offerIds"));
        this.entityType = "MMP_OFFER";
        this.entityIds = ids;
        return this;
    }

    public ThreadFilter updatedSince(OffsetDateTime since) {
        this.updatedSince = Args.notNull(since, "since");
        return this;
    }

    /** Include each thread's messages in the response. */
    public ThreadFilter withMessages(boolean withMessages) {
        this.withMessages = withMessages;
        return this;
    }

    public MultiValueMap<String, String> toQueryParams() {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        if (entityType != null) {
            params.add("entity_type", entityType);
            params.add("entity_id", String.join(",", entityIds));
        }
        if (updatedSince != null) {
            params.add("updated_since",
                    updatedSince.withOffsetSameInstant(ZoneOffset.UTC).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        }
        if (withMessages) params.add("with_messages", "true");
        return params;
    }
}
