package com.empik.marketplace.auth;

/**
 * Reads the API key from a {@link TokenStore} and caches it.
 * Use {@link #saveToken(String)} to rotate the key; the cache is only updated once the store has saved it.
 */
public final class PersistedTokenProvider implements TokenProvider {

    private final TokenStore store;
    private final Object lock = new Object();
    private volatile String cached;

    public PersistedTokenProvider(TokenStore store) {
        if (store == null) {
            throw new IllegalArgumentException("store must not be null");
        }
        this.store = store;
    }

    @Override
    public String getToken() {
        String token = cached;
        if (token != null) {
            return token;
        }
        synchronized (lock) {
            if (cached == null) {
                cached = store.load()
                        .filter(t -> !t.isBlank())
                        .orElseThrow(() -> new IllegalStateException("No Mirakl API key stored"));
            }
            return cached;
        }
    }

    /** Stores a new key and starts using it for subsequent requests. */
    public void saveToken(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("API key must not be blank");
        }
        String stripped = token.strip();
        synchronized (lock) {
            store.save(stripped);
            cached = stripped;
        }
    }

    /** Drops the cached key so the next request reloads it from the store. */
    public void invalidate() {
        synchronized (lock) {
            cached = null;
        }
    }
}
