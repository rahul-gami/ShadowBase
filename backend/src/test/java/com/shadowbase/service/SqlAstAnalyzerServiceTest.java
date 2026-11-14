package com.shadowbase.service;

import com.shadowbase.model.AstAnalysisReport;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SqlAstAnalyzerServiceTest {

    private final SqlAstAnalyzerService analyzerService = new SqlAstAnalyzerService();

    @Test
    void testAnalyzeDroppingActiveTableDetectsCriticalRisk() {
        String migrationSql = """
            ALTER TABLE users ADD COLUMN first_name VARCHAR(100);
            DROP TABLE user_profiles;
        """;

        AstAnalysisReport report = analyzerService.analyzeMigrationSql(migrationSql, List.of("users", "user_profiles"));

        assertNotNull(report);
        assertEquals("CRITICAL", report.getRiskLevel());
        assertTrue(report.getDroppedTables().contains("user_profiles"));
        assertFalse(report.getWarnings().isEmpty());
        assertTrue(report.getWarnings().stream().anyMatch(w -> w.getTitle().contains("Dropping Heavily Queried Table")));
    }

    @Test
    void testAnalyzeSafeAddColumnReportsSafe() {
        String safeSql = "ALTER TABLE users ADD COLUMN status_code INT DEFAULT 0;";
        AstAnalysisReport report = analyzerService.analyzeMigrationSql(safeSql, List.of("users"));

        assertNotNull(report);
        assertEquals("SAFE", report.getRiskLevel());
        assertTrue(report.getDroppedTables().isEmpty());
        assertTrue(report.getDroppedColumns().isEmpty());
    }

    @Test
    void testAnalyzeDropColumnDetectsHighRisk() {
        String dropColSql = "ALTER TABLE users DROP COLUMN phone;";
        AstAnalysisReport report = analyzerService.analyzeMigrationSql(dropColSql, List.of("users"));

        assertNotNull(report);
        assertEquals("HIGH", report.getRiskLevel());
        assertTrue(report.getDroppedColumns().contains("users.phone"));
    }
}
