package com.empik.marketplace.auth;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Stores the key in a database table {@code (store_key, token, updated_at)}.
 * {@code storeKey} lets several shops share one table. Uses portable SQL (UPDATE, then INSERT).
 */
public class JdbcTokenStore implements TokenStore {

    private static final Pattern TABLE_NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)?");

    private final DataSource dataSource;
    private final String table;
    private final String storeKey;

    public JdbcTokenStore(DataSource dataSource, String tableName, String storeKey) {
        if (dataSource == null) {
            throw new IllegalArgumentException("dataSource must not be null");
        }
        if (tableName == null || !TABLE_NAME.matcher(tableName).matches()) {
            throw new IllegalArgumentException("Invalid table name: " + tableName);
        }
        if (storeKey == null || storeKey.isBlank()) {
            throw new IllegalArgumentException("storeKey must not be blank");
        }
        this.dataSource = dataSource;
        this.table = tableName;
        this.storeKey = storeKey;
    }

    /** Creates the table when it does not exist yet. */
    public void initTable() {
        String ddl = "CREATE TABLE IF NOT EXISTS " + table + " ("
                + "store_key VARCHAR(100) NOT NULL PRIMARY KEY, "
                + "token VARCHAR(4000) NOT NULL, "
                + "updated_at TIMESTAMP NOT NULL)";
        try (Connection c = dataSource.getConnection(); Statement s = c.createStatement()) {
            s.execute(ddl);
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot create token table " + table, e);
        }
    }

    @Override
    public Optional<String> load() {
        String sql = "SELECT token FROM " + table + " WHERE store_key = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, storeKey);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String token = rs.getString(1);
                    return token == null || token.isBlank() ? Optional.empty() : Optional.of(token);
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot load API key from " + table, e);
        }
    }

    @Override
    public void save(String apiKey) {
        try (Connection c = dataSource.getConnection()) {
            boolean autoCommit = c.getAutoCommit();
            // Autocommit, so a failed INSERT does not abort the transaction (e.g. on PostgreSQL).
            c.setAutoCommit(true);
            try {
                if (update(c, apiKey) == 0) {
                    try {
                        insert(c, apiKey);
                    } catch (SQLException e) {
                        // Another instance inserted the row first: update it instead.
                        if (e.getSQLState() != null && e.getSQLState().startsWith("23")) {
                            update(c, apiKey);
                        } else {
                            throw e;
                        }
                    }
                }
            } finally {
                c.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot save API key to " + table, e);
        }
    }

    private int update(Connection c, String apiKey) throws SQLException {
        String sql = "UPDATE " + table + " SET token = ?, updated_at = ? WHERE store_key = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, apiKey);
            ps.setTimestamp(2, Timestamp.from(Instant.now()));
            ps.setString(3, storeKey);
            return ps.executeUpdate();
        }
    }

    private void insert(Connection c, String apiKey) throws SQLException {
        String sql = "INSERT INTO " + table + " (store_key, token, updated_at) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, storeKey);
            ps.setString(2, apiKey);
            ps.setTimestamp(3, Timestamp.from(Instant.now()));
            ps.executeUpdate();
        }
    }
}
