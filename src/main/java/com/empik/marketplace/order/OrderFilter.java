package com.empik.marketplace.order;

import com.empik.marketplace.internal.Args;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Filters for OR11 (list orders). All criteria are optional.
 */
public class OrderFilter {

    private List<String> orderIds;
    private List<String> orderStateCodes;
    private OffsetDateTime startDate;
    private OffsetDateTime endDate;
    private OffsetDateTime startUpdateDate;
    private OffsetDateTime endUpdateDate;
    private Boolean customerDebited;
    private Boolean hasIncident;

    public OrderFilter orderIds(List<String> orderIds) {
        this.orderIds = List.copyOf(Args.notEmpty(orderIds, "orderIds"));
        return this;
    }

    /** Order states, e.g. {@code WAITING_ACCEPTANCE}, {@code SHIPPING}, {@code SHIPPED}. */
    public OrderFilter orderStateCodes(List<String> codes) {
        this.orderStateCodes = List.copyOf(Args.notEmpty(codes, "orderStateCodes"));
        return this;
    }

    /** Orders created at or after this time. */
    public OrderFilter createdFrom(OffsetDateTime from) {
        this.startDate = Args.notNull(from, "from");
        return this;
    }

    /** Orders created before this time. */
    public OrderFilter createdTo(OffsetDateTime to) {
        this.endDate = Args.notNull(to, "to");
        return this;
    }

    /** Orders updated at or after this time; use it to poll for changes. */
    public OrderFilter updatedFrom(OffsetDateTime from) {
        this.startUpdateDate = Args.notNull(from, "from");
        return this;
    }

    public OrderFilter updatedTo(OffsetDateTime to) {
        this.endUpdateDate = Args.notNull(to, "to");
        return this;
    }

    public OrderFilter customerDebited(boolean debited) {
        this.customerDebited = debited;
        return this;
    }

    public OrderFilter hasIncident(boolean hasIncident) {
        this.hasIncident = hasIncident;
        return this;
    }

    public MultiValueMap<String, String> toQueryParams() {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        if (orderIds != null) params.add("order_ids", String.join(",", orderIds));
        if (orderStateCodes != null) params.add("order_state_codes", String.join(",", orderStateCodes));
        if (startDate != null) params.add("start_date", format(startDate));
        if (endDate != null) params.add("end_date", format(endDate));
        if (startUpdateDate != null) params.add("start_update_date", format(startUpdateDate));
        if (endUpdateDate != null) params.add("end_update_date", format(endUpdateDate));
        if (customerDebited != null) params.add("customer_debited", customerDebited.toString());
        if (hasIncident != null) params.add("has_incident", hasIncident.toString());
        return params;
    }

    private static String format(OffsetDateTime time) {
        return time.withOffsetSameInstant(ZoneOffset.UTC).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }
}
