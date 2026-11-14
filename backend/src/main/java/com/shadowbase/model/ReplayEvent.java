package com.shadowbase.model;

import java.time.Instant;

public class ReplayEvent {
    private String id;
    private String environmentId;
    private String table;
    private String operation;
    private String sql;
    private Instant timestamp;
    private String status; // SUCCESS, ERROR
    private long executionTimeMs;
    private String errorMessage;

    public ReplayEvent() {
    }

    public ReplayEvent(String id, String environmentId, String table, String operation,
                       String sql, Instant timestamp, String status, long executionTimeMs, String errorMessage) {
        this.id = id;
        this.environmentId = environmentId;
        this.table = table;
        this.operation = operation;
        this.sql = sql;
        this.timestamp = timestamp;
        this.status = status;
        this.executionTimeMs = executionTimeMs;
        this.errorMessage = errorMessage;
    }

    public String getId() {
        return id;
    }

    public String getEnvironmentId() {
        return environmentId;
    }

    public String getTable() {
        return table;
    }

    public String getOperation() {
        return operation;
    }

    public String getSql() {
        return sql;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getStatus() {
        return status;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
