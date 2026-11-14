package com.shadowbase.service;

import com.shadowbase.model.QueryResult;
import com.shadowbase.model.ReplayEvent;
import com.shadowbase.model.ReplayMetricsSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ReplayerService {

    private static final Logger log = LoggerFactory.getLogger(ReplayerService.class);

    private final EnvironmentService environmentService;

    private final AtomicInteger totalReplayed = new AtomicInteger(0);
    private final AtomicInteger successCount = new AtomicInteger(0);
    private final AtomicInteger errorCount = new AtomicInteger(0);
    private final AtomicReference<String> latestError = new AtomicReference<>(null);
    private final AtomicReference<Instant> lastReplayedAt = new AtomicReference<>(null);
    private final Deque<ReplayEvent> recentEvents = new ConcurrentLinkedDeque<>();
    private static final int MAX_EVENTS = 100;

    public ReplayerService(EnvironmentService environmentService) {
        this.environmentService = environmentService;
    }

    public ReplayEvent replayQuery(String envId, String sql, String table, String op) {
        QueryResult result = environmentService.executeQuery(envId, sql);
        Instant now = Instant.now();
        lastReplayedAt.set(now);
        totalReplayed.incrementAndGet();

        String status;
        String errorMessage = null;

        if (result.isSuccess()) {
            status = "SUCCESS";
            successCount.incrementAndGet();
        } else {
            status = "ERROR";
            errorMessage = result.getErrorMessage();
            errorCount.incrementAndGet();
            latestError.set(errorMessage);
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

        recentEvents.addFirst(event);
        while (recentEvents.size() > MAX_EVENTS) {
            recentEvents.pollLast();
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
        int total = totalReplayed.get();
        int success = successCount.get();
        int err = errorCount.get();
        double errorRate = (total > 0) ? ((double) err / total) * 100.0 : 0.0;

        return new ReplayMetricsSummary(
                total,
                success,
                err,
                Math.round(errorRate * 10.0) / 10.0,
                lastReplayedAt.get(),
                latestError.get(),
                envId
        );
    }

    public List<ReplayEvent> getRecentEvents(String envId, int limit) {
        List<ReplayEvent> list = new ArrayList<>();
        for (ReplayEvent event : recentEvents) {
            if (envId == null || envId.equals(event.getEnvironmentId())) {
                list.add(event);
                if (list.size() >= limit) break;
            }
        }
        return list;
    }

    public void resetMetrics(String envId) {
        totalReplayed.set(0);
        successCount.set(0);
        errorCount.set(0);
        latestError.set(null);
        lastReplayedAt.set(null);
        recentEvents.removeIf(e -> envId == null || envId.equals(e.getEnvironmentId()));
    }
}
