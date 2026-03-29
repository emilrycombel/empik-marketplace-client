package com.empik.marketplace.offer;

import com.empik.marketplace.pagination.PageResult;
import com.empik.marketplace.pagination.PagedStream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class OfferClient {

    private static final Logger log = LogManager.getLogger(OfferClient.class);
    private final RestClient restClient;
    private final int defaultPageSize;

    public OfferClient(RestClient restClient, int defaultPageSize) {
        this.restClient = restClient;
        this.defaultPageSize = defaultPageSize;
    }

    public Stream<Offer> list() {
        return list(new OfferFilter());
    }

    public Stream<Offer> list(OfferFilter filter) {
        log.debug("Listing offers with filter");
        return PagedStream.create(
                (offset, limit) -> fetchPage(filter, offset, limit),
                defaultPageSize
        );
    }

    public Offer get(String offerId) {
        log.debug("Fetching offer: {}", offerId);
        return restClient.get()
                .uri("/offers/{offerId}", offerId)
                .retrieve()
                .body(Offer.class);
    }

    public void create(List<CreateOfferRequest> requests) {
        log.debug("Creating {} offers", requests.size());
        restClient.post()
                .uri("/offers")
                .body(Map.of("offers", requests))
                .retrieve()
                .toBodilessEntity();
    }

    public void update(List<UpdateOfferRequest> requests) {
        log.debug("Updating {} offers", requests.size());
        restClient.post()
                .uri("/offers")
                .body(Map.of("offers", requests))
                .retrieve()
                .toBodilessEntity();
    }

    public void updateStock(String shopSku, int quantity) {
        log.debug("Updating stock for shopSku={} to quantity={}", shopSku, quantity);
        var stockUpdate = new OfferStockUpdate(shopSku, quantity);
        restClient.post()
                .uri("/offers")
                .body(Map.of("offers", List.of(
                        Map.of("shop_sku", stockUpdate.shopSku(),
                                "quantity", stockUpdate.quantity())
                )))
                .retrieve()
                .toBodilessEntity();
    }

    public void updatePrice(String shopSku, BigDecimal price) {
        log.debug("Updating price for shopSku={} to price={}", shopSku, price);
        var priceUpdate = new OfferPriceUpdate(shopSku, price);
        restClient.post()
                .uri("/offers")
                .body(Map.of("offers", List.of(
                        Map.of("shop_sku", priceUpdate.shopSku(),
                                "price", priceUpdate.price())
                )))
                .retrieve()
                .toBodilessEntity();
    }

    public void deactivate(String shopSku) {
        log.debug("Deactivating offer with shopSku={}", shopSku);
        restClient.post()
                .uri("/offers")
                .body(Map.of("offers", List.of(
                        Map.of("shop_sku", shopSku, "active", false)
                )))
                .retrieve()
                .toBodilessEntity();
    }

    private PageResult<Offer> fetchPage(OfferFilter filter, int offset, int limit) {
        var uriBuilder = UriComponentsBuilder.fromPath("/offers")
                .queryParam("offset", offset)
                .queryParam("limit", limit)
                .queryParams(filter.toQueryParams());

        OfferPage page = restClient.get()
                .uri(uriBuilder.build().toUriString())
                .retrieve()
                .body(OfferPage.class);

        if (page == null) {
            return new PageResult<>(List.of(), 0);
        }
        return new PageResult<>(page.offers(), page.totalCount());
    }
}
