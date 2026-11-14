package com.shadowbase.controller;

import com.shadowbase.model.AstAnalysisReport;
import com.shadowbase.model.QueryResult;
import com.shadowbase.model.ShadowEnvironment;
import com.shadowbase.service.EnvironmentService;
import com.shadowbase.service.SqlAstAnalyzerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/environments")
@CrossOrigin(origins = "*")
public class EnvironmentController {

    private final EnvironmentService environmentService;
    private final SqlAstAnalyzerService astAnalyzerService;

    public EnvironmentController(EnvironmentService environmentService, SqlAstAnalyzerService astAnalyzerService) {
        this.environmentService = environmentService;
        this.astAnalyzerService = astAnalyzerService;
    }

    @PostMapping
    public ResponseEntity<ShadowEnvironment> createEnvironment(@RequestBody(required = false) Map<String, String> request) {
        String name = (request != null) ? request.get("name") : null;
        ShadowEnvironment env = environmentService.createEnvironment(name);
        return ResponseEntity.status(HttpStatus.CREATED).body(env);
    }

    @GetMapping
    public ResponseEntity<List<ShadowEnvironment>> listEnvironments() {
        return ResponseEntity.ok(environmentService.listEnvironments());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ShadowEnvironment> getEnvironment(@PathVariable String id) {
        ShadowEnvironment env = environmentService.getEnvironment(id);
        if (env == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(env);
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
        String sql = request.get("sql");
        QueryResult result = environmentService.executeQuery(id, sql);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/migrate")
    public ResponseEntity<QueryResult> applyMigration(@PathVariable String id, @RequestBody Map<String, String> request) {
        String sql = request.get("sql");
        QueryResult result = environmentService.applyMigration(id, sql);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/analyze")
    public ResponseEntity<AstAnalysisReport> analyzeMigration(
            @PathVariable String id,
            @RequestBody Map<String, String> request) {
        String sql = request.get("sql");
        ShadowEnvironment env = environmentService.getEnvironment(id);
        List<String> queriedTables = (env != null && env.getTables() != null) ? env.getTables() : Collections.emptyList();
        AstAnalysisReport report = astAnalyzerService.analyzeMigrationSql(sql, queriedTables);
        return ResponseEntity.ok(report);
    }

    @PostMapping("/analyze")
    public ResponseEntity<AstAnalysisReport> analyzeSqlRaw(@RequestBody Map<String, String> request) {
        String sql = request.get("sql");
        AstAnalysisReport report = astAnalyzerService.analyzeMigrationSql(sql, List.of("users", "user_profiles"));
        return ResponseEntity.ok(report);
    }
}
