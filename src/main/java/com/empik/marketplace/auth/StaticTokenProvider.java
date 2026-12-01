package com.empik.marketplace.auth;

/**
 * Returns a fixed API key, typically taken from configuration.
 */
public final class StaticTokenProvider implements TokenProvider {

    private final String token;

    public StaticTokenProvider(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("API key must not be blank");
        }
        this.token = token.strip();
    }

    @Override
    public String getToken() {
        return token;
    }
}
