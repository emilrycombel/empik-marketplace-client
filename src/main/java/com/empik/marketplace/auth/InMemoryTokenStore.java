package com.empik.marketplace.auth;

import java.util.concurrent.atomic.AtomicReference;

public class InMemoryTokenStore implements TokenStore {

    private final AtomicReference<String> apiKey = new AtomicReference<>();

    public InMemoryTokenStore() {
    }

    public InMemoryTokenStore(String initialApiKey) {
        this.apiKey.set(initialApiKey);
    }

    @Override
    public String getApiKey() {
        return apiKey.get();
    }

    @Override
    public void storeApiKey(String apiKey) {
        this.apiKey.set(apiKey);
    }
}
