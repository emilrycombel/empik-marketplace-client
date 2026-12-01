package com.empik.marketplace.http;

import com.empik.marketplace.exception.MiraklResponseErrorHandler;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;

/**
 * Retries requests answered with HTTP 429, waiting for the longer of an exponential backoff
 * ({@code initialDelay * 2^(attempt-1)}) and the server's {@code Retry-After}.
 * When retries run out, the last 429 is passed on and the error handler raises
 * {@link com.empik.marketplace.exception.MiraklRateLimitException}.
 */
public class RateLimitInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger log = LogManager.getLogger(RateLimitInterceptor.class);

    private final int maxRetries;
    private final Duration initialDelay;

    public RateLimitInterceptor(int maxRetries, Duration initialDelay) {
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must be >= 0");
        }
        this.maxRetries = maxRetries;
        this.initialDelay = initialDelay == null || initialDelay.isNegative() ? Duration.ZERO : initialDelay;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        ClientHttpResponse response = execution.execute(request, body);
        for (int attempt = 1; attempt <= maxRetries && response.getStatusCode().value() == 429; attempt++) {
            Duration wait = retryDelay(attempt, response.getHeaders().getFirst("Retry-After"));
            log.warn("HTTP 429 from {} {}; retry {}/{} in {} ms",
                    request.getMethod(), request.getURI().getPath(), attempt, maxRetries, wait.toMillis());
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return response;
            }
            response.close();
            response = execution.execute(request, body);
        }
        return response;
    }

    Duration retryDelay(int attempt, String retryAfterHeader) {
        Duration backoff = initialDelay.multipliedBy(1L << Math.min(attempt - 1, 20));
        if (retryAfterHeader == null) {
            return backoff;
        }
        Duration retryAfter = MiraklResponseErrorHandler.parseRetryAfter(retryAfterHeader, Instant.now());
        return retryAfter.compareTo(backoff) > 0 ? retryAfter : backoff;
    }
}
