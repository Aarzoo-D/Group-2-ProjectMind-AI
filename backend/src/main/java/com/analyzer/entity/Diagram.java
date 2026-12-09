package com.analyzer.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;

@Entity
@Table(name = "diagrams")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Diagram {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false)
    private String diagramType; // USE_CASE, CLASS, ER, etc.

    @Column(nullable = false)
    private String complexityLevel; // SIMPLE, DETAILED

    @Column(columnDefinition = "TEXT", nullable = false)
    private String mermaidCode;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    public Diagram() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public String getDiagramType() { return diagramType; }
    public void setDiagramType(String diagramType) { this.diagramType = diagramType; }
    public String getComplexityLevel() { return complexityLevel; }
    public void setComplexityLevel(String complexityLevel) { this.complexityLevel = complexityLevel; }
    public String getMermaidCode() { return mermaidCode; }
    public void setMermaidCode(String mermaidCode) { this.mermaidCode = mermaidCode; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
}
