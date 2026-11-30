package com.empik.marketplace.offer;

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

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The shop's offers: OF21 (list), OF22 (get), OF24 (create, update, delete),
 * OF01/OF02 (file import and its status).
 */
public class OfferClient {

    /** Import modes accepted by OF01. */
    public enum ImportMode { NORMAL, PARTIAL_UPDATE, REPLACE }

    private static final Logger log = LogManager.getLogger(OfferClient.class);
    private static final MediaType CSV = MediaType.parseMediaType("text/csv");

    private final RestClient restClient;
    private final PagingOptions paging;

    public OfferClient(RestClient restClient, PagingOptions paging) {
        this.restClient = Args.notNull(restClient, "restClient");
        this.paging = paging == null ? PagingOptions.DEFAULT : paging;
    }

    /** All of the shop's offers. Close the stream unless you read it to the end. */
    public Stream<Offer> list() {
        return list(new OfferFilter());
    }

    /** The shop's offers matching the filter (OF21). Close the stream unless you read it to the end. */
    public Stream<Offer> list(OfferFilter filter) {
        Args.notNull(filter, "filter");
        var params = filter.toQueryParams();
        return PagedStream.create((offset, limit) -> {
            OffersResponse page = restClient.get()
                    .uri(b -> b.path("/offers")
                            .queryParam("paginate", true)
                            .queryParam("offset", offset)
                            .queryParam("max", limit)
                            .queryParams(params)
                            .build())
                    .retrieve()
                    .body(OffersResponse.class);
            return page == null ? PageResult.empty() : new PageResult<>(page.offers(), page.totalCount() == null ? -1 : page.totalCount());
        }, paging);
    }

    /** One offer by its Mirakl id (OF22). */
    public Offer get(long offerId) {
        log.debug("Fetching offer {}", offerId);
        return restClient.get()
                .uri("/offers/{offerId}", offerId)
                .retrieve()
                .body(Offer.class);
    }

    /**
     * Creates offers (OF24). Each entry replaces the whole offer, see {@link OfferUpsert}.
     * The import runs asynchronously; check it with {@link #getImport(long)}.
     */
    public ImportTracking create(List<OfferUpsert> offers) {
        return upsert(offers);
    }

    /**
     * Updates offers (OF24). Each entry replaces the whole offer: fields left {@code null} are reset.
     * For stock or price only, use {@link #updateStock} or {@link #updatePrice}.
     */
    public ImportTracking update(List<OfferUpsert> offers) {
        return upsert(offers);
    }

    /** Deletes offers by shop SKU (OF24 with {@code update_delete=delete}). */
    public ImportTracking delete(List<String> shopSkus) {
        Args.notEmpty(shopSkus, "shopSkus");
        return upsert(shopSkus.stream().map(OfferUpsert::delete).toList());
    }

    /** Changes the stock of one offer, leaving its other fields unchanged. */
    public ImportTracking updateStock(String shopSku, int quantity) {
        return updateStock(Map.of(Args.notBlank(shopSku, "shopSku"), quantity));
    }

    /**
     * Changes the stock of several offers (shop SKU to quantity), leaving their other fields
     * unchanged. Sent as an OF01 partial-update import.
     */
    public ImportTracking updateStock(Map<String, Integer> quantities) {
        Args.notNull(quantities, "quantities");
        if (quantities.isEmpty()) {
            throw new IllegalArgumentException("quantities must not be empty");
        }
        List<Map<String, Object>> rows = quantities.entrySet().stream()
                .map(e -> row("sku", Args.notBlank(e.getKey(), "shopSku"),
                        "quantity", Args.notNegative(Args.notNull(e.getValue(), "quantity"), "quantity")))
                .toList();
        log.debug("Updating stock of {} offers", rows.size());
        return importCsv(Csv.write(List.of("sku", "quantity"), rows), ImportMode.PARTIAL_UPDATE);
    }

    /** Changes the price of one offer, leaving its other fields unchanged. */
    public ImportTracking updatePrice(String shopSku, BigDecimal price) {
        return updatePrice(Map.of(Args.notBlank(shopSku, "shopSku"), Args.notNegative(price, "price")));
    }

    /**
     * Changes the price of several offers (shop SKU to price), leaving their other fields
     * unchanged. Sent as an OF01 partial-update import.
     */
    public ImportTracking updatePrice(Map<String, BigDecimal> prices) {
        Args.notNull(prices, "prices");
        if (prices.isEmpty()) {
            throw new IllegalArgumentException("prices must not be empty");
        }
        List<Map<String, Object>> rows = prices.entrySet().stream()
                .map(e -> row("sku", Args.notBlank(e.getKey(), "shopSku"),
                        "price", Args.notNegative(e.getValue(), "price")))
                .toList();
        log.debug("Updating price of {} offers", rows.size());
        return importCsv(Csv.write(List.of("sku", "price"), rows), ImportMode.PARTIAL_UPDATE);
    }

    /**
     * Takes an offer off sale by setting its stock to zero. Mirakl has no "active" flag to set: an
     * offer without stock is inactive and keeps its price and data, so setting stock again
     * reactivates it. Use {@link #delete(List)} to remove the offer instead.
     */
    public ImportTracking deactivate(String shopSku) {
        return updateStock(shopSku, 0);
    }

    /** Imports an offer file in Mirakl's offer format (OF01). */
    public ImportTracking importFile(byte[] file, String fileName, ImportMode mode) {
        Args.notNull(file, "file");
        Args.notBlank(fileName, "fileName");
        Args.notNull(mode, "mode");
        return restClient.post()
                .uri("/offers/imports")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(Multipart.create()
                        .file("file", fileName, file, CSV)
                        .text("import_mode", mode.name())
                        .build())
                .retrieve()
                .body(ImportTracking.class);
    }

    /** Status of an offer import (OF02). */
    public OfferImportStatus getImport(long importId) {
        return restClient.get()
                .uri("/offers/imports/{importId}", importId)
                .retrieve()
                .body(OfferImportStatus.class);
    }

    private ImportTracking upsert(List<OfferUpsert> offers) {
        Args.notEmpty(offers, "offers");
        log.debug("Sending {} offers to OF24", offers.size());
        return restClient.post()
                .uri("/offers")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("offers", offers))
                .retrieve()
                .body(ImportTracking.class);
    }

    private ImportTracking importCsv(byte[] csv, ImportMode mode) {
        return importFile(csv, "offers.csv", mode);
    }

    private static Map<String, Object> row(String k1, Object v1, String k2, Object v2) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put(k1, v1);
        row.put(k2, v2);
        return row;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OffersResponse(@JsonProperty("offers") List<Offer> offers,
                          @JsonProperty("total_count") Long totalCount) {
    }
}
