package com.shadowbase.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.Iterator;
import java.util.Map;

@Service
@ConditionalOnProperty(name = "shadowbase.kafka.enabled", havingValue = "true", matchIfMissing = false)
public class KafkaCdcConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaCdcConsumer.class);

    private final ReplayerService replayerService;
    private final EnvironmentService environmentService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public KafkaCdcConsumer(ReplayerService replayerService, EnvironmentService environmentService) {
        this.replayerService = replayerService;
        this.environmentService = environmentService;
    }

    @KafkaListener(topics = {"shadowbase.public.users", "shadowbase.public.user_profiles"}, groupId = "shadowbase-replayer-group")
    public void consumeCdcEvent(String message) {
        try {
            JsonNode root = objectMapper.readTree(message);
            JsonNode payload = root.has("payload") ? root.get("payload") : root;

            if (payload == null || !payload.has("op")) {
                return;
            }

            String op = payload.get("op").asText(); // 'c' (create), 'u' (update), 'd' (delete), 'r' (read)
            JsonNode source = payload.get("source");
            String table = (source != null && source.has("table")) ? source.get("table").asText() : "unknown";

            String activeEnvId = environmentService.listEnvironments().stream()
                    .filter(e -> "READY".equalsIgnoreCase(e.getStatus()))
                    .map(e -> e.getId())
                    .findFirst()
                    .orElse(null);

            if (activeEnvId == null) {
                log.debug("CDC event received for table {}, but no active shadow environment is running to replay to.", table);
                return;
            }

            String generatedSql = buildSqlFromCdc(table, op, payload.get("before"), payload.get("after"));
            if (generatedSql != null) {
                String opName = switch (op) {
                    case "c" -> "INSERT";
                    case "u" -> "UPDATE";
                    case "d" -> "DELETE";
                    default -> "CDC_REPLAY";
                };
                replayerService.replayQuery(activeEnvId, generatedSql, table, opName);
            }

        } catch (Exception e) {
            log.error("Failed to parse and replay CDC event: {}", e.getMessage(), e);
        }
    }

    private String buildSqlFromCdc(String table, String op, JsonNode before, JsonNode after) {
        if ("c".equals(op) && after != null) {
            StringBuilder cols = new StringBuilder();
            StringBuilder vals = new StringBuilder();
            Iterator<Map.Entry<String, JsonNode>> fields = after.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> f = fields.next();
                if (cols.length() > 0) cols.append(", ");
                cols.append(f.getKey());
                if (vals.length() > 0) vals.append(", ");
                vals.append("'").append(f.getValue().asText().replace("'", "''")).append("'");
            }
            return String.format("INSERT INTO %s (%s) VALUES (%s)", table, cols, vals);
        } else if ("u".equals(op) && after != null) {
            StringBuilder sets = new StringBuilder();
            Iterator<Map.Entry<String, JsonNode>> fields = after.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> f = fields.next();
                if (!"id".equals(f.getKey())) {
                    if (sets.length() > 0) sets.append(", ");
                    sets.append(f.getKey()).append(" = '").append(f.getValue().asText().replace("'", "''")).append("'");
                }
            }
            String idVal = after.has("id") ? after.get("id").asText() : "1";
            return String.format("UPDATE %s SET %s WHERE id = %s", table, sets, idVal);
        } else if ("d".equals(op) && before != null && before.has("id")) {
            return String.format("DELETE FROM %s WHERE id = %s", table, before.get("id").asText());
        }
        return null;
    }
}
