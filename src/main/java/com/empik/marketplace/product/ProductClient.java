package com.empik.marketplace.product;

import com.empik.marketplace.pagination.PageResult;
import com.empik.marketplace.pagination.PagedStream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.stream.Stream;

public class ProductClient {

    private static final Logger log = LogManager.getLogger(ProductClient.class);
    private final RestClient restClient;
    private final int defaultPageSize;

    public ProductClient(RestClient restClient, int defaultPageSize) {
        this.restClient = restClient;
        this.defaultPageSize = defaultPageSize;
    }

    public Stream<Product> list() {
        return list(new ProductFilter());
    }

    public Stream<Product> list(ProductFilter filter) {
        log.debug("Listing products with filter");
        return PagedStream.create(
                (offset, limit) -> fetchPage(filter, offset, limit),
                defaultPageSize
        );
    }

    public Product get(String productId) {
        log.debug("Fetching product: {}", productId);
        return restClient.get()
                .uri("/products/{productId}", productId)
                .retrieve()
                .body(Product.class);
    }

    public void create(List<CreateProductRequest> requests) {
        log.debug("Creating {} products", requests.size());
        restClient.post()
                .uri("/products")
                .body(requests)
                .retrieve()
                .toBodilessEntity();
    }

    private PageResult<Product> fetchPage(ProductFilter filter, int offset, int limit) {
        var uriBuilder = UriComponentsBuilder.fromPath("/products")
                .queryParam("offset", offset)
                .queryParam("limit", limit)
                .queryParams(filter.toQueryParams());

        ProductPage page = restClient.get()
                .uri(uriBuilder.build().toUriString())
                .retrieve()
                .body(ProductPage.class);

        if (page == null) {
            return new PageResult<>(List.of(), 0);
        }
        return new PageResult<>(page.products(), page.totalCount());
    }
}
