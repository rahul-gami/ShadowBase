package com.shadowbase.model;

import java.time.Instant;
import java.util.List;

public class EnvironmentResponseDto {
    private String id;
    private String name;
    private String containerId;
    private String status; // INITIALIZING, READY, FAILED, STOPPING, STOPPED
    private String host;
    private int port;
    private String databaseName;
    private Instant createdAt;
    private List<String> tables;
    private boolean migrationApplied;
    private String lastMigrationError;
    private String initializationError;
    private List<MigrationRecord> migrationHistory = new java.util.ArrayList<>();

    public EnvironmentResponseDto() {
    }

    public static EnvironmentResponseDto fromEntity(ShadowEnvironment env) {
        if (env == null) return null;
        EnvironmentResponseDto dto = new EnvironmentResponseDto();
        dto.setId(env.getId());
        dto.setName(env.getName());
        dto.setContainerId(env.getContainerId());
        dto.setStatus(env.getStatus());
        dto.setHost(env.getHost());
        dto.setPort(env.getPort());
        dto.setDatabaseName(env.getDatabaseName());
        dto.setCreatedAt(env.getCreatedAt());
        dto.setTables(env.getTables());
        dto.setMigrationApplied(env.isMigrationApplied());
        dto.setLastMigrationError(env.getLastMigrationError());
        dto.setInitializationError(env.getInitializationError());
        dto.setMigrationHistory(env.getMigrationHistory() != null ? new java.util.ArrayList<>(env.getMigrationHistory()) : new java.util.ArrayList<>());
        return dto;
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
