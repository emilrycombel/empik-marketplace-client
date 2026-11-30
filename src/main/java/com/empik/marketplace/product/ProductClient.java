package com.empik.marketplace.product;

import com.empik.marketplace.ImportTracking;
import com.empik.marketplace.internal.Args;
import com.empik.marketplace.internal.Csv;
import com.empik.marketplace.internal.Multipart;
import com.empik.marketplace.pagination.PageResult;
import com.empik.marketplace.pagination.PagedStream;
import com.empik.marketplace.pagination.PagingOptions;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Catalogue products: P31 (look up by reference), P41 (import products), P42 (import status).
 */
public class ProductClient {

    private static final Logger log = LogManager.getLogger(ProductClient.class);
    private static final MediaType CSV = MediaType.parseMediaType("text/csv");

    private final RestClient restClient;
    private final PagingOptions paging;

    public ProductClient(RestClient restClient, PagingOptions paging) {
        this.restClient = Args.notNull(restClient, "restClient");
        this.paging = paging == null ? PagingOptions.DEFAULT : paging;
    }

    /** Products matching the filter's references (P31). Close the stream unless you read it to the end. */
    public Stream<Product> list(ProductFilter filter) {
        Args.notNull(filter, "filter");
        var params = filter.toQueryParams();
        log.debug("Listing products for {}", params.getFirst("product_references"));
        return PagedStream.create((offset, limit) -> {
            ProductsResponse page = restClient.get()
                    .uri(b -> b.path("/products")
                            .queryParam("offset", offset)
                            .queryParam("max", limit)
                            .queryParams(params)
                            .build())
                    .retrieve()
                    .body(ProductsResponse.class);
            return page == null ? PageResult.empty()
                    : new PageResult<>(page.products(), page.totalCount() == null ? -1 : page.totalCount());
        }, paging);
    }

    /** The catalogue product with this EAN, if there is one. */
    public Optional<Product> findByEan(String ean) {
        try (Stream<Product> products = list(new ProductFilter().ean(ean))) {
            return products.findFirst();
        }
    }

    /**
     * Imports products from rows of attribute values (P41). Each row maps an attribute code from
     * Empik's product data model (e.g. the category, title, EAN and image columns) to its value;
     * the CSV header is the union of all codes. Returns the import id to track with {@link #getImport(long)}.
     */
    public ImportTracking create(List<Map<String, String>> rows) {
        Args.notEmpty(rows, "rows");
        Set<String> header = new LinkedHashSet<>();
        rows.forEach(r -> header.addAll(r.keySet()));
        if (header.isEmpty()) {
            throw new IllegalArgumentException("rows must contain at least one attribute");
        }
        log.debug("Importing {} products", rows.size());
        return importFile(Csv.write(new ArrayList<>(header), rows), "products.csv", false);
    }

    /**
     * Imports a product file (P41).
     *
     * @param operatorFormat {@code true} when the file already uses the operator's (Empik's) format
     */
    public ImportTracking importFile(byte[] file, String fileName, boolean operatorFormat) {
        Args.notNull(file, "file");
        Args.notBlank(fileName, "fileName");
        return restClient.post()
                .uri("/products/imports")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(Multipart.create()
                        .file("file", fileName, file, CSV)
                        .text("operator_format", Boolean.toString(operatorFormat))
                        .build())
                .retrieve()
                .body(ImportTracking.class);
    }

    /** Status of a product import (P42). */
    public ProductImportStatus getImport(long importId) {
        return restClient.get()
                .uri("/products/imports/{importId}", importId)
                .retrieve()
                .body(ProductImportStatus.class);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProductsResponse(@JsonProperty("products") List<Product> products,
                            @JsonProperty("total_count") Long totalCount) {
    }
}
