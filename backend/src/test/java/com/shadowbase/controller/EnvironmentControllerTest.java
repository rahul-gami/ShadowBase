package com.shadowbase.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shadowbase.model.AstAnalysisReport;
import com.shadowbase.model.QueryResult;
import com.shadowbase.model.ShadowEnvironment;
import com.shadowbase.service.EnvironmentService;
import com.shadowbase.service.SqlAstAnalyzerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EnvironmentControllerTest {

    private MockMvc mockMvc;
    private EnvironmentService environmentService;
    private SqlAstAnalyzerService astAnalyzerService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        environmentService = mock(EnvironmentService.class);
        astAnalyzerService = mock(SqlAstAnalyzerService.class);
        EnvironmentController controller = new EnvironmentController(environmentService, astAnalyzerService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    private ShadowEnvironment createMockEnv(String id, String name, int port, String status) {
        ShadowEnvironment env = new ShadowEnvironment();
        env.setId(id);
        env.setName(name);
        env.setPort(port);
        env.setStatus(status);
        env.setTables(List.of("users"));
        env.setCreatedAt(Instant.now());
        env.setPassword("SUPER_SECRET_PASSWORD");
        env.setUsername("db_user");
        env.setJdbcUrl("jdbc:postgresql://localhost:" + port + "/shadowdb");
        return env;
    }

    @Test
    void testListEnvironments_ReturnsDtoWithoutSensitiveCredentials() throws Exception {
        ShadowEnvironment env = createMockEnv("env-abc", "Production-Shadow", 54321, "READY");
        when(environmentService.listEnvironments()).thenReturn(List.of(env));

        mockMvc.perform(get("/api/environments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("env-abc"))
                .andExpect(jsonPath("$[0].name").value("Production-Shadow"))
                .andExpect(jsonPath("$[0].port").value(54321))
                .andExpect(jsonPath("$[0].status").value("READY"))
                .andExpect(jsonPath("$[0].tables[0]").value("users"))
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[0].credentials").doesNotExist())
                .andExpect(jsonPath("$[0].jdbcUrl").doesNotExist());
    }

    @Test
    void testGetEnvironment_Found() throws Exception {
        ShadowEnvironment env = createMockEnv("env-1", "Test Env", 54322, "READY");
        when(environmentService.getEnvironment("env-1")).thenReturn(env);

        mockMvc.perform(get("/api/environments/env-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("env-1"))
                .andExpect(jsonPath("$.name").value("Test Env"));
    }

    @Test
    void testGetEnvironment_NotFound() throws Exception {
        when(environmentService.getEnvironment("unknown")).thenReturn(null);

        mockMvc.perform(get("/api/environments/unknown"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testCreateEnvironment_Success() throws Exception {
        ShadowEnvironment env = createMockEnv("env-new", "Alpha-Slice", 54323, "READY");
        when(environmentService.createEnvironment(eq("Alpha-Slice"))).thenReturn(env);

        mockMvc.perform(post("/api/environments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Alpha-Slice"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("env-new"))
                .andExpect(jsonPath("$.name").value("Alpha-Slice"));
    }

    @Test
    void testDestroyEnvironment_Success() throws Exception {
        when(environmentService.destroyEnvironment("env-1")).thenReturn(true);

        mockMvc.perform(delete("/api/environments/env-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.id").value("env-1"));
    }

    @Test
    void testDestroyEnvironment_NotFound() throws Exception {
        when(environmentService.destroyEnvironment("env-missing")).thenReturn(false);

        mockMvc.perform(delete("/api/environments/env-missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void testExecuteQuery_EmptySqlFailsValidation() throws Exception {
        mockMvc.perform(post("/api/environments/env-1/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("sql", "   "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorMessage").value("SQL query cannot be empty"));
    }

    @Test
    void testExecuteQuery_Success() throws Exception {
        QueryResult result = QueryResult.success("SELECT 1", 1, List.of("num"), List.of(Map.of("num", 1)), 5L);
        when(environmentService.executeQuery("env-1", "SELECT 1")).thenReturn(result);

        mockMvc.perform(post("/api/environments/env-1/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("sql", "SELECT 1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.rowsAffected").value(1));
    }

    @Test
    void testAnalyzeSqlRaw() throws Exception {
        AstAnalysisReport report = new AstAnalysisReport();
        report.setRiskLevel("SAFE");
        report.setStatementsCount(1);
        when(astAnalyzerService.analyzeMigrationSql(any(), any())).thenReturn(report);

        mockMvc.perform(post("/api/environments/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("sql", "CREATE TABLE dummy (id INT);"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskLevel").value("SAFE"))
                .andExpect(jsonPath("$.statementsCount").value(1));
    }
}
