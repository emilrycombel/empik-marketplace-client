package com.empik.marketplace;

import com.empik.marketplace.auth.ApiKeyAuthenticator;
import com.empik.marketplace.auth.InMemoryTokenStore;
import com.empik.marketplace.auth.TokenStore;
import com.empik.marketplace.competition.CompetitionClient;
import com.empik.marketplace.exception.MiraklResponseErrorHandler;
import com.empik.marketplace.message.MessageClient;
import com.empik.marketplace.offer.OfferClient;
import com.empik.marketplace.order.OrderClient;
import com.empik.marketplace.product.ProductClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

@AutoConfiguration
@EnableConfigurationProperties(MiraklClientProperties.class)
public class MiraklClientAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public TokenStore tokenStore(MiraklClientProperties properties) {
        return new InMemoryTokenStore(properties.apiKey());
    }

    @Bean
    @ConditionalOnMissingBean
    public ApiKeyAuthenticator apiKeyAuthenticator(TokenStore tokenStore) {
        return new ApiKeyAuthenticator(tokenStore);
    }

    @Bean
    @ConditionalOnMissingBean(name = "miraklRestClient")
    public RestClient miraklRestClient(MiraklClientProperties properties,
                                       ApiKeyAuthenticator apiKeyAuthenticator,
                                       ObjectMapper objectMapper) {
        return RestClient.builder()
                .baseUrl(properties.baseUrl() + "/api")
                .requestInterceptor(apiKeyAuthenticator)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultStatusHandler(new MiraklResponseErrorHandler(objectMapper))
                .build();
    }

    @Bean
    @ConditionalOnMissingBean
    public ProductClient productClient(RestClient miraklRestClient, MiraklClientProperties properties) {
        return new ProductClient(miraklRestClient, properties.pageSize());
    }

    @Bean
    @ConditionalOnMissingBean
    public OfferClient offerClient(RestClient miraklRestClient, MiraklClientProperties properties) {
        return new OfferClient(miraklRestClient, properties.pageSize());
    }

    @Bean
    @ConditionalOnMissingBean
    public OrderClient orderClient(RestClient miraklRestClient, MiraklClientProperties properties) {
        return new OrderClient(miraklRestClient, properties.pageSize());
    }

    @Bean
    @ConditionalOnMissingBean
    public MessageClient messageClient(RestClient miraklRestClient, MiraklClientProperties properties) {
        return new MessageClient(miraklRestClient, properties.pageSize());
    }

    @Bean
    @ConditionalOnMissingBean
    public CompetitionClient competitionClient(RestClient miraklRestClient, MiraklClientProperties properties) {
        return new CompetitionClient(miraklRestClient, properties.pageSize());
    }

    @Bean
    @ConditionalOnMissingBean
    public MiraklClient miraklClient(ProductClient productClient, OfferClient offerClient,
                                     OrderClient orderClient, MessageClient messageClient,
                                     CompetitionClient competitionClient) {
        return new MiraklClient(productClient, offerClient, orderClient, messageClient, competitionClient);
    }
}
