package com.empik.marketplace.auth;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Keeps the key in memory only; it is lost on restart.
 */
public class InMemoryTokenStore implements TokenStore {

    private final AtomicReference<String> apiKey = new AtomicReference<>();

    public InMemoryTokenStore() {
    }

    public InMemoryTokenStore(String initialApiKey) {
        this.apiKey.set(initialApiKey);
    }

    @Override
    public Optional<String> load() {
        return Optional.ofNullable(apiKey.get());
    }

    @Override
    public void save(String apiKey) {
        this.apiKey.set(apiKey);
    }
}
