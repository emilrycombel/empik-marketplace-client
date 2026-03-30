package com.empik.marketplace.auth;

public interface TokenStore {

    String getApiKey();

    void storeApiKey(String apiKey);
}
