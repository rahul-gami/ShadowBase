package com.shadowbase.model;

import java.time.Instant;

public class MigrationRecord {
    private String id;
    private Instant executedAt;
    private String query;
    private long durationMs;
    private boolean success;
    private String errorMessage;

    public MigrationRecord() {
    }

    public MigrationRecord(String id, Instant executedAt, String query, long durationMs, boolean success, String errorMessage) {
        this.id = id;
        this.executedAt = executedAt;
        this.query = query;
        this.durationMs = durationMs;
        this.success = success;
        this.errorMessage = errorMessage;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Instant getExecutedAt() {
        return executedAt;
    }

    public void setExecutedAt(Instant executedAt) {
        this.executedAt = executedAt;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
