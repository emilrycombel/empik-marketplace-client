package com.empik.marketplace.message;

import com.empik.marketplace.internal.Args;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A recipient of a reply (M12).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Recipient(@JsonProperty("type") String type, @JsonProperty("id") String id) {

    public static final Recipient CUSTOMER = new Recipient("CUSTOMER", null);
    public static final Recipient OPERATOR = new Recipient("OPERATOR", null);

    public Recipient {
        type = Args.notBlank(type, "type");
    }
}
