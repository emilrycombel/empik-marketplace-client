package com.empik.marketplace.offer;

import org.junit.jupiter.api.Test;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class OfferFilterTest {

    @Test
    void shouldBuildEmptyParams() {
        OfferFilter filter = new OfferFilter();
        MultiValueMap<String, String> params = filter.toQueryParams();
        assertTrue(params.isEmpty());
    }

    @Test
    void shouldBuildAllParams() {
        LocalDateTime since = LocalDateTime.of(2026, 1, 15, 10, 30);
        OfferFilter filter = new OfferFilter()
                .shopId("shop-1")
                .productId("prod-1")
                .active(true)
                .stateCode("11")
                .ean("1234567890123")
                .updatedSince(since)
                .shopSku("SKU-001");

        MultiValueMap<String, String> params = filter.toQueryParams();

        assertEquals("shop-1", params.getFirst("shop_id"));
        assertEquals("prod-1", params.getFirst("product_id"));
        assertEquals("true", params.getFirst("active"));
        assertEquals("11", params.getFirst("state_code"));
        assertEquals("1234567890123", params.getFirst("ean"));
        assertNotNull(params.getFirst("updated_since"));
        assertEquals("SKU-001", params.getFirst("shop_sku"));
    }

    @Test
    void shouldBuildPartialParams() {
        OfferFilter filter = new OfferFilter()
                .active(false)
                .ean("9876543210987");

        MultiValueMap<String, String> params = filter.toQueryParams();

        assertEquals(2, params.size());
        assertEquals("false", params.getFirst("active"));
        assertEquals("9876543210987", params.getFirst("ean"));
    }
}
