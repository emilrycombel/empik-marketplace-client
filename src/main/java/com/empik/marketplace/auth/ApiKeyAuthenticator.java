package com.empik.marketplace.auth;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/**
 * Sends the shop API key as the raw {@code Authorization} header value, as Mirakl expects.
 * The key is read on every request, so a rotated key takes effect immediately.
 */
public class ApiKeyAuthenticator implements ClientHttpRequestInterceptor {

    private final TokenProvider tokenProvider;

    public ApiKeyAuthenticator(TokenProvider tokenProvider) {
        if (tokenProvider == null) {
            throw new IllegalArgumentException("tokenProvider must not be null");
        }
        this.tokenProvider = tokenProvider;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        request.getHeaders().set(HttpHeaders.AUTHORIZATION, tokenProvider.getToken());
        return execution.execute(request, body);
    }
}
