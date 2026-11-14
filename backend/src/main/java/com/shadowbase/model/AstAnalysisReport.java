package com.shadowbase.model;

import java.util.ArrayList;
import java.util.List;

public class AstAnalysisReport {
    private String riskLevel; // SAFE, LOW, MEDIUM, HIGH, CRITICAL
    private int statementsCount;
    private List<String> droppedTables = new ArrayList<>();
    private List<String> droppedColumns = new ArrayList<>();
    private List<String> renamedColumns = new ArrayList<>();
    private List<AstWarning> warnings = new ArrayList<>();

    public AstAnalysisReport() {
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }

    public int getStatementsCount() {
        return statementsCount;
    }

    public void setStatementsCount(int statementsCount) {
        this.statementsCount = statementsCount;
    }

    public List<String> getDroppedTables() {
        return droppedTables;
    }

    public void setDroppedTables(List<String> droppedTables) {
        this.droppedTables = droppedTables;
    }

    public List<String> getDroppedColumns() {
        return droppedColumns;
    }

    public void setDroppedColumns(List<String> droppedColumns) {
        this.droppedColumns = droppedColumns;
    }

    public List<String> getRenamedColumns() {
        return renamedColumns;
    }

    public void setRenamedColumns(List<String> renamedColumns) {
        this.renamedColumns = renamedColumns;
    }

    public List<AstWarning> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<AstWarning> warnings) {
        this.warnings = warnings;
    }
}
