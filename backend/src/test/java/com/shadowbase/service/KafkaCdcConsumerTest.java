package com.shadowbase.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shadowbase.model.ShadowEnvironment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KafkaCdcConsumerTest {

    private ReplayerService replayerService;
    private EnvironmentService environmentService;
    private KafkaCdcConsumer consumer;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        replayerService = mock(ReplayerService.class);
        environmentService = mock(EnvironmentService.class);
        consumer = new KafkaCdcConsumer(replayerService, environmentService, mapper);
    }

    private ShadowEnvironment createMockEnv(String id, String status) {
        ShadowEnvironment env = new ShadowEnvironment();
        env.setId(id);
        env.setName("Test-" + id);
        env.setStatus(status);
        env.setPort(5432);
        env.setTables(Collections.emptyList());
        return env;
    }

    @Test
    void testBuildSqlFromCdc_Create() throws Exception {
        String json = """
            {
                "id": 101,
                "username": "alice's_account",
                "email": "alice@test.com",
                "is_active": true,
                "notes": null
            }
        """;
        var afterNode = mapper.readTree(json);
        String sql = consumer.buildSqlFromCdc("users", "c", null, afterNode);

        assertNotNull(sql);
        assertTrue(sql.startsWith("INSERT INTO users ("));
        assertTrue(sql.contains("alice''s_account"));
        assertTrue(sql.contains("TRUE"));
        assertTrue(sql.contains("NULL"));
        assertTrue(sql.contains("101"));
    }

    @Test
    void testBuildSqlFromCdc_SnapshotRead() throws Exception {
        String json = """
            {
                "id": 202,
                "first_name": "Bob",
                "last_name": "Smith"
            }
        """;
        var afterNode = mapper.readTree(json);
        String sql = consumer.buildSqlFromCdc("user_profiles", "r", null, afterNode);

        assertNotNull(sql);
        assertTrue(sql.startsWith("INSERT INTO user_profiles ("));
        assertTrue(sql.contains("'Bob'"));
        assertTrue(sql.contains("'Smith'"));
    }

    @Test
    void testBuildSqlFromCdc_Update() throws Exception {
        String afterJson = """
            {
                "id": 5,
                "email": "updated@test.com",
                "status": "SUSPENDED"
            }
        """;
        var afterNode = mapper.readTree(afterJson);
        String sql = consumer.buildSqlFromCdc("users", "u", null, afterNode);

        assertNotNull(sql);
        assertTrue(sql.startsWith("UPDATE users SET "));
        assertTrue(sql.contains("email = 'updated@test.com'"));
        assertTrue(sql.contains("status = 'SUSPENDED'"));
        assertTrue(sql.endsWith("WHERE id = 5"));
        assertFalse(sql.contains("id = '5'")); // numeric doesn't need quotes
    }

    @Test
    void testBuildSqlFromCdc_Delete() throws Exception {
        String beforeJson = """
            {
                "id": 42
            }
        """;
        var beforeNode = mapper.readTree(beforeJson);
        String sql = consumer.buildSqlFromCdc("users", "d", beforeNode, null);

        assertNotNull(sql);
        assertEquals("DELETE FROM users WHERE id = 42", sql);
    }

    @Test
    void testBuildSqlFromCdc_SanitizesIdentifiers() throws Exception {
        String json = """
            {
                "id": 1
            }
        """;
        var afterNode = mapper.readTree(json);
        String sql = consumer.buildSqlFromCdc("users; DROP TABLE users;--", "c", null, afterNode);

        assertNotNull(sql);
        // Special chars and semicolons stripped out
        assertTrue(sql.startsWith("INSERT INTO usersDROPTABLEusers ("));
    }

    @Test
    void testConsumeCdcEvent_RoutesToAllReadyEnvironments() throws Exception {
        ShadowEnvironment env1 = createMockEnv("env-1", "READY");
        ShadowEnvironment env2 = createMockEnv("env-2", "INITIALIZING");
        when(environmentService.listEnvironments()).thenReturn(List.of(env1, env2));

        String cdcPayload = """
            {
                "payload": {
                    "op": "c",
                    "source": { "table": "users" },
                    "after": { "id": 1, "username": "cdc_user" }
                }
            }
        """;

        consumer.consumeCdcEvent(cdcPayload);

        verify(replayerService, times(1)).replayQuery(eq("env-1"), anyString(), eq("users"), eq("INSERT"));
        verify(replayerService, never()).replayQuery(eq("env-2"), anyString(), anyString(), anyString());
    }

    @Test
    void testConsumeCdcEvent_RespectsTargetEnvId() throws Exception {
        ShadowEnvironment env1 = createMockEnv("env-1", "READY");
        ShadowEnvironment env2 = createMockEnv("env-2", "READY");
        when(environmentService.listEnvironments()).thenReturn(List.of(env1, env2));

        consumer.setConfiguredTargetEnvId("env-2");

        String cdcPayload = """
            {
                "payload": {
                    "op": "c",
                    "source": { "table": "users" },
                    "after": { "id": 2, "username": "target_user" }
                }
            }
        """;

        consumer.consumeCdcEvent(cdcPayload);

        verify(replayerService, never()).replayQuery(eq("env-1"), anyString(), anyString(), anyString());
        verify(replayerService, times(1)).replayQuery(eq("env-2"), anyString(), eq("users"), eq("INSERT"));
    }

    @Test
    void testBuildSqlFromCdc_ConvertsMicroTimestampAndAddsOnConflict() throws Exception {
        String json = """
            {
                "id": 5,
                "username": "prod_user_live",
                "created_at": 1796025092010045
            }
        """;
        var afterNode = mapper.readTree(json);
        String sql = consumer.buildSqlFromCdc("users", "c", null, afterNode);

        assertNotNull(sql);
        assertTrue(sql.contains("ON CONFLICT (id) DO NOTHING"), "Insert with id must be idempotent");
        assertTrue(sql.contains("'2026-11-30T07:51:32.010045Z'"), "MicroTimestamp should convert to ISO-8601 instant literal, got: " + sql);
    }
}
