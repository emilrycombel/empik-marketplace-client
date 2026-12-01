package com.empik.marketplace;

import com.empik.marketplace.auth.FileTokenStore;
import com.empik.marketplace.auth.JdbcTokenStore;
import com.empik.marketplace.auth.PersistedTokenProvider;
import com.empik.marketplace.auth.StaticTokenProvider;
import com.empik.marketplace.auth.TokenProvider;
import com.empik.marketplace.auth.TokenStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.AnyNestedCondition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.nio.file.Path;

/**
 * Creates a {@link MiraklClient} when an API key source is configured: {@code empik.marketplace.api-key},
 * {@code empik.marketplace.api-key-file}, {@code empik.marketplace.token-store=jdbc}, or a {@link TokenStore} bean.
 * Without any of these the application starts normally and no client is created.
 */
@AutoConfiguration(afterName = "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
@EnableConfigurationProperties(MiraklClientProperties.class)
public class MiraklClientAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    @Conditional(ApiKeyConfiguredCondition.class)
    public TokenProvider miraklTokenProvider(MiraklClientProperties properties,
                                             ObjectProvider<TokenStore> tokenStore) {
        TokenStore store = tokenStore.getIfAvailable();
        if (store == null && "jdbc".equalsIgnoreCase(properties.tokenStore())) {
            throw new IllegalStateException(
                    "empik.marketplace.token-store=jdbc requires a DataSource bean (add spring-boot-starter-jdbc)");
        }
        if (store == null && StringUtils.hasText(properties.apiKeyFile())) {
            store = new FileTokenStore(Path.of(properties.apiKeyFile().strip()));
        }
        if (store != null) {
            PersistedTokenProvider provider = new PersistedTokenProvider(store);
            // Seed an empty store from the configured key. A stored key wins over configuration,
            // so a key rotated with saveToken(..) survives restarts.
            if (StringUtils.hasText(properties.apiKey()) && store.load().isEmpty()) {
                provider.saveToken(properties.apiKey());
            }
            return provider;
        }
        if (StringUtils.hasText(properties.apiKey())) {
            return new StaticTokenProvider(properties.apiKey());
        }
        throw new IllegalStateException("No Mirakl API key source configured");
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(TokenProvider.class)
    public MiraklClient miraklClient(MiraklClientProperties properties, TokenProvider tokenProvider) {
        if (!StringUtils.hasText(properties.baseUrl())) {
            throw new IllegalStateException("empik.marketplace.base-url must be set");
        }
        return MiraklClient.builder()
                .baseUrl(properties.baseUrl())
                .tokenProvider(tokenProvider)
                .connectTimeout(properties.connectTimeout())
                .readTimeout(properties.readTimeout())
                .maxRetries(properties.rateLimit().maxRetries())
                .initialRetryDelay(properties.rateLimit().initialDelay())
                .pageSize(properties.pagination().pageSize())
                .prefetchPages(properties.pagination().prefetchPages())
                .build();
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnBean(DataSource.class)
    @ConditionalOnProperty(prefix = "empik.marketplace", name = "token-store", havingValue = "jdbc")
    static class JdbcTokenStoreConfiguration {

        @Bean
        @ConditionalOnMissingBean(TokenStore.class)
        JdbcTokenStore miraklJdbcTokenStore(DataSource dataSource, MiraklClientProperties properties) {
            MiraklClientProperties.Jdbc jdbc = properties.jdbc();
            JdbcTokenStore store = new JdbcTokenStore(dataSource, jdbc.tableName(), jdbc.storeKey());
            if (jdbc.initTable()) {
                store.initTable();
            }
            return store;
        }
    }

    /** Matches when any source of an API key is configured. */
    static class ApiKeyConfiguredCondition extends AnyNestedCondition {

        ApiKeyConfiguredCondition() {
            super(ConfigurationPhase.REGISTER_BEAN);
        }

        @Conditional(ApiKeyPropertyCondition.class)
        static class ApiKeyProperty {
        }

        @ConditionalOnProperty(prefix = "empik.marketplace", name = "token-store", havingValue = "jdbc")
        static class JdbcStore {
        }

        @ConditionalOnBean(TokenStore.class)
        static class TokenStoreBean {
        }
    }

    /** Non-blank {@code api-key} or {@code api-key-file}; blank values do not count. */
    static class ApiKeyPropertyCondition implements Condition {

        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            var env = context.getEnvironment();
            return StringUtils.hasText(env.getProperty("empik.marketplace.api-key"))
                    || StringUtils.hasText(env.getProperty("empik.marketplace.api-key-file"));
        }
    }
}
