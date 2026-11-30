package com.empik.marketplace;

import com.empik.marketplace.auth.StaticTokenProvider;
import com.empik.marketplace.auth.TokenProvider;
import com.empik.marketplace.category.CategoryClient;
import com.empik.marketplace.competition.CompetitionClient;
import com.empik.marketplace.http.MiraklRestClientFactory;
import com.empik.marketplace.internal.Args;
import com.empik.marketplace.message.MessageClient;
import com.empik.marketplace.offer.OfferClient;
import com.empik.marketplace.order.OrderClient;
import com.empik.marketplace.pagination.PagingOptions;
import com.empik.marketplace.product.ProductClient;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Entry point to the Empik marketplace (Mirakl seller API).
 *
 * <p>In a Spring Boot application, inject the auto-configured bean. Without Spring:
 * <pre>{@code
 * MiraklClient client = MiraklClient.builder()
 *         .baseUrl("https://marketplace.empik.com")
 *         .apiKey(System.getenv("EMPIK_API_KEY"))
 *         .build();
 * }</pre>
 */
public class MiraklClient {

    private final ProductClient products;
    private final OfferClient offers;
    private final OrderClient orders;
    private final MessageClient messages;
    private final CompetitionClient competition;
    private final CategoryClient categories;

    public MiraklClient(RestClient restClient, PagingOptions paging) {
        Args.notNull(restClient, "restClient");
        this.products = new ProductClient(restClient, paging);
        this.offers = new OfferClient(restClient, paging);
        this.orders = new OrderClient(restClient, paging);
        this.messages = new MessageClient(restClient, paging);
        this.competition = new CompetitionClient(restClient, paging);
        this.categories = new CategoryClient(restClient);
    }

    public static Builder builder() {
        return new Builder();
    }

    public ProductClient products() {
        return products;
    }

    public OfferClient offers() {
        return offers;
    }

    public OrderClient orders() {
        return orders;
    }

    public MessageClient messages() {
        return messages;
    }

    public CompetitionClient competition() {
        return competition;
    }

    public CategoryClient categories() {
        return categories;
    }

    public static final class Builder {
        private String baseUrl;
        private TokenProvider tokenProvider;
        private Duration connectTimeout = Duration.ofSeconds(10);
        private Duration readTimeout = Duration.ofSeconds(30);
        private int maxRetries = 3;
        private Duration initialRetryDelay = Duration.ofSeconds(1);
        private int pageSize = PagingOptions.DEFAULT.pageSize();
        private int prefetchPages = PagingOptions.DEFAULT.prefetchPages();

        private Builder() {
        }

        /** Mirakl host, e.g. {@code https://marketplace.empik.com}; {@code /api} is added when missing. */
        public Builder baseUrl(String baseUrl) {
            this.baseUrl = Args.notBlank(baseUrl, "baseUrl");
            return this;
        }

        public Builder apiKey(String apiKey) {
            this.tokenProvider = new StaticTokenProvider(apiKey);
            return this;
        }

        /** Where to read the API key from, e.g. a {@link com.empik.marketplace.auth.PersistedTokenProvider}. */
        public Builder tokenProvider(TokenProvider tokenProvider) {
            this.tokenProvider = Args.notNull(tokenProvider, "tokenProvider");
            return this;
        }

        public Builder connectTimeout(Duration timeout) {
            this.connectTimeout = positive(timeout, "connectTimeout");
            return this;
        }

        public Builder readTimeout(Duration timeout) {
            this.readTimeout = positive(timeout, "readTimeout");
            return this;
        }

        /** Retries after HTTP 429; {@code 0} disables retrying. */
        public Builder maxRetries(int maxRetries) {
            this.maxRetries = Args.notNegative(maxRetries, "maxRetries");
            return this;
        }

        public Builder initialRetryDelay(Duration delay) {
            Args.notNull(delay, "initialRetryDelay");
            if (delay.isNegative()) {
                throw new IllegalArgumentException("initialRetryDelay must be >= 0");
            }
            this.initialRetryDelay = delay;
            return this;
        }

        /** Items per request, 1 to 100. */
        public Builder pageSize(int pageSize) {
            this.pageSize = pageSize;
            return this;
        }

        /** Pages loaded ahead of the one being read. */
        public Builder prefetchPages(int prefetchPages) {
            this.prefetchPages = prefetchPages;
            return this;
        }

        public MiraklClient build() {
            if (baseUrl == null) {
                throw new IllegalStateException("baseUrl is required");
            }
            if (tokenProvider == null) {
                throw new IllegalStateException("apiKey or tokenProvider is required");
            }
            PagingOptions paging = new PagingOptions(pageSize, prefetchPages);
            RestClient restClient = MiraklRestClientFactory.create(baseUrl, tokenProvider, maxRetries,
                    initialRetryDelay, connectTimeout, readTimeout);
            return new MiraklClient(restClient, paging);
        }

        private static Duration positive(Duration d, String name) {
            Args.notNull(d, name);
            if (d.isNegative() || d.isZero()) {
                throw new IllegalArgumentException(name + " must be positive");
            }
            return d;
        }
    }
}
