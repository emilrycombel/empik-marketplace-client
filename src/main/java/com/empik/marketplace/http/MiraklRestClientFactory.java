package com.empik.marketplace.http;

import com.empik.marketplace.auth.ApiKeyAuthenticator;
import com.empik.marketplace.auth.TokenProvider;
import com.empik.marketplace.exception.MiraklResponseErrorHandler;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Builds the {@link RestClient} used by all domain clients.
 */
public final class MiraklRestClientFactory {

    private MiraklRestClientFactory() {
    }

    public static RestClient create(String baseUrl, TokenProvider tokenProvider, int maxRetries,
                                    Duration initialRetryDelay, Duration connectTimeout, Duration readTimeout) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(readTimeout);

        return RestClient.builder()
                .baseUrl(apiBaseUrl(baseUrl))
                .requestFactory(requestFactory)
                // The auth interceptor runs first so retried requests carry the header too.
                .requestInterceptor(new ApiKeyAuthenticator(tokenProvider))
                .requestInterceptor(new RateLimitInterceptor(maxRetries, initialRetryDelay))
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultStatusHandler(new MiraklResponseErrorHandler())
                .build();
    }

    /**
     * Normalises the configured host to {@code https://host/api}: strips trailing slashes and
     * appends {@code /api} unless it is already there.
     */
    public static String apiBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("Mirakl base URL must not be blank");
        }
        String url = baseUrl.strip();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url.endsWith("/api") ? url : url + "/api";
    }
}
