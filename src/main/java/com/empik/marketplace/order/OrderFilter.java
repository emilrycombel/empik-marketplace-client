package com.empik.marketplace.order;

import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class OrderFilter {

    private String status;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String commercialId;
    private String orderId;
    private Boolean paginate;

    public OrderFilter status(String status) {
        this.status = status;
        return this;
    }

    public OrderFilter startDate(LocalDateTime startDate) {
        this.startDate = startDate;
        return this;
    }

    public OrderFilter endDate(LocalDateTime endDate) {
        this.endDate = endDate;
        return this;
    }

    public OrderFilter commercialId(String commercialId) {
        this.commercialId = commercialId;
        return this;
    }

    public OrderFilter orderId(String orderId) {
        this.orderId = orderId;
        return this;
    }

    public OrderFilter paginate(Boolean paginate) {
        this.paginate = paginate;
        return this;
    }

    public MultiValueMap<String, String> toQueryParams() {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        if (status != null) params.add("order_state_codes", status);
        if (startDate != null) params.add("start_date", startDate.format(DateTimeFormatter.ISO_DATE_TIME));
        if (endDate != null) params.add("end_date", endDate.format(DateTimeFormatter.ISO_DATE_TIME));
        if (commercialId != null) params.add("commercial_ids", commercialId);
        if (orderId != null) params.add("order_ids", orderId);
        if (paginate != null) params.add("paginate", paginate.toString());
        return params;
    }
}
