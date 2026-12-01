package com.empik.marketplace.exception;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.ResponseErrorHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Turns Mirakl error responses into {@link MiraklApiException}s.
 */
public class MiraklResponseErrorHandler implements ResponseErrorHandler {

    /** Used when a 429 carries no usable {@code Retry-After} header. */
    public static final Duration DEFAULT_RETRY_AFTER = Duration.ofSeconds(1);

    private static final Logger log = LogManager.getLogger(MiraklResponseErrorHandler.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public boolean hasError(ClientHttpResponse response) throws IOException {
        return response.getStatusCode().isError();
    }

    @Override
    public void handleError(URI url, HttpMethod method, ClientHttpResponse response) throws IOException {
        int status = response.getStatusCode().value();
        String body = new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8);

        if (status == 429) {
            Duration retryAfter = parseRetryAfter(response.getHeaders().getFirst("Retry-After"), Instant.now());
            log.warn("Mirakl rate limit hit on {} {}; retry after {}", method, url, retryAfter);
            throw new MiraklRateLimitException("Too many requests to " + url.getPath(), body, retryAfter);
        }

        String errorCode = null;
        String message = body.isBlank() ? response.getStatusText() : body;
        try {
            JsonNode node = JSON.readTree(body);
            if (node != null && node.isObject()) {
                if (node.hasNonNull("code")) {
                    errorCode = node.get("code").asString();
                }
                if (node.hasNonNull("message")) {
                    message = node.get("message").asString();
                }
            }
        } catch (RuntimeException notJson) {
            // keep the raw body as the message
        }
        log.debug("Mirakl API error {} on {} {}: {}", status, method, url, message);
        throw new MiraklApiException(status, errorCode, message, body);
    }

    /**
     * Parses a {@code Retry-After} header, given either as delta-seconds or as an RFC 1123 date.
     * A date in the past gives zero; a missing or unparsable value gives {@link #DEFAULT_RETRY_AFTER}.
     */
    public static Duration parseRetryAfter(String header, Instant now) {
        if (header == null || header.isBlank()) {
            return DEFAULT_RETRY_AFTER;
        }
        String value = header.trim();
        try {
            long seconds = Long.parseLong(value);
            return seconds < 0 ? DEFAULT_RETRY_AFTER : Duration.ofSeconds(seconds);
        } catch (NumberFormatException ignored) {
            // not delta-seconds, try an HTTP-date
        }
        try {
            Instant at = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
            Duration wait = Duration.between(now, at);
            return wait.isNegative() ? Duration.ZERO : wait;
        } catch (DateTimeParseException ignored) {
            return DEFAULT_RETRY_AFTER;
        }
    }
}
