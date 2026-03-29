package com.empik.marketplace.offer;

import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class OfferFilter {

    private String shopId;
    private String productId;
    private Boolean active;
    private String stateCode;
    private String ean;
    private LocalDateTime updatedSince;
    private String shopSku;

    public OfferFilter shopId(String shopId) {
        this.shopId = shopId;
        return this;
    }

    public OfferFilter productId(String productId) {
        this.productId = productId;
        return this;
    }

    public OfferFilter active(Boolean active) {
        this.active = active;
        return this;
    }

    public OfferFilter stateCode(String stateCode) {
        this.stateCode = stateCode;
        return this;
    }

    public OfferFilter ean(String ean) {
        this.ean = ean;
        return this;
    }

    public OfferFilter updatedSince(LocalDateTime updatedSince) {
        this.updatedSince = updatedSince;
        return this;
    }

    public OfferFilter shopSku(String shopSku) {
        this.shopSku = shopSku;
        return this;
    }

    public MultiValueMap<String, String> toQueryParams() {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        if (shopId != null) params.add("shop_id", shopId);
        if (productId != null) params.add("product_id", productId);
        if (active != null) params.add("active", active.toString());
        if (stateCode != null) params.add("state_code", stateCode);
        if (ean != null) params.add("ean", ean);
        if (updatedSince != null) params.add("updated_since", updatedSince.format(DateTimeFormatter.ISO_DATE_TIME));
        if (shopSku != null) params.add("shop_sku", shopSku);
        return params;
    }
}
