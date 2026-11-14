package com.shadowbase.model;

import java.time.Instant;

public class ReplayMetricsSummary {
    private int totalReplayed;
    private int successCount;
    private int errorCount;
    private double errorRatePercent;
    private Instant lastReplayedAt;
    private String latestError;
    private String environmentId;

    public ReplayMetricsSummary() {
    }

    public ReplayMetricsSummary(int totalReplayed, int successCount, int errorCount,
                                double errorRatePercent, Instant lastReplayedAt, String latestError, String environmentId) {
        this.totalReplayed = totalReplayed;
        this.successCount = successCount;
        this.errorCount = errorCount;
        this.errorRatePercent = errorRatePercent;
        this.lastReplayedAt = lastReplayedAt;
        this.latestError = latestError;
        this.environmentId = environmentId;
    }

    public int getTotalReplayed() {
        return totalReplayed;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getErrorCount() {
        return errorCount;
    }

    public double getErrorRatePercent() {
        return errorRatePercent;
    }

    public Instant getLastReplayedAt() {
        return lastReplayedAt;
    }

    public String getLatestError() {
        return latestError;
    }

    public String getEnvironmentId() {
        return environmentId;
    }
}
