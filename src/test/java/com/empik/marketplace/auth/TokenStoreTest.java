package com.empik.marketplace.auth;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenStoreTest {

    @TempDir
    Path dir;

    @Test
    void fileStoreSavesAndOverwrites() {
        FileTokenStore store = new FileTokenStore(dir.resolve("sub/key"));
        assertThat(store.load()).isEmpty();
        store.save("first");
        store.save("second");
        assertThat(store.load()).contains("second");
    }

    @Test
    void fileStoreIsOwnerOnlyAndLeavesNoTempFiles() throws Exception {
        Path file = dir.resolve("key");
        new FileTokenStore(file).save("secret");
        if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
            assertThat(Files.getPosixFilePermissions(file))
                    .containsExactlyInAnyOrder(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
        }
        try (var files = Files.list(dir)) {
            assertThat(files).containsExactly(file);
        }
    }

    @Test
    void aclCheckFlagsOtherPrincipalsGrantedAccess() {
        java.nio.file.attribute.UserPrincipal me = () -> "me";
        java.nio.file.attribute.UserPrincipal users = () -> "BUILTIN\\Users";
        var allowMe = java.nio.file.attribute.AclEntry.newBuilder()
                .setType(java.nio.file.attribute.AclEntryType.ALLOW).setPrincipal(me)
                .setPermissions(java.nio.file.attribute.AclEntryPermission.READ_DATA).build();
        var allowUsers = java.nio.file.attribute.AclEntry.newBuilder()
                .setType(java.nio.file.attribute.AclEntryType.ALLOW).setPrincipal(users)
                .setPermissions(java.nio.file.attribute.AclEntryPermission.READ_DATA).build();
        var denyUsers = java.nio.file.attribute.AclEntry.newBuilder()
                .setType(java.nio.file.attribute.AclEntryType.DENY).setPrincipal(users)
                .setPermissions(java.nio.file.attribute.AclEntryPermission.READ_DATA).build();

        assertThat(FileTokenStore.otherPrincipalsWithAccess(java.util.List.of(allowMe, denyUsers), me)).isEmpty();
        assertThat(FileTokenStore.otherPrincipalsWithAccess(java.util.List.of(allowMe, allowUsers), me))
                .containsExactly(users);
    }

    @Test
    void providerRejectsBlankKeyAndKeepsTheOldOne() {
        InMemoryTokenStore store = new InMemoryTokenStore("old");
        PersistedTokenProvider provider = new PersistedTokenProvider(store);
        assertThatThrownBy(() -> provider.saveToken(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThat(provider.getToken()).isEqualTo("old");
    }

    @Test
    void providerKeepsOldKeyWhenSaveFails() {
        TokenStore failing = new TokenStore() {
            @Override
            public Optional<String> load() {
                return Optional.of("old");
            }

            @Override
            public void save(String apiKey) {
                throw new IllegalStateException("disk full");
            }
        };
        PersistedTokenProvider provider = new PersistedTokenProvider(failing);
        assertThat(provider.getToken()).isEqualTo("old");
        assertThatThrownBy(() -> provider.saveToken("new")).isInstanceOf(IllegalStateException.class);
        assertThat(provider.getToken()).isEqualTo("old");
    }

    @Test
    void providerFailsClearlyWhenStoreIsEmpty() {
        PersistedTokenProvider provider = new PersistedTokenProvider(new InMemoryTokenStore());
        assertThatThrownBy(provider::getToken).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void jdbcStoreSavesUpdatesAndIsolatesKeys() {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        JdbcTokenStore shopA = new JdbcTokenStore(ds, "mirakl_token", "shop-a");
        JdbcTokenStore shopB = new JdbcTokenStore(ds, "mirakl_token", "shop-b");
        shopA.initTable();
        shopA.initTable();

        assertThat(shopA.load()).isEmpty();
        shopA.save("a1");
        shopA.save("a2");
        shopB.save("b1");
        assertThat(shopA.load()).contains("a2");
        assertThat(shopB.load()).contains("b1");
    }

    @Test
    void jdbcStoreRejectsUnsafeTableNames() {
        assertThatThrownBy(() -> new JdbcTokenStore(new JdbcDataSource(), "t; DROP TABLE x", "k"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
