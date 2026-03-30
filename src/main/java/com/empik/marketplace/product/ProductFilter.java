package com.empik.marketplace.product;

import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ProductFilter {

    private String categoryCode;
    private Boolean active;
    private String ean;
    private LocalDateTime updatedSince;
    private String shopId;

    public ProductFilter categoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
        return this;
    }

    public ProductFilter active(Boolean active) {
        this.active = active;
        return this;
    }

    public ProductFilter ean(String ean) {
        this.ean = ean;
        return this;
    }

    public ProductFilter updatedSince(LocalDateTime updatedSince) {
        this.updatedSince = updatedSince;
        return this;
    }

    public ProductFilter shopId(String shopId) {
        this.shopId = shopId;
        return this;
    }

    public MultiValueMap<String, String> toQueryParams() {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        if (categoryCode != null) params.add("category_code", categoryCode);
        if (active != null) params.add("active", active.toString());
        if (ean != null) params.add("product_references", "EAN|" + ean);
        if (updatedSince != null) params.add("updated_since", updatedSince.format(DateTimeFormatter.ISO_DATE_TIME));
        if (shopId != null) params.add("shop_id", shopId);
        return params;
    }
}
