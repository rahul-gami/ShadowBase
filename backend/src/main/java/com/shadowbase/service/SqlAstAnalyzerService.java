package com.shadowbase.service;

import com.shadowbase.model.AstAnalysisReport;
import com.shadowbase.model.AstWarning;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.Statements;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.alter.AlterOperation;
import net.sf.jsqlparser.statement.drop.Drop;
import net.sf.jsqlparser.statement.truncate.Truncate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SqlAstAnalyzerService {

    private static final Logger log = LoggerFactory.getLogger(SqlAstAnalyzerService.class);

    public AstAnalysisReport analyzeMigrationSql(String sql, List<String> activeQueriedTables) {
        AstAnalysisReport report = new AstAnalysisReport();
        if (sql == null || sql.trim().isEmpty()) {
            report.setRiskLevel("SAFE");
            return report;
        }

        try {
            Statements statements = CCJSqlParserUtil.parseStatements(sql);
            report.setStatementsCount(statements.getStatements().size());

            boolean hasCritical = false;
            boolean hasHigh = false;
            boolean hasMedium = false;

            for (Statement stmt : statements.getStatements()) {
                if (stmt instanceof Drop drop) {
                    if ("TABLE".equalsIgnoreCase(drop.getType())) {
                        String tableName = drop.getName().getName();
                        report.getDroppedTables().add(tableName);

                        boolean isQueried = activeQueriedTables != null && activeQueriedTables.stream()
                                .anyMatch(t -> t.equalsIgnoreCase(tableName));

                        if (isQueried) {
                            hasCritical = true;
                            report.getWarnings().add(new AstWarning(
                                    "DANGER",
                                    "Dropping Heavily Queried Table: " + tableName,
                                    "Table '" + tableName + "' is targeted by live production traffic. Dropping it will cause immediate breaking changes (relation does not exist errors).",
                                    tableName,
                                    "Implement an Expand/Contract migration pattern: expand destination schema, dual-write, and contract table only after client traffic has migrated."
                            ));
                        } else {
                            hasHigh = true;
                            report.getWarnings().add(new AstWarning(
                                    "WARNING",
                                    "Destructive Drop Table: " + tableName,
                                    "Migration drops table '" + tableName + "'. All data in this table will be permanently removed.",
                                    tableName,
                                    "Ensure data has been migrated to the new schema prior to dropping."
                            ));
                        }
                    }
                } else if (stmt instanceof Alter alter) {
                    String tableName = alter.getTable() != null ? alter.getTable().getName() : "unknown";
                    if (alter.getAlterExpressions() != null) {
                        for (AlterExpression expr : alter.getAlterExpressions()) {
                            if (expr.getOperation() == AlterOperation.DROP) {
                                String colName = expr.getColumnName() != null ? expr.getColumnName() : "unknown";
                                String fullCol = tableName + "." + colName;
                                report.getDroppedColumns().add(fullCol);
                                hasHigh = true;
                                report.getWarnings().add(new AstWarning(
                                        "WARNING",
                                        "Dropping Column: " + fullCol,
                                        "Column '" + fullCol + "' is dropped by this migration. Queries selecting or updating this column will break.",
                                        fullCol,
                                        "Verify no live application queries reference this column before dropping."
                                ));
                            } else if (expr.getOperation() == AlterOperation.RENAME) {
                                String oldCol = expr.getColumnOldName() != null ? expr.getColumnOldName() : "unknown";
                                String newCol = expr.getColumnName() != null ? expr.getColumnName() : "unknown";
                                String fullRename = tableName + "." + oldCol + " -> " + newCol;
                                report.getRenamedColumns().add(fullRename);
                                hasMedium = true;
                                report.getWarnings().add(new AstWarning(
                                        "WARNING",
                                        "Renaming Column: " + fullRename,
                                        "Renaming column breaks queries using the old column name unless an alias or view is provided.",
                                        fullRename,
                                        "Use a temporary generated column or view to support both names during zero-downtime transition."
                                ));
                            }
                        }
                    }
                } else if (stmt instanceof Truncate truncate) {
                    hasHigh = true;
                    String tableName = truncate.getTable() != null ? truncate.getTable().getName() : "unknown";
                    report.getWarnings().add(new AstWarning(
                            "DANGER",
                            "Truncate Table: " + tableName,
                            "TRUNCATE operation will remove all rows in table '" + tableName + "' without transaction logs.",
                            tableName,
                            "Review whether truncate is intended in a live migration script."
                    ));
                }
            }

            if (hasCritical) {
                report.setRiskLevel("CRITICAL");
            } else if (hasHigh) {
                report.setRiskLevel("HIGH");
            } else if (hasMedium) {
                report.setRiskLevel("MEDIUM");
            } else {
                report.setRiskLevel("SAFE");
            }

        } catch (Exception e) {
            log.warn("Could not completely parse SQL AST: {}", e.getMessage());
            report.setRiskLevel("MEDIUM");
            report.getWarnings().add(new AstWarning(
                    "INFO",
                    "Complex or Non-Standard SQL Dialect",
                    "SQL contains procedural blocks or constructs that require full shadow database execution for validation: " + e.getMessage(),
                    "SQL",
                    "Run migration against the isolated Shadow database container to verify PostgreSQL behavior."
            ));
        }

        return report;
    }
}
