package com.empik.marketplace;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Settings under {@code empik.marketplace}. Every field has a default, so setting one value
 * in a group never clears the others.
 *
 * @param baseUrl        Mirakl host, with or without a trailing {@code /api}
 * @param apiKey         shop API key (sent as the raw {@code Authorization} header)
 * @param apiKeyFile     file that stores the API key (see {@link com.empik.marketplace.auth.FileTokenStore})
 * @param tokenStore     {@code jdbc} to keep the key in a database table
 * @param connectTimeout TCP connect timeout
 * @param readTimeout    time to wait for a response
 */
@ConfigurationProperties(prefix = "empik.marketplace")
public record MiraklClientProperties(
        String baseUrl,
        String apiKey,
        String apiKeyFile,
        String tokenStore,
        @DefaultValue("10s") Duration connectTimeout,
        @DefaultValue("30s") Duration readTimeout,
        @DefaultValue RateLimit rateLimit,
        @DefaultValue Pagination pagination,
        @DefaultValue Jdbc jdbc
) {

    /**
     * @param maxRetries   retries after HTTP 429; {@code 0} disables retrying
     * @param initialDelay backoff before the first retry, doubled for each further retry
     */
    public record RateLimit(
            @DefaultValue("3") int maxRetries,
            @DefaultValue("1s") Duration initialDelay
    ) {
    }

    /**
     * @param pageSize      items per request (Mirakl allows at most 100)
     * @param prefetchPages pages loaded ahead of the one being read
     */
    public record Pagination(
            @DefaultValue("50") int pageSize,
            @DefaultValue("2") int prefetchPages
    ) {
    }

    /**
     * @param tableName table holding the key
     * @param storeKey  row key, so several shops can share the table
     * @param initTable create the table on startup when missing
     */
    public record Jdbc(
            @DefaultValue("mirakl_token") String tableName,
            @DefaultValue("default") String storeKey,
            @DefaultValue("true") boolean initTable
    ) {
    }
}
