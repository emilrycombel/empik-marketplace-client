package com.empik.marketplace.auth;

/**
 * Supplies the API key sent in the {@code Authorization} header of every request.
 */
@FunctionalInterface
public interface TokenProvider {

    String getToken();
}
