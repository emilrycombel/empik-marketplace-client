package com.empik.marketplace;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "empik.marketplace")
public record MiraklClientProperties(
        String baseUrl,
        String apiKey,
        int pageSize
) {
    public MiraklClientProperties {
        if (pageSize <= 0) {
            pageSize = 50;
        }
    }
}
