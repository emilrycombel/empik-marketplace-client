package com.empik.marketplace;

import com.empik.marketplace.auth.InMemoryTokenStore;
import com.empik.marketplace.auth.JdbcTokenStore;
import com.empik.marketplace.auth.PersistedTokenProvider;
import com.empik.marketplace.auth.StaticTokenProvider;
import com.empik.marketplace.auth.TokenProvider;
import com.empik.marketplace.auth.TokenStore;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MiraklClientAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(MiraklClientAutoConfiguration.class));

    @TempDir
    Path dir;

    @Test
    void startsWithoutAnyConfigurationAndCreatesNoClient() {
        runner.run(ctx -> {
            assertThat(ctx).hasNotFailed();
            assertThat(ctx).doesNotHaveBean(MiraklClient.class);
        });
    }

    @Test
    void blankKeyDoesNotActivateTheClient() {
        runner.withPropertyValues("empik.marketplace.api-key= ", "empik.marketplace.base-url=https://x")
                .run(ctx -> assertThat(ctx).hasNotFailed().doesNotHaveBean(MiraklClient.class));
    }

    @Test
    void createsClientFromApiKeyProperty() {
        runner.withPropertyValues("empik.marketplace.api-key=abc", "empik.marketplace.base-url=https://marketplace.empik.com")
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(MiraklClient.class);
                    assertThat(ctx.getBean(TokenProvider.class)).isInstanceOf(StaticTokenProvider.class);
                });
    }

    @Test
    void missingBaseUrlFailsAtStartup() {
        runner.withPropertyValues("empik.marketplace.api-key=abc")
                .run(ctx -> assertThat(ctx).hasFailed());
    }

    @Test
    void keepsDefaultsWhenOnlyOneNestedValueIsSet() {
        runner.withPropertyValues("empik.marketplace.rate-limit.max-retries=0")
                .run(ctx -> {
                    MiraklClientProperties p = ctx.getBean(MiraklClientProperties.class);
                    assertThat(p.rateLimit().maxRetries()).isZero();
                    assertThat(p.rateLimit().initialDelay()).hasSeconds(1);
                    assertThat(p.pagination().pageSize()).isEqualTo(50);
                    assertThat(p.pagination().prefetchPages()).isEqualTo(2);
                    assertThat(p.readTimeout()).hasSeconds(30);
                    assertThat(p.jdbc().tableName()).isEqualTo("mirakl_token");
                });
    }

    @Test
    void apiKeyFileSeedsAndReusesThePersistedKey() throws Exception {
        Path file = dir.resolve("key");
        runner.withPropertyValues("empik.marketplace.api-key=first", "empik.marketplace.api-key-file=" + file,
                        "empik.marketplace.base-url=https://x")
                .run(ctx -> assertThat(ctx.getBean(TokenProvider.class).getToken()).isEqualTo("first"));
        assertThat(Files.readString(file)).isEqualTo("first");

        // A stored key wins over configuration, so a rotated key survives restarts.
        Files.writeString(file, "rotated");
        runner.withPropertyValues("empik.marketplace.api-key=first", "empik.marketplace.api-key-file=" + file,
                        "empik.marketplace.base-url=https://x")
                .run(ctx -> assertThat(ctx.getBean(TokenProvider.class).getToken()).isEqualTo("rotated"));
    }

    @Test
    void userTokenStoreTakesPrecedence() {
        runner.withBean(TokenStore.class, () -> new InMemoryTokenStore("from-bean"))
                .withPropertyValues("empik.marketplace.base-url=https://x")
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(MiraklClient.class);
                    assertThat(ctx.getBean(TokenProvider.class)).isInstanceOf(PersistedTokenProvider.class);
                    assertThat(ctx.getBean(TokenProvider.class).getToken()).isEqualTo("from-bean");
                });
    }

    @Test
    void jdbcStoreCreatesItsTableAndStoresTheKey() {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        runner.withBean(DataSource.class, () -> ds)
                .withPropertyValues("empik.marketplace.token-store=jdbc", "empik.marketplace.jdbc.store-key=shop-1",
                        "empik.marketplace.api-key=seed", "empik.marketplace.base-url=https://x")
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(JdbcTokenStore.class).hasSingleBean(MiraklClient.class);
                    assertThat(ctx.getBean(TokenStore.class).load()).contains("seed");
                });
    }

    @Test
    void jdbcStoreWithoutDataSourceFailsEvenWhenAKeyIsConfigured() {
        runner.withPropertyValues("empik.marketplace.token-store=jdbc", "empik.marketplace.api-key=abc",
                        "empik.marketplace.base-url=https://x")
                .run(ctx -> assertThat(ctx).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("DataSource"));
    }

    @Test
    void jdbcStoreWithoutDataSourceFailsClearly() {
        runner.withPropertyValues("empik.marketplace.token-store=jdbc", "empik.marketplace.base-url=https://x")
                .run(ctx -> assertThat(ctx).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("DataSource"));
    }
}
