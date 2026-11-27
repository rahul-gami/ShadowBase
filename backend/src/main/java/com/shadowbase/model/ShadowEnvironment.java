package com.shadowbase.model;

import java.time.Instant;
import java.util.List;

public class ShadowEnvironment {
    private String id;
    private String name;
    private String containerId;
    private String status; // INITIALIZING, READY, STOPPED, FAILED
    private String host;
    private int port;
    private String databaseName;
    private String username;
    private String password;
    private String jdbcUrl;
    private Instant createdAt;
    private List<String> tables;
    private boolean migrationApplied;
    private String lastMigrationError;
    private String initializationError;
    private List<MigrationRecord> migrationHistory = new java.util.ArrayList<>();

    public ShadowEnvironment() {
    }

    public ShadowEnvironment(String id, String name, String containerId, String status,
                             String host, int port, String databaseName, String username,
                             String password, String jdbcUrl, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.containerId = containerId;
        this.status = status;
        this.host = host;
        this.port = port;
        this.databaseName = databaseName;
        this.username = username;
        this.password = password;
        this.jdbcUrl = jdbcUrl;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getContainerId() {
        return containerId;
    }

    public void setContainerId(String containerId) {
        this.containerId = containerId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getDatabaseName() {
        return databaseName;
    }

    public void setDatabaseName(String databaseName) {
        this.databaseName = databaseName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    public void setJdbcUrl(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public List<String> getTables() {
        return tables;
    }

    public void setTables(List<String> tables) {
        this.tables = tables;
    }

    public boolean isMigrationApplied() {
        return migrationApplied;
    }

    public void setMigrationApplied(boolean migrationApplied) {
        this.migrationApplied = migrationApplied;
    }

    public String getLastMigrationError() {
        return lastMigrationError;
    }

    public void setLastMigrationError(String lastMigrationError) {
        this.lastMigrationError = lastMigrationError;
    }

    public String getInitializationError() {
        return initializationError;
    }

    public void setInitializationError(String initializationError) {
        this.initializationError = initializationError;
    }

    public List<MigrationRecord> getMigrationHistory() {
        return migrationHistory;
    }

    public void setMigrationHistory(List<MigrationRecord> migrationHistory) {
        this.migrationHistory = migrationHistory;
    }
}
