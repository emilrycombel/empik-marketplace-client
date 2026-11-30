package com.empik.marketplace.competition;

import com.empik.marketplace.internal.Args;
import com.empik.marketplace.pagination.PageResult;
import com.empik.marketplace.pagination.PagedStream;
import com.empik.marketplace.pagination.PagingOptions;
import com.empik.marketplace.product.ProductReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.stream.Stream;

/**
 * Offers from all shops on a product (P11), for price comparison.
 */
public class CompetitionClient {

    private static final Logger log = LogManager.getLogger(CompetitionClient.class);

    private final RestClient restClient;
    private final PagingOptions paging;

    public CompetitionClient(RestClient restClient, PagingOptions paging) {
        this.restClient = Args.notNull(restClient, "restClient");
        this.paging = paging == null ? PagingOptions.DEFAULT : paging;
    }

    /** Active offers from every shop on the product with this EAN, best price first. */
    public Stream<CompetitionOffer> listByEan(String ean) {
        return listByEan(ean, false);
    }

    /**
     * Offers from every shop on the product with this EAN, best price first (P11).
     * Close the stream unless you read it to the end.
     *
     * @param includeInactive also return inactive offers (P11 {@code all_offers=true})
     */
    public Stream<CompetitionOffer> listByEan(String ean, boolean includeInactive) {
        String reference = ProductReference.ean(Args.notBlank(ean, "ean")).toParam();
        log.debug("Listing competition offers for {}", reference);
        return PagedStream.create((offset, limit) -> {
            ProductOffersResponse page = restClient.get()
                    .uri(b -> b.path("/products/offers")
                            .queryParam("product_references", reference)
                            .queryParam("all_offers", includeInactive)
                            .queryParam("sort", "bestPrice")
                            .queryParam("offset", offset)
                            .queryParam("max", limit)
                            .build())
                    .retrieve()
                    .body(ProductOffersResponse.class);
            if (page == null || page.products() == null || page.products().isEmpty()) {
                return PageResult.empty();
            }
            // Paging applies to the offers of each product; an EAN normally matches one product.
            long total = page.products().stream()
                    .mapToLong(p -> p.totalCount() == null ? -1 : p.totalCount())
                    .max().orElse(-1);
            List<CompetitionOffer> offers = page.products().stream()
                    .flatMap(p -> p.offers() == null ? Stream.empty()
                            : p.offers().stream().map(o -> o.withProduct(p.productSku(), p.productTitle())))
                    .toList();
            return new PageResult<>(offers, total);
        }, paging);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProductOffersResponse(@JsonProperty("products") List<ProductOffers> products) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProductOffers(@JsonProperty("product_sku") String productSku,
                         @JsonProperty("product_title") String productTitle,
                         @JsonProperty("total_count") Long totalCount,
                         @JsonProperty("offers") List<CompetitionOffer> offers) {
    }
}
