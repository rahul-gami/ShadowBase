package com.shadowbase.model;

public class AstWarning {
    private String severity; // INFO, WARNING, DANGER
    private String title;
    private String description;
    private String affectedEntity;
    private String recommendation;

    public AstWarning() {
    }

    public AstWarning(String severity, String title, String description, String affectedEntity, String recommendation) {
        this.severity = severity;
        this.title = title;
        this.description = description;
        this.affectedEntity = affectedEntity;
        this.recommendation = recommendation;
    }

    public String getSeverity() {
        return severity;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getAffectedEntity() {
        return affectedEntity;
    }

    public String getRecommendation() {
        return recommendation;
    }
}
