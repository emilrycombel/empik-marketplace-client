package com.empik.marketplace.exception;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.ResponseErrorHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class MiraklResponseErrorHandler implements ResponseErrorHandler {

    private static final Logger log = LogManager.getLogger(MiraklResponseErrorHandler.class);
    private final ObjectMapper objectMapper;

    public MiraklResponseErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean hasError(ClientHttpResponse response) throws IOException {
        return response.getStatusCode().isError();
    }

    @Override
    public void handleError(ClientHttpResponse response) throws IOException {
        int statusCode = response.getStatusCode().value();
        String body = new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8);
        String retryAfter = response.getHeaders().getFirst("Retry-After");

        if (statusCode == 429) {
            log.warn("Rate limited by Mirakl API. Retry-After: {}", retryAfter);
        }

        String errorCode = "UNKNOWN";
        String message = body;

        try {
            JsonNode node = objectMapper.readTree(body);
            if (node.has("code")) {
                errorCode = node.get("code").asText();
            }
            if (node.has("message")) {
                message = node.get("message").asText();
            }
        } catch (Exception ignored) {
            // Use raw body as message
        }

        throw new MiraklApiException(statusCode, errorCode, message, retryAfter);
    }
}
