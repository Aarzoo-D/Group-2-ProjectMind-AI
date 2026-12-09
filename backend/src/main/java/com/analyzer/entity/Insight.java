package com.analyzer.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;

@Entity
@Table(name = "insights")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Insight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false, unique = true)
    private Project project;

    @Column(columnDefinition = "TEXT")
    private String advantagesJson;

    @Column(columnDefinition = "TEXT")
    private String limitationsJson;

    @Column(columnDefinition = "TEXT")
    private String risksJson;
    
    @Column(columnDefinition = "TEXT")
    private String futureScopeJson;

    @Column(columnDefinition = "TEXT")
    private String techStackJson;

    @Column(columnDefinition = "TEXT")
    private String effortEstimationJson;

    public Insight() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public String getAdvantagesJson() { return advantagesJson; }
    public void setAdvantagesJson(String advantagesJson) { this.advantagesJson = advantagesJson; }
    public String getLimitationsJson() { return limitationsJson; }
    public void setLimitationsJson(String limitationsJson) { this.limitationsJson = limitationsJson; }
    public String getRisksJson() { return risksJson; }
    public void setRisksJson(String risksJson) { this.risksJson = risksJson; }
    public String getFutureScopeJson() { return futureScopeJson; }
    public void setFutureScopeJson(String futureScopeJson) { this.futureScopeJson = futureScopeJson; }
    public String getTechStackJson() { return techStackJson; }
    public void setTechStackJson(String techStackJson) { this.techStackJson = techStackJson; }
    public String getEffortEstimationJson() { return effortEstimationJson; }
    public void setEffortEstimationJson(String effortEstimationJson) { this.effortEstimationJson = effortEstimationJson; }
}
