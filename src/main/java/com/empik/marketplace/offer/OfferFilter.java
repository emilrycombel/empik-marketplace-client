package com.empik.marketplace.offer;

import com.empik.marketplace.internal.Args;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.List;

/**
 * Filters for OF21 (list the shop's offers). All criteria are optional.
 */
public class OfferFilter {

    /** Sort fields OF21 accepts. */
    public enum Sort {
        TOTAL_PRICE("totalPrice"), PRICE("price"), PRODUCT_TITLE("productTitle");

        private final String param;

        Sort(String param) {
            this.param = param;
        }
    }

    private String sku;
    private String productId;
    private List<String> offerStateCodes;
    private Boolean favorite;
    private Sort sort;
    private boolean descending;

    /** Offer SKU (the shop's own SKU). */
    public OfferFilter sku(String sku) {
        this.sku = Args.notBlank(sku, "sku");
        return this;
    }

    /** Product SKU in the marketplace catalogue. */
    public OfferFilter productId(String productId) {
        this.productId = Args.notBlank(productId, "productId");
        return this;
    }

    /** Offer condition codes, e.g. {@code 11} for new. */
    public OfferFilter offerStateCodes(List<String> codes) {
        this.offerStateCodes = List.copyOf(Args.notEmpty(codes, "offerStateCodes"));
        return this;
    }

    public OfferFilter favorite(boolean favorite) {
        this.favorite = favorite;
        return this;
    }

    public OfferFilter sort(Sort sort, boolean descending) {
        this.sort = Args.notNull(sort, "sort");
        this.descending = descending;
        return this;
    }

    public MultiValueMap<String, String> toQueryParams() {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        if (sku != null) params.add("sku", sku);
        if (productId != null) params.add("product_id", productId);
        if (offerStateCodes != null) params.add("offer_state_codes", String.join(",", offerStateCodes));
        if (favorite != null) params.add("favorite", favorite.toString());
        if (sort != null) {
            params.add("sort", sort.param);
            params.add("order", descending ? "desc" : "asc");
        }
        return params;
    }
}
