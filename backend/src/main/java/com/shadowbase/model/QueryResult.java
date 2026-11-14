package com.shadowbase.model;

import java.util.List;
import java.util.Map;

public class QueryResult {
    private boolean success;
    private String query;
    private int rowsAffected;
    private List<String> columns;
    private List<Map<String, Object>> rows;
    private long executionTimeMs;
    private String errorMessage;
    private String sqlState;
    private Integer errorCode;

    public static QueryResult success(String query, int rowsAffected, List<String> columns, List<Map<String, Object>> rows, long executionTimeMs) {
        QueryResult r = new QueryResult();
        r.success = true;
        r.query = query;
        r.rowsAffected = rowsAffected;
        r.columns = columns;
        r.rows = rows;
        r.executionTimeMs = executionTimeMs;
        return r;
    }

    public static QueryResult error(String query, String errorMessage, String sqlState, Integer errorCode, long executionTimeMs) {
        QueryResult r = new QueryResult();
        r.success = false;
        r.query = query;
        r.errorMessage = errorMessage;
        r.sqlState = sqlState;
        r.errorCode = errorCode;
        r.executionTimeMs = executionTimeMs;
        return r;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getQuery() {
        return query;
    }

    public int getRowsAffected() {
        return rowsAffected;
    }

    public List<String> getColumns() {
        return columns;
    }

    public List<Map<String, Object>> getRows() {
        return rows;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public String getSqlState() {
        return sqlState;
    }

    public Integer getErrorCode() {
        return errorCode;
    }
}
