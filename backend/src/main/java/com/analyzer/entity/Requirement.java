package com.analyzer.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;

@Entity
@Table(name = "requirements")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Requirement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false)
    private String type; // FUNCTIONAL, NON_FUNCTIONAL

    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;
    
    @Column(name = "req_priority")
    private String priority; // HIGH, MEDIUM, LOW
    
    private String relatedModule;
    private String relatedActor;
    
    @Column(name = "is_user_edited")
    private Boolean isUserEdited = false;

    @Column(name = "req_source")
    private String source = "EXTRACTED"; // EXTRACTED, AI_INFERRED, AI_RECOMMENDED

    @Column(name = "confidence_score")
    private Double confidenceScore = 0.95; // 0.0 to 1.0

    @Column(name = "category")
    private String category = "CORE_ACTION"; // CORE_ACTION, SECURITY, RELIABILITY, SCALABILITY, COMPLIANCE

    @Column(name = "status")
    private String status = "DRAFT"; // DRAFT, PROPOSED, APPROVED, IN_PROGRESS, COMPLETED, REJECTED

    @Column(name = "acceptance_criteria", columnDefinition = "TEXT")
    private String acceptanceCriteria;

    public Requirement() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getRelatedModule() { return relatedModule; }
    public void setRelatedModule(String relatedModule) { this.relatedModule = relatedModule; }
    public String getRelatedActor() { return relatedActor; }
    public void setRelatedActor(String relatedActor) { this.relatedActor = relatedActor; }
    public Boolean getIsUserEdited() { return isUserEdited != null && isUserEdited; }
    public void setIsUserEdited(Boolean isUserEdited) { this.isUserEdited = isUserEdited; }
    public String getSource() { return source != null ? source : "EXTRACTED"; }
    public void setSource(String source) { this.source = source; }
    public Double getConfidenceScore() { return confidenceScore != null ? confidenceScore : 0.95; }
    public void setConfidenceScore(Double confidenceScore) { this.confidenceScore = confidenceScore; }
    public String getCategory() { return category != null ? category : "CORE_ACTION"; }
    public void setCategory(String category) { this.category = category; }
    public String getStatus() { return status != null ? status : "DRAFT"; }
    public void setStatus(String status) { this.status = status; }
    public String getAcceptanceCriteria() { return acceptanceCriteria; }
    public void setAcceptanceCriteria(String acceptanceCriteria) { this.acceptanceCriteria = acceptanceCriteria; }
}
