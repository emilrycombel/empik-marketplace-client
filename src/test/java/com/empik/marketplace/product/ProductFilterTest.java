package com.empik.marketplace.product;

import org.junit.jupiter.api.Test;
import org.springframework.util.MultiValueMap;

import static org.junit.jupiter.api.Assertions.*;

class ProductFilterTest {

    @Test
    void shouldBuildEanFilter() {
        ProductFilter filter = new ProductFilter().ean("1234567890123");
        MultiValueMap<String, String> params = filter.toQueryParams();

        assertEquals("EAN|1234567890123", params.getFirst("product_references"));
    }

    @Test
    void shouldBuildCombinedFilter() {
        ProductFilter filter = new ProductFilter()
                .categoryCode("BOOKS")
                .active(true)
                .shopId("shop-1");

        MultiValueMap<String, String> params = filter.toQueryParams();

        assertEquals("BOOKS", params.getFirst("category_code"));
        assertEquals("true", params.getFirst("active"));
        assertEquals("shop-1", params.getFirst("shop_id"));
    }

    @Test
    void shouldBuildEmptyFilter() {
        ProductFilter filter = new ProductFilter();
        assertTrue(filter.toQueryParams().isEmpty());
    }
}
