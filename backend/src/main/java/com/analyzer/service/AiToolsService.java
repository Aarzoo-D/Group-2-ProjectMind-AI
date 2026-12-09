package com.analyzer.service;

import com.analyzer.entity.*;
import com.analyzer.entity.Module;
import com.analyzer.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Provides 15 grounded software-engineering AI tools operating on actual persisted project data.
 */
@Service
public class AiToolsService {

    @Autowired private RequirementRepository reqRepo;
    @Autowired private ActorRepository actorRepo;
    @Autowired private ModuleRepository modRepo;
    @Autowired private DbEntityRepository dbRepo;
    @Autowired private ArchitectureOptionRepository archRepo;
    @Autowired private DiagramRepository diagRepo;
    @Autowired private InsightRepository insightRepo;

    private final ObjectMapper mapper = new ObjectMapper();

    public Map<String, Object> runTool(Project project, String toolId) {
        Long pid = project.getId();
        List<Requirement> reqs = reqRepo.findByProjectId(pid);
        List<Actor> actors = actorRepo.findByProjectId(pid);
        List<Module> modules = modRepo.findByProjectId(pid);
        List<DbEntity> entities = dbRepo.findByProjectId(pid);
        List<ArchitectureOption> archs = archRepo.findByProjectId(pid);
        List<Diagram> diagrams = diagRepo.findByProjectId(pid);
        Insight insight = insightRepo.findByProjectId(pid).orElse(null);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("toolId", toolId);
        result.put("projectId", pid);
        result.put("projectName", project.getName());
        result.put("domain", project.getDomain());

        switch (toolId.toUpperCase()) {
            case "QUALITY_ANALYZER" -> result.put("data", analyzeQuality(reqs));
            case "DUPLICATE_DETECTOR" -> result.put("data", detectDuplicates(reqs));
            case "COMPLETENESS_CHECKER" -> result.put("data", checkCompleteness(project, reqs, actors, modules, entities, diagrams));
            case "RISK_ANALYZER" -> result.put("data", analyzeRisks(project, reqs, insight));
            case "TEST_CASE_GENERATOR" -> result.put("data", generateTestCases(reqs));
            case "USER_STORY_GENERATOR" -> result.put("data", generateUserStories(reqs, actors));
            case "ACCEPTANCE_CRITERIA_GENERATOR" -> result.put("data", generateAcceptanceCriteria(reqs));
            case "ESTIMATION_ASSISTANT" -> result.put("data", estimateEffort(reqs, modules, entities, insight));
            case "ROADMAP_GENERATOR" -> result.put("data", generateRoadmap(modules, reqs));
            case "TECH_STACK_RECOMMENDER" -> result.put("data", recommendTechStack(project, insight));
            case "DB_SCHEMA_DESIGNER" -> result.put("data", designDbSchema(entities));
            case "API_SPEC_GENERATOR" -> result.put("data", generateApiSpecs(project, modules, entities));
            case "ARCHITECTURE_RECOMMENDER" -> result.put("data", recommendArchitecture(archs));
            case "TRACEABILITY_MATRIX" -> result.put("data", buildTraceabilityMatrix(reqs, modules, actors));
            case "DOCUMENTATION_ASSISTANT" -> result.put("data", buildDocumentationSummary(project, reqs, actors, modules, entities, archs, diagrams));
            default -> throw new IllegalArgumentException("Unknown AI tool: " + toolId);
        }
        return result;
    }

    private Map<String, Object> analyzeQuality(List<Requirement> reqs) {
        List<Map<String, Object>> issues = new ArrayList<>();
        int clearCount = 0;
        String[] vagueWords = {"fast", "good", "nice", "easy", "etc", "somehow", "appropriate", "user-friendly", "efficient"};

        for (int i = 0; i < reqs.size(); i++) {
            Requirement r = reqs.get(i);
            String desc = r.getDescription() != null ? r.getDescription() : "";
            List<String> reqIssues = new ArrayList<>();

            if (desc.length() < 25) reqIssues.add("Too short (< 25 chars) — lacks testable detail.");
            for (String vw : vagueWords) {
                if (desc.toLowerCase().contains(" " + vw + " ")) {
                    reqIssues.add("Contains subjective term '" + vw + "' — specify measurable criteria.");
                }
            }
            if (r.getRelatedModule() == null || r.getRelatedModule().isBlank()) {
                reqIssues.add("Unassigned to any system module.");
            }
            if (reqIssues.isEmpty()) clearCount++;
            else {
                issues.add(Map.of(
                        "reqId", "REQ-" + (i + 1),
                        "description", desc,
                        "issues", reqIssues,
                        "confidence", r.getConfidenceScore()
                ));
            }
        }
        int score = reqs.isEmpty() ? 0 : (int) Math.round((clearCount * 100.0) / reqs.size());
        return Map.of("overallScore", score, "totalAnalyzed", reqs.size(), "clearCount", clearCount, "issues", issues);
    }

    private Map<String, Object> detectDuplicates(List<Requirement> reqs) {
        List<Map<String, Object>> pairs = new ArrayList<>();
        for (int i = 0; i < reqs.size(); i++) {
            Set<String> tokensA = tokenize(reqs.get(i).getDescription());
            for (int j = i + 1; j < reqs.size(); j++) {
                Set<String> tokensB = tokenize(reqs.get(j).getDescription());
                double sim = jaccard(tokensA, tokensB);
                if (sim >= 0.45) {
                    pairs.add(Map.of(
                            "reqA", "REQ-" + (i + 1) + ": " + reqs.get(i).getDescription(),
                            "reqB", "REQ-" + (j + 1) + ": " + reqs.get(j).getDescription(),
                            "similarityPercent", Math.round(sim * 100)
                    ));
                }
            }
        }
        return Map.of("totalChecked", reqs.size(), "duplicatePairsFound", pairs.size(), "pairs", pairs);
    }

    private Map<String, Object> checkCompleteness(Project p, List<Requirement> reqs, List<Actor> actors, List<Module> modules, List<DbEntity> entities, List<Diagram> diagrams) {
        List<Map<String, Object>> checks = new ArrayList<>();
        long frCount = reqs.stream().filter(r -> "FUNCTIONAL".equalsIgnoreCase(r.getType())).count();
        long nfrCount = reqs.stream().filter(r -> "NON_FUNCTIONAL".equalsIgnoreCase(r.getType())).count();

        checks.add(Map.of("area", "Project Overview & Domain", "passed", p.getDescription() != null && !p.getDescription().isBlank(), "detail", p.getDomain() != null ? p.getDomain() : "Detected"));
        checks.add(Map.of("area", "Functional Requirements (>= 3)", "passed", frCount >= 3, "detail", frCount + " functional requirements"));
        checks.add(Map.of("area", "Non-Functional Requirements (>= 2)", "passed", nfrCount >= 2, "detail", nfrCount + " non-functional requirements"));
        checks.add(Map.of("area", "Actors & Stakeholders (>= 2)", "passed", actors.size() >= 2, "detail", actors.size() + " actors"));
        checks.add(Map.of("area", "System Modules (>= 2)", "passed", modules.size() >= 2, "detail", modules.size() + " modules"));
        checks.add(Map.of("area", "Database Entities (>= 2)", "passed", entities.size() >= 2, "detail", entities.size() + " entities"));
        checks.add(Map.of("area", "Architecture & Diagrams (>= 3)", "passed", diagrams.size() >= 3, "detail", diagrams.size() + " diagrams"));

        long passed = checks.stream().filter(c -> Boolean.TRUE.equals(c.get("passed"))).count();
        int score = (int) Math.round((passed * 100.0) / checks.size());
        return Map.of("completenessScore", score, "checks", checks);
    }

    private Map<String, Object> analyzeRisks(Project p, List<Requirement> reqs, Insight insight) {
        List<String> risks = new ArrayList<>(parseJsonList(insight != null ? insight.getRisksJson() : null));
        long highPriorityCount = reqs.stream().filter(r -> "HIGH".equalsIgnoreCase(r.getPriority())).count();
        if (highPriorityCount > reqs.size() * 0.7 && !reqs.isEmpty()) {
            risks.add("Scope Creep Risk: " + highPriorityCount + " of " + reqs.size() + " requirements are marked HIGH priority.");
        }
        return Map.of("projectDomain", p.getDomain() != null ? p.getDomain() : "General", "riskCount", risks.size(), "risks", risks);
    }

    private List<Map<String, Object>> generateTestCases(List<Requirement> reqs) {
        List<Map<String, Object>> cases = new ArrayList<>();
        int idx = 1;
        for (Requirement r : reqs) {
            if (!"FUNCTIONAL".equalsIgnoreCase(r.getType())) continue;
            cases.add(Map.of(
                    "testId", "TC-" + String.format("%03d", idx++),
                    "requirement", r.getDescription(),
                    "module", r.getRelatedModule() != null ? r.getRelatedModule() : "Core",
                    "priority", r.getPriority() != null ? r.getPriority() : "MEDIUM",
                    "precondition", (r.getRelatedActor() != null ? r.getRelatedActor() : "Signed-in User") + " is logged into the system with the right role permission.",
                    "steps", List.of(
                            "1. Open the " + (r.getRelatedModule() != null ? r.getRelatedModule() : "main") + " screen.",
                            "2. Enter valid test inputs and click Submit.",
                            "3. Check that the system shows a clear success message and saves the updated record in the database."
                    ),
                    "expectedResult", "The feature finishes smoothly without errors, and the saved record appears accurately on the screen."
            ));
        }
        return cases;
    }

    private List<Map<String, Object>> generateUserStories(List<Requirement> reqs, List<Actor> actors) {
        List<Map<String, Object>> stories = new ArrayList<>();
        String fallbackActor = actors.isEmpty() ? "User" : actors.get(0).getName();
        int idx = 1;
        for (Requirement r : reqs) {
            if (!"FUNCTIONAL".equalsIgnoreCase(r.getType())) continue;
            String actor = (r.getRelatedActor() != null && !r.getRelatedActor().isBlank()) ? r.getRelatedActor() : fallbackActor;
            stories.add(Map.of(
                    "storyId", "US-" + String.format("%03d", idx++),
                    "actor", actor,
                    "module", r.getRelatedModule() != null ? r.getRelatedModule() : "Core",
                    "priority", r.getPriority() != null ? r.getPriority() : "MEDIUM",
                    "story", "As a " + actor + ", I want to " + lowercaseFirst(r.getDescription()) + " so that " + (r.getRelatedModule() != null ? r.getRelatedModule() : "the system") + " delivers its intended workflow."
            ));
        }
        return stories;
    }

    private List<Map<String, Object>> generateAcceptanceCriteria(List<Requirement> reqs) {
        List<Map<String, Object>> list = new ArrayList<>();
        int idx = 1;
        for (Requirement r : reqs) {
            String existing = r.getAcceptanceCriteria();
            List<String> criteria = (existing != null && !existing.isBlank())
                    ? List.of(existing)
                    : List.of(
                        "Given a signed-in " + (r.getRelatedActor() != null ? r.getRelatedActor() : "user") + " with the right permission, when they open this feature, the screen loads all required fields clearly.",
                        "When the user fills in valid details and submits, the system saves the data safely and shows a clear success message.",
                        "When required fields are missing or invalid, the system shows a helpful, easy-to-understand error message without losing data."
                    );
            list.add(Map.of(
                    "reqId", "REQ-" + idx++,
                    "description", r.getDescription(),
                    "criteria", criteria
            ));
        }
        return list;
    }

    private Map<String, Object> estimateEffort(List<Requirement> reqs, List<Module> modules, List<DbEntity> entities, Insight insight) {
        int frCount = (int) reqs.stream().filter(r -> "FUNCTIONAL".equalsIgnoreCase(r.getType())).count();
        int storyPoints = frCount * 5 + modules.size() * 8 + entities.size() * 3;
        int estimatedWeeks = Math.max(4, (int) Math.ceil(storyPoints / 20.0));
        return Map.of(
                "functionalRequirements", frCount,
                "modules", modules.size(),
                "entities", entities.size(),
                "estimatedStoryPoints", storyPoints,
                "estimatedWeeks", estimatedWeeks,
                "aiEffortSummary", insight != null && insight.getEffortEstimationJson() != null ? insight.getEffortEstimationJson() : estimatedWeeks + " weeks (2-4 developers)"
        );
    }

    private List<Map<String, Object>> generateRoadmap(List<Module> modules, List<Requirement> reqs) {
        List<Map<String, Object>> phases = new ArrayList<>();
        phases.add(Map.of("phase", "Phase 1: Foundation & Security", "duration", "Weeks 1-2", "deliverables", List.of("Database Schema Setup", "Authentication & RBAC", "Core API Gateway")));
        List<String> coreMods = modules.stream().limit(3).map(Module::getName).toList();
        phases.add(Map.of("phase", "Phase 2: Core Domain Modules", "duration", "Weeks 3-6", "deliverables", coreMods.isEmpty() ? List.of("Primary Workflows") : coreMods));
        List<String> advMods = modules.stream().skip(3).map(Module::getName).toList();
        phases.add(Map.of("phase", "Phase 3: Extended Services & Integrations", "duration", "Weeks 7-9", "deliverables", advMods.isEmpty() ? List.of("Notifications & Reporting") : advMods));
        phases.add(Map.of("phase", "Phase 4: QA, Load Testing & Deployment", "duration", "Weeks 10-12", "deliverables", List.of("Automated Test Suite (" + reqs.size() + " reqs)", "Security Audit", "Production CI/CD")));
        return phases;
    }

    private Map<String, Object> recommendTechStack(Project project, Insight insight) {
        List<String> stack = parseJsonList(insight != null ? insight.getTechStackJson() : null);
        return Map.of("domain", project.getDomain() != null ? project.getDomain() : "General", "recommendations", stack);
    }

    private List<Map<String, Object>> designDbSchema(List<DbEntity> entities) {
        List<Map<String, Object>> tables = new ArrayList<>();
        for (DbEntity e : entities) {
            tables.add(Map.of(
                    "tableName", e.getName(),
                    "description", e.getDescription() != null ? e.getDescription() : "",
                    "columns", parseJsonList(e.getAttributesJson())
            ));
        }
        return tables;
    }

    private List<Map<String, Object>> generateApiSpecs(Project project, List<Module> modules, List<DbEntity> entities) {
        List<Map<String, Object>> endpoints = new ArrayList<>();
        for (DbEntity e : entities) {
            String slug = e.getName().toLowerCase().replaceAll("[^a-z0-9]+", "-");
            endpoints.add(Map.of("method", "GET", "path", "/api/" + slug, "summary", "List all " + e.getName() + " records"));
            endpoints.add(Map.of("method", "POST", "path", "/api/" + slug, "summary", "Create new " + e.getName()));
            endpoints.add(Map.of("method", "PUT", "path", "/api/" + slug + "/{id}", "summary", "Update " + e.getName() + " by ID"));
            endpoints.add(Map.of("method", "DELETE", "path", "/api/" + slug + "/{id}", "summary", "Delete " + e.getName() + " by ID"));
        }
        return endpoints;
    }

    private List<ArchitectureOption> recommendArchitecture(List<ArchitectureOption> archs) {
        return archs;
    }

    private List<Map<String, Object>> buildTraceabilityMatrix(List<Requirement> reqs, List<Module> modules, List<Actor> actors) {
        List<Map<String, Object>> rows = new ArrayList<>();
        int idx = 1;
        for (Requirement r : reqs) {
            rows.add(Map.of(
                    "reqId", "REQ-" + String.format("%03d", idx++),
                    "type", r.getType(),
                    "description", r.getDescription(),
                    "priority", r.getPriority() != null ? r.getPriority() : "MEDIUM",
                    "status", r.getStatus(),
                    "module", r.getRelatedModule() != null ? r.getRelatedModule() : "Unassigned",
                    "actor", r.getRelatedActor() != null ? r.getRelatedActor() : "System",
                    "source", r.getSource()
            ));
        }
        return rows;
    }

    private Map<String, Object> buildDocumentationSummary(Project p, List<Requirement> reqs, List<Actor> actors, List<Module> modules, List<DbEntity> entities, List<ArchitectureOption> archs, List<Diagram> diagrams) {
        return Map.of(
                "title", p.getName(),
                "domain", p.getDomain() != null ? p.getDomain() : "General",
                "summary", p.getDescription() != null ? p.getDescription() : "",
                "counts", Map.of(
                        "requirements", reqs.size(),
                        "actors", actors.size(),
                        "modules", modules.size(),
                        "entities", entities.size(),
                        "architectures", archs.size(),
                        "diagrams", diagrams.size()
                )
        );
    }

    private List<String> parseJsonList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            JsonNode node = mapper.readTree(json);
            if (node.isArray()) {
                List<String> out = new ArrayList<>();
                node.forEach(n -> out.add(n.asText()));
                return out;
            }
        } catch (Exception ignored) {}
        return List.of(json);
    }

    private Set<String> tokenize(String s) {
        if (s == null) return Set.of();
        return Arrays.stream(s.toLowerCase().replaceAll("[^a-z0-9\\s]", " ").split("\\s+"))
                .filter(w -> w.length() > 2)
                .collect(Collectors.toSet());
    }

    private double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() && b.isEmpty()) return 0;
        Set<String> inter = new HashSet<>(a);
        inter.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return union.isEmpty() ? 0 : (double) inter.size() / union.size();
    }

    private String lowercaseFirst(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }
}

