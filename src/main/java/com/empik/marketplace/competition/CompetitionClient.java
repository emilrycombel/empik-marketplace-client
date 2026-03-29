package com.empik.marketplace.competition;

import com.empik.marketplace.pagination.PageResult;
import com.empik.marketplace.pagination.PagedStream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.stream.Stream;

public class CompetitionClient {

    private static final Logger log = LogManager.getLogger(CompetitionClient.class);
    private final RestClient restClient;
    private final int defaultPageSize;

    public CompetitionClient(RestClient restClient, int defaultPageSize) {
        this.restClient = restClient;
        this.defaultPageSize = defaultPageSize;
    }

    public Stream<CompetitionOffer> listByEan(String ean) {
        log.debug("Listing competition offers for EAN: {}", ean);
        return PagedStream.create(
                (offset, limit) -> fetchPage(ean, offset, limit),
                defaultPageSize
        );
    }

    private PageResult<CompetitionOffer> fetchPage(String ean, int offset, int limit) {
        var uriBuilder = UriComponentsBuilder.fromPath("/products/offers")
                .queryParam("product_references", "EAN|" + ean)
                .queryParam("offset", offset)
                .queryParam("limit", limit);

        CompetitionPage page = restClient.get()
                .uri(uriBuilder.build().toUriString())
                .retrieve()
                .body(CompetitionPage.class);

        if (page == null) {
            return new PageResult<>(List.of(), 0);
        }
        return new PageResult<>(page.offers(), page.totalCount());
    }
}
