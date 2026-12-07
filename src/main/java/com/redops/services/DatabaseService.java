package com.redops.services;

import com.redops.config.AppConfig;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseService implements AutoCloseable {
    private final HikariDataSource dataSource;

    private DatabaseService(HikariDataSource dataSource) {
        this.dataSource = dataSource;
    }

    public static DatabaseService createIfEnabled() {
        AppConfig config = AppConfig.get();
        if (!config.dbEnabled()) return null;

        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(config.dbUrl());
        hikari.setUsername(config.dbUser());
        hikari.setPassword(config.dbPassword());
        hikari.setMaximumPoolSize(5);
        hikari.setPoolName("RedOpsPool");
        return new DatabaseService(new HikariDataSource(hikari));
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public boolean ping() {
        if (dataSource == null) return false;
        try (Connection connection = getConnection()) {
            return connection.isValid(3);
        } catch (SQLException exception) {
            return false;
        }
    }

    @Override
    public void close() {
        if (dataSource != null) dataSource.close();
    }
}
