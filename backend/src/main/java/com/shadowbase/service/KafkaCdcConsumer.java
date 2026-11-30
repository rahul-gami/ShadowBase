package com.shadowbase.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Service
@ConditionalOnProperty(name = "shadowbase.kafka.enabled", havingValue = "true", matchIfMissing = false)
public class KafkaCdcConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaCdcConsumer.class);

    private final ReplayerService replayerService;
    private final EnvironmentService environmentService;
    private final ObjectMapper objectMapper;

    @Value("${shadowbase.kafka.target-env-id:}")
    private String configuredTargetEnvId;

    @Autowired
    public KafkaCdcConsumer(ReplayerService replayerService, EnvironmentService environmentService) {
        this(replayerService, environmentService, new ObjectMapper());
    }

    public KafkaCdcConsumer(ReplayerService replayerService, EnvironmentService environmentService, ObjectMapper objectMapper) {
        this.replayerService = replayerService;
        this.environmentService = environmentService;
        this.objectMapper = objectMapper;
    }

    public void setConfiguredTargetEnvId(String configuredTargetEnvId) {
        this.configuredTargetEnvId = configuredTargetEnvId;
    }

    @KafkaListener(topics = {"shadowbase.public.users", "shadowbase.public.user_profiles"}, groupId = "shadowbase-replayer-group")
    public void consumeCdcEvent(String message) {
        try {
            JsonNode root = objectMapper.readTree(message);
            JsonNode payload = root.has("payload") ? root.get("payload") : root;

            if (payload == null || !payload.has("op")) {
                return;
            }

            String op = payload.get("op").asText(); // 'c' (create), 'r' (read/snapshot), 'u' (update), 'd' (delete)
            JsonNode source = payload.get("source");
            String rawTable = (source != null && source.has("table")) ? source.get("table").asText() : "unknown";
            String table = sanitizeIdentifier(rawTable);

            String generatedSql = buildSqlFromCdc(table, op, payload.get("before"), payload.get("after"));
            if (generatedSql == null || generatedSql.isBlank()) {
                return;
            }

            String opName = switch (op) {
                case "c" -> "INSERT";
                case "r" -> "SNAPSHOT_INSERT";
                case "u" -> "UPDATE";
                case "d" -> "DELETE";
                default -> "CDC_REPLAY";
            };

            List<String> targetEnvIds = resolveTargetEnvironments();
            if (targetEnvIds.isEmpty()) {
                log.debug("CDC event received for table {}, but no matching shadow environment is available to replay to.", table);
                return;
            }

            for (String envId : targetEnvIds) {
                replayerService.replayQuery(envId, generatedSql, table, opName);
            }

        } catch (Exception e) {
            log.error("Failed to parse and replay CDC event: {}", e.getMessage(), e);
        }
    }

    public List<String> resolveTargetEnvironments() {
        if (configuredTargetEnvId != null && !configuredTargetEnvId.trim().isEmpty()) {
            return environmentService.listEnvironments().stream()
                    .filter(e -> configuredTargetEnvId.trim().equalsIgnoreCase(e.getId()) && "READY".equalsIgnoreCase(e.getStatus()))
                    .map(e -> e.getId())
                    .toList();
        }

        // Default: replay to all READY shadow environments
        return environmentService.listEnvironments().stream()
                .filter(e -> "READY".equalsIgnoreCase(e.getStatus()))
                .map(e -> e.getId())
                .toList();
    }

    public String buildSqlFromCdc(String table, String op, JsonNode before, JsonNode after) {
        String safeTable = sanitizeIdentifier(table);
        if (safeTable == null || safeTable.isBlank()) {
            return null;
        }

        // 'c' = Create/Insert, 'r' = Snapshot Read
        if (("c".equals(op) || "r".equals(op)) && after != null && after.isObject() && !after.isEmpty()) {
            StringBuilder cols = new StringBuilder();
            StringBuilder vals = new StringBuilder();
            boolean hasId = after.hasNonNull("id");
            Iterator<Map.Entry<String, JsonNode>> fields = after.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> f = fields.next();
                String col = sanitizeIdentifier(f.getKey());
                if (cols.length() > 0) cols.append(", ");
                cols.append(col);
                if (vals.length() > 0) vals.append(", ");
                vals.append(formatSqlValue(col, f.getValue()));
            }
            String conflictClause = hasId ? " ON CONFLICT (id) DO NOTHING" : "";
            return String.format("INSERT INTO %s (%s) VALUES (%s)%s", safeTable, cols, vals, conflictClause);
        } else if ("u".equals(op) && after != null && after.isObject() && !after.isEmpty()) {
            StringBuilder sets = new StringBuilder();
            Iterator<Map.Entry<String, JsonNode>> fields = after.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> f = fields.next();
                String col = sanitizeIdentifier(f.getKey());
                if (!"id".equalsIgnoreCase(col)) {
                    if (sets.length() > 0) sets.append(", ");
                    sets.append(col).append(" = ").append(formatSqlValue(col, f.getValue()));
                }
            }

            if (sets.length() == 0) {
                return null; // Nothing to update
            }

            String whereClause = buildWhereClause(safeTable, before, after);
            if (whereClause == null) {
                log.warn("Cannot construct safe WHERE clause for CDC UPDATE on table {}", safeTable);
                return null;
            }
            return String.format("UPDATE %s SET %s WHERE %s", safeTable, sets, whereClause);
        } else if ("d".equals(op) && (before != null || after != null)) {
            String whereClause = buildWhereClause(safeTable, before, after);
            if (whereClause == null) {
                log.warn("Cannot construct safe WHERE clause for CDC DELETE on table {}", safeTable);
                return null;
            }
            return String.format("DELETE FROM %s WHERE %s", safeTable, whereClause);
        }
        return null;
    }

    private String buildWhereClause(String table, JsonNode before, JsonNode after) {
        // Priority 1: Check 'id' column in before or after
        if (before != null && before.hasNonNull("id")) {
            return "id = " + formatSqlValue(before.get("id"));
        }
        if (after != null && after.hasNonNull("id")) {
            return "id = " + formatSqlValue(after.get("id"));
        }

        // Priority 2: Use matching composite keys from before
        JsonNode candidate = (before != null && before.isObject() && !before.isEmpty()) ? before : after;
        if (candidate != null && candidate.isObject() && !candidate.isEmpty()) {
            StringBuilder where = new StringBuilder();
            Iterator<Map.Entry<String, JsonNode>> fields = candidate.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> f = fields.next();
                if (f.getValue() != null && !f.getValue().isNull()) {
                    if (where.length() > 0) where.append(" AND ");
                    where.append(sanitizeIdentifier(f.getKey())).append(" = ").append(formatSqlValue(f.getValue()));
                }
            }
            if (where.length() > 0) {
                return where.toString();
            }
        }

        return null;
    }

    private String sanitizeIdentifier(String identifier) {
        if (identifier == null) return "unknown";
        // Allow alphanumeric and underscore only to prevent SQL injection in identifier positions
        return identifier.replaceAll("[^a-zA-Z0-9_]", "");
    }

    private String formatSqlValue(JsonNode node) {
        return formatSqlValue(null, node);
    }

    private String formatSqlValue(String columnName, JsonNode node) {
        if (node == null || node.isNull()) {
            return "NULL";
        }
        if (node.isBoolean()) {
            return node.asBoolean() ? "TRUE" : "FALSE";
        }
        if (node.isNumber()) {
            if (columnName != null && (columnName.endsWith("_at") || columnName.contains("timestamp")) && node.isIntegralNumber()) {
                long raw = node.asLong();
                // Debezium MicroTimestamp (microseconds since epoch) vs epoch millis
                Instant instant = raw > 1_000_000_000_000_000L
                        ? Instant.ofEpochSecond(raw / 1_000_000L, (raw % 1_000_000L) * 1_000L)
                        : Instant.ofEpochMilli(raw);
                return "'" + instant.toString() + "'";
            }
            return node.asText();
        }
        // String or other types: escape single quotes
        return "'" + node.asText().replace("'", "''") + "'";
    }
}
