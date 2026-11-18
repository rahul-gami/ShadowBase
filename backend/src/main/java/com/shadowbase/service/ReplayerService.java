package com.shadowbase.service;

import com.shadowbase.model.QueryResult;
import com.shadowbase.model.ReplayEvent;
import com.shadowbase.model.ReplayMetricsSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ReplayerService {

    private static final Logger log = LoggerFactory.getLogger(ReplayerService.class);
    private static final int MAX_EVENTS_PER_ENV = 100;

    private final EnvironmentService environmentService;

    private static class EnvMetricsTracker {
        final AtomicInteger totalReplayed = new AtomicInteger(0);
        final AtomicInteger successCount = new AtomicInteger(0);
        final AtomicInteger errorCount = new AtomicInteger(0);
        final AtomicReference<String> latestError = new AtomicReference<>(null);
        final AtomicReference<Instant> lastReplayedAt = new AtomicReference<>(null);
        final Deque<ReplayEvent> events = new ConcurrentLinkedDeque<>();
    }

    private final Map<String, EnvMetricsTracker> metricsByEnv = new ConcurrentHashMap<>();

    public ReplayerService(EnvironmentService environmentService) {
        this.environmentService = environmentService;
    }

    private EnvMetricsTracker getTracker(String envId) {
        String key = (envId != null && !envId.trim().isEmpty()) ? envId.trim() : "default";
        return metricsByEnv.computeIfAbsent(key, k -> new EnvMetricsTracker());
    }

    public ReplayEvent replayQuery(String envId, String sql, String table, String op) {
        QueryResult result = environmentService.executeQuery(envId, sql);
        Instant now = Instant.now();

        EnvMetricsTracker tracker = getTracker(envId);
        tracker.lastReplayedAt.set(now);
        tracker.totalReplayed.incrementAndGet();

        String status;
        String errorMessage = null;

        if (result.isSuccess()) {
            status = "SUCCESS";
            tracker.successCount.incrementAndGet();
        } else {
            status = "ERROR";
            errorMessage = result.getErrorMessage();
            tracker.errorCount.incrementAndGet();
            tracker.latestError.set(errorMessage);
        }

        ReplayEvent event = new ReplayEvent(
                UUID.randomUUID().toString().substring(0, 8),
                envId,
                table,
                op,
                sql,
                now,
                status,
                result.getExecutionTimeMs(),
                errorMessage
        );

        tracker.events.addFirst(event);
        while (tracker.events.size() > MAX_EVENTS_PER_ENV) {
            tracker.events.pollLast();
        }

        return event;
    }

    public List<ReplayEvent> simulateTraffic(String envId, int count) {
        List<ReplayEvent> generated = new ArrayList<>();
        Random random = new Random();

        for (int i = 0; i < count; i++) {
            int scenario = random.nextInt(5);
            String sql;
            String table;
            String op;

            switch (scenario) {
                case 0: {
                    String username = "prod_user_" + UUID.randomUUID().toString().substring(0, 6);
                    sql = "INSERT INTO users (username, email, status) VALUES ('" + username + "', '" + username + "@test.com', 'ACTIVE')";
                    table = "users";
                    op = "INSERT";
                    break;
                }
                case 1: {
                    sql = "SELECT id, username, email FROM users WHERE status = 'ACTIVE' LIMIT 5";
                    table = "users";
                    op = "SELECT";
                    break;
                }
                case 2: {
                    sql = "INSERT INTO user_profiles (user_id, first_name, last_name, phone, address, bio) VALUES (1, 'Replay', 'User', '+1-555-8888', 'Prod Lane', 'CDC Replay Stream')";
                    table = "user_profiles";
                    op = "INSERT";
                    break;
                }
                case 3: {
                    sql = "SELECT * FROM user_profiles WHERE user_id = 1";
                    table = "user_profiles";
                    op = "SELECT";
                    break;
                }
                case 4:
                default: {
                    sql = "UPDATE user_profiles SET bio = 'Updated by production traffic at " + System.currentTimeMillis() + "' WHERE id = 1";
                    table = "user_profiles";
                    op = "UPDATE";
                    break;
                }
            }

            ReplayEvent event = replayQuery(envId, sql, table, op);
            generated.add(event);
        }

        return generated;
    }

    public ReplayMetricsSummary getMetrics(String envId) {
        if (envId != null && !envId.trim().isEmpty()) {
            EnvMetricsTracker tracker = metricsByEnv.get(envId.trim());
            if (tracker == null) {
                return new ReplayMetricsSummary(0, 0, 0, 0.0, null, null, envId);
            }
            int total = tracker.totalReplayed.get();
            int success = tracker.successCount.get();
            int err = tracker.errorCount.get();
            double errorRate = (total > 0) ? ((double) err / total) * 100.0 : 0.0;
            return new ReplayMetricsSummary(
                    total,
                    success,
                    err,
                    Math.round(errorRate * 10.0) / 10.0,
                    tracker.lastReplayedAt.get(),
                    tracker.latestError.get(),
                    envId
            );
        }

        // Aggregate across all environments if envId is not specified
        int aggTotal = 0;
        int aggSuccess = 0;
        int aggErrors = 0;
        Instant latestTime = null;
        String latestErr = null;

        for (EnvMetricsTracker t : metricsByEnv.values()) {
            aggTotal += t.totalReplayed.get();
            aggSuccess += t.successCount.get();
            aggErrors += t.errorCount.get();
            Instant tTime = t.lastReplayedAt.get();
            if (tTime != null && (latestTime == null || tTime.isAfter(latestTime))) {
                latestTime = tTime;
            }
            if (t.latestError.get() != null) {
                latestErr = t.latestError.get();
            }
        }

        double errorRate = (aggTotal > 0) ? ((double) aggErrors / aggTotal) * 100.0 : 0.0;
        return new ReplayMetricsSummary(
                aggTotal,
                aggSuccess,
                aggErrors,
                Math.round(errorRate * 10.0) / 10.0,
                latestTime,
                latestErr,
                "all"
        );
    }

    public List<ReplayEvent> getRecentEvents(String envId, int limit) {
        if (envId != null && !envId.trim().isEmpty()) {
            EnvMetricsTracker tracker = metricsByEnv.get(envId.trim());
            if (tracker == null) return Collections.emptyList();
            List<ReplayEvent> list = new ArrayList<>();
            for (ReplayEvent e : tracker.events) {
                list.add(e);
                if (list.size() >= limit) break;
            }
            return list;
        }

        // Merge and sort events across all environments
        List<ReplayEvent> all = new ArrayList<>();
        for (EnvMetricsTracker t : metricsByEnv.values()) {
            all.addAll(t.events);
        }
        all.sort((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()));
        return all.stream().limit(limit).toList();
    }

    public void resetMetrics(String envId) {
        if (envId != null && !envId.trim().isEmpty()) {
            metricsByEnv.remove(envId.trim());
        } else {
            metricsByEnv.clear();
        }
    }
}
