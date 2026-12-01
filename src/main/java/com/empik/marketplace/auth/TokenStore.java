package com.empik.marketplace.auth;

import java.util.Optional;

/**
 * Persists the Mirakl API key so it can be reused across restarts.
 * Register your own implementation as a Spring bean to replace the built-in stores.
 */
public interface TokenStore {

    /** The stored key, or empty when nothing has been stored yet. */
    Optional<String> load();

    /** Stores the key, replacing any previous one. */
    void save(String apiKey);
}
