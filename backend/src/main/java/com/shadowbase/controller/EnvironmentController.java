package com.shadowbase.controller;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shadowbase.model.AstAnalysisReport;
import com.shadowbase.model.EnvironmentResponseDto;
import com.shadowbase.model.QueryResult;
import com.shadowbase.model.ShadowEnvironment;
import com.shadowbase.service.EnvironmentService;
import com.shadowbase.service.SqlAstAnalyzerService;

@RestController
@RequestMapping("/api/environments")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:5174", "http://localhost:3000", "http://127.0.0.1:5173"})
public class EnvironmentController {

    private final EnvironmentService environmentService;
    private final SqlAstAnalyzerService astAnalyzerService;

    public EnvironmentController(EnvironmentService environmentService, SqlAstAnalyzerService astAnalyzerService) {
        this.environmentService = environmentService;
        this.astAnalyzerService = astAnalyzerService;
    }

    @PostMapping
    public ResponseEntity<?> createEnvironment(@RequestBody(required = false) Map<String, String> request) {
        String name = (request != null) ? request.get("name") : null;
        try {
            ShadowEnvironment env = environmentService.createEnvironment(name);
            return ResponseEntity.status(HttpStatus.CREATED).body(EnvironmentResponseDto.fromEntity(env));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                    "success", false,
                    "error", "Failed to initialize environment: " + e.getMessage()
            ));
        }
    }

    @GetMapping
    public ResponseEntity<List<EnvironmentResponseDto>> listEnvironments() {
        List<EnvironmentResponseDto> dtos = environmentService.listEnvironments().stream()
                .map(EnvironmentResponseDto::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EnvironmentResponseDto> getEnvironment(@PathVariable String id) {
        ShadowEnvironment env = environmentService.getEnvironment(id);
        if (env == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(EnvironmentResponseDto.fromEntity(env));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> destroyEnvironment(@PathVariable String id) {
        boolean removed = environmentService.destroyEnvironment(id);
        if (!removed) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "success", false,
                    "message", "Environment not found or already stopped: " + id
            ));
        }
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Shadow environment successfully destroyed",
                "id", id
        ));
    }

    @PostMapping("/{id}/execute")
    public ResponseEntity<QueryResult> executeQuery(@PathVariable String id, @RequestBody Map<String, String> request) {
        String sql = request != null ? request.get("sql") : null;
        if (sql == null || sql.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(QueryResult.error("", "SQL query cannot be empty", null, null, 0));
        }
        QueryResult result = environmentService.executeQuery(id, sql);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/migrate")
    public ResponseEntity<QueryResult> applyMigration(@PathVariable String id, @RequestBody Map<String, String> request) {
        String sql = request != null ? request.get("sql") : null;
        if (sql == null || sql.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(QueryResult.error("", "Migration SQL cannot be empty", null, null, 0));
        }
        QueryResult result = environmentService.applyMigration(id, sql);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/analyze")
    public ResponseEntity<AstAnalysisReport> analyzeMigration(
            @PathVariable String id,
            @RequestBody Map<String, String> request) {
        String sql = request != null ? request.get("sql") : "";
        ShadowEnvironment env = environmentService.getEnvironment(id);
        List<String> queriedTables = (env != null && env.getTables() != null) ? env.getTables() : Collections.emptyList();
        AstAnalysisReport report = astAnalyzerService.analyzeMigrationSql(sql, queriedTables);
        return ResponseEntity.ok(report);
    }

    @PostMapping("/analyze")
    public ResponseEntity<AstAnalysisReport> analyzeSqlRaw(@RequestBody Map<String, String> request) {
        String sql = request != null ? request.get("sql") : "";
        AstAnalysisReport report = astAnalyzerService.analyzeMigrationSql(sql, List.of("users", "user_profiles"));
        return ResponseEntity.ok(report);
    }
}

