package com.empik.marketplace.auth;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

public class ApiKeyAuthenticator implements ClientHttpRequestInterceptor {

    private final TokenStore tokenStore;

    public ApiKeyAuthenticator(TokenStore tokenStore) {
        this.tokenStore = tokenStore;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        String apiKey = tokenStore.getApiKey();
        if (apiKey != null && !apiKey.isBlank()) {
            request.getHeaders().set("Authorization", apiKey);
        }
        return execution.execute(request, body);
    }
}
