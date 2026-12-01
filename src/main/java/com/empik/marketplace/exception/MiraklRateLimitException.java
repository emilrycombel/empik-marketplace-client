package com.empik.marketplace.exception;

import java.time.Duration;

/**
 * Raised for HTTP 429 once the client has used up its retries.
 */
public class MiraklRateLimitException extends MiraklApiException {

    private final Duration retryAfter;

    public MiraklRateLimitException(String message, String responseBody, Duration retryAfter) {
        super(429, null, message, responseBody);
        this.retryAfter = retryAfter;
    }

    /** How long the server asked the caller to wait before trying again. */
    public Duration getRetryAfter() {
        return retryAfter;
    }
}
