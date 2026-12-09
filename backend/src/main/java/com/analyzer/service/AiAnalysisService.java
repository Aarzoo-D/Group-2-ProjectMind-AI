package com.analyzer.service;

import java.time.Duration;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import com.analyzer.entity.Actor;
import com.analyzer.entity.ArchitectureOption;
import com.analyzer.entity.DbEntity;
import com.analyzer.entity.Diagram;
import com.analyzer.entity.Insight;
import com.analyzer.entity.Module;
import com.analyzer.entity.Project;
import com.analyzer.entity.Requirement;
import com.analyzer.entity.UseCase;
import com.analyzer.repository.ActorRepository;
import com.analyzer.repository.ArchitectureOptionRepository;
import com.analyzer.repository.DbEntityRepository;
import com.analyzer.repository.DiagramRepository;
import com.analyzer.repository.InsightRepository;
import com.analyzer.repository.ModuleRepository;
import com.analyzer.repository.ProjectRepository;
import com.analyzer.repository.RequirementRepository;
import com.analyzer.repository.UseCaseRepository;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

@Service
public class AiAnalysisService {

    @Value("${ai.gemini.api.key:}")
    private String geminiApiKey;

    @Autowired private ProjectRepository projectRepository;
    @Autowired private RequirementRepository requirementRepository;
    @Autowired private ActorRepository actorRepository;
    @Autowired private UseCaseRepository useCaseRepository;
    @Autowired private ModuleRepository moduleRepository;
    @Autowired private DbEntityRepository dbEntityRepository;
    @Autowired private ArchitectureOptionRepository architectureOptionRepository;
    @Autowired private DiagramRepository diagramRepository;
    @Autowired private InsightRepository insightRepository;

    private final ObjectMapper objectMapper = createConfiguredMapper();

    private static ObjectMapper createConfiguredMapper() {
        JsonFactory factory = JsonFactory.builder()
                .enable(JsonReadFeature.ALLOW_UNESCAPED_CONTROL_CHARS)
                .enable(JsonReadFeature.ALLOW_BACKSLASH_ESCAPING_ANY_CHARACTER)
                .enable(JsonReadFeature.ALLOW_SINGLE_QUOTES)
                .enable(JsonReadFeature.ALLOW_LEADING_ZEROS_FOR_NUMBERS)
                .build();

        ObjectMapper mapper = new ObjectMapper(factory);
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.configure(JsonParser.Feature.ALLOW_COMMENTS, true);
        return mapper;
    }

    @Transactional
    public void analyzeAndSave(Project project, String extractedText) {
        clearExistingAnalysis(project.getId());

        String textToAnalyze = (extractedText != null && !extractedText.trim().isEmpty())
                ? extractedText
                : ((project.getDescription() != null && !project.getDescription().trim().isEmpty())
                    ? project.getDescription()
                    : project.getName());

        boolean aiSuccess = false;

        if (geminiApiKey != null && !geminiApiKey.trim().isEmpty() && !geminiApiKey.equals("your_api_key_here")) {
            try {
                String prompt = buildPrompt(project.getName(), project.getDescription(), textToAnalyze);
                String rawResponse = callGeminiApi(prompt);
                String cleanedJson = cleanAndExtractJson(rawResponse);
                String sanitizedJson = sanitizeJsonControlCharacters(cleanedJson);

                if (isValidAiAnalysisJson(sanitizedJson)) {
                    parseAndSave(project, sanitizedJson, textToAnalyze);
                    aiSuccess = true;
                    return;
                } else {
                    System.err.println("Gemini JSON did not pass validation check. Proceeding to Universal Engine fallback.");
                }
            } catch (Exception e) {
                System.err.println("Gemini API call or JSON parsing failed (" + e.getMessage() + "). Running Universal Project Analyzer engine.");
            }
        }

        if (!aiSuccess) {
            // Truly Domain-Independent Universal Project Knowledge Engine
            try {
                String fallbackJson = UniversalProjectAnalyzer.analyze(project.getName(), project.getDescription(), textToAnalyze, objectMapper);
                parseAndSave(project, fallbackJson, textToAnalyze);
            } catch (Exception ex) {
                System.err.println("Universal Project Analyzer serialization/parsing error: " + ex.getMessage());
                throw new RuntimeException("Analysis generation failed: " + ex.getMessage(), ex);
            }
        }
    }

    private void clearExistingAnalysis(Long projectId) {
        if (projectId == null) return;
        try { insightRepository.findByProjectId(projectId).ifPresent(insightRepository::delete); } catch (Exception ignored) {}
        try { diagramRepository.deleteAll(diagramRepository.findByProjectId(projectId)); } catch (Exception ignored) {}
        try { architectureOptionRepository.deleteAll(architectureOptionRepository.findByProjectId(projectId)); } catch (Exception ignored) {}
        try { dbEntityRepository.deleteAll(dbEntityRepository.findByProjectId(projectId)); } catch (Exception ignored) {}
        try { moduleRepository.deleteAll(moduleRepository.findByProjectId(projectId)); } catch (Exception ignored) {}
        try { useCaseRepository.deleteAll(useCaseRepository.findByProjectId(projectId)); } catch (Exception ignored) {}
        try { actorRepository.deleteAll(actorRepository.findByProjectId(projectId)); } catch (Exception ignored) {}
        try { requirementRepository.deleteAll(requirementRepository.findByProjectId(projectId)); } catch (Exception ignored) {}
    }

    @Transactional
    public Diagram generateSingleDiagram(Project project, String diagramType, String complexityLevel) {
        String code = "";
        String explanation = "";

        List<Actor> actors = actorRepository.findByProjectId(project.getId());
        List<Module> modules = moduleRepository.findByProjectId(project.getId());
        List<DbEntity> dbEntities = dbEntityRepository.findByProjectId(project.getId());

        if (geminiApiKey != null && !geminiApiKey.trim().isEmpty() && !geminiApiKey.equals("your_api_key_here")) {
            try {
                StringBuilder contextBuilder = new StringBuilder();
                contextBuilder.append("Project: ").append(project.getName()).append(" (Domain: ").append(project.getDomain()).append(")\\n");
                if (project.getDescription() != null) contextBuilder.append("Description: ").append(project.getDescription()).append("\\n");
                if (!actors.isEmpty()) contextBuilder.append("Actors: ").append(actors.stream().map(Actor::getName).toList()).append("\\n");
                if (!modules.isEmpty()) contextBuilder.append("Modules: ").append(modules.stream().map(Module::getName).toList()).append("\\n");
                if (!dbEntities.isEmpty()) contextBuilder.append("Entities: ").append(dbEntities.stream().map(DbEntity::getName).toList()).append("\\n");

                String prompt = "You are a Principal Software Architect. Generate a 100% project-specific Mermaid.js diagram for:\\n" +
                        "Diagram Type: " + diagramType + "\\n" +
                        "Complexity Level: " + complexityLevel + "\\n" +
                        "Project Context:\\n" + contextBuilder + "\\n" +
                        "CRITICAL INSTRUCTIONS:\\n" +
                        "- MUST represent ONLY the components, actors, modules, and workflows of this specific project.\\n" +
                        "- Use valid Mermaid syntax (e.g., 'graph TD', 'classDiagram', 'sequenceDiagram', 'erDiagram', 'stateDiagram-v2').\\n" +
                        "- Write the 'explanation' in simple, clear, easy-to-understand English (avoid difficult jargon). Explain: (1) Diagram Purpose, (2) Main Components, (3) Relationships & Interactions, and (4) Step-by-step Workflow represented.\\n" +
                        "- Return ONLY a JSON object: {\\\"mermaidCode\\\": \\\"string\\\", \\\"explanation\\\": \\\"string\\\"}. No markdown code fences.";

                String raw = callGeminiApi(prompt);
                String cleaned = cleanAndExtractJson(raw);
                String sanitized = sanitizeJsonControlCharacters(cleaned);
                JsonNode node = objectMapper.readTree(sanitized);
                code = node.path("mermaidCode").asText("");
                explanation = node.path("explanation").asText("");
            } catch (Exception e) {
                System.err.println("Gemini single diagram call failed: " + e.getMessage());
            }
        }

        if (code == null || code.trim().isEmpty() || code.equals("null")) {
            String text = (project.getDescription() != null ? project.getDescription() : "") + " " + project.getName();
            UniversalProjectAnalyzer.ProjectKnowledgeModel model = UniversalProjectAnalyzer.buildModel(project.getName(), project.getDescription(), text);
            code = model.diagrams.getOrDefault(diagramType.toUpperCase().replace(" ", "_"), "graph TD\\n  Start([Start]) --> Process([Process]) --> End([End])");
            explanation = UniversalProjectAnalyzer.buildDetailedDiagramExplanation(diagramType, project.getName(), model.domain, model.actors, model.modules, model.entities);
        }

        if (code.startsWith("```mermaid")) code = code.replace("```mermaid", "");
        if (code.startsWith("```")) code = code.replace("```", "");
        code = code.trim();

        Diagram diag = diagramRepository.findByProjectId(project.getId()).stream()
                .filter(d -> d.getDiagramType().equalsIgnoreCase(diagramType))
                .findFirst().orElse(new Diagram());

        diag.setProject(project);
        diag.setDiagramType(diagramType);
        diag.setComplexityLevel(complexityLevel);
        diag.setMermaidCode(code);
        diag.setExplanation(explanation);

        return diagramRepository.save(diag);
    }

    private String callGeminiApi(String prompt) {
        String[] models = {"gemini-1.5-flash", "gemini-1.5-pro", "gemini-2.0-flash"};
        Exception lastException = null;

        for (String model : models) {
            try {
                WebClient webClient = WebClient.builder()
                        .baseUrl("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent")
                        .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .build();

                Map<String, Object> requestBody = new HashMap<>();
                List<Map<String, Object>> contents = new ArrayList<>();
                Map<String, Object> contentMap = new HashMap<>();
                List<Map<String, Object>> parts = new ArrayList<>();
                Map<String, Object> part = new HashMap<>();

                part.put("text", prompt);
                parts.add(part);
                contentMap.put("parts", parts);
                contents.add(contentMap);
                requestBody.put("contents", contents);

                Map<String, Object> generationConfig = new HashMap<>();
                generationConfig.put("temperature", 0.1);
                generationConfig.put("topP", 0.95);
                generationConfig.put("responseMimeType", "application/json");
                requestBody.put("generationConfig", generationConfig);

                JsonNode responseNode = webClient.post()
                        .uri(uriBuilder -> uriBuilder.queryParam("key", geminiApiKey).build())
                        .bodyValue(requestBody)
                        .retrieve()
                        .bodyToMono(JsonNode.class)
                        .timeout(Duration.ofSeconds(45))
                        .block();

                if (responseNode != null) {
                    JsonNode candidates = responseNode.path("candidates");
                    if (candidates.isArray() && candidates.size() > 0) {
                        JsonNode partsArray = candidates.get(0).path("content").path("parts");
                        if (partsArray.isArray() && partsArray.size() > 0) {
                            String text = partsArray.get(0).path("text").asText();
                            if (text != null && !text.trim().isEmpty()) {
                                return text;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                lastException = e;
                System.err.println("Attempt with Gemini model " + model + " failed: " + e.getMessage());
            }
        }

        throw new RuntimeException("All Gemini models failed. Last error: " + (lastException != null ? lastException.getMessage() : "Unknown"));
    }

    private String cleanAndExtractJson(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim();
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        cleaned = cleaned.trim();

        int firstBrace = cleaned.indexOf('{');
        int lastBrace = cleaned.lastIndexOf('}');
        if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
            cleaned = cleaned.substring(firstBrace, lastBrace + 1);
        }
        return cleaned;
    }

    private boolean isValidAiAnalysisJson(String json) {
        if (json == null || json.trim().isEmpty()) return false;
        try {
            JsonNode root = objectMapper.readTree(sanitizeJsonControlCharacters(json));
            return root.has("projectDomain") &&
                   root.has("requirements") && root.get("requirements").isArray() && root.get("requirements").size() > 0 &&
                   root.has("actors") && root.get("actors").isArray() && root.get("actors").size() > 0 &&
                   root.has("modules") && root.get("modules").isArray() && root.get("modules").size() > 0 &&
                   root.has("dbEntities") && root.get("dbEntities").isArray() && root.get("dbEntities").size() > 0 &&
                   root.has("architectureOptions") && root.get("architectureOptions").isArray() && root.get("architectureOptions").size() > 0 &&
                   root.has("diagrams") && root.get("diagrams").isArray() && root.get("diagrams").size() > 0 &&
                   root.has("insights");
        } catch (Exception e) {
            return false;
        }
    }

    private String buildPrompt(String projectName, String projectDescription, String extractedText) {
        return "You are an expert Chief Software Architect, Requirements Engineer, and Systems Analyst.\\n" +
               "Your task is to analyze ANY arbitrary software project description across ANY domain (e.g. Healthcare, Education, E-Commerce, Banking, Insurance, HR, Logistics, Agriculture, Real Estate, Government, Social Networking, Entertainment, Cloud, AI/ML, Cybersecurity, SaaS, or any Custom/Unseen domain) and generate its complete, production-grade engineering blueprint in JSON format.\\n\\n" +
               "==================================================\\n" +
               "CORE ARCHITECTURAL & QUALITY REQUIREMENTS:\\n" +
               "0. SIMPLE, CLEAR & DETAILED ENGLISH (MANDATORY FOR EVERY FIELD):\\n" +
               "   - Write ALL descriptions in simple, clear, easy-to-understand English that students, beginners, developers, and non-technical readers can understand.\\n" +
               "   - Avoid unnecessarily complicated jargon; explain technical terms in plain words without changing the technical meaning.\\n" +
               "   - NEVER write short one-line descriptions. Every Functional Requirement must be 80-150 words explaining: Requirement Title, what the system should do, what action the user performs, how the feature works, how the system responds, and the expected result.\\n" +
               "   - Every Non-Functional Requirement must explain what quality is expected, why it is important, and how it affects the system (do NOT invent fake metrics or standards; label AI suggestions as recommendations).\\n" +
               "   - Every Actor must include actor type, responsibilities, accessible features, and expected interactions.\\n" +
               "   - Every Use Case must explain purpose, user actions, system response, and expected outcome.\\n" +
               "   - Every Module must include a detailed introduction, main purpose, how it works, interacting users, and expected outcome.\\n" +
               "   - Every Database Entity must explain its purpose, important attributes, primary/foreign keys, relationships in simple English, and why it is required.\\n" +
               "   - Every Architecture option must explain why it is suitable, how main components work together, how data moves, benefits, limitations, scalability, and deployment.\\n" +
               "   - Every Diagram explanation must cover purpose, main components, interactions, and the workflow represented.\\n" +
               "1. DYNAMIC DOMAIN DETECTION & ADAPTATION:\\n" +
               "   - Dynamically detect the domain from user input. Do not assume or restrict to any predefined domain.\\n" +
               "   - Generate domain-grounded actors, modules, entities, business workflows, and quality attributes tailored strictly to that domain.\\n" +
               "2. STRICT FUNCTIONAL REQUIREMENT EXTRACTION:\\n" +
               "   - ONLY actual, concrete user and system actions/behaviors can be classified as FUNCTIONAL requirements (e.g. 'Students can enroll in courses', 'Drivers receive optimized route waypoints').\\n" +
               "   - NEVER classify headings, overviews, summaries, objectives, technology stacks, or future enhancements as Functional Requirements!\\n" +
               "   - Route technology stacks to 'insights.techStack'.\\n" +
               "   - Route future enhancements to 'insights.futureScope'.\\n" +
               "3. STRICT ACTOR EXTRACTION:\\n" +
               "   - Actors must ONLY be real personas, user roles, organizations, devices, or external services.\\n" +
               "   - NEVER classify actions, features, or use cases as actors (e.g. NEVER use 'Registration', 'Login', 'Booking', 'Managing', or any verb phrase as an actor!).\\n" +
               "4. RELEVANT MODULES & SEMANTIC MAPPING:\\n" +
               "   - Dynamically synthesize 6-8 cohesive domain modules relevant to the detected domain.\\n" +
               "   - Map each requirement to its relevant module based on semantic meaning! Never cycle through modules in a round-robin pattern.\\n" +
               "5. THREE-TIER NFR SPECIFICATION:\\n" +
               "   - Set 'source' to:\\n" +
               "     * 'EXTRACTED' for requirements explicitly stated in user input.\\n" +
               "     * 'AI_INFERRED' for domain regulations, integrity rules, and compliance standards inferred from business context.\\n" +
               "     * 'AI_RECOMMENDED' for recommended technical targets (e.g. throughput, SLA uptime, encryption targets).\\n" +
               "   - In each requirement object, include: \\\"confidenceScore\\\": 0.95 (0.0 to 1.0), \\\"category\\\": \\\"CORE_ACTION\\\", \\\"SECURITY\\\", \\\"RELIABILITY\\\", \\\"SCALABILITY\\\", or \\\"COMPLIANCE\\\".\\n" +
               "   - NEVER present AI assumptions as user-extracted requirements.\\n" +
               "6. DOMAIN-INDEPENDENT DATABASE ENTITY EXTRACTION:\\n" +
               "   - Identify all domain entities with realistic attributes, primary keys (PK), and foreign key references (FK).\\n\\n" +
               "==================================================\\n" +
               "PROJECT INPUT:\\n" +
               "Project Name: " + projectName + "\\n" +
               (projectDescription != null ? "Project Overview: " + projectDescription + "\\n" : "") +
               "Specification / Requirements Text:\\n" + extractedText + "\\n\\n" +
               "==================================================\\n" +
               "JSON OUTPUT STRUCTURE:\\n" +
               "{\\n" +
               "  \\\"projectDomain\\\": \\\"Discovered Domain Name\\\",\\n" +
               "  \\\"requirements\\\": [\\n" +
               "    { \\\"type\\\": \\\"FUNCTIONAL or NON_FUNCTIONAL\\\", \\\"description\\\": \\\"Detailed requirement\\\", \\\"priority\\\": \\\"HIGH, MEDIUM, or LOW\\\", \\\"relatedModule\\\": \\\"Specific Module Name\\\", \\\"relatedActor\\\": \\\"Specific Actor Name\\\", \\\"source\\\": \\\"EXTRACTED, AI_INFERRED, or AI_RECOMMENDED\\\", \\\"confidenceScore\\\": 0.95, \\\"category\\\": \\\"CORE_ACTION, SECURITY, RELIABILITY, SCALABILITY, or COMPLIANCE\\\" }\\n" +
               "  ],\\n" +
               "  \\\"actors\\\": [\\n" +
               "    { \\\"name\\\": \\\"Actor Name (Human, Role, Device, External API)\\\", \\\"description\\\": \\\"Role and responsibilities\\\" }\\n" +
               "  ],\\n" +
               "  \\\"useCases\\\": [\\n" +
               "    { \\\"title\\\": \\\"Use Case Title\\\", \\\"description\\\": \\\"Step-by-step workflow\\\", \\\"actorName\\\": \\\"Related Actor Name\\\" }\\n" +
               "  ],\\n" +
               "  \\\"modules\\\": [\\n" +
               "    { \\\"name\\\": \\\"Specific Module Name\\\", \\\"purpose\\\": \\\"Core responsibility\\\", \\\"features\\\": [\\\"Feature 1\\\", \\\"Feature 2\\\"] }\\n" +
               "  ],\\n" +
               "  \\\"dbEntities\\\": [\\n" +
               "    { \\\"name\\\": \\\"Entity Name\\\", \\\"description\\\": \\\"What data is stored\\\", \\\"attributes\\\": [\\\"id: Long/UUID (PK)\\\", \\\"field: Type\\\", \\\"foreign_id: Long (FK)\\\"] }\\n" +
               "  ],\\n" +
               "  \\\"architectureOptions\\\": [\\n" +
               "    { \\\"type\\\": \\\"Architecture Pattern Name\\\", \\\"description\\\": \\\"Why and how pattern applies\\\", \\\"advantages\\\": \\\"Advantages\\\", \\\"limitations\\\": \\\"Limitations\\\", \\\"complexity\\\": \\\"Low/Moderate/High\\\", \\\"scalability\\\": \\\"Moderate/High/Very High\\\", \\\"deployment\\\": \\\"Target Infrastructure\\\" }\\n" +
               "  ],\\n" +
               "  \\\"diagrams\\\": [\\n" +
               "    { \\\"diagramType\\\": \\\"USE_CASE\\\", \\\"complexityLevel\\\": \\\"DETAILED\\\", \\\"mermaidCode\\\": \\\"Mermaid code\\\", \\\"explanation\\\": \\\"Explanation\\\" }\\n" +
               "  ],\\n" +
               "  \\\"insights\\\": {\\n" +
               "    \\\"advantages\\\": [\\\"Advantage 1\\\"],\\n" +
               "    \\\"limitations\\\": [\\\"Limitation 1\\\"],\\n" +
               "    \\\"risks\\\": [\\\"Risk 1\\\"],\\n" +
               "    \\\"futureScope\\\": [\\\"Future Enhancement 1\\\"],\\n" +
               "    \\\"techStack\\\": [\\\"Technology 1\\\", \\\"Technology 2\\\"],\\n" +
               "    \\\"effortEstimation\\\": \\\"Delivery estimate\\\"\\n" +
               "  }\\n" +
               "}";
    }

    private void parseAndSave(Project project, String jsonResponse, String originalText) throws JsonProcessingException {
        String safeJson = sanitizeJsonControlCharacters(jsonResponse);
        JsonNode rootNode = objectMapper.readTree(safeJson);

        // Run deterministic quality validation and post-processing filter on the generated tree
        rootNode = RequirementQualityEngine.sanitizeAndEnrichJsonTree(rootNode, originalText, project.getName(), objectMapper);

        if (rootNode.has("projectDomain") && (project.getDomain() == null || project.getDomain().trim().isEmpty())) {
            project.setDomain(rootNode.get("projectDomain").asText());
        }

        // Update project description if an overview was extracted from text and current description is short
        String extractedOverview = RequirementQualityEngine.extractOverviewFromText(originalText);
        if (extractedOverview != null && !extractedOverview.trim().isEmpty() && (project.getDescription() == null || project.getDescription().trim().isEmpty() || project.getDescription().length() < 30)) {
            project.setDescription(extractedOverview.trim());
            projectRepository.save(project);
        }

        if (rootNode.has("requirements") && rootNode.get("requirements").isArray()) {
            for (JsonNode reqNode : rootNode.get("requirements")) {
                Requirement req = new Requirement();
                req.setProject(project);
                req.setType(reqNode.path("type").asText("FUNCTIONAL"));
                req.setDescription(reqNode.path("description").asText(""));
                req.setPriority(reqNode.path("priority").asText("MEDIUM"));
                req.setRelatedModule(reqNode.path("relatedModule").asText(null));
                req.setRelatedActor(reqNode.path("relatedActor").asText(null));
                req.setSource(reqNode.path("source").asText("EXTRACTED"));
                req.setConfidenceScore(reqNode.path("confidenceScore").asDouble(0.95));
                req.setCategory(reqNode.path("category").asText("CORE_ACTION"));
                req.setIsUserEdited(false);
                requirementRepository.save(req);
            }
        }

        Map<String, Actor> actorMap = new HashMap<>();
        if (rootNode.has("actors") && rootNode.get("actors").isArray()) {
            for (JsonNode actorNode : rootNode.get("actors")) {
                Actor actor = new Actor();
                actor.setProject(project);
                actor.setName(actorNode.path("name").asText(""));
                actor.setDescription(actorNode.path("description").asText(""));
                actor.setIsUserEdited(false);
                Actor savedActor = actorRepository.save(actor);
                actorMap.put(savedActor.getName().toLowerCase().trim(), savedActor);
            }
        }

        if (rootNode.has("useCases") && rootNode.get("useCases").isArray()) {
            for (JsonNode ucNode : rootNode.get("useCases")) {
                UseCase uc = new UseCase();
                uc.setProject(project);
                uc.setTitle(ucNode.path("title").asText(""));
                uc.setDescription(ucNode.path("description").asText(""));
                String actorName = ucNode.path("actorName").asText("").toLowerCase().trim();
                if (actorMap.containsKey(actorName)) {
                    uc.setActor(actorMap.get(actorName));
                } else {
                    for (Map.Entry<String, Actor> entry : actorMap.entrySet()) {
                        if (actorName.contains(entry.getKey()) || entry.getKey().contains(actorName)) {
                            uc.setActor(entry.getValue());
                            break;
                        }
                    }
                }
                useCaseRepository.save(uc);
            }
        }

        if (rootNode.has("modules") && rootNode.get("modules").isArray()) {
            for (JsonNode modNode : rootNode.get("modules")) {
                Module mod = new Module();
                mod.setProject(project);
                mod.setName(modNode.path("name").asText(""));
                mod.setPurpose(modNode.path("purpose").asText(""));
                JsonNode featuresNode = modNode.path("features");
                if (featuresNode.isArray()) {
                    mod.setFeatures(featuresNode.toString());
                } else {
                    mod.setFeatures(objectMapper.writeValueAsString(List.of(featuresNode.asText())));
                }
                mod.setIsUserEdited(false);
                moduleRepository.save(mod);
            }
        }

        if (rootNode.has("dbEntities") && rootNode.get("dbEntities").isArray()) {
            for (JsonNode entNode : rootNode.get("dbEntities")) {
                DbEntity ent = new DbEntity();
                ent.setProject(project);
                ent.setName(entNode.path("name").asText(""));
                ent.setDescription(entNode.path("description").asText(""));
                JsonNode attrNode = entNode.path("attributes");
                if (attrNode.isArray()) {
                    ent.setAttributesJson(attrNode.toString());
                } else {
                    ent.setAttributesJson(objectMapper.writeValueAsString(List.of(attrNode.asText())));
                }
                ent.setIsUserEdited(false);
                dbEntityRepository.save(ent);
            }
        }

        if (rootNode.has("architectureOptions") && rootNode.get("architectureOptions").isArray()) {
            for (JsonNode archNode : rootNode.get("architectureOptions")) {
                ArchitectureOption arch = new ArchitectureOption();
                arch.setProject(project);
                arch.setType(archNode.path("type").asText(""));
                arch.setDescription(archNode.path("description").asText(""));
                arch.setAdvantages(archNode.path("advantages").asText(""));
                arch.setLimitations(archNode.path("limitations").asText(""));
                arch.setComplexity(archNode.path("complexity").asText("Moderate"));
                arch.setScalability(archNode.path("scalability").asText("High"));
                arch.setDeployment(archNode.path("deployment").asText("Cloud Native"));
                arch.setIsUserEdited(false);
                architectureOptionRepository.save(arch);
            }
        }

        if (rootNode.has("diagrams") && rootNode.get("diagrams").isArray()) {
            for (JsonNode diagNode : rootNode.get("diagrams")) {
                Diagram diag = new Diagram();
                diag.setProject(project);
                diag.setDiagramType(diagNode.path("diagramType").asText(""));
                diag.setComplexityLevel(diagNode.path("complexityLevel").asText("DETAILED"));

                String code = diagNode.path("mermaidCode").asText("");
                if (code.startsWith("```mermaid")) code = code.replace("```mermaid", "");
                if (code.startsWith("```")) code = code.replace("```", "");
                code = code.trim();

                diag.setMermaidCode(code);
                diag.setExplanation(diagNode.path("explanation").asText(""));
                diagramRepository.save(diag);
            }
        }

        if (rootNode.has("insights")) {
            JsonNode insNode = rootNode.get("insights");
            Insight ins = new Insight();
            ins.setProject(project);
            ins.setAdvantagesJson(insNode.path("advantages").toString());
            ins.setLimitationsJson(insNode.path("limitations").toString());
            ins.setRisksJson(insNode.path("risks").toString());
            ins.setFutureScopeJson(insNode.path("futureScope").toString());
            ins.setTechStackJson(insNode.path("techStack").toString());
            ins.setEffortEstimationJson(insNode.path("effortEstimation").asText("4-6 Months"));
            insightRepository.save(ins);
        }
    }

    private String sanitizeJsonControlCharacters(String json) {
        if (json == null) return "";
        StringBuilder result = new StringBuilder();
        boolean insideString = false;
        boolean escaped = false;

        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaped) {
                result.append(c);
                escaped = false;
                continue;
            }
            if (c == '\\') {
                result.append(c);
                escaped = true;
                continue;
            }
            if (c == '"') {
                insideString = !insideString;
                result.append(c);
                continue;
            }
            if (insideString) {
                switch (c) {
                    case '\n': result.append("\\n"); break;
                    case '\r': result.append("\\r"); break;
                    case '\t': result.append("\\t"); break;
                    case '\b': result.append("\\b"); break;
                    case '\f': result.append("\\f"); break;
                    default:
                        if (c < 0x20) {
                            result.append(String.format("\\u%04x", (int) c));
                        } else {
                            result.append(c);
                        }
                }
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }


    // =========================================================================
    // TRULY DOMAIN-INDEPENDENT UNIVERSAL REQUIREMENT ANALYZER & KNOWLEDGE SYNTHESIS ENGINE
    // =========================================================================

    public static class UniversalProjectAnalyzer {

        public enum DomainType {
            HEALTHCARE,
            EDUCATION,
            ECOMMERCE,
            BANKING_FINANCE,
            INSURANCE,
            HR_PAYROLL,
            LOGISTICS_TRANSPORTATION,
            AGRICULTURE,
            REAL_ESTATE,
            GOVERNMENT,
            SOCIAL_NETWORKING,
            ENTERTAINMENT,
            CLOUD_COMPUTING,
            AI_MACHINE_LEARNING,
            CYBERSECURITY,
            SAAS_PLATFORMS,
            TRAVEL_HOSPITALITY,
            CUSTOM_DOMAIN
        }

        public static class ParsedSpecDocument {
            public String projectName = "";
            public String overview = "";
            public List<String> objectives = new ArrayList<>();
            public List<String> rawFunctionalRequirements = new ArrayList<>();
            public List<String> rawNonFunctionalRequirements = new ArrayList<>();
            public List<String> explicitActors = new ArrayList<>();
            public List<String> explicitModules = new ArrayList<>();
            public List<String> explicitEntities = new ArrayList<>();
            public List<String> suggestedTechnologies = new ArrayList<>();
            public List<String> futureEnhancements = new ArrayList<>();
            public List<String> unclassifiedLines = new ArrayList<>();
        }

        public static class ProjectKnowledgeModel {
            public String domain;
            public String projectName;
            public String summary;
            public List<ReqData> functionalReqs = new ArrayList<>();
            public List<ReqData> nonFunctionalReqs = new ArrayList<>();
            public List<ActorData> actors = new ArrayList<>();
            public List<UseCaseData> useCases = new ArrayList<>();
            public List<ModuleData> modules = new ArrayList<>();
            public List<EntityData> entities = new ArrayList<>();
            public List<ArchData> archOptions = new ArrayList<>();
            public Map<String, String> diagrams = new LinkedHashMap<>();
            public List<String> advantages = new ArrayList<>();
            public List<String> limitations = new ArrayList<>();
            public List<String> risks = new ArrayList<>();
            public List<String> futureScope = new ArrayList<>();
            public List<String> techStack = new ArrayList<>();
            public String effortEstimation;
            public List<String> clarifications = new ArrayList<>();
            public List<String> assumptions = new ArrayList<>();
        }

        public static class ReqData {
            public String description;
            public String priority;
            public String relatedModule;
            public String relatedActor;
            public String source = "EXTRACTED"; // EXTRACTED, AI_INFERRED, AI_RECOMMENDED
            public double confidenceScore = 0.95;
            public String category = "CORE_ACTION"; // CORE_ACTION, SECURITY, RELIABILITY, SCALABILITY, COMPLIANCE

            public ReqData(String d, String p, String m, String a) {
                this(d, p, m, a, "EXTRACTED", 0.95, "CORE_ACTION");
            }

            public ReqData(String d, String p, String m, String a, String s, double c, String cat) {
                this.description = d;
                this.priority = p;
                this.relatedModule = m;
                this.relatedActor = a;
                this.source = s;
                this.confidenceScore = c;
                this.category = cat;
            }
        }

        public static class ActorData {
            public String name;
            public String description;
            public ActorData(String n, String d) { this.name = n; this.description = d; }
        }

        public static class UseCaseData {
            public String title;
            public String description;
            public String actorName;
            public UseCaseData(String t, String d, String a) { this.title = t; this.description = d; this.actorName = a; }
        }

        public static class ModuleData {
            public String name;
            public String purpose;
            public List<String> features = new ArrayList<>();
            public ModuleData(String n, String p, List<String> f) { this.name = n; this.purpose = p; this.features = f; }
        }

        public static class EntityData {
            public String name;
            public String description;
            public List<String> attributes = new ArrayList<>();
            public EntityData(String n, String d, List<String> a) { this.name = n; this.description = d; this.attributes = a; }
        }

        public static class ArchData {
            public String type;
            public String description;
            public String advantages;
            public String limitations;
            public String complexity;
            public String scalability;
            public String deployment;
            public ArchData(String t, String d, String a, String l, String c, String s, String dep) {
                this.type = t; this.description = d; this.advantages = a; this.limitations = l;
                this.complexity = c; this.scalability = s; this.deployment = dep;
            }
        }

        public static class DomainProfile {
            public DomainType type;
            public String domainTitle;
            public List<ActorData> canonicalActors = new ArrayList<>();
            public List<ModuleData> defaultModules = new ArrayList<>();
            public List<EntityData> defaultEntities = new ArrayList<>();
            public List<ReqData> inferredNfrs = new ArrayList<>();
            public List<ReqData> recommendedNfrs = new ArrayList<>();
            public Map<String, List<String>> moduleKeywordMap = new LinkedHashMap<>();
            public String primaryOperation = "Operation";
            public String secondaryOperation = "Processing";
            public String entityRelationshipVerb = "manages";
        }

        // =========================================================================
        // DOMAIN KNOWLEDGE REGISTRY (17 PREDEFINED DOMAINS + CUSTOM DOMAIN SYNTHESIZER)
        // =========================================================================

        public static class DomainRegistry {

            public static DomainType detectDomain(String name, String text) {
                String combined = ((name != null ? name : "") + " " + (text != null ? text : "")).toLowerCase();

                Map<DomainType, Integer> scores = new HashMap<>();
                for (DomainType dt : DomainType.values()) {
                    scores.put(dt, 0);
                }

                // 1. HEALTHCARE
                scoreMatch(scores, DomainType.HEALTHCARE, combined,
                    "hospital", "patient", "doctor", "physician", "clinic", "clinical", "telemedicine",
                    "prescription", "medical record", "health record", "ehr", "emr", "healthcare", "nurse", "ward", "triage");

                // 2. EDUCATION
                scoreMatch(scores, DomainType.EDUCATION, combined,
                    "student", "course", "curriculum", "enrollment", "grade", "grading", "school", "university",
                    "faculty", "lms", "tuition", "attendance", "teacher", "instructor", "academic", "exam", "syllabus");

                // 3. ECOMMERCE
                scoreMatch(scores, DomainType.ECOMMERCE, combined,
                    "ecommerce", "e-commerce", "cart", "checkout", "store", "product catalog", "merchant",
                    "inventory", "order fulfillment", "marketplace", "buyer", "seller", "shopping", "catalog", "sku");

                // 4. BANKING_FINANCE
                scoreMatch(scores, DomainType.BANKING_FINANCE, combined,
                    "bank", "banking", "account balance", "fund transfer", "ledger", "loan", "fraud detection",
                    "credit card", "deposit", "atm", "fintech", "wealth", "interest rate", "wire transfer");

                // 5. INSURANCE
                scoreMatch(scores, DomainType.INSURANCE, combined,
                    "insurance", "policy", "policyholder", "claim", "claims", "underwriting", "premium",
                    "coverage", "adjuster", "actuary", "deductible", "loss adjust");

                // 6. HR_PAYROLL
                scoreMatch(scores, DomainType.HR_PAYROLL, combined,
                    "payroll", "employee", "leave management", "attendance tracking", "salary", "recruitment",
                    "human resources", "timesheet", "benefits", "pay slip", "tax deduction", "compensation");

                // 7. LOGISTICS_TRANSPORTATION
                scoreMatch(scores, DomainType.LOGISTICS_TRANSPORTATION, combined,
                    "logistics", "freight", "fleet", "shipment", "cargo", "warehouse", "delivery tracking",
                    "courier", "transportation", "route optimization", "carrier", "waybill", "dispatch", "telematics");

                // 8. AGRICULTURE
                scoreMatch(scores, DomainType.AGRICULTURE, combined,
                    "agriculture", "crop", "farming", "soil", "harvest", "drone", "irrigation", "precision ag",
                    "agronomy", "agri", "fertilizer", "field parcel", "ndvi", "yield forecast");

                // 9. REAL_ESTATE
                scoreMatch(scores, DomainType.REAL_ESTATE, combined,
                    "real estate", "property", "tenant", "lease", "landlord", "rental", "listing", "escrow",
                    "realtor", "broker", "mortgage", "housing", "workorder", "tenancy");

                // 10. GOVERNMENT
                scoreMatch(scores, DomainType.GOVERNMENT, combined,
                    "government", "citizen", "public service", "permit", "license", "civic", "municipal",
                    "welfare", "e-governance", "public sector", "grievance", "public records", "compliance audit");

                // 11. SOCIAL_NETWORKING
                scoreMatch(scores, DomainType.SOCIAL_NETWORKING, combined,
                    "social network", "feed", "followers", "posts", "direct message", "friend graph", "creator",
                    "social media", "timeline", "comments", "reactions", "hashtag", "viral");

                // 12. ENTERTAINMENT
                scoreMatch(scores, DomainType.ENTERTAINMENT, combined,
                    "streaming", "video on demand", "music", "media streaming", "content catalog", "drm",
                    "ticket", "broadcasting", "multimedia", "player", "playlist", "hls", "dash");

                // 13. CLOUD_COMPUTING
                scoreMatch(scores, DomainType.CLOUD_COMPUTING, combined,
                    "cloud", "kubernetes", "container orchestration", "virtual machine", "load balancer", "sre", "vpc",
                    "cloud infrastructure", "container cluster", "auto-scaling", "serverless", "multi-cloud");

                // 14. AI_MACHINE_LEARNING
                scoreMatch(scores, DomainType.AI_MACHINE_LEARNING, combined,
                    "machine learning", "deep learning", "model training", "neural network", "dataset curation", "inference serving",
                    "prediction api", "llm", "mlops", "feature store", "ai model", "hyperparameter", "model registry");

                // 15. CYBERSECURITY
                scoreMatch(scores, DomainType.CYBERSECURITY, combined,
                    "cybersecurity", "threat detection", "siem", "soc", "vulnerability scan", "firewall rule", "incident response",
                    "endpoint quarantine", "malware", "zero trust", "security analytics", "intrusion", "ciso", "exploit");

                // 16. SAAS_PLATFORMS
                scoreMatch(scores, DomainType.SAAS_PLATFORMS, combined,
                    "saas", "multi-tenant", "workspace management", "subscription billing", "tier pricing", "api key gateway", "webhook dispatcher",
                    "tenant isolation", "organization hierarchy", "b2b saas");

                // 17. TRAVEL_HOSPITALITY
                scoreMatch(scores, DomainType.TRAVEL_HOSPITALITY, combined,
                    "travel", "flight", "hotel", "booking", "reservation", "itinerary", "hospitality", "guest",
                    "tourism", "vacation", "resort", "airline", "boarding pass", "room inventory");

                DomainType bestDomain = DomainType.CUSTOM_DOMAIN;
                int maxScore = 0;
                for (Map.Entry<DomainType, Integer> entry : scores.entrySet()) {
                    if (entry.getValue() > maxScore) {
                        maxScore = entry.getValue();
                        bestDomain = entry.getKey();
                    }
                }

                // If score is too low (< 3), classify as generic/custom domain
                return (maxScore >= 3) ? bestDomain : DomainType.CUSTOM_DOMAIN;
            }

            private static void scoreMatch(Map<DomainType, Integer> scores, DomainType type, String text, String... keywords) {
                int count = 0;
                for (String kw : keywords) {
                    if (text.contains(kw)) {
                        count += (kw.length() > 6) ? 2 : 1;
                    }
                }
                scores.put(type, scores.getOrDefault(type, 0) + count);
            }

            public static DomainProfile resolveDomain(String name, String text, ParsedSpecDocument doc) {
                String combined = ((name != null ? name : "") + " " + (text != null ? text : "")).toLowerCase();
                Map<DomainType, Integer> scores = new HashMap<>();
                for (DomainType dt : DomainType.values()) scores.put(dt, 0);

                scoreMatch(scores, DomainType.HEALTHCARE, combined, "hospital", "patient", "doctor", "physician", "clinic", "clinical", "telemedicine", "prescription", "medical record", "health record", "ehr", "emr", "healthcare", "nurse", "ward", "triage");
                scoreMatch(scores, DomainType.EDUCATION, combined, "student", "course", "curriculum", "enrollment", "grade", "grading", "school", "university", "faculty", "lms", "tuition", "attendance", "teacher", "instructor", "academic", "exam", "syllabus");
                scoreMatch(scores, DomainType.ECOMMERCE, combined, "ecommerce", "e-commerce", "cart", "checkout", "store", "product catalog", "merchant", "inventory", "order fulfillment", "marketplace", "buyer", "seller", "shopping", "catalog", "sku");
                scoreMatch(scores, DomainType.BANKING_FINANCE, combined, "bank", "banking", "account balance", "fund transfer", "ledger", "loan", "fraud detection", "credit card", "deposit", "atm", "fintech", "wealth", "interest rate", "wire transfer");
                scoreMatch(scores, DomainType.INSURANCE, combined, "insurance", "policy", "policyholder", "claim", "claims", "underwriting", "premium", "coverage", "adjuster", "actuary", "deductible", "loss adjust");
                scoreMatch(scores, DomainType.HR_PAYROLL, combined, "payroll", "employee", "leave management", "attendance tracking", "salary", "recruitment", "human resources", "timesheet", "benefits", "pay slip", "tax deduction", "compensation");
                scoreMatch(scores, DomainType.LOGISTICS_TRANSPORTATION, combined, "logistics", "freight", "fleet", "shipment", "cargo", "warehouse", "delivery tracking", "courier", "transportation", "route optimization", "carrier", "waybill", "dispatch", "telematics");
                scoreMatch(scores, DomainType.AGRICULTURE, combined, "agriculture", "crop", "farming", "soil", "harvest", "drone", "irrigation", "precision ag", "agronomy", "agri", "fertilizer", "field parcel", "ndvi", "yield forecast");
                scoreMatch(scores, DomainType.REAL_ESTATE, combined, "real estate", "property", "tenant", "lease", "landlord", "rental", "listing", "escrow", "realtor", "broker", "mortgage", "housing", "workorder", "tenancy");
                scoreMatch(scores, DomainType.GOVERNMENT, combined, "government", "citizen", "public service", "permit", "license", "civic", "municipal", "welfare", "e-governance", "public sector", "grievance", "public records", "compliance audit");
                scoreMatch(scores, DomainType.SOCIAL_NETWORKING, combined, "social network", "feed", "followers", "posts", "direct message", "community", "likes", "moderation");
                scoreMatch(scores, DomainType.ENTERTAINMENT, combined, "streaming", "media", "video", "music", "playlist", "ticket", "gaming", "entertainment", "subscription");
                scoreMatch(scores, DomainType.CLOUD_COMPUTING, combined, "cloud", "kubernetes", "container", "serverless", "terraform", "devops", "prometheus", "microservice", "api key");
                scoreMatch(scores, DomainType.AI_MACHINE_LEARNING, combined, "machine learning", "neural", "training", "inference", "dataset", "model", "llm", "drift", "feature store");
                scoreMatch(scores, DomainType.CYBERSECURITY, combined, "cybersecurity", "siem", "threat", "vulnerability", "quarantine", "forensic", "firewall", "intrusion", "soc", "incident");
                scoreMatch(scores, DomainType.SAAS_PLATFORMS, combined, "saas", "multi-tenant", "workspace", "subscription", "billing", "seat", "organization");
                scoreMatch(scores, DomainType.TRAVEL_HOSPITALITY, combined, "travel", "flight", "hotel", "booking", "reservation", "itinerary", "hospitality", "guest", "tourism", "vacation", "resort", "airline", "boarding pass", "room inventory");

                List<Map.Entry<DomainType, Integer>> ranked = scores.entrySet().stream()
                        .filter(e -> e.getKey() != DomainType.CUSTOM_DOMAIN && e.getValue() >= 3)
                        .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                        .toList();

                if (ranked.isEmpty()) {
                    return buildCustomDomainProfile(name, text, doc);
                }

                DomainProfile primary = getPredefinedProfile(ranked.get(0).getKey(), name, text, doc);
                int topScore = ranked.get(0).getValue();

                // Multi-domain fusion when secondary domain also has strong presence
                if (ranked.size() > 1 && ranked.get(1).getValue() >= Math.max(4, topScore / 2)) {
                    DomainProfile secondary = getPredefinedProfile(ranked.get(1).getKey(), name, text, doc);
                    primary.domainTitle = primary.domainTitle + " + " + secondary.domainTitle;
                    List<ModuleData> mergedMods = new ArrayList<>(primary.defaultModules);
                    Set<String> modNames = new HashSet<>();
                    mergedMods.forEach(m -> modNames.add(m.name.toLowerCase()));
                    for (ModuleData sm : secondary.defaultModules) {
                        if (modNames.add(sm.name.toLowerCase()) && mergedMods.size() < 10) {
                            mergedMods.add(sm);
                        }
                    }
                    primary.defaultModules = mergedMods;
                    if (secondary.moduleKeywordMap != null) {
                        primary.moduleKeywordMap.putAll(secondary.moduleKeywordMap);
                    }
                }
                return primary;
            }

            private static DomainProfile getPredefinedProfile(DomainType type, String name, String fullText, ParsedSpecDocument doc) {
                DomainProfile p = new DomainProfile();
                p.type = type;

                switch (type) {
                    case HEALTHCARE:
                        p.domainTitle = "Hospital Management & Healthcare System";
                        p.primaryOperation = "Appointment Booking";
                        p.secondaryOperation = "Prescription Generation";
                        p.entityRelationshipVerb = "generates";
                        p.canonicalActors = List.of(
                            new ActorData("Patient", "Registers accounts, searches doctor availability, books appointments, and views medical prescriptions."),
                            new ActorData("Doctor", "Reviews scheduled patient appointments, inspects clinical history, and issues digital prescriptions."),
                            new ActorData("Administrator", "Oversees hospital department structure, manages staff profiles, and monitors bed allocations.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("Authentication & User Management", "Role-based authentication, user registration, credential management, and session control.", List.of("User Registration", "RBAC Guard", "Session Controller")),
                            new ModuleData("Patient Management", "Patient registration, demographic maintenance, admission history, and patient portal access.", List.of("Demographic Registry", "Admission Tracker", "Patient Portal")),
                            new ModuleData("Doctor Management", "Physician credential profiles, clinical specialties, department assignments, and consultation hours.", List.of("Specialty Directory", "Roster Schedule", "Consultation Calendar")),
                            new ModuleData("Appointment Management", "Appointment booking, scheduling, doctor availability calendars, and visit status updates.", List.of("Calendar Engine", "Booking Dispatcher", "Visit Status Tracker")),
                            new ModuleData("Prescription Management", "Digital prescription authoring, dosage instructions, electronic records, and pharmacy dispatch.", List.of("Prescription Creator", "Dosage Validator", "Pharmacy Dispatcher")),
                            new ModuleData("Medical Records Management", "Electronic health records (EHR/EMR), diagnostic notes, lab test results, and clinical observations.", List.of("EHR Vault", "Diagnostic Lab Hub", "Clinical Timeline")),
                            new ModuleData("Notification Management", "Automated appointment reminders, SMS alerts, email notifications, and health dispatches.", List.of("SMS Dispatch Worker", "Email Reminder Pipeline", "Event Broadcaster")),
                            new ModuleData("Department Management", "Hospital department configuration, ward allocations, ICU bed availability, and staff allocation.", List.of("Department Registry", "Bed Capacity Monitor", "Ward Controller"))
                        );
                        p.moduleKeywordMap.put("Appointment Management", List.of("appointment", "appointments", "book", "booking", "schedule", "scheduling", "calendar", "visit"));
                        p.moduleKeywordMap.put("Prescription Management", List.of("prescription", "prescriptions", "prescribe", "medication", "medicine", "drug", "dosage", "pharmacy"));
                        p.moduleKeywordMap.put("Medical Records Management", List.of("medical record", "records", "lab result", "lab results", "ehr", "emr", "diagnosis", "vitals", "history"));
                        p.moduleKeywordMap.put("Notification Management", List.of("notification", "notifications", "sms", "email", "alert", "alerts", "reminder", "reminders"));
                        p.moduleKeywordMap.put("Department Management", List.of("department", "departments", "ward", "wards", "bed", "beds", "icu", "staff profile"));
                        p.moduleKeywordMap.put("Authentication & User Management", List.of("register", "registration", "login", "log in", "password", "authenticate", "credentials", "session"));
                        p.moduleKeywordMap.put("Doctor Management", List.of("doctor", "doctors", "physician", "physicians", "specialist"));
                        p.moduleKeywordMap.put("Patient Management", List.of("patient", "patients"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"), createDomainEntity("Patient"), createDomainEntity("Doctor"),
                            createDomainEntity("Department"), createDomainEntity("Appointment"), createDomainEntity("Prescription"),
                            createDomainEntity("MedicalRecord"), createDomainEntity("Notification")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("Medical Data Privacy & Regulatory Compliance (HIPAA / GDPR): Enforce strict role-based data isolation ensuring patient health records are accessible only to authorized care teams.", "HIGH", "Medical Records Management", "Administrator", "AI_INFERRED", 0.95, "COMPLIANCE"),
                            new ReqData("Immutable Clinical Audit Logging: Log tamper-evident, time-stamped audit records for all medical record views, diagnosis alterations, and prescription dispatches.", "HIGH", "Medical Records Management", "Administrator", "AI_INFERRED", 0.90, "COMPLIANCE")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — High Availability Target: Deploy multi-zone database replication and load balancing to target 99.9% portal uptime with automated failover.", "MEDIUM", "Authentication & User Management", "Administrator", "AI_RECOMMENDED", 0.80, "RELIABILITY"),
                            new ReqData("AI Recommendation — Scalability & Response Latency: Scale API endpoints to sustain concurrent user appointment searches with sub-second response times during peak hours.", "MEDIUM", "Appointment Management", "Patient", "AI_RECOMMENDED", 0.75, "SCALABILITY"),
                            new ReqData("AI Recommendation — Data Encryption Standard: Encrypt sensitive patient records at rest using AES-256 and enforce TLS 1.3 encryption for all network traffic in transit.", "HIGH", "Medical Records Management", "Administrator", "AI_RECOMMENDED", 0.80, "SECURITY")
                        );
                        break;

                    case EDUCATION:
                        p.domainTitle = "Education & Learning Management Platform";
                        p.primaryOperation = "Course Enrollment";
                        p.secondaryOperation = "Grade Submission";
                        p.entityRelationshipVerb = "enrolls_in";
                        p.canonicalActors = List.of(
                            new ActorData("Student", "Enrolls in academic courses, submits course assignments, tracks attendance, and views semester grade reports."),
                            new ActorData("Instructor", "Publishes course materials, manages assignment submissions, records attendance, and submits student grades."),
                            new ActorData("Academic Administrator", "Oversees curriculum programs, manages faculty departments, and approves graduation audits.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("Authentication & Identity Management", "Multi-factor authentication, student and faculty credentials, and role access control.", List.of("Student Identity Provider", "Faculty Access Guard", "SSO Integrator")),
                            new ModuleData("Course & Curriculum Management", "Course catalog listings, syllabus publishing, prerequisite rules, and semester schedules.", List.of("Course Catalog Registry", "Syllabus Publisher", "Prerequisite Validator")),
                            new ModuleData("Student Enrollment & Admissions", "Course enrollment, waitlist automation, add/drop workflows, and admission verification.", List.of("Enrollment Dispatcher", "Waitlist Engine", "Registration Gateway")),
                            new ModuleData("Grading & Assessment Engine", "Assignment submission, rubric grading, GPA calculation, and transcript generation.", List.of("Assignment Submitter", "Gradebook Calculator", "Transcript Generator")),
                            new ModuleData("Attendance & Class Scheduling", "Lecture room assignments, timetable scheduling, and biometric/digital attendance logging.", List.of("Timetable Orchestrator", "Attendance Tracker", "Room Allocator")),
                            new ModuleData("Student Portal & LMS", "Interactive learning materials, discussion forums, announcement boards, and study resources.", List.of("Learning Resource Hub", "Discussion Forum", "Student Dashboard")),
                            new ModuleData("Faculty & Department Administration", "Faculty workload tracking, department budget allocations, and accreditation compliance.", List.of("Workload Balancer", "Faculty Directory", "Accreditation Monitor")),
                            new ModuleData("Communication & Notification Subsystem", "Academic deadline alerts, semester notices, grade publication SMS, and email alerts.", List.of("SMS Dispatcher", "Academic Notice Board", "Email Pipeline"))
                        );
                        p.moduleKeywordMap.put("Student Enrollment & Admissions", List.of("enroll", "enrollment", "register course", "registration", "admissions", "waitlist", "add/drop"));
                        p.moduleKeywordMap.put("Grading & Assessment Engine", List.of("grade", "grading", "grades", "assignment", "assignments", "exam", "transcript", "gpa", "quiz", "rubric"));
                        p.moduleKeywordMap.put("Course & Curriculum Management", List.of("course", "courses", "curriculum", "syllabus", "prerequisite", "catalog", "class"));
                        p.moduleKeywordMap.put("Attendance & Class Scheduling", List.of("attendance", "schedule", "timetable", "lecture", "room", "calendar"));
                        p.moduleKeywordMap.put("Communication & Notification Subsystem", List.of("notification", "notifications", "sms", "email", "alert", "reminder", "notice"));
                        p.moduleKeywordMap.put("Student Portal & LMS", List.of("portal", "forum", "material", "study", "discussion", "download"));
                        p.moduleKeywordMap.put("Authentication & Identity Management", List.of("login", "password", "authenticate", "credentials", "session", "role"));
                        p.moduleKeywordMap.put("Faculty & Department Administration", List.of("faculty", "department", "staff", "workload", "dean", "professor"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"), createDomainEntity("Student"), createDomainEntity("Instructor"),
                            createDomainEntity("Course"), createDomainEntity("Enrollment"), createDomainEntity("Assignment"),
                            createDomainEntity("GradeRecord"), createDomainEntity("Notification")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("Educational Privacy Compliance (FERPA / COPPA): Guarantee confidentiality of student educational records and grades, restricting access to authorized guardians and academic personnel.", "HIGH", "Grading & Assessment Engine", "Academic Administrator", "AI_INFERRED", 0.95, "COMPLIANCE"),
                            new ReqData("Academic Audit Trail Integrity: Maintain immutable, time-stamped history logs for all grade submissions, grade changes, and enrollment status modifications.", "HIGH", "Grading & Assessment Engine", "Academic Administrator", "AI_INFERRED", 0.90, "COMPLIANCE")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — Peak Enrollment Concurrency: Scale course enrollment workers to sustain high concurrency during semester registration opening hours.", "HIGH", "Student Enrollment & Admissions", "Student", "AI_RECOMMENDED", 0.80, "SCALABILITY"),
                            new ReqData("AI Recommendation — Course Catalog Search SLA: Optimize full-text course catalog and prerequisite search queries to return in under 200 milliseconds.", "MEDIUM", "Course & Curriculum Management", "Student", "AI_RECOMMENDED", 0.75, "SCALABILITY"),
                            new ReqData("AI Recommendation — Automated Grade Archive Snapshots: Implement automated nightly encrypted database backups of student transcripts and final course evaluations.", "MEDIUM", "Grading & Assessment Engine", "Academic Administrator", "AI_RECOMMENDED", 0.80, "RELIABILITY")
                        );
                        break;

                    case ECOMMERCE:
                        p.domainTitle = "E-Commerce & Distributed Marketplace Platform";
                        p.primaryOperation = "Order Placement";
                        p.secondaryOperation = "Inventory Reservation";
                        p.entityRelationshipVerb = "contains";
                        p.canonicalActors = List.of(
                            new ActorData("Customer", "Browses catalog items, adds products to shopping cart, completes checkout, and tracks orders."),
                            new ActorData("Merchant Seller", "Manages product inventory, updates pricing, fulfills orders, and views sales revenue analytics."),
                            new ActorData("Warehouse Operator", "Scans order barcodes, packs fulfillment parcels, and dispatches packages to logistics couriers.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("User Authentication & Profile Management", "Customer registration, merchant onboarding, multi-factor login, and address book vault.", List.of("Customer Sign-in", "Merchant Onboarding", "Address Vault")),
                            new ModuleData("Product Catalog & Search Engine", "Product indexing, facet filtering, category hierarchies, and search query suggestions.", List.of("Search Indexer", "Facet Filter", "Catalog Manager")),
                            new ModuleData("Shopping Cart & Wishlist Service", "Real-time cart state, session persistence, promotional coupon evaluation, and stock reservation.", List.of("Cart Manager", "Wishlist Syncer", "Coupon Evaluator")),
                            new ModuleData("Order Processing & Checkout Pipeline", "Checkout orchestration, order lifecycle state machine, tax calculation, and receipt generation.", List.of("Order State Machine", "Tax Engine", "Receipt Builder")),
                            new ModuleData("Payment Gateway & Invoicing", "PCI-DSS tokenized payments, multi-currency processing, refund automation, and ledger settlement.", List.of("Payment Tokenizer", "Refund Handler", "Settlement Ledger")),
                            new ModuleData("Inventory & Stock Fulfillment", "Real-time stock reservation, low-stock threshold alerting, and warehouse SKU allocations.", List.of("Stock Guard", "Threshold Notifier", "SKU Allocator")),
                            new ModuleData("Shipping & Delivery Tracking", "Carrier dispatch integration, automated shipping label generation, and GPS package tracking.", List.of("Carrier Dispatcher", "Label Generator", "Live Parcel Tracker")),
                            new ModuleData("Review & Rating Subsystem", "Verified purchaser reviews, star rating aggregations, and sentiment moderation.", List.of("Review Aggregator", "Purchaser Verifier", "Moderation Guard"))
                        );
                        p.moduleKeywordMap.put("Product Catalog & Search Engine", List.of("product", "products", "catalog", "search", "category", "filter", "item", "sku"));
                        p.moduleKeywordMap.put("Shopping Cart & Wishlist Service", List.of("cart", "shopping cart", "wishlist", "coupon", "discount", "basket"));
                        p.moduleKeywordMap.put("Order Processing & Checkout Pipeline", List.of("order", "orders", "checkout", "place order", "purchase", "invoice"));
                        p.moduleKeywordMap.put("Payment Gateway & Invoicing", List.of("payment", "pay", "credit card", "stripe", "refund", "billing", "gateway"));
                        p.moduleKeywordMap.put("Inventory & Stock Fulfillment", List.of("inventory", "stock", "warehouse", "fulfill", "fulfillment", "supply"));
                        p.moduleKeywordMap.put("Shipping & Delivery Tracking", List.of("ship", "shipping", "delivery", "track", "tracking", "carrier", "parcel"));
                        p.moduleKeywordMap.put("Review & Rating Subsystem", List.of("review", "reviews", "rating", "ratings", "feedback", "comment"));
                        p.moduleKeywordMap.put("User Authentication & Profile Management", List.of("register", "login", "profile", "account", "customer", "merchant"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"), createDomainEntity("Customer"), createDomainEntity("Product"),
                            createDomainEntity("Category"), createDomainEntity("Order"), createDomainEntity("OrderItem"),
                            createDomainEntity("Payment"), createDomainEntity("Shipment")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("Payment Card Data Security (PCI-DSS): Customer credit card numbers and CVV codes must never be persisted; payment tokens must be handled via certified vaults.", "HIGH", "Payment Gateway & Invoicing", "Customer", "AI_INFERRED", 0.98, "SECURITY"),
                            new ReqData("Transactional Inventory Consistency: Maintain ACID transactional guarantees during checkout to prevent duplicate inventory deduction under concurrent purchases.", "HIGH", "Inventory & Stock Fulfillment", "Warehouse Operator", "AI_INFERRED", 0.95, "RELIABILITY")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — Flash Sale Peak Throughput: Architect stateless order checkout pods capable of sustaining 5,000 checkout transactions per second during holiday peak sales.", "HIGH", "Order Processing & Checkout Pipeline", "Customer", "AI_RECOMMENDED", 0.85, "SCALABILITY"),
                            new ReqData("AI Recommendation — Catalog Search Response SLA: Utilize distributed in-memory cache and Elasticsearch to achieve sub-50ms catalog search response latency.", "MEDIUM", "Product Catalog & Search Engine", "Customer", "AI_RECOMMENDED", 0.80, "SCALABILITY"),
                            new ReqData("AI Recommendation — Multi-Region Cart Durability: Replicate shopping cart state to geo-distributed Redis clusters with automated failover.", "MEDIUM", "Shopping Cart & Wishlist Service", "Customer", "AI_RECOMMENDED", 0.75, "RELIABILITY")
                        );
                        break;

                    case BANKING_FINANCE:
                        p.domainTitle = "Banking & Financial Services Platform";
                        p.primaryOperation = "Fund Transfer";
                        p.secondaryOperation = "Ledger Audit Logging";
                        p.entityRelationshipVerb = "holds";
                        p.canonicalActors = List.of(
                            new ActorData("Account Holder", "Views account balance, initiates domestic/international fund transfers, and requests credit loans."),
                            new ActorData("Loan Officer", "Reviews loan applications, assesses credit scores, and authorizes lending disbursements."),
                            new ActorData("Compliance & Fraud Analyst", "Monitors anomalous transaction alerts, investigates AML compliance, and freezes high-risk accounts.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("Customer Authentication & MFA Guard", "Biometric and OTP authentication, session hardening, and device fingerprint verification.", List.of("Biometric Authenticator", "OTP Gateway", "Device Fingerprinter")),
                            new ModuleData("Account & Balance Management", "Account opening, multi-currency balance ledgers, interest accrual, and account tier settings.", List.of("Account Registry", "Balance Calculator", "Tier Manager")),
                            new ModuleData("Fund Transfer & Payment Gateway", "Instant wire transfers, ACH batch clearing, SWIFT foreign exchange, and QR payments.", List.of("Wire Engine", "ACH Cleared Dispatcher", "FX Rate Converter")),
                            new ModuleData("Core Transaction Ledger Engine", "Double-entry immutable financial ledger, transaction journals, and end-of-day reconciliations.", List.of("Double-Entry Bookkeeper", "Journal Auditor", "Reconciliation Engine")),
                            new ModuleData("Loan & Credit Evaluation Service", "Credit bureau scoring, loan eligibility assessment, collateral tracking, and installment schedules.", List.of("Credit Scorer", "Underwriting Engine", "Installment Scheduler")),
                            new ModuleData("Fraud Detection & Risk Scoring", "Real-time transaction anomaly detection, velocity checks, and automatic risk quarantines.", List.of("Anomaly Detector", "Velocity Guard", "Risk Quarantine Dispatcher")),
                            new ModuleData("Regulatory Compliance & Reporting", "Anti-Money Laundering (AML), Know Your Customer (KYC) verification, and statutory reporting.", List.of("KYC Verifier", "AML Suspicious Reporter", "Statutory Export Engine")),
                            new ModuleData("Notification & Transaction Alerting", "Instant push notifications, SMS debit/credit alerts, and monthly e-statement delivery.", List.of("SMS Debit Notifier", "Push Dispatcher", "E-Statement Compiler"))
                        );
                        p.moduleKeywordMap.put("Fund Transfer & Payment Gateway", List.of("transfer", "wire", "payment", "send money", "ach", "swift", "remittance"));
                        p.moduleKeywordMap.put("Core Transaction Ledger Engine", List.of("ledger", "transaction", "transactions", "balance", "audit", "reconciliation", "journal"));
                        p.moduleKeywordMap.put("Loan & Credit Evaluation Service", List.of("loan", "credit", "borrow", "lending", "mortgage", "collateral", "interest"));
                        p.moduleKeywordMap.put("Fraud Detection & Risk Scoring", List.of("fraud", "risk", "anomaly", "suspicious", "quarantine", "freeze", "aml"));
                        p.moduleKeywordMap.put("Customer Authentication & MFA Guard", List.of("login", "mfa", "otp", "biometric", "password", "authenticate", "credentials"));
                        p.moduleKeywordMap.put("Regulatory Compliance & Reporting", List.of("compliance", "kyc", "regulatory", "sanctions", "reporting", "tax"));
                        p.moduleKeywordMap.put("Account & Balance Management", List.of("account", "accounts", "deposit", "savings", "checking", "holder"));
                        p.moduleKeywordMap.put("Notification & Transaction Alerting", List.of("alert", "alerts", "notification", "sms", "statement", "receipt"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"), createDomainEntity("Customer"), createDomainEntity("BankAccount"),
                            createDomainEntity("Transaction"), createDomainEntity("LedgerEntry"), createDomainEntity("LoanApplication"),
                            createDomainEntity("FraudAlert"), createDomainEntity("Notification")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("Immutable Double-Entry Ledger (SOX / Financial Regulations): Every monetary debit must have an equal credit balancing entry; historical journal ledger rows must be cryptographically immutable.", "HIGH", "Core Transaction Ledger Engine", "Account Holder", "AI_INFERRED", 0.98, "COMPLIANCE"),
                            new ReqData("Anti-Money Laundering (AML) & KYC Isolation: Customer verification records and sanctions watch-lists must be verified prior to processing cross-border transactions.", "HIGH", "Regulatory Compliance & Reporting", "Compliance & Fraud Analyst", "AI_INFERRED", 0.95, "COMPLIANCE")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — Financial High Availability (99.999% SLA): Deploy multi-region active-active database clusters to target less than 5 minutes of downtime annually.", "HIGH", "Account & Balance Management", "Account Holder", "AI_RECOMMENDED", 0.85, "RELIABILITY"),
                            new ReqData("AI Recommendation — Transaction Latency Target: Guarantee wire and transfer validation processing within 50 milliseconds under high concurrent load.", "HIGH", "Fund Transfer & Payment Gateway", "Account Holder", "AI_RECOMMENDED", 0.80, "SCALABILITY"),
                            new ReqData("AI Recommendation — End-to-End Cryptographic Signing: Enforce hardware security module (HSM) key signing for inter-bank transaction settlement payloads.", "HIGH", "Core Transaction Ledger Engine", "Compliance & Fraud Analyst", "AI_RECOMMENDED", 0.85, "SECURITY")
                        );
                        break;

                    case LOGISTICS_TRANSPORTATION:
                        p.domainTitle = "Logistics & Supply Chain Orchestration Platform";
                        p.primaryOperation = "Freight Dispatch";
                        p.secondaryOperation = "Route Optimization";
                        p.entityRelationshipVerb = "transports";
                        p.canonicalActors = List.of(
                            new ActorData("Shipper", "Creates cargo booking requests, prints bill of lading waybills, and tracks freight milestones."),
                            new ActorData("Fleet Driver", "Receives turn-by-turn route waypoints, logs cargo loading timestamps, and captures digital proof-of-delivery."),
                            new ActorData("Warehouse Dispatcher", "Orchestrates carrier fleet assignments, supervises loading docks, and manages cross-docking inventory.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("Authentication & Carrier Verification", "Carrier credential validation, commercial driver license (CDL) verification, and login.", List.of("Carrier Validator", "CDL Checker", "Session Guard")),
                            new ModuleData("Shipment Booking & Order Ingestion", "Freight booking forms, cargo dimension/weight validation, freight rating, and waybill generation.", List.of("Waybill Generator", "Freight Ingestion", "Dimension Validator")),
                            new ModuleData("Fleet & Vehicle Telematics", "Vehicle maintenance schedules, engine diagnostics, fuel efficiency, and driver hours-of-service.", List.of("Hours-of-Service Tracker", "Diagnostic Engine", "Fleet Registry")),
                            new ModuleData("Route Optimization & Dispatch Engine", "AI-powered dynamic routing, toll minimization, traffic delay rerouting, and driver dispatch.", List.of("Dynamic Router", "Toll Optimizer", "Dispatch Orchestrator")),
                            new ModuleData("Warehouse & Cargo Inventory", "Loading dock scheduling, cross-docking transfers, pallet barcoding, and yard inventory.", List.of("Dock Scheduler", "Barcode Scanner", "Pallet Tracker")),
                            new ModuleData("Real-Time GPS Tracking Subsystem", "High-frequency GPS telemetry ingestion, geofencing milestone alerts, and live map feeds.", List.of("GPS Ingestion Pipeline", "Geofence Sentinel", "Live Map Feeder")),
                            new ModuleData("Proof of Delivery & Invoicing", "Digital signature capture, photo proof-of-delivery, bill-of-lading archiving, and invoicing.", List.of("Signature Capture", "POD Archiver", "Freight Invoicer")),
                            new ModuleData("Alerts & Exception Notification Engine", "Transit delay notifications, route deviation alerts, temperature threshold alerts, and SMS.", List.of("Delay Detector", "Deviation Notifier", "SMS Dispatcher"))
                        );
                        p.moduleKeywordMap.put("Shipment Booking & Order Ingestion", List.of("shipment", "shipments", "cargo", "freight", "booking", "waybill", "order", "parcel"));
                        p.moduleKeywordMap.put("Route Optimization & Dispatch Engine", List.of("route", "routing", "dispatch", "waypoints", "traffic", "reroute", "gps path"));
                        p.moduleKeywordMap.put("Fleet & Vehicle Telematics", List.of("fleet", "vehicle", "vehicles", "truck", "driver", "hours of service", "telematics"));
                        p.moduleKeywordMap.put("Real-Time GPS Tracking Subsystem", List.of("tracking", "gps", "geofence", "location", "milestone", "live map"));
                        p.moduleKeywordMap.put("Warehouse & Cargo Inventory", List.of("warehouse", "dock", "cross-docking", "pallet", "inventory", "loading"));
                        p.moduleKeywordMap.put("Proof of Delivery & Invoicing", List.of("delivery", "proof of delivery", "signature", "pod", "invoice", "receipt"));
                        p.moduleKeywordMap.put("Alerts & Exception Notification Engine", List.of("alert", "delay", "notification", "exception", "sms", "email"));
                        p.moduleKeywordMap.put("Authentication & Carrier Verification", List.of("carrier", "login", "authenticate", "cdl", "verification"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"), createDomainEntity("Shipment"), createDomainEntity("Carrier"),
                            createDomainEntity("Vehicle"), createDomainEntity("WarehouseLocation"), createDomainEntity("RouteWaypoint"),
                            createDomainEntity("DeliveryReceipt"), createDomainEntity("Notification")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("GPS Telemetry Ingestion Resilience: Mobile client drivers must buffer GPS telemetry during cellular coverage loss and sync seamlessly upon signal recovery.", "HIGH", "Real-Time GPS Tracking Subsystem", "Fleet Driver", "AI_INFERRED", 0.95, "RELIABILITY"),
                            new ReqData("Proof-of-Delivery Cryptographic Tamper-Proofing: Captured delivery recipient signatures and delivery timestamp geotags must be archived with cryptographic hashes.", "HIGH", "Proof of Delivery & Invoicing", "Warehouse Dispatcher", "AI_INFERRED", 0.90, "SECURITY")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — Real-Time GPS Pipeline Throughput: Ingest up to 50,000 MQTT vehicle telemetry pings per second with latency under 50 milliseconds.", "HIGH", "Real-Time GPS Tracking Subsystem", "Fleet Driver", "AI_RECOMMENDED", 0.85, "SCALABILITY"),
                            new ReqData("AI Recommendation — Route Optimization Execution SLA: Compute multi-stop route solutions in under 500 milliseconds using heuristic path algorithms.", "MEDIUM", "Route Optimization & Dispatch Engine", "Warehouse Dispatcher", "AI_RECOMMENDED", 0.80, "SCALABILITY"),
                            new ReqData("AI Recommendation — Geo-Redundant Bill of Lading Archive: Store rasterized shipment delivery photos in cloud object storage with 99.999999999% durability.", "MEDIUM", "Proof of Delivery & Invoicing", "Shipper", "AI_RECOMMENDED", 0.75, "RELIABILITY")
                        );
                        break;

                    case CYBERSECURITY:
                        p.domainTitle = "Cybersecurity SIEM & Threat Intelligence Platform";
                        p.primaryOperation = "Threat Detection";
                        p.secondaryOperation = "Incident Quarantine";
                        p.entityRelationshipVerb = "investigates";
                        p.canonicalActors = List.of(
                            new ActorData("Security Analyst", "Triages incoming SIEM security events, analyzes attack vectors, and authors correlation rules."),
                            new ActorData("SOC Incident Responder", "Executes containment playbooks, isolates compromised hosts, and gathers forensic memory dumps."),
                            new ActorData("Chief Information Security Officer (CISO)", "Reviews organizational risk postures, oversees compliance certifications, and audits access policies.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("Zero-Trust Identity & Privilege Access Guard", "Multi-factor authentication, privileged identity management (PIM), and session revocation.", List.of("PIM Controller", "Session Revoker", "Zero-Trust Guard")),
                            new ModuleData("Security Event & Syslog Ingestion Pipeline", "High-throughput log collector, Syslog/JSON parsers, and event schema normalizer.", List.of("Syslog Collector", "Event Normalizer", "Buffer Queue")),
                            new ModuleData("SIEM Correlation & Threat Detection Engine", "Sigma rule evaluation, behavioral anomaly machine learning, and MITRE ATT&CK mapping.", List.of("Correlation Evaluator", "MITRE Mapper", "Anomaly Scorer")),
                            new ModuleData("Incident Management & Playbook Orchestrator", "Incident ticketing, security orchestration automation and response (SOAR) playbooks.", List.of("SOAR Runner", "Incident Vault", "Triage Dispatcher")),
                            new ModuleData("Automated Endpoint Quarantine Subsystem", "Network host isolation, compromised process termination, and credential revocation.", List.of("Host Isolator", "Process Killer", "Revocation Dispatcher")),
                            new ModuleData("Vulnerability Scanning & Asset Inventory", "Continuous asset discovery, CVE vulnerability scoring, and patch recommendation tracker.", List.of("Asset Discoverer", "CVE Scorer", "Patch Tracker")),
                            new ModuleData("Forensic Audit & Compliance Reporting", "Tamper-evident WORM log retention, cryptographic hash validation, and SOC 2 / ISO reports.", List.of("WORM Vault", "Hash Validator", "SOC 2 Exporter")),
                            new ModuleData("Real-Time Alert Dispatcher", "Critical incident paging, Slack/PagerDuty webhooks, and emergency SMS broadcaster.", List.of("PagerDuty Integrator", "Slack Dispatcher", "SMS Broadcaster"))
                        );
                        p.moduleKeywordMap.put("Security Event & Syslog Ingestion Pipeline", List.of("log", "logs", "syslog", "ingest", "collector", "telemetry", "events"));
                        p.moduleKeywordMap.put("SIEM Correlation & Threat Detection Engine", List.of("threat", "detection", "siem", "correlation", "mitre", "attack", "anomaly", "malware"));
                        p.moduleKeywordMap.put("Incident Management & Playbook Orchestrator", List.of("incident", "incidents", "soar", "playbook", "ticket", "triage", "investigate"));
                        p.moduleKeywordMap.put("Automated Endpoint Quarantine Subsystem", List.of("quarantine", "isolate", "contain", "block", "firewall rule", "compromised"));
                        p.moduleKeywordMap.put("Vulnerability Scanning & Asset Inventory", List.of("vulnerability", "cve", "scan", "patch", "asset", "inventory"));
                        p.moduleKeywordMap.put("Forensic Audit & Compliance Reporting", List.of("audit", "forensic", "compliance", "soc 2", "iso 27001", "worm", "tamper"));
                        p.moduleKeywordMap.put("Zero-Trust Identity & Privilege Access Guard", List.of("zero trust", "auth", "login", "identity", "privilege", "mfa"));
                        p.moduleKeywordMap.put("Real-Time Alert Dispatcher", List.of("alert", "pagerduty", "slack", "notification", "dispatch"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"), createDomainEntity("SecurityEvent"), createDomainEntity("ThreatIncident"),
                            createDomainEntity("QuarantineAction"), createDomainEntity("AssetInventory"), createDomainEntity("VulnerabilityReport"),
                            createDomainEntity("PlaybookExecution"), createDomainEntity("AuditLog")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("Immutable Append-Only Audit Trail (SOC 2 / ISO 27001): All security logs, detections, and analyst remediation actions must be written to write-once-read-many (WORM) storage.", "HIGH", "Forensic Audit & Compliance Reporting", "Chief Information Security Officer (CISO)", "AI_INFERRED", 0.98, "COMPLIANCE"),
                            new ReqData("Zero-Trust Least Privilege Access: Internal inter-service communications must mandate mutual TLS (mTLS) with cryptographically rotating service mesh certificates.", "HIGH", "Zero-Trust Identity & Privilege Access Guard", "Security Analyst", "AI_INFERRED", 0.95, "SECURITY")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — High-Throughput Log Ingestion Capacity: Benchmark ingestion pipeline to sustain 100,000 security syslog events per second with zero message drop.", "HIGH", "Security Event & Syslog Ingestion Pipeline", "Security Analyst", "AI_RECOMMENDED", 0.85, "SCALABILITY"),
                            new ReqData("AI Recommendation — Automated Threat Quarantine SLA: Execute automated endpoint quarantine and credential revocation playbooks within 3 seconds of high-fidelity threat detection.", "HIGH", "Automated Endpoint Quarantine Subsystem", "SOC Incident Responder", "AI_RECOMMENDED", 0.85, "RELIABILITY"),
                            new ReqData("AI Recommendation — Cold Log Archive Durability: Retain raw compressed forensic telemetry for at least 365 days across geographically distinct immutable cloud buckets.", "MEDIUM", "Forensic Audit & Compliance Reporting", "Chief Information Security Officer (CISO)", "AI_RECOMMENDED", 0.80, "RELIABILITY")
                        );
                        break;

                    case AGRICULTURE:
                        p.domainTitle = "Precision Agriculture & Farm IoT Platform";
                        p.primaryOperation = "Sensor Reading Ingestion";
                        p.secondaryOperation = "Precision Irrigation Dispatch";
                        p.entityRelationshipVerb = "monitors";
                        p.canonicalActors = List.of(
                            new ActorData("Farm Owner", "Monitors crop yield projections, reviews weather alerts, and configures automated irrigation schedules."),
                            new ActorData("Agronomist Specialist", "Analyzes soil nitrogen/phosphorus telemetry, reviews multispectral NDVI heatmaps, and issues fertilization prescriptions."),
                            new ActorData("Drone Fleet Operator", "Calibrates multispectral drone flight paths, schedules aerial imagery surveys, and inspects field boundaries.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("Identity & Farm Access Governance", "Farm manager authentication, field technician access permissions, and mobile logins.", List.of("Farm Auth Guard", "Field Tech Roles", "Device Manager")),
                            new ModuleData("Field Parcel & Soil Mapping", "GPS polygonal field boundary mapping, soil classification maps, and historical crop rotation logs.", List.of("Parcel Boundary Mapper", "Soil Map Registry", "Rotation Tracker")),
                            new ModuleData("IoT Sensor Telemetry Pipeline", "Ingestion of soil moisture, ambient temperature, humidity, and solar radiation sensor telemetry.", List.of("Sensor Ingestion Worker", "Telemetry Filter", "Sensor Health Monitor")),
                            new ModuleData("Precision Irrigation & Fertigation Engine", "Automated sprinkler valve actuation based on soil moisture thresholds and weather forecasts.", List.of("Irrigation Valve Controller", "Fertigation Scheduler", "Threshold Evaluator")),
                            new ModuleData("Drone Flight Path & Aerial Surveying", "GPS waypoint mission planning, autonomous launch scheduling, and GeoTIFF raster upload.", List.of("Mission Planner", "Waypoint Orchestrator", "GeoTIFF Ingestor")),
                            new ModuleData("Crop Health & NDVI Analytics", "Orthomosaic image stitching, Normalized Difference Vegetation Index (NDVI) heatmap generation, and disease detection.", List.of("NDVI Processor", "Heatmap Generator", "Crop Stress Detector")),
                            new ModuleData("Harvest Forecasting & Yield Tracker", "Predictive machine learning yield estimation, harvest calendar scheduling, and grain storage tracking.", List.of("Yield Predictor", "Harvest Scheduler", "Silo Storage Tracker")),
                            new ModuleData("Weather & Agronomic Alerting Service", "Frost warnings, drought hazard notifications, pest outbreak bulletins, and SMS alerts.", List.of("Frost Sentinel", "Pest Bulletin Dispatcher", "SMS Broadcaster"))
                        );
                        p.moduleKeywordMap.put("IoT Sensor Telemetry Pipeline", List.of("sensor", "sensors", "soil moisture", "temperature", "humidity", "iot", "telemetry"));
                        p.moduleKeywordMap.put("Precision Irrigation & Fertigation Engine", List.of("irrigation", "water", "sprinkler", "valve", "fertigation", "fertilizer"));
                        p.moduleKeywordMap.put("Drone Flight Path & Aerial Surveying", List.of("drone", "drones", "flight", "aerial", "waypoint", "geotiff", "survey"));
                        p.moduleKeywordMap.put("Crop Health & NDVI Analytics", List.of("crop", "crop health", "ndvi", "vegetation", "disease", "stress", "pest"));
                        p.moduleKeywordMap.put("Field Parcel & Soil Mapping", List.of("parcel", "field", "farm", "boundary", "soil", "rotation"));
                        p.moduleKeywordMap.put("Harvest Forecasting & Yield Tracker", List.of("harvest", "yield", "forecast", "grain", "storage"));
                        p.moduleKeywordMap.put("Weather & Agronomic Alerting Service", List.of("weather", "frost", "drought", "alert", "notification", "sms"));
                        p.moduleKeywordMap.put("Identity & Farm Access Governance", List.of("login", "authenticate", "farmer", "operator"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"), createDomainEntity("FarmParcel"), createDomainEntity("SoilSensor"),
                            createDomainEntity("DroneDevice"), createDomainEntity("TelemetryReading"), createDomainEntity("IrrigationSchedule"),
                            createDomainEntity("CropHealthReport"), createDomainEntity("Notification")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("Resilient Edge Sensor Buffering: Field base stations must locally buffer sensor telemetry during cellular dropouts and automatically sync without data loss upon reconnect.", "HIGH", "IoT Sensor Telemetry Pipeline", "Drone Fleet Operator", "AI_INFERRED", 0.95, "RELIABILITY"),
                            new ReqData("GeoTIFF Imagery Archival Durability: Multispectral aerial imagery and NDVI orthomosaic maps must be persisted in geo-redundant storage with zero raster degradation.", "HIGH", "Crop Health & NDVI Analytics", "Agronomist Specialist", "AI_INFERRED", 0.90, "RELIABILITY")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — MQTT Telemetry Ingestion Throughput: Support processing of up to 25,000 MQTT sensor packets per second with end-to-end latency below 100 milliseconds.", "HIGH", "IoT Sensor Telemetry Pipeline", "Farm Owner", "AI_RECOMMENDED", 0.80, "SCALABILITY"),
                            new ReqData("AI Recommendation — NDVI Orthomosaic Stitching SLA: Complete aerial field image processing and NDVI index generation within 15 minutes of drone mission completion.", "MEDIUM", "Crop Health & NDVI Analytics", "Agronomist Specialist", "AI_RECOMMENDED", 0.75, "SCALABILITY"),
                            new ReqData("AI Recommendation — Low-Power Edge Protocol Optimization: Optimize sensor communication payloads using CoAP/Protobuf to maximize remote sensor battery life beyond 3 years.", "MEDIUM", "IoT Sensor Telemetry Pipeline", "Drone Fleet Operator", "AI_RECOMMENDED", 0.80, "RELIABILITY")
                        );
                        break;

                    default:
                        // General domain fallbacks for HR, Insurance, Real Estate, Government, Social, Entertainment, Cloud, AI/ML, SaaS, Travel
                        populateGenericPredefinedProfile(p, type, name, fullText);
                        break;
                }

                return p;
            }

            private static void populateGenericPredefinedProfile(DomainProfile p, DomainType type, String name, String fullText) {
                String typeStr = capitalizeWords(type.name().replace('_', ' '));
                p.domainTitle = typeStr + " Platform";
                p.primaryOperation = "Entity Processing";
                p.secondaryOperation = "Workflow Execution";
                p.entityRelationshipVerb = "coordinates";

                switch (type) {
                    case HR_PAYROLL:
                        p.domainTitle = "Enterprise HR & Payroll Management Platform";
                        p.primaryOperation = "Payroll Computation";
                        p.secondaryOperation = "Leave Processing";
                        p.canonicalActors = List.of(
                            new ActorData("Employee", "Submits timesheets, applies for leave, and views monthly payroll stubs."),
                            new ActorData("HR Manager", "Oversees employee onboarding, manages leave approvals, and tracks performance reviews."),
                            new ActorData("Payroll Specialist", "Executes monthly payroll runs, calculates tax deductions, and authorizes direct deposit disbursements.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("Employee Directory & Profile Hub", "Employee records, department hierarchies, and emergency contacts.", List.of("Employee Directory", "Profile Vault")),
                            new ModuleData("Attendance & Timesheet Tracking", "Daily clock-in/out, biometric attendance, and overtime tracking.", List.of("Timesheet Recorder", "Overtime Evaluator")),
                            new ModuleData("Leave & Absence Management", "Leave request applications, accrual calculation, and approval workflows.", List.of("Leave Dispatcher", "Accrual Calculator")),
                            new ModuleData("Payroll & Tax Calculation Engine", "Gross-to-net salary computation, tax withholdings, and bonus allocations.", List.of("Tax Calculator", "Salary Processor")),
                            new ModuleData("Benefits & Compensation Administration", "Health insurance benefits, retirement funds, and stock option plans.", List.of("Benefits Enroller", "Comp Planner")),
                            new ModuleData("Performance Review & Goal Subsystem", "Quarterly appraisals, KPI metric tracking, and manager feedback.", List.of("Appraisal Tracker", "Goal Setter")),
                            new ModuleData("Authentication & Access Control", "Employee SSO, role authorizations, and audit login controls.", List.of("SSO Guard", "RBAC Enforcer")),
                            new ModuleData("Notification & Alert Subsystem", "Pay slip delivery notices, leave approval alerts, and company bulletins.", List.of("Pay Stub Notifier", "Email Dispatcher"))
                        );
                        p.moduleKeywordMap.put("Payroll & Tax Calculation Engine", List.of("payroll", "salary", "tax", "compensation", "wages", "pay slip", "direct deposit"));
                        p.moduleKeywordMap.put("Leave & Absence Management", List.of("leave", "absence", "vacation", "sick leave", "pto", "holiday"));
                        p.moduleKeywordMap.put("Attendance & Timesheet Tracking", List.of("attendance", "timesheet", "clock", "hours", "overtime", "time tracking"));
                        p.moduleKeywordMap.put("Employee Directory & Profile Hub", List.of("employee", "employees", "profile", "directory", "staff", "onboarding"));
                        p.moduleKeywordMap.put("Benefits & Compensation Administration", List.of("benefits", "insurance", "retirement", "pension", "bonus"));
                        p.moduleKeywordMap.put("Performance Review & Goal Subsystem", List.of("performance", "review", "kpi", "goal", "appraisal"));
                        p.moduleKeywordMap.put("Notification & Alert Subsystem", List.of("notification", "sms", "email", "alert", "bulletin"));
                        p.moduleKeywordMap.put("Authentication & Access Control", List.of("login", "auth", "sso", "credentials", "role"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"), createDomainEntity("Employee"), createDomainEntity("Department"),
                            createDomainEntity("Timesheet"), createDomainEntity("LeaveRequest"), createDomainEntity("PayrollSlip"),
                            createDomainEntity("TaxDeduction"), createDomainEntity("Notification")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("Statutory Payroll Compliance & Wage Privacy: Ensure salary computations strictly comply with statutory tax deductions; restrict employee compensation details to authorized personnel.", "HIGH", "Payroll & Tax Calculation Engine", "Payroll Specialist", "AI_INFERRED", 0.95, "COMPLIANCE"),
                            new ReqData("Immutable Compensation Record Audit: Retain immutable transaction records for all payroll disbursements and tax remittances.", "HIGH", "Payroll & Tax Calculation Engine", "HR Manager", "AI_INFERRED", 0.90, "COMPLIANCE")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — Batch Payroll Execution Window: Execute month-end payroll computations for up to 50,000 employees within a 15-minute batch window.", "HIGH", "Payroll & Tax Calculation Engine", "Payroll Specialist", "AI_RECOMMENDED", 0.80, "SCALABILITY"),
                            new ReqData("AI Recommendation — Encrypted Direct Deposit Pay Vault: Encrypt employee banking routing and account numbers using AES-256 with key management service.", "HIGH", "Payroll & Tax Calculation Engine", "Payroll Specialist", "AI_RECOMMENDED", 0.85, "SECURITY")
                        );
                        break;

                    case REAL_ESTATE:
                        p.domainTitle = "Real Estate & Property Management Platform";
                        p.primaryOperation = "Lease Execution";
                        p.secondaryOperation = "Rent Escrow Processing";
                        p.canonicalActors = List.of(
                            new ActorData("Property Buyer / Tenant", "Searches property listings, schedules in-person tours, and submits rental lease applications."),
                            new ActorData("Property Owner / Landlord", "Manages property portfolios, reviews tenant applications, and inspects maintenance requests."),
                            new ActorData("Real Estate Agent", "Conducts property showings, drafts digital lease agreements, and collects security deposits.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("Property Listing & Catalog Hub", "Property listings, virtual tours, photo galleries, and architectural specs.", List.of("Listing Catalog", "Virtual Tour Viewer")),
                            new ModuleData("Tour Scheduling & Agent Dispatch", "In-person tour scheduling, agent calendar synchronization, and visitor verification.", List.of("Showing Scheduler", "Agent Dispatcher")),
                            new ModuleData("Lease Contract & Digital Signature Vault", "Standardized lease drafting, e-signature execution, and tenant onboarding.", List.of("Lease Generator", "Digital Signature Vault")),
                            new ModuleData("Rent Collection & Escrow Processing", "Monthly rent collection, security deposit escrow, and automated late fees.", List.of("Rent Invoicer", "Escrow Account Manager")),
                            new ModuleData("Maintenance & Repair Workorder Engine", "Tenant repair tickets, contractor dispatching, and resolution tracking.", List.of("Workorder Dispatcher", "Contractor Portal")),
                            new ModuleData("Tenant Screening & Background Verifier", "Credit checks, eviction history lookups, and identity verification.", List.of("Background Checker", "Credit Verifier")),
                            new ModuleData("Authentication & User Access Control", "Tenant, owner, and agent identity management with role permissions.", List.of("Identity Provider", "Role Controller")),
                            new ModuleData("Communication & Notification Subsystem", "Rent due reminders, maintenance status alerts, and property announcements.", List.of("Rent Reminder", "Notice Broadcaster"))
                        );
                        p.moduleKeywordMap.put("Property Listing & Catalog Hub", List.of("property", "properties", "listing", "listings", "catalog", "home", "apartment", "unit"));
                        p.moduleKeywordMap.put("Lease Contract & Digital Signature Vault", List.of("lease", "contract", "agreement", "signature", "e-sign", "tenancy"));
                        p.moduleKeywordMap.put("Rent Collection & Escrow Processing", List.of("rent", "escrow", "payment", "deposit", "fee", "late fee", "collection"));
                        p.moduleKeywordMap.put("Maintenance & Repair Workorder Engine", List.of("maintenance", "repair", "ticket", "workorder", "fix", "damage"));
                        p.moduleKeywordMap.put("Tour Scheduling & Agent Dispatch", List.of("tour", "showing", "schedule", "agent", "visit", "calendar"));
                        p.moduleKeywordMap.put("Tenant Screening & Background Verifier", List.of("screening", "tenant", "background", "credit check", "applicant"));
                        p.moduleKeywordMap.put("Communication & Notification Subsystem", List.of("notification", "sms", "email", "reminder", "notice"));
                        p.moduleKeywordMap.put("Authentication & User Access Control", List.of("login", "auth", "landlord", "owner", "credentials"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"), createDomainEntity("PropertyListing"), createDomainEntity("LeaseAgreement"),
                            createDomainEntity("TenantProfile"), createDomainEntity("RentPayment"), createDomainEntity("MaintenanceRequest"),
                            createDomainEntity("AgentProfile"), createDomainEntity("Notification")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("Lease Agreement Legal Integrity & Digital Signatures: Digitally signed lease agreements must comply with e-signature legal standards and be permanently archived.", "HIGH", "Lease Contract & Digital Signature Vault", "Property Owner / Landlord", "AI_INFERRED", 0.95, "COMPLIANCE"),
                            new ReqData("Tenant Financial Escrow Segregation: Security deposits must be isolated into legally segregated escrow accounts per tenancy regulations.", "HIGH", "Rent Collection & Escrow Processing", "Property Owner / Landlord", "AI_INFERRED", 0.90, "COMPLIANCE")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — Media CDN Caching SLA: Deliver high-resolution property imagery and 3D virtual tour streams with edge CDN latency under 150ms.", "MEDIUM", "Property Listing & Catalog Hub", "Property Buyer / Tenant", "AI_RECOMMENDED", 0.75, "SCALABILITY"),
                            new ReqData("AI Recommendation — Emergency Maintenance Escalation SLA: Route emergency plumbing or electrical repair requests to on-call contractors within 5 minutes.", "HIGH", "Maintenance & Repair Workorder Engine", "Property Owner / Landlord", "AI_RECOMMENDED", 0.80, "RELIABILITY")
                        );
                        break;

                    case CLOUD_COMPUTING:
                    case SAAS_PLATFORMS:
                        p.domainTitle = "Cloud & Multi-Tenant SaaS Platform";
                        p.primaryOperation = "Tenant Provisioning";
                        p.secondaryOperation = "Resource Metering";
                        p.canonicalActors = List.of(
                            new ActorData("Workspace Administrator", "Manages organization workspaces, provisions user seats, and configures API access keys."),
                            new ActorData("DevOps Engineer", "Monitors infrastructure cluster health, configures auto-scaling rules, and reviews telemetry."),
                            new ActorData("Billing Manager", "Oversees subscription plan upgrades, tracks resource consumption quotas, and manages invoices.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("Multi-Tenant Identity & SSO Governance", "SAML/OIDC SSO, organization tenancy isolation, and role permissions.", List.of("SSO Enforcer", "Tenancy Guard")),
                            new ModuleData("Workspace & Resource Provisioner", "Automated container cluster provisioning, workspace setup, and storage allocation.", List.of("Workspace Orchestrator", "Resource Allocator")),
                            new ModuleData("Subscription Tier & Metered Billing", "Usage-based resource metering, subscription plan tiers, and automated stripe invoices.", List.of("Metering Engine", "Tier Evaluator", "Invoice Generator")),
                            new ModuleData("Public API & Webhook Gateway", "Rate-limited developer API endpoints, webhook subscriptions, and token auth.", List.of("API Rate Limiter", "Webhook Dispatcher")),
                            new ModuleData("Telemetry, Metrics & SRE Alerting", "Real-time CPU/memory metrics, latency dashboards, and Prometheus integration.", List.of("Telemetry Collector", "Alert Rule Engine")),
                            new ModuleData("Audit Logging & Configuration Versioning", "Immutable change logs, API request audit trails, and policy rollback.", List.of("Audit Logger", "Config Versioner")),
                            new ModuleData("Notification & Event Broadcaster", "Usage threshold alerts, system maintenance bulletins, and webhook retries.", List.of("Alert Dispatcher", "Webhook Worker"))
                        );
                        p.moduleKeywordMap.put("Multi-Tenant Identity & SSO Governance", List.of("sso", "tenant", "organization", "workspace", "auth", "saml", "oidc"));
                        p.moduleKeywordMap.put("Subscription Tier & Metered Billing", List.of("billing", "subscription", "tier", "metering", "invoice", "quota", "usage"));
                        p.moduleKeywordMap.put("Public API & Webhook Gateway", List.of("api", "webhook", "gateway", "rate limit", "developer", "token"));
                        p.moduleKeywordMap.put("Telemetry, Metrics & SRE Alerting", List.of("telemetry", "metric", "metrics", "cpu", "memory", "sre", "alert", "prometheus"));
                        p.moduleKeywordMap.put("Workspace & Resource Provisioner", List.of("cluster", "provision", "container", "resource", "kubernetes", "pod"));
                        p.moduleKeywordMap.put("Audit Logging & Configuration Versioning", List.of("audit", "config", "version", "history", "log"));
                        p.moduleKeywordMap.put("Notification & Event Broadcaster", List.of("notification", "event", "broadcast", "email"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"), createDomainEntity("Organization"), createDomainEntity("Workspace"),
                            createDomainEntity("SubscriptionTier"), createDomainEntity("ApiKey"), createDomainEntity("WebhookEndpoint"),
                            createDomainEntity("AuditLog"), createDomainEntity("Notification")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("Multi-Tenant Data Isolation Guard: Strictly isolate database queries by tenant ID preventing any cross-tenant data leakage across shared infrastructure.", "HIGH", "Multi-Tenant Identity & SSO Governance", "Workspace Administrator", "AI_INFERRED", 0.98, "SECURITY"),
                            new ReqData("Immutable Audit Trail Retention: Record cryptographically signed audit logs for all administrative configuration changes and API key creations.", "HIGH", "Audit Logging & Configuration Versioning", "Workspace Administrator", "AI_INFERRED", 0.90, "COMPLIANCE")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — Platform High Availability Target: Maintain 99.95% API gateway uptime with automated multi-zone failover.", "HIGH", "Public API & Webhook Gateway", "Workspace Administrator", "AI_RECOMMENDED", 0.85, "RELIABILITY"),
                            new ReqData("AI Recommendation — Resilient Webhook Exponential Backoff: Dispatch customer webhooks with automated retries and dead-letter queues upon delivery failure.", "MEDIUM", "Public API & Webhook Gateway", "DevOps Engineer", "AI_RECOMMENDED", 0.80, "RELIABILITY")
                        );
                        break;

                    case AI_MACHINE_LEARNING:
                        p.domainTitle = "AI & Machine Learning MLOps Platform";
                        p.primaryOperation = "Model Training";
                        p.secondaryOperation = "Inference Serving";
                        p.canonicalActors = List.of(
                            new ActorData("Data Scientist", "Curates training datasets, initiates distributed training jobs, and analyzes evaluation metrics."),
                            new ActorData("MLOps Engineer", "Deploys real-time model inference endpoints, configures auto-scaling GPU nodes, and monitors drift."),
                            new ActorData("Application Developer", "Integrates prediction APIs, manages API keys, and consumes model inference results.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("Dataset Curation & Feature Store", "Versioned data ingestion, feature transformation pipelines, and lineage tracking.", List.of("Feature Store Vault", "Dataset Versioner")),
                            new ModuleData("Model Training & Cluster Orchestrator", "Distributed GPU cluster job scheduling, hyperparameter tuning, and checkpointing.", List.of("GPU Job Scheduler", "Checkpoint Manager")),
                            new ModuleData("Model Registry & Versioning Vault", "Model artifact versioning, validation benchmarking, and production deployment approvals.", List.of("Artifact Registry", "Approval Gatekeeper")),
                            new ModuleData("Real-Time Inference Serving Gateway", "Low-latency REST/gRPC prediction endpoints, batch scoring, and request batching.", List.of("Prediction Gateway", "Batch Scorer")),
                            new ModuleData("Model Drift & Observability Monitor", "Data drift detection, accuracy degradation alerts, and automated retraining triggers.", List.of("Drift Monitor", "Retraining Trigger")),
                            new ModuleData("Authentication & API Key Management", "Developer authentication, API rate quotas, and service account keys.", List.of("API Key Manager", "Quota Enforcer")),
                            new ModuleData("Notification & Pipeline Alerting", "Training completion notifications, error alerts, and model deployment bulletins.", List.of("Training Notifier", "Alert Broadcaster"))
                        );
                        p.moduleKeywordMap.put("Dataset Curation & Feature Store", List.of("dataset", "data", "feature", "features", "curation", "lineage"));
                        p.moduleKeywordMap.put("Model Training & Cluster Orchestrator", List.of("training", "train", "gpu", "cluster", "hyperparameter", "checkpoint", "loss"));
                        p.moduleKeywordMap.put("Model Registry & Versioning Vault", List.of("registry", "artifact", "model version", "benchmark", "approval"));
                        p.moduleKeywordMap.put("Real-Time Inference Serving Gateway", List.of("inference", "prediction", "predict", "serving", "endpoint", "grpc"));
                        p.moduleKeywordMap.put("Model Drift & Observability Monitor", List.of("drift", "accuracy", "observability", "monitor", "degradation"));
                        p.moduleKeywordMap.put("Authentication & API Key Management", List.of("api key", "quota", "auth", "token", "developer"));
                        p.moduleKeywordMap.put("Notification & Pipeline Alerting", List.of("notification", "alert", "email", "pipeline"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"), createDomainEntity("DatasetVersion"), createDomainEntity("TrainingJob"),
                            createDomainEntity("ModelArtifact"), createDomainEntity("FeatureRecord"), createDomainEntity("InferenceEndpoint"),
                            createDomainEntity("DriftMetric"), createDomainEntity("Notification")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("AI Model Reproducibility & Data Lineage: Persist immutable hash linkages between training code git commits, dataset versions, and output model artifacts.", "HIGH", "Model Registry & Versioning Vault", "Data Scientist", "AI_INFERRED", 0.95, "COMPLIANCE"),
                            new ReqData("Inference Endpoint Isolation & Sandboxing: Run untrusted model inference workloads inside memory-isolated microVM sandboxes.", "HIGH", "Real-Time Inference Serving Gateway", "MLOps Engineer", "AI_INFERRED", 0.90, "SECURITY")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — Prediction Latency SLA: Target sub-25 millisecond p99 inference latency for optimized real-time neural network queries.", "HIGH", "Real-Time Inference Serving Gateway", "Application Developer", "AI_RECOMMENDED", 0.85, "SCALABILITY"),
                            new ReqData("AI Recommendation — Automated GPU Preemption Recovery: Save training optimizer checkpoints every 30 minutes to enable automated recovery upon spot instance preemption.", "MEDIUM", "Model Training & Cluster Orchestrator", "Data Scientist", "AI_RECOMMENDED", 0.80, "RELIABILITY")
                        );
                        break;

                    default:
                        // General Software Platform
                        p.canonicalActors = List.of(
                            new ActorData("Primary Operator", "Performs core business workflows and executes application capabilities."),
                            new ActorData("Domain Specialist", "Evaluates operational data, manages business rules, and reviews reports."),
                            new ActorData("System Administrator", "Configures system security, manages user roles, and monitors platform health.")
                        );
                        p.defaultModules = List.of(
                            new ModuleData("Authentication & Access Governance", "User credentials, role-based access control, and session validation.", List.of("Identity Provider", "RBAC Enforcer")),
                            new ModuleData(name + " Core Operations Engine", "Coordinates primary business workflows and state transitions.", List.of("Workflow Coordinator", "State Evaluator")),
                            new ModuleData("Data Ingestion & Integration Gateway", "Validates incoming data streams, external APIs, and payload structures.", List.of("Data Ingestion Gateway", "Payload Validator")),
                            new ModuleData("Analytics & Reporting Console", "Aggregates telemetry, computes performance metrics, and compiles exportable reports.", List.of("Metrics Aggregator", "Report Builder")),
                            new ModuleData("Event Notification & Dispatcher", "Triggers real-time alerts, email notifications, and webhook updates.", List.of("Alert Dispatcher", "Webhook Broadcaster"))
                        );
                        p.moduleKeywordMap.put("Authentication & Access Governance", List.of("login", "auth", "register", "password", "role", "user"));
                        p.moduleKeywordMap.put(name + " Core Operations Engine", List.of("process", "operation", "workflow", "execute", "manage", "core"));
                        p.moduleKeywordMap.put("Data Ingestion & Integration Gateway", List.of("data", "ingest", "api", "integration", "stream", "payload"));
                        p.moduleKeywordMap.put("Analytics & Reporting Console", List.of("analytics", "report", "metrics", "dashboard", "export"));
                        p.moduleKeywordMap.put("Event Notification & Dispatcher", List.of("notification", "alert", "email", "dispatch", "event"));
                        p.defaultEntities = List.of(
                            createDomainEntity("User"),
                            new EntityData(capitalizeWords(name.replaceAll("[^a-zA-Z]", "")) + "Record", "Primary operational domain entity recording state payload.", List.of("id: Long/UUID (PK)", "recordCode: String (Unique)", "status: String", "payloadJson: JSON", "createdAt: DateTime", "updatedAt: DateTime")),
                            createDomainEntity("AuditLog"),
                            createDomainEntity("Notification")
                        );
                        p.inferredNfrs = List.of(
                            new ReqData("Domain Data Integrity & Role Isolation: Enforce strict role-based authorization ensuring sensitive domain entities are isolated and protected against unauthorized tampering.", "HIGH", "Authentication & Access Governance", "System Administrator", "AI_INFERRED", 0.90, "SECURITY")
                        );
                        p.recommendedNfrs = List.of(
                            new ReqData("AI Recommendation — High Availability & Resilience: Deploy load-balanced application instances and database replication to target 99.9% uptime with automated failover.", "HIGH", "Authentication & Access Governance", "System Administrator", "AI_RECOMMENDED", 0.80, "RELIABILITY"),
                            new ReqData("AI Recommendation — Scalable Query Latency: Optimize database indexes to ensure primary operational queries return within 200 milliseconds.", "MEDIUM", "Analytics & Reporting Console", "Primary Operator", "AI_RECOMMENDED", 0.75, "SCALABILITY")
                        );
                        break;
                }
            }

            public static DomainProfile buildCustomDomainProfile(String name, String fullText, ParsedSpecDocument doc) {
                DomainProfile p = new DomainProfile();
                p.type = DomainType.CUSTOM_DOMAIN;

                List<String> keywords = extractDomainConceptKeywords(name + " " + fullText);
                String concept1 = keywords.size() > 0 ? capitalizeWords(keywords.get(0)) : "Custom";
                String concept2 = keywords.size() > 1 ? capitalizeWords(keywords.get(1)) : "Domain";

                p.domainTitle = concept1 + " " + concept2 + " Orchestration Platform";
                p.primaryOperation = concept1 + " Operations";
                p.secondaryOperation = concept2 + " Processing";
                p.entityRelationshipVerb = "coordinates";

                // 1. Dynamic Actors
                Set<String> seenActors = new HashSet<>();
                for (String raw : doc.explicitActors) {
                    String clean = sanitizeActorCandidate(raw);
                    if (isValidActor(clean) && seenActors.add(clean.toLowerCase())) {
                        p.canonicalActors.add(new ActorData(capitalizeWords(clean), "Domain participant managing " + clean.toLowerCase() + " workflows."));
                    }
                }
                for (String req : doc.rawFunctionalRequirements) {
                    String subj = extractSubjectFromRequirement(req);
                    if (isValidActor(subj) && seenActors.add(subj.toLowerCase())) {
                        p.canonicalActors.add(new ActorData(capitalizeWords(subj), "Domain persona responsible for: " + req));
                    }
                }
                if (p.canonicalActors.isEmpty()) {
                    p.canonicalActors.add(new ActorData(concept1 + " Operator", "Executes primary " + concept1.toLowerCase() + " operational workflows and interactions."));
                    p.canonicalActors.add(new ActorData(concept2 + " Specialist", "Reviews operational telemetry, evaluates domain results, and configures parameters."));
                    p.canonicalActors.add(new ActorData("System Administrator", "Oversees system security, manages user authorizations, and monitors platform health."));
                }

                // 2. Dynamic Modules
                Set<String> seenMods = new HashSet<>();
                for (String raw : doc.explicitModules) {
                    String clean = raw.replaceAll("^[-*•0-9.)\\s]+", "").trim();
                    if (clean.length() >= 4 && seenMods.add(clean.toLowerCase())) {
                        p.defaultModules.add(new ModuleData(clean, "Manages " + clean.toLowerCase() + " capabilities.", List.of(clean + " Engine", "Workflow Coordinator")));
                    }
                }
                if (p.defaultModules.size() < 2) {
                    p.defaultModules.add(new ModuleData(concept1 + " Operations Engine", "Orchestrates core " + concept1.toLowerCase() + " procedures, execution lifecycles, and transactions.", List.of(concept1 + " Coordinator", "State Evaluator")));
                    if (!concept2.equalsIgnoreCase("Domain")) {
                        p.defaultModules.add(new ModuleData(concept2 + " Processing Service", "Coordinates " + concept2.toLowerCase() + " processing and domain data flows.", List.of(concept2 + " Pipeline", "Data Validator")));
                    }
                    p.defaultModules.add(new ModuleData("Authentication & Access Governance", "User credentials, role-based authorization, and session security.", List.of("Identity Provider", "RBAC Controller")));
                    if (doc.rawFunctionalRequirements.size() >= 3 && p.defaultModules.size() < 4) {
                        p.defaultModules.add(new ModuleData("Analytics & Reporting Console", "Aggregates domain metrics, tracks operational KPIs, and compiles exportable reports.", List.of("Metrics Aggregator", "Report Builder")));
                    }
                }

                for (ModuleData m : p.defaultModules) {
                    List<String> words = Arrays.stream(m.name.toLowerCase().split("[\\s&]+")).filter(w -> w.length() >= 3).toList();
                    p.moduleKeywordMap.put(m.name, words);
                }

                // 3. Dynamic Entities
                Set<String> seenEntities = new HashSet<>();
                for (String raw : doc.explicitEntities) {
                    String clean = raw.replaceAll("[^a-zA-Z0-9]", "").trim();
                    if (clean.length() >= 3 && seenEntities.add(clean.toLowerCase())) {
                        p.defaultEntities.add(createDomainEntity(clean));
                    }
                }
                if (p.defaultEntities.isEmpty()) {
                    p.defaultEntities.add(createDomainEntity("User"));
                    p.defaultEntities.add(createDomainEntity(concept1 + "Record"));
                    p.defaultEntities.add(createDomainEntity(concept2 + "Entity"));
                    p.defaultEntities.add(createDomainEntity("AuditLog"));
                    p.defaultEntities.add(createDomainEntity("Notification"));
                }

                // 4. Inferred & Recommended NFRs
                p.inferredNfrs.add(new ReqData(
                    concept1 + " Data Integrity & Role Authorization: Enforce strict role-based access ensuring sensitive " + concept1.toLowerCase() + " data assets are isolated and protected against unauthorized modification.",
                    "HIGH",
                    p.defaultModules.get(0).name,
                    p.canonicalActors.get(0).name,
                    "AI_INFERRED",
                    0.90,
                    "SECURITY"
                ));
                p.recommendedNfrs.add(new ReqData(
                    "AI Recommendation — High Availability Architecture: Deploy multi-zone active redundancy to achieve 99.9% platform uptime with zero unrecoverable state loss.",
                    "HIGH",
                    p.defaultModules.get(0).name,
                    p.canonicalActors.get(0).name,
                    "AI_RECOMMENDED",
                    0.80,
                    "RELIABILITY"
                ));
                p.recommendedNfrs.add(new ReqData(
                    "AI Recommendation — Latency & Throughput SLA: Scale system worker pools to sustain concurrent operations with sub-second response latency under peak load.",
                    "MEDIUM",
                    p.defaultModules.size() > 1 ? p.defaultModules.get(1).name : p.defaultModules.get(0).name,
                    p.canonicalActors.get(0).name,
                    "AI_RECOMMENDED",
                    0.75,
                    "SCALABILITY"
                ));

                return p;
            }
        }

        // =========================================================================
        // MAIN MODEL BUILDER & CONTROLLER
        // =========================================================================

        public static String analyze(String projectName, String projectDescription, String rawText, ObjectMapper mapper) {
            ProjectKnowledgeModel model = buildModel(projectName, projectDescription, rawText);
            return serializeModel(model, mapper);
        }

        public static ProjectKnowledgeModel buildModel(String projectName, String projectDescription, String rawText) {
            ProjectKnowledgeModel m = new ProjectKnowledgeModel();
            String name = (projectName != null && !projectName.trim().isEmpty()) ? projectName.trim() : "Software Platform";
            m.projectName = name;

            String fullText = ((projectDescription != null ? projectDescription : "") + " " + (rawText != null ? rawText : "")).trim();
            if (fullText.isEmpty()) fullText = name;

            // 1. STRUCTURED DOCUMENT INGESTION & SECTION PARSING
            ParsedSpecDocument doc = parseDocumentSections(fullText, name);

            // 2. DYNAMICALLY DETECT & RESOLVE DOMAIN PROFILE
            DomainProfile profile = DomainRegistry.resolveDomain(name, fullText, doc);
            m.domain = profile.domainTitle;
            m.summary = !doc.overview.isEmpty() ? doc.overview : extractSummary(fullText, name, m.domain);

            // 3. VALIDATED ACTOR EXTRACTION
            m.actors.addAll(extractValidatedActors(doc, name, fullText, profile));

            // 4. RELEVANT MODULE SYNTHESIS
            m.modules.addAll(synthesizeDomainModules(doc, name, fullText, profile));

            // 5. EXTRACT FUNCTIONAL REQUIREMENTS WITH SEMANTIC MODULE & ACTOR MAPPING
            m.functionalReqs.addAll(deriveFunctionalRequirements(doc, m.actors, m.modules, fullText, profile));

            // 6. THREE-TIER NON-FUNCTIONAL REQUIREMENTS
            m.nonFunctionalReqs.addAll(deriveThreeTierNonFunctionalRequirements(doc, name, m.domain, fullText, m.modules, m.actors, profile));

            // 7. DOMAIN DATABASE ENTITIES WITH SCHEMA ATTRIBUTES (PKs & FKs)
            m.entities.addAll(extractEntities(doc, name, fullText, m.functionalReqs, m.actors, profile));

            // 8. USE CASES DIRECTLY GROUNDED IN ACTIONABLE CAPABILITIES
            m.useCases.addAll(deriveDomainUseCases(m.actors, m.modules, m.functionalReqs));

            // 9. DYNAMIC ARCHITECTURE TRADEOFFS
            m.archOptions.addAll(deriveArchitectureOptions(name, m.domain, fullText, m.modules));

            // 10. DYNAMIC MERMAID DIAGRAMS (11 Types strictly mapped to project entities)
            m.diagrams = generateAllDiagrams(name, m.domain, m.actors, m.modules, m.entities, m.useCases, profile);

            // 11. DYNAMIC INSIGHTS, SUGGESTED TECH STACK & FUTURE SCOPE
            deriveInsights(m, doc, name, fullText);

            // 11b. UNCERTAINTY & CLARIFICATION ANALYSIS
            if (fullText.length() < 80) {
                m.clarifications.add("Input description is brief (" + fullText.length() + " chars). Please clarify primary user roles, core workflows, and data retention rules.");
            }
            if (doc.rawNonFunctionalRequirements.isEmpty()) {
                m.clarifications.add("No explicit Non-Functional Requirements were supplied; confirm target latency, compliance regulations, and availability SLAs.");
            }
            if (doc.explicitActors.isEmpty()) {
                m.assumptions.add("System actors were inferred from requirement subjects because no explicit Actors section was provided.");
            }
            if (profile.type == DomainType.CUSTOM_DOMAIN) {
                m.clarifications.add("Custom or specialized domain detected (" + m.domain + "). Verify domain-specific regulatory constraints and external hardware/API integrations.");
            }
            if (!m.clarifications.isEmpty()) {
                m.limitations.addAll(m.clarifications.stream().map(c -> "Clarification Needed: " + c).toList());
            }

            // 12. RUN DETERMINISTIC QUALITY VALIDATION PASS
            RequirementQualityEngine.validateAndSanitizeModel(m, doc, profile);

            // 13. ENRICH ALL OUTPUTS WITH SIMPLE, CLEAR, DETAILED ENGLISH
            enrichDescriptionsInSimpleEnglish(m);

            return m;
        }

        // --- Document Section Parsing ---
        public static ParsedSpecDocument parseDocumentSections(String text, String projectName) {
            ParsedSpecDocument doc = new ParsedSpecDocument();
            doc.projectName = (projectName != null && !projectName.trim().isEmpty()) ? projectName.trim() : "Software Platform";
            if (text == null || text.trim().isEmpty()) return doc;

            String[] rawLines = text.split("\\r?\\n");
            String currentSection = "NONE";

            Pattern overviewPat = Pattern.compile("(?i)^(?::?\\d+[\\.\\)]\\s*)?(?:project\\s+overview|overview|introduction|about\\s+the\\s+project|project\\s+summary|background)\\s*[:\\-]?\\s*$");
            Pattern objectivesPat = Pattern.compile("(?i)^(?::?\\d+[\\.\\)]\\s*)?(?:main\\s+objectives|objectives|project\\s+goals|goals|purpose|target\\s+outcomes)\\s*[:\\-]?\\s*$");
            Pattern frPat = Pattern.compile("(?i)^(?::?\\d+[\\.\\)]\\s*)?(?:functional\\s+requirements|functional\\s+specs?|core\\s+features|features|system\\s+features|capabilities|system\\s+requirements)\\s*[:\\-]?\\s*$");
            Pattern nfrPat = Pattern.compile("(?i)^(?::?\\d+[\\.\\)]\\s*)?(?:non[- ]functional\\s+requirements|nfrs?|quality\\s+attributes|system\\s+constraints|security\\s+requirements|performance\\s+requirements)\\s*[:\\-]?\\s*$");
            Pattern actorsPat = Pattern.compile("(?i)^(?::?\\d+[\\.\\)]\\s*)?(?:system\\s+actors|actors|users|user\\s+roles|roles|personas)\\s*[:\\-]?\\s*$");
            Pattern modulesPat = Pattern.compile("(?i)^(?::?\\d+[\\.\\)]\\s*)?(?:core\\s+modules|modules|subsystems|components|system\\s+modules)\\s*[:\\-]?\\s*$");
            Pattern entitiesPat = Pattern.compile("(?i)^(?::?\\d+[\\.\\)]\\s*)?(?:expected\\s+database\\s+entities|database\\s+entities|entities|data\\s+models?|database\\s+schema|tables?|schema)\\s*[:\\-]?\\s*$");
            Pattern techPat = Pattern.compile("(?i)^(?::?\\d+[\\.\\)]\\s*)?(?:suggested\\s+technologies|technologies|tech\\s+stack|technology\\s+stack|tools\\s+and\\s+technologies|tools)\\s*[:\\-]?\\s*$");
            Pattern futurePat = Pattern.compile("(?i)^(?::?\\d+[\\.\\)]\\s*)?(?:future\\s+enhancements|future\\s+scope|upcoming\\s+features|future\\s+roadmap|phase\\s+2|next\\s+steps)\\s*[:\\-]?\\s*$");

            for (String rawLine : rawLines) {
                String line = rawLine.trim();
                if (line.isEmpty()) continue;

                if (overviewPat.matcher(line).matches()) { currentSection = "OVERVIEW"; continue; }
                if (objectivesPat.matcher(line).matches()) { currentSection = "OBJECTIVES"; continue; }
                if (frPat.matcher(line).matches()) { currentSection = "FR"; continue; }
                if (nfrPat.matcher(line).matches()) { currentSection = "NFR"; continue; }
                if (actorsPat.matcher(line).matches()) { currentSection = "ACTORS"; continue; }
                if (modulesPat.matcher(line).matches()) { currentSection = "MODULES"; continue; }
                if (entitiesPat.matcher(line).matches()) { currentSection = "ENTITIES"; continue; }
                if (techPat.matcher(line).matches()) { currentSection = "TECH"; continue; }
                if (futurePat.matcher(line).matches()) { currentSection = "FUTURE"; continue; }

                Matcher mOverview = Pattern.compile("(?i)^project\\s+overview\\s*[:\\-]\\s*(.+)$").matcher(line);
                if (mOverview.matches()) { doc.overview = mOverview.group(1).trim(); currentSection = "OVERVIEW"; continue; }

                Matcher mTech = Pattern.compile("(?i)^(?:suggested\\s+technologies|technologies|tech\\s+stack)\\s*[:\\-]\\s*(.+)$").matcher(line);
                if (mTech.matches()) {
                    for (String t : mTech.group(1).split("[,;/]|\\band\\b")) {
                        if (!t.trim().isEmpty()) doc.suggestedTechnologies.add(t.trim());
                    }
                    currentSection = "TECH";
                    continue;
                }

                Matcher mEntities = Pattern.compile("(?i)^(?:expected\\s+database\\s+entities|database\\s+entities|entities|schema)\\s*[:\\-]\\s*(.+)$").matcher(line);
                if (mEntities.matches()) {
                    for (String e : mEntities.group(1).split("[,;/]|\\band\\b")) {
                        if (!e.trim().isEmpty()) doc.explicitEntities.add(e.trim());
                    }
                    currentSection = "ENTITIES";
                    continue;
                }

                Matcher mFuture = Pattern.compile("(?i)^(?:future\\s+enhancements|future\\s+scope)\\s*[:\\-]\\s*(.+)$").matcher(line);
                if (mFuture.matches()) {
                    doc.futureEnhancements.add(mFuture.group(1).trim());
                    currentSection = "FUTURE";
                    continue;
                }

                Matcher mActors = Pattern.compile("(?i)^(?:system\\s+actors|actors|users|roles)\\s*[:\\-]\\s*(.+)$").matcher(line);
                if (mActors.matches()) {
                    for (String a : mActors.group(1).split("[,;/]|\\band\\b")) {
                        if (!a.trim().isEmpty()) doc.explicitActors.add(a.trim());
                    }
                    currentSection = "ACTORS";
                    continue;
                }

                Matcher mModules = Pattern.compile("(?i)^(?:core\\s+modules|modules)\\s*[:\\-]\\s*(.+)$").matcher(line);
                if (mModules.matches()) {
                    for (String mod : mModules.group(1).split("[,;/]|\\band\\b")) {
                        if (!mod.trim().isEmpty()) doc.explicitModules.add(mod.trim());
                    }
                    currentSection = "MODULES";
                    continue;
                }

                String clean = line.replaceAll("^[-*•0-9.)\\s]+", "").trim();
                if (clean.isEmpty()) continue;

                switch (currentSection) {
                    case "OVERVIEW":
                        if (doc.overview.isEmpty()) doc.overview = clean;
                        else doc.overview += " " + clean;
                        break;
                    case "OBJECTIVES":
                        doc.objectives.add(clean);
                        break;
                    case "FR":
                        doc.rawFunctionalRequirements.add(clean);
                        break;
                    case "NFR":
                        doc.rawNonFunctionalRequirements.add(clean);
                        break;
                    case "ACTORS":
                        for (String a : clean.split("[,;/]|\\band\\b")) {
                            if (!a.trim().isEmpty()) doc.explicitActors.add(a.trim());
                        }
                        break;
                    case "MODULES":
                        for (String mod : clean.split("[,;/]|\\band\\b")) {
                            if (!mod.trim().isEmpty()) doc.explicitModules.add(mod.trim());
                        }
                        break;
                    case "ENTITIES":
                        for (String e : clean.split("[,;/]|\\band\\b")) {
                            if (!e.trim().isEmpty()) doc.explicitEntities.add(e.trim());
                        }
                        break;
                    case "TECH":
                        for (String t : clean.split("[,;/]|\\band\\b")) {
                            if (!t.trim().isEmpty()) doc.suggestedTechnologies.add(t.trim());
                        }
                        break;
                    case "FUTURE":
                        doc.futureEnhancements.add(clean);
                        break;
                    default:
                        if (line.toLowerCase().startsWith("project name:")) {
                            doc.projectName = line.substring(13).trim();
                        } else {
                            doc.unclassifiedLines.add(clean);
                        }
                        break;
                }
            }
            return doc;
        }

        // --- Domain Concept Keywords Extractor ---
        public static List<String> extractDomainConceptKeywords(String text) {
            if (text == null) return List.of();
            Set<String> stopWords = Set.of(
                "a", "an", "the", "and", "or", "but", "in", "on", "at", "to", "for", "of", "with", "by", "from",
                "is", "are", "was", "were", "be", "been", "being", "have", "has", "had", "do", "does", "did",
                "will", "would", "shall", "should", "can", "could", "may", "might", "must", "that", "which",
                "who", "whom", "this", "these", "those", "system", "platform", "software", "project", "application",
                "engine", "service", "management", "interface", "tool", "solution", "support", "supported", "perform",
                "performs", "using", "used", "real", "time", "high", "low", "level", "automated", "autonomous",
                "core", "user", "users", "data", "process", "processing", "requirements", "functional", "non-functional"
            );

            Map<String, Integer> freq = new LinkedHashMap<>();
            String[] tokens = text.toLowerCase().replaceAll("[^a-z0-9\\s\\-]", " ").split("\\s+");
            for (String t : tokens) {
                String cleaned = t.trim();
                if (cleaned.length() >= 4 && !stopWords.contains(cleaned)) {
                    freq.put(cleaned, freq.getOrDefault(cleaned, 0) + 1);
                }
            }

            return freq.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .map(Map.Entry::getKey)
                .limit(6)
                .toList();
        }

        private static String extractSummary(String text, String name, String domain) {
            if (text.length() > 250) {
                return text.substring(0, 247).trim() + "...";
            }
            return text.isEmpty() ? name + " (" + domain + ")" : text;
        }

        // --- Validated Actor Extraction ---
        public static List<ActorData> extractValidatedActors(ParsedSpecDocument doc, String name, String fullText, DomainProfile profile) {
            List<ActorData> actors = new ArrayList<>();
            Set<String> seen = new HashSet<>();

            // 1. Explicit actors from user
            for (String raw : doc.explicitActors) {
                String clean = sanitizeActorCandidate(raw);
                if (isValidActor(clean) && seen.add(clean.toLowerCase())) {
                    actors.add(new ActorData(capitalizeWords(clean), "Key domain actor participating in " + name + " operations."));
                }
            }

            // 2. Extract subjects from functional requirements
            List<String> reqCandidates = new ArrayList<>(doc.rawFunctionalRequirements);
            reqCandidates.addAll(doc.unclassifiedLines);

            for (String req : reqCandidates) {
                String subj = extractSubjectFromRequirement(req);
                if (isValidActor(subj) && seen.add(subj.toLowerCase())) {
                    actors.add(new ActorData(capitalizeWords(subj), "Actor interacting with the system to execute: " + req));
                }
            }

            // 3. Fallback to canonical actors of the resolved domain profile
            if (profile != null && profile.canonicalActors != null) {
                for (ActorData ca : profile.canonicalActors) {
                    if (seen.add(ca.name.toLowerCase())) {
                        actors.add(ca);
                    }
                }
            }

            // 4. Absolute fallback
            if (actors.isEmpty()) {
                actors.add(new ActorData("End User", "Interacts with the application to submit requests and access services."));
                actors.add(new ActorData("System Administrator", "Manages platform configurations, security policies, and user authorizations."));
            }

            return actors;
        }

        public static String sanitizeActorCandidate(String raw) {
            if (raw == null) return "";
            String clean = raw.replaceAll("^[-*•0-9.)\\s]+", "").replaceAll("[^a-zA-Z\\s]", " ").trim();

            String lower = clean.toLowerCase();
            if (lower.contains("patient")) return "Patient";
            if (lower.contains("doctor") || lower.contains("physician")) return "Doctor";
            if (lower.contains("student")) return "Student";
            if (lower.contains("instructor") || lower.contains("teacher") || lower.contains("professor")) return "Instructor";
            if (lower.contains("customer") || lower.contains("buyer")) return "Customer";
            if (lower.contains("merchant") || lower.contains("seller")) return "Merchant";
            if (lower.contains("driver")) return "Driver";
            if (lower.contains("dispatcher")) return "Dispatcher";
            if (lower.contains("analyst")) return "Analyst";
            if (lower.contains("admin")) return "Administrator";

            return clean;
        }

        public static boolean isValidActor(String candidate) {
            if (candidate == null) return false;
            String clean = candidate.trim().toLowerCase();
            if (clean.length() < 3 || clean.length() > 35) return false;

            String[] blacklisted = {
                "registration", "register", "login", "log in", "sign in", "signing", "signup", "sign up",
                "booking", "book", "managing", "can ", "could ", "must ", "shall ", "securely",
                "authenticate", "authentication", "system", "platform", "process", "workflow",
                "overview", "objective", "technology", "entity", "future", "enhancement", "service",
                "action", "operation", "module", "database", "portal", "subsystem", "engine"
            };
            for (String bad : blacklisted) {
                if (clean.contains(bad)) return false;
            }

            return true;
        }

        public static String extractSubjectFromRequirement(String req) {
            if (req == null) return "";
            String lower = req.toLowerCase().trim();

            String prefix = lower.split("\\b(?:can|must|shall|should|will|allows|enables|is\\s+able\\s+to|views|manages|creates|submits|monitors|triggers|ingests|archives|executes|generates|tracks|processes)\\b")[0].trim();
            prefix = prefix.replaceAll("^(?:the|a|an|all|each|every)\\s+", "").trim();
            String[] words = prefix.split("\\s+");
            if (words.length >= 1 && words.length <= 3) {
                String last = words[words.length - 1];
                if (last.endsWith("ies") && last.length() > 4) {
                    last = last.substring(0, last.length() - 3) + "y";
                } else if (last.endsWith("s") && !last.endsWith("ss") && !last.endsWith("us") && last.length() > 3) {
                    last = last.substring(0, last.length() - 1);
                }
                words[words.length - 1] = last;
                String candidate = String.join(" ", words);
                if (isValidActor(candidate)) return capitalizeWords(candidate);
            }

            return "";
        }

        // --- Domain Module Synthesis ---
        public static List<ModuleData> synthesizeDomainModules(ParsedSpecDocument doc, String name, String fullText, DomainProfile profile) {
            List<ModuleData> modules = new ArrayList<>();
            Set<String> seen = new HashSet<>();

            // Explicit user modules
            for (String raw : doc.explicitModules) {
                String clean = raw.replaceAll("^[-*•0-9.)\\s]+", "").trim();
                if (clean.length() >= 3 && seen.add(clean.toLowerCase())) {
                    modules.add(new ModuleData(clean, "Core domain module managing " + clean.toLowerCase() + " workflows.", List.of(clean + " Engine", "Operations Subsystem")));
                }
            }

            // Domain profile modules
            if (profile != null && profile.defaultModules != null) {
                for (ModuleData dm : profile.defaultModules) {
                    if (seen.add(dm.name.toLowerCase())) {
                        modules.add(dm);
                    }
                }
            }

            if (modules.isEmpty()) {
                modules.add(new ModuleData("Authentication & Access Governance", "Manages user identity verification and access permissions.", List.of("Identity Provider", "Access Guard")));
                modules.add(new ModuleData(name + " Core Operations Module", "Coordinates primary business logic and state transitions.", List.of("Workflow Orchestrator", "Logic Evaluator")));
                modules.add(new ModuleData("Data Ingestion & Integration Gateway", "Validates incoming data and external API integrations.", List.of("Ingestion Gateway", "Payload Validator")));
                modules.add(new ModuleData("Analytics & Reporting Service", "Compiles operational telemetry and performance reports.", List.of("Metrics Collector", "Report Generator")));
                modules.add(new ModuleData("Event Notification & Dispatcher", "Triggers real-time alerts and user notifications.", List.of("Alert Router", "Notification Dispatcher")));
            }

            return modules;
        }

        // --- Semantic Module Scoring & Requirement Mapping ---
        public static String scoreAndMapModule(String reqText, List<ModuleData> modules, DomainProfile profile) {
            String lower = reqText.toLowerCase();
            Map<String, Integer> scores = new HashMap<>();
            for (ModuleData m : modules) {
                scores.put(m.name, 0);
            }

            // 1. Keyword scoring via DomainProfile dictionary
            if (profile != null && profile.moduleKeywordMap != null) {
                for (Map.Entry<String, List<String>> entry : profile.moduleKeywordMap.entrySet()) {
                    String modName = entry.getKey();
                    for (String kw : entry.getValue()) {
                        if (lower.contains(kw.toLowerCase())) {
                            addScore(scores, modName, 15);
                        }
                    }
                }
            }

            // 2. Token overlap with module names and purposes
            for (ModuleData m : modules) {
                for (String word : m.name.toLowerCase().split("[\\s&]+")) {
                    if (word.length() >= 4 && lower.contains(word)) {
                        scores.put(m.name, scores.getOrDefault(m.name, 0) + 5);
                    }
                }
                if (m.purpose != null) {
                    for (String pword : m.purpose.toLowerCase().split("[\\s,;.]+")) {
                        if (pword.length() >= 5 && lower.contains(pword)) {
                            scores.put(m.name, scores.getOrDefault(m.name, 0) + 2);
                        }
                    }
                }
            }

            String bestModule = modules.get(0).name;
            int highest = -1;
            for (Map.Entry<String, Integer> entry : scores.entrySet()) {
                if (entry.getValue() > highest) {
                    highest = entry.getValue();
                    bestModule = entry.getKey();
                }
            }

            return bestModule;
        }

        private static void addScore(Map<String, Integer> map, String key, int delta) {
            for (String k : map.keySet()) {
                if (k.equalsIgnoreCase(key) || k.contains(key) || key.contains(k)) {
                    map.put(k, map.getOrDefault(k, 0) + delta);
                }
            }
        }

        public static String extractSubjectActor(String text, List<ActorData> actors) {
            String lower = text.toLowerCase();

            for (ActorData a : actors) {
                if (lower.contains(a.name.toLowerCase())) return a.name;
            }

            String subj = extractSubjectFromRequirement(text);
            if (isValidActor(subj)) {
                for (ActorData a : actors) {
                    if (a.name.equalsIgnoreCase(subj)) return a.name;
                }
            }

            return actors.isEmpty() ? "User" : actors.get(0).name;
        }

        // --- Functional Requirement Extraction ---
        public static List<ReqData> deriveFunctionalRequirements(ParsedSpecDocument doc, List<ActorData> actors, List<ModuleData> modules, String fullText, DomainProfile profile) {
            List<ReqData> reqs = new ArrayList<>();
            Set<String> seen = new HashSet<>();

            List<String> candidateLines = new ArrayList<>(doc.rawFunctionalRequirements);
            if (candidateLines.isEmpty()) {
                for (String line : doc.unclassifiedLines) {
                    if (isActionableRequirement(line)) {
                        candidateLines.add(line);
                    }
                }
            }

            for (String raw : candidateLines) {
                String clean = cleanRequirementText(raw);
                if (isActionableRequirement(clean)) {
                    String normalized = clean.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
                    if (seen.add(normalized)) {
                        String mod = scoreAndMapModule(clean, modules, profile);
                        String act = extractSubjectActor(clean, actors);
                        String priority = determinePriority(clean);
                        reqs.add(new ReqData(clean, priority, mod, act, "EXTRACTED", 0.98, "CORE_ACTION"));
                    }
                }
            }

            // If empty, synthesize domain-grounded starter requirements
            if (reqs.isEmpty() && profile != null && profile.defaultModules != null && !profile.defaultModules.isEmpty()) {
                for (int i = 0; i < Math.min(profile.defaultModules.size(), 4); i++) {
                    ModuleData mod = profile.defaultModules.get(i);
                    ActorData act = actors.get(i % actors.size());
                    String baseAction = act.name + " uses the " + mod.name + " feature to perform key tasks and manage records.";
                    String detailedDesc = buildDetailedFrDescription(baseAction, act.name, mod.name);
                    reqs.add(new ReqData(
                        detailedDesc,
                        "HIGH",
                        mod.name,
                        act.name,
                        "AI_INFERRED",
                        0.92,
                        "CORE_ACTION"
                    ));
                }
            }

            return reqs;
        }

        private static String buildDetailedFrDescription(String coreRequirement, String actor, String module) {
            return module + " Feature — What the system should do: " + coreRequirement
                    + " How it works: When the " + actor + " opens the " + module + " section, the system displays a clear form or workspace with the required options."
                    + " User action: The " + actor + " enters or selects the needed details and submits the request."
                    + " System response: The application checks that all required fields are valid, verifies that the " + actor + " has permission for this action, and saves the updated information safely in the database."
                    + " Expected result: The system shows a clear confirmation message and updates the screen immediately so the " + actor + " can see the completed change.";
        }

        public static boolean isActionableRequirement(String text) {
            if (text == null) return false;
            String clean = text.trim();
            if (clean.length() < 15) return false;

            if (clean.matches("(?i)^(?:project\\s+overview|overview|main\\s+objectives|objectives|suggested\\s+technologies|technologies|expected\\s+database\\s+entities|database\\s+entities|entities|future\\s+enhancements|future\\s+scope):?$")) {
                return false;
            }

            if (clean.matches("(?i).*(?:react|spring\\s+boot|mysql|docker|kubernetes|postgresql|mongodb).*\\b") && !clean.contains("can ") && !clean.contains("must ") && !clean.contains("shall ") && !clean.contains("provides ")) {
                return false;
            }

            if (clean.contains(",") && clean.split(",").length >= 4 && !clean.contains("can ") && !clean.contains("must ") && !clean.contains("shall ")) {
                return false;
            }

            // Filter high-level objectives
            if (clean.toLowerCase().matches("^(?:streamline|maintain|provide|enhance|achieve|ensure)\\s+[a-z\\s]{5,40}$")) {
                return false;
            }

            return true;
        }

        public static String cleanRequirementText(String raw) {
            if (raw == null) return "";
            String clean = raw.replaceAll("^[-*•0-9.)\\s]+", "").trim();
            if (clean.endsWith(";")) clean = clean.substring(0, clean.length() - 1);
            return clean;
        }

        public static String determinePriority(String text) {
            String lower = text.toLowerCase();
            if (lower.contains("must") || lower.contains("critical") || lower.contains("essential") || lower.contains("mandatory")) {
                return "HIGH";
            }
            if (lower.contains("notify") || lower.contains("reminder") || lower.contains("download") || lower.contains("optional")) {
                return "MEDIUM";
            }
            return "HIGH";
        }

        // --- Three-Tier NFR Extraction ---
        public static List<ReqData> deriveThreeTierNonFunctionalRequirements(ParsedSpecDocument doc, String name, String domain, String fullText, List<ModuleData> modules, List<ActorData> actors, DomainProfile profile) {
            List<ReqData> nfrs = new ArrayList<>();
            Set<String> seen = new HashSet<>();

            String primaryMod = modules.isEmpty() ? "System Infrastructure" : modules.get(0).name;
            String primaryAct = actors.isEmpty() ? "System" : actors.get(0).name;

            // 1. TIER 1: USER-PROVIDED NFRs (source: EXTRACTED, confidence: 1.0)
            for (String raw : doc.rawNonFunctionalRequirements) {
                String clean = cleanRequirementText(raw);
                if (clean.length() >= 10 && seen.add(clean.toLowerCase())) {
                    String category = categorizeNfr(clean);
                    String mod = scoreAndMapModule(clean, modules, profile);
                    String detailedNfr = clean
                            + " Why this matters: This quality rule keeps the " + mod + " reliable, safe, and easy for users to trust."
                            + " How it affects the system: Every request handled by " + mod + " must follow this rule before data is saved or shown.";
                    nfrs.add(new ReqData(detailedNfr, "HIGH", mod, primaryAct, "EXTRACTED", 1.0, category));
                }
            }

            // 2. TIER 2: AI-INFERRED DOMAIN REQUIREMENTS (source: AI_INFERRED, confidence: 0.90)
            if (profile != null && profile.inferredNfrs != null && !profile.inferredNfrs.isEmpty()) {
                for (ReqData infr : profile.inferredNfrs) {
                    if (seen.add(infr.description.toLowerCase())) {
                        nfrs.add(new ReqData(infr.description, infr.priority, scoreAndMapModule(infr.description, modules, profile), primaryAct, "AI_INFERRED", 0.90, infr.category));
                    }
                }
            } else {
                nfrs.add(new ReqData(
                    domain + " Data Protection & Role-Based Access: The system should allow users to access only the features and records that match their assigned role. Why this is important: It prevents unauthorized people from viewing or changing sensitive " + domain + " data. How it affects the system: Every API call and screen checks the user's login token and role before showing or updating data.",
                    "HIGH",
                    primaryMod,
                    primaryAct,
                    "AI_INFERRED",
                    0.90,
                    "SECURITY"
                ));
            }

            // 3. TIER 3: AI RECOMMENDATIONS (source: AI_RECOMMENDED, confidence: 0.80)
            if (profile != null && profile.recommendedNfrs != null && !profile.recommendedNfrs.isEmpty()) {
                for (ReqData rnfr : profile.recommendedNfrs) {
                    if (seen.add(rnfr.description.toLowerCase())) {
                        nfrs.add(new ReqData(rnfr.description, rnfr.priority, scoreAndMapModule(rnfr.description, modules, profile), primaryAct, "AI_RECOMMENDED", rnfr.confidenceScore, rnfr.category));
                    }
                }
            } else {
                nfrs.add(new ReqData(
                    "AI Recommendation — Reliable Availability & Backup: We recommend running the application with automatic backups and health checks so the platform stays available when users need it. Why this is important: If a server restarts or fails, users can keep working without losing their saved records. How it affects the system: Database backups and server monitoring should be configured during deployment.",
                    "MEDIUM",
                    primaryMod,
                    primaryAct,
                    "AI_RECOMMENDED",
                    0.80,
                    "RELIABILITY"
                ));
                nfrs.add(new ReqData(
                    "AI Architectural Recommendation — Scalability & Response Latency: Recommend scaling API endpoints to sustain concurrent domain requests with sub-second response times during peak hours.",
                    "MEDIUM",
                    primaryMod,
                    primaryAct,
                    "AI_RECOMMENDED",
                    0.75,
                    "SCALABILITY"
                ));
            }

            return nfrs;
        }

        private static String categorizeNfr(String text) {
            String lower = text.toLowerCase();
            if (lower.contains("privacy") || lower.contains("hipaa") || lower.contains("gdpr") || lower.contains("ferpa") || lower.contains("compliance") || lower.contains("sox") || lower.contains("regulation")) return "COMPLIANCE";
            if (lower.contains("security") || lower.contains("encryption") || lower.contains("auth") || lower.contains("pci")) return "SECURITY";
            if (lower.contains("uptime") || lower.contains("availability") || lower.contains("downtime") || lower.contains("fault") || lower.contains("recovery")) return "RELIABILITY";
            if (lower.contains("latency") || lower.contains("throughput") || lower.contains("performance") || lower.contains("requests") || lower.contains("concurrent")) return "SCALABILITY";
            return "RELIABILITY";
        }

        // --- Database Entity Extraction ---
        public static List<EntityData> extractEntities(ParsedSpecDocument doc, String name, String fullText, List<ReqData> functionalReqs, List<ActorData> actors, DomainProfile profile) {
            List<EntityData> entities = new ArrayList<>();
            Set<String> seen = new HashSet<>();

            // 1. Explicit entities listed by user
            if (!doc.explicitEntities.isEmpty()) {
                for (String raw : doc.explicitEntities) {
                    String clean = raw.replaceAll("[^a-zA-Z0-9]", "").trim();
                    if (clean.length() >= 3 && seen.add(clean.toLowerCase())) {
                        entities.add(createDomainEntity(clean));
                    }
                }
            }

            // 2. Domain profile entities
            if (profile != null && profile.defaultEntities != null) {
                for (EntityData de : profile.defaultEntities) {
                    if (seen.add(de.name.toLowerCase())) {
                        entities.add(de);
                    }
                }
            }

            // 3. Fallbacks
            if (entities.isEmpty()) {
                entities.add(createDomainEntity("User"));
                entities.add(createDomainEntity(name.replaceAll("[^a-zA-Z]", "") + "Record"));
                entities.add(createDomainEntity("AuditLog"));
                entities.add(createDomainEntity("Notification"));
            }

            return entities;
        }

        public static EntityData createDomainEntity(String entityName) {
            String name = capitalizeWords(entityName);
            String lower = name.toLowerCase();

            switch (lower) {
                // Identity & Common
                case "user":
                    return new EntityData("User", "Stores system credentials, hashed passwords, roles, and authorization states.",
                        List.of("id: Long/UUID (PK)", "email: String (Unique)", "passwordHash: String", "role: UserRole (Enum)", "fullName: String", "createdAt: DateTime"));
                case "auditlog":
                case "audit_log":
                    return new EntityData("AuditLog", "Immutable event trace recording system actions, user authorizations, and state changes.",
                        List.of("id: Long/UUID (PK)", "userId: Long (FK)", "actionType: String", "detailsJson: JSON", "ipAddress: String", "timestamp: DateTime"));
                case "notification":
                    return new EntityData("Notification", "Dispatched SMS, email, and push alerts with delivery status tracking.",
                        List.of("id: Long/UUID (PK)", "recipientUserId: Long (FK)", "channelType: String (SMS/EMAIL/PUSH)", "subject: String", "body: Text", "sentAt: DateTime"));

                // Healthcare
                case "patient":
                    return new EntityData("Patient", "Patient demographic data, emergency contacts, and assigned hospital identifier.",
                        List.of("id: Long/UUID (PK)", "userId: Long (FK)", "dateOfBirth: LocalDate", "gender: String", "contactPhone: String", "bloodGroup: String", "createdAt: DateTime"));
                case "doctor":
                    return new EntityData("Doctor", "Physician credentials, specialty assignments, consultation fees, and active rosters.",
                        List.of("id: Long/UUID (PK)", "userId: Long (FK)", "departmentId: Long (FK)", "specialization: String", "licenseNumber: String", "consultationFee: Decimal"));
                case "department":
                    return new EntityData("Department", "Hospital or academic organizational department, facilities, and staff allocations.",
                        List.of("id: Long (PK)", "departmentName: String", "departmentCode: String", "buildingLocation: String", "headStaffId: Long (FK)"));
                case "appointment":
                    return new EntityData("Appointment", "Scheduled doctor consultation visits, patient slots, and appointment states.",
                        List.of("id: Long/UUID (PK)", "patientId: Long (FK)", "doctorId: Long (FK)", "departmentId: Long (FK)", "appointmentDateTime: DateTime", "status: AppointmentStatus", "reasonForVisit: String"));
                case "prescription":
                    return new EntityData("Prescription", "Digital prescription orders, medication instructions, dosages, and fulfillment flags.",
                        List.of("id: Long/UUID (PK)", "appointmentId: Long (FK)", "patientId: Long (FK)", "doctorId: Long (FK)", "diagnosis: Text", "medicationDetails: Text", "issuedAt: DateTime"));
                case "medicalrecord":
                case "medical_record":
                    return new EntityData("MedicalRecord", "Electronic health record timeline, diagnostic attachments, and clinical observations.",
                        List.of("id: Long/UUID (PK)", "patientId: Long (FK)", "doctorId: Long (FK)", "recordType: String", "clinicalNotes: Text", "labReportAttachment: String", "updatedAt: DateTime"));

                // Education
                case "student":
                    return new EntityData("Student", "Student enrollment details, academic major, advisor assignment, and GPA.",
                        List.of("id: Long/UUID (PK)", "userId: Long (FK)", "studentIdNumber: String (Unique)", "major: String", "academicYear: Integer", "gpa: Decimal", "enrolledAt: LocalDate"));
                case "instructor":
                    return new EntityData("Instructor", "Faculty member credentials, academic department affiliation, and office hours.",
                        List.of("id: Long/UUID (PK)", "userId: Long (FK)", "departmentId: Long (FK)", "facultyTitle: String", "officeLocation: String", "hiredAt: LocalDate"));
                case "course":
                    return new EntityData("Course", "Academic course curriculum listing, credits, prerequisite rules, and syllabus overview.",
                        List.of("id: Long/UUID (PK)", "courseCode: String (Unique)", "courseTitle: String", "credits: Integer", "departmentId: Long (FK)", "description: Text"));
                case "enrollment":
                    return new EntityData("Enrollment", "Student semester course enrollment record, registration status, and final grade.",
                        List.of("id: Long/UUID (PK)", "studentId: Long (FK)", "courseId: Long (FK)", "semester: String", "status: EnrollmentStatus", "finalGrade: String", "enrolledAt: DateTime"));
                case "assignment":
                    return new EntityData("Assignment", "Course homework, project specs, submission deadlines, and maximum rubric points.",
                        List.of("id: Long/UUID (PK)", "courseId: Long (FK)", "title: String", "instructions: Text", "dueDate: DateTime", "maxScore: Decimal"));
                case "graderecord":
                case "grade_record":
                    return new EntityData("GradeRecord", "Evaluated student score, instructor feedback notes, and evaluation timestamp.",
                        List.of("id: Long/UUID (PK)", "studentId: Long (FK)", "assignmentId: Long (FK)", "scoreEarned: Decimal", "instructorFeedback: Text", "gradedAt: DateTime"));

                // E-Commerce
                case "customer":
                    return new EntityData("Customer", "Customer profile, default shipping address, and loyalty rewards tier.",
                        List.of("id: Long/UUID (PK)", "userId: Long (FK)", "defaultShippingAddress: String", "loyaltyPoints: Integer", "createdAt: DateTime"));
                case "product":
                    return new EntityData("Product", "Product catalog SKU, pricing, inventory stock level, and description.",
                        List.of("id: Long/UUID (PK)", "sku: String (Unique)", "name: String", "unitPrice: Decimal", "stockQuantity: Integer", "categoryId: Long (FK)", "description: Text"));
                case "category":
                    return new EntityData("Category", "Product classification hierarchy and display sorting order.",
                        List.of("id: Long (PK)", "categoryName: String", "slug: String", "parentCategoryId: Long (FK)"));
                case "order":
                    return new EntityData("Order", "Customer purchase transaction record, total amount, order state, and shipping info.",
                        List.of("id: Long/UUID (PK)", "customerId: Long (FK)", "orderNumber: String (Unique)", "totalAmount: Decimal", "status: OrderStatus", "placedAt: DateTime"));
                case "orderitem":
                case "order_item":
                    return new EntityData("OrderItem", "Individual product line item in a purchase order with quantity and price.",
                        List.of("id: Long/UUID (PK)", "orderId: Long (FK)", "productId: Long (FK)", "quantity: Integer", "unitPrice: Decimal", "subtotal: Decimal"));
                case "payment":
                    return new EntityData("Payment", "Payment transaction record, gateway transaction ID, payment method, and state.",
                        List.of("id: Long/UUID (PK)", "orderId: Long (FK)", "gatewayReference: String", "amount: Decimal", "paymentMethod: String", "status: PaymentStatus", "paidAt: DateTime"));
                case "shipment":
                    return new EntityData("Shipment", "Carrier dispatch details, tracking code, shipping status, and estimated delivery.",
                        List.of("id: Long/UUID (PK)", "orderId: Long (FK)", "carrierName: String", "trackingNumber: String", "status: ShippingStatus", "shippedAt: DateTime"));

                // Banking
                case "bankaccount":
                case "account":
                    return new EntityData("BankAccount", "Customer deposit or checking account balance, account type, and currency.",
                        List.of("id: Long/UUID (PK)", "customerId: Long (FK)", "accountNumber: String (Unique)", "accountType: AccountType", "balance: Decimal", "currency: String", "createdAt: DateTime"));
                case "transaction":
                    return new EntityData("Transaction", "Monetary fund transfer record, source/destination accounts, amount, and status.",
                        List.of("id: Long/UUID (PK)", "sourceAccountId: Long (FK)", "destinationAccountId: Long (FK)", "amount: Decimal", "transactionType: TransactionType", "status: TransactionStatus", "executedAt: DateTime"));
                case "ledgerentry":
                case "ledger":
                    return new EntityData("LedgerEntry", "Immutable double-entry book journal entry validating debit/credit balance equality.",
                        List.of("id: Long/UUID (PK)", "transactionId: Long (FK)", "debitAccountId: Long (FK)", "creditAccountId: Long (FK)", "entryAmount: Decimal", "recordedAt: DateTime"));

                // Logistics
                case "carrier":
                    return new EntityData("Carrier", "Logistics shipping company, DOT license number, and operational rating.",
                        List.of("id: Long/UUID (PK)", "carrierName: String", "licenseNumber: String", "fleetCapacity: Integer", "contactEmail: String"));
                case "vehicle":
                    return new EntityData("Vehicle", "Fleet transport vehicle, license plate, cargo payload limit, and maintenance state.",
                        List.of("id: Long/UUID (PK)", "carrierId: Long (FK)", "vinNumber: String (Unique)", "vehicleType: String", "maxPayloadKg: Decimal", "activeStatus: Boolean"));
                case "routewaypoint":
                case "waypoint":
                    return new EntityData("RouteWaypoint", "Optimized route stop coordinate, scheduled arrival window, and delivery flag.",
                        List.of("id: Long/UUID (PK)", "shipmentId: Long (FK)", "sequenceOrder: Integer", "latitude: Decimal", "longitude: Decimal", "estimatedArrival: DateTime", "completed: Boolean"));

                // Agriculture
                case "farmparcel":
                    return new EntityData("FarmParcel", "Geographical crop parcel boundary, acreage size, and soil classification.",
                        List.of("id: Long/UUID (PK)", "parcelCode: String (Unique)", "acreage: Decimal", "cropType: String", "soilCategory: String"));
                case "soilsensor":
                    return new EntityData("SoilSensor", "IoT field probe device, battery health, and telemetry transmission interval.",
                        List.of("id: Long/UUID (PK)", "parcelId: Long (FK)", "sensorSerial: String (Unique)", "batteryLevel: Integer", "lastPingAt: DateTime"));
                case "telemetryreading":
                    return new EntityData("TelemetryReading", "Moisture, ambient temperature, humidity, and solar radiation sensor values.",
                        List.of("id: Long/UUID (PK)", "sensorId: Long (FK)", "soilMoisturePct: Decimal", "temperatureC: Decimal", "humidityPct: Decimal", "recordedAt: DateTime"));

                // Cybersecurity
                case "securityevent":
                    return new EntityData("SecurityEvent", "Normalized raw security syslog entry, source/destination IP, and event code.",
                        List.of("id: Long/UUID (PK)", "sourceIp: String", "destinationIp: String", "severityLevel: String", "eventSignature: String", "timestamp: DateTime"));
                case "threatincident":
                    return new EntityData("ThreatIncident", "Aggregated SIEM threat alert, MITRE ATT&CK technique, and remediation status.",
                        List.of("id: Long/UUID (PK)", "incidentCode: String (Unique)", "mitreTechnique: String", "riskScore: Integer", "status: IncidentStatus", "assignedAnalystId: Long (FK)"));

                // Real Estate
                case "propertylisting":
                    return new EntityData("PropertyListing", "Real estate property address, square footage, asking price, and listing status.",
                        List.of("id: Long/UUID (PK)", "listingCode: String (Unique)", "propertyAddress: String", "squareFeet: Integer", "price: Decimal", "status: ListingStatus"));
                case "leaseagreement":
                    return new EntityData("LeaseAgreement", "Legally binding tenancy contract, term dates, monthly rent, and signature status.",
                        List.of("id: Long/UUID (PK)", "propertyId: Long (FK)", "tenantId: Long (FK)", "monthlyRent: Decimal", "startDate: LocalDate", "endDate: LocalDate", "signed: Boolean"));

                // Fallback for custom or novel entity names
                default:
                    return new EntityData(
                        name,
                        "Persists structured operational domain data regarding " + name.toLowerCase() + " records.",
                        List.of(
                            "id: Long/UUID (PK)",
                            lower + "Code: String (Unique)",
                            "status: String",
                            "configurationJson: JSON",
                            "createdAt: DateTime",
                            "updatedAt: DateTime"
                        )
                    );
            }
        }

        // --- Use Cases ---
        public static List<UseCaseData> deriveDomainUseCases(List<ActorData> actors, List<ModuleData> modules, List<ReqData> functionalReqs) {
            List<UseCaseData> useCases = new ArrayList<>();
            Set<String> seen = new HashSet<>();

            for (ReqData req : functionalReqs) {
                String title = extractUseCaseTitle(req.description);
                if (title.length() >= 5 && seen.add(title.toLowerCase())) {
                    String detailedUc = "Purpose: Enable " + req.relatedActor + " to complete '" + title + "' inside the " + req.relatedModule + " module. "
                            + "User Action: The " + req.relatedActor + " opens " + req.relatedModule + " and submits the required details. "
                            + "System Response: The system checks permissions, validates the input data, and saves the changes to the database. "
                            + "Expected Outcome: The action finishes successfully and displays an updated confirmation to the " + req.relatedActor + ".";
                    useCases.add(new UseCaseData(
                        title,
                        detailedUc,
                        req.relatedActor
                    ));
                }
                if (useCases.size() >= 8) break;
            }
            return useCases;
        }

        private static String extractUseCaseTitle(String desc) {
            String clean = desc.replaceAll("^[-*•0-9.)\\s]+", "").trim();
            if (clean.length() > 45) return clean.substring(0, 42) + "...";
            return clean;
        }

        // --- Architecture Options ---
        private static List<ArchData> deriveArchitectureOptions(String name, String domain, String fullText, List<ModuleData> modules) {
            List<ArchData> archs = new ArrayList<>();
            String topMods = String.join(", ", modules.stream().map(m -> m.name).limit(3).toList());

            archs.add(new ArchData(
                "Modular Monolith Architecture",
                "Why it is suitable: A Modular Monolith keeps the entire " + name + " (" + domain + ") application in one clean codebase while separating features into clear modules (" + topMods + "). How components work together: Each module communicates through clean Java service interfaces, and data moves directly inside the same server process to the shared relational database.",
                "Easy to build, test, and debug; simple database transactions without network delays; lower hosting cost and simpler team workflow.",
                "All modules are deployed together in one package, so a very large team must coordinate releases carefully.",
                "Moderate", "High", "Single Spring Boot application container with a managed MySQL database and daily automated backups."
            ));

            archs.add(new ArchData(
                "Microservices Architecture",
                "Why it is suitable: Microservices split " + name + " into small, independent services (such as " + topMods + ") that each run on their own. How components work together: User requests arrive at an API Gateway, which routes them to the right service over REST APIs or message queues, and each service manages its own data.",
                "Each service can be scaled and updated independently; a problem in one service does not crash the whole system; teams can work in parallel.",
                "More complex to set up, monitor, and test; requires handling network failures and keeping data consistent across separate services.",
                "High", "Very High", "Docker containers managed on a cloud Kubernetes cluster with an API Gateway and per-service databases."
            ));

            archs.add(new ArchData(
                "Event-Driven Architecture",
                "Why it is suitable: An Event-Driven setup is ideal when actions in " + name + " need to trigger background work such as notifications, alerts, or reports without making the user wait. How components work together: When a user finishes an action, the core service publishes an event to a message broker (such as Kafka or RabbitMQ), and background workers pick it up and process it.",
                "Users get fast responses because slow tasks run in the background; handles sudden traffic spikes smoothly; easy to add new listeners later.",
                "Harder to trace bugs across asynchronous messages; updates happen shortly after the action rather than instantaneously.",
                "High", "Extremely High", "Spring Boot services connected to a managed message broker cluster and worker nodes."
            ));

            archs.add(new ArchData(
                "Cloud-Native Serverless",
                "Why it is suitable: Serverless architecture runs backend functions only when users send a request, which works well for " + name + " if traffic varies throughout the day. How components work together: The frontend calls managed API endpoints that trigger cloud functions, which read and write to a managed cloud database.",
                "No servers to patch or manage manually; automatically scales up during busy hours and costs very little when idle.",
                "First request after an idle period can feel slightly slower (cold start); long-running tasks have execution time limits.",
                "Moderate", "High", "Managed Cloud Functions, API Gateway, and Managed Cloud SQL database."
            ));

            archs.add(new ArchData(
                "Edge + Cloud Hybrid Architecture",
                "Why it is suitable: If " + name + " uses local sensors, kiosks, or field devices that must keep working even when internet is slow, Edge + Cloud Hybrid is a strong fit. How components work together: Local edge devices collect and process urgent data immediately, then sync summarized records to the central cloud server whenever connected.",
                "Keeps working offline during internet drops; very fast local response for hardware or field operators.",
                "Requires extra logic to sync offline data safely and resolve conflicts when two places edit the same record.",
                "Very High", "High", "Local edge gateway devices paired with a central cloud Spring Boot + MySQL server."
            ));

            archs.add(new ArchData(
                "Layered Monolithic Architecture",
                "Why it is suitable: A classic Layered Monolith (Controller -> Service -> Repository -> Database) is great for getting an initial version of " + name + " live quickly. How components work together: The React frontend sends HTTP requests to Spring Boot controllers, which call business services and save data through JPA repositories.",
                "Fastest to set up for small teams and academic or MVP projects; very easy to understand and maintain early on.",
                "As the project grows very large, scaling only one busy feature requires scaling the whole application.",
                "Low", "Moderate", "Single cloud VM or App Service running the Spring Boot JAR and MySQL database."
            ));

            return archs;
        }

        // --- Truly Domain-Independent Mermaid Diagram Generators (11 Diagram Types) ---
        private static Map<String, String> generateAllDiagrams(String name, String domain, List<ActorData> actors, List<ModuleData> modules, List<EntityData> entities, List<UseCaseData> useCases, DomainProfile profile) {
            Map<String, String> map = new LinkedHashMap<>();

            String a1 = actors.isEmpty() ? "Operator" : sanitizeMermaidId(actors.get(0).name);
            String a1Label = actors.isEmpty() ? "Operator" : actors.get(0).name;
            String a2 = actors.size() > 1 ? sanitizeMermaidId(actors.get(1).name) : "Administrator";
            String a2Label = actors.size() > 1 ? actors.get(1).name : "Administrator";

            String m1 = modules.isEmpty() ? "CoreEngine" : sanitizeMermaidId(modules.get(0).name);
            String m1Label = modules.isEmpty() ? "Core Operations Engine" : modules.get(0).name;
            String m2 = modules.size() > 1 ? sanitizeMermaidId(modules.get(1).name) : "WorkflowEngine";
            String m2Label = modules.size() > 1 ? modules.get(1).name : "Processing Service";
            String m3 = modules.size() > 2 ? sanitizeMermaidId(modules.get(2).name) : "AnalyticsEngine";
            String m3Label = modules.size() > 2 ? modules.get(2).name : "Analytics Service";

            String e1 = entities.isEmpty() ? "PrimaryEntity" : sanitizeMermaidId(entities.get(0).name);
            String e2 = entities.size() > 1 ? sanitizeMermaidId(entities.get(1).name) : "RecordEntity";
            String e3 = entities.size() > 2 ? sanitizeMermaidId(entities.get(2).name) : "AuditEntity";
            String e4 = entities.size() > 3 ? sanitizeMermaidId(entities.get(3).name) : "NotificationEntity";

            String op1 = profile != null ? profile.primaryOperation : "Submit Operation";
            String op2 = profile != null ? profile.secondaryOperation : "Execute Workflow";
            String relVerb = profile != null ? profile.entityRelationshipVerb : "coordinates";

            // 1. USE_CASE
            StringBuilder uc = new StringBuilder("graph LR\n");
            for (int i = 0; i < Math.min(actors.size(), 3); i++) {
                String actId = sanitizeMermaidId(actors.get(i).name);
                uc.append("    ").append(actId).append("((").append(actors.get(i).name).append("))\n");
            }
            for (int i = 0; i < Math.min(useCases.size(), 5); i++) {
                String actId = sanitizeMermaidId(useCases.get(i).actorName);
                uc.append("    ").append(actId).append(" --> UC").append(i+1).append("(").append(useCases.get(i).title).append(")\n");
            }
            map.put("USE_CASE", uc.toString().trim());

            // 2. CLASS
            StringBuilder cls = new StringBuilder("classDiagram\n");
            cls.append("    class ").append(e1).append(" {\n");
            cls.append("        +Long id\n        +String status\n        +DateTime createdAt\n        +executeOperation()\n    }\n");
            cls.append("    class ").append(e2).append(" {\n");
            cls.append("        +Long id\n        +String payloadData\n        +processWorkflow()\n    }\n");
            cls.append("    class ").append(e3).append(" {\n");
            cls.append("        +Long id\n        +String details\n    }\n");
            cls.append("    ").append(e1).append(" \"1\" -- \"*\" ").append(e2).append(" : ").append(relVerb).append("\n");
            cls.append("    ").append(e1).append(" \"1\" -- \"1\" ").append(e3).append(" : records_to\n");
            map.put("CLASS", cls.toString().trim());

            // 3. SEQUENCE
            StringBuilder seq = new StringBuilder("sequenceDiagram\n");
            seq.append("    actor ").append(a1).append(" as ").append(a1Label).append("\n");
            seq.append("    participant Gateway as API Gateway\n");
            seq.append("    participant ").append(m1).append(" as ").append(m1Label).append("\n");
            seq.append("    participant ").append(m2).append(" as ").append(m2Label).append("\n");
            seq.append("    participant DB as MySQL Database\n");
            seq.append("    ").append(a1).append("->>Gateway: Submit ").append(op1).append(" Request\n");
            seq.append("    Gateway->>").append(m1).append(": Route Validated Payload\n");
            seq.append("    ").append(m1).append("->>DB: Check Constraints & Persist ").append(e1).append(" State\n");
            seq.append("    DB-->>").append(m1).append(": Transaction Confirmed (ID: #1042)\n");
            seq.append("    ").append(m1).append("->>").append(m2).append(": Trigger Asynchronous ").append(op2).append(" Event\n");
            seq.append("    ").append(m1).append("-->>").append(a1).append(": Return 200 OK Operation Confirmation\n");
            map.put("SEQUENCE", seq.toString().trim());

            // 4. ACTIVITY
            StringBuilder act = new StringBuilder("stateDiagram-v2\n");
            act.append("    [*] --> Submitted : ").append(a1Label).append(" Initiates\n");
            act.append("    Submitted --> Validating : Payload Ingestion\n");
            act.append("    Validating --> Processing : Validation Succeeded\n");
            act.append("    Processing --> StateCommitted : Persist to Database\n");
            act.append("    StateCommitted --> EventDispatched : Trigger Notifications\n");
            act.append("    Validating --> Rejected : Invalid Parameters\n");
            act.append("    Rejected --> [*]\n");
            act.append("    EventDispatched --> Completed : Execution Finalized\n");
            act.append("    Completed --> [*]\n");
            map.put("ACTIVITY", act.toString().trim());

            // 5. DFD_LEVEL_0
            StringBuilder dfd0 = new StringBuilder("graph LR\n");
            dfd0.append("    ").append(a1).append("((").append(a1Label).append(")) -->|Operational Inquiries & ").append(op1).append("| System[").append(name).append("]\n");
            dfd0.append("    ").append(a2).append("((").append(a2Label).append(")) -->|Administrative Directives & Policies| System\n");
            dfd0.append("    System -->|Confirmations & Operational Data| ").append(a1).append("\n");
            dfd0.append("    System -->|Audit Logs & Analytics Reports| ").append(a2).append("\n");
            map.put("DFD_LEVEL_0", dfd0.toString().trim());

            // 6. DFD_LEVEL_1
            StringBuilder dfd1 = new StringBuilder("graph TD\n");
            dfd1.append("    ").append(a1).append("((").append(a1Label).append(")) --> P1[1.0 Identity Auth & Ingress]\n");
            dfd1.append("    P1 --> D1[(Users & Session DB)]\n");
            dfd1.append("    P1 --> P2[2.0 ").append(m1Label).append("]\n");
            dfd1.append("    P2 --> D2[(").append(e1).append(" Data Store)]\n");
            dfd1.append("    P2 --> P3[3.0 ").append(m2Label).append("]\n");
            dfd1.append("    P3 -->|Dispatch Notifications & Events| ").append(a1).append("\n");
            map.put("DFD_LEVEL_1", dfd1.toString().trim());

            // 7. ER_DIAGRAM
            StringBuilder er = new StringBuilder("erDiagram\n");
            er.append("    ").append(e1.toUpperCase()).append(" ||--o{ ").append(e2.toUpperCase()).append(" : ").append(relVerb).append("\n");
            er.append("    ").append(e2.toUpperCase()).append(" ||--o| ").append(e3.toUpperCase()).append(" : records_to\n");
            er.append("    ").append(e1.toUpperCase()).append(" ||--o{ ").append(e4.toUpperCase()).append(" : notifies\n");
            map.put("ER_DIAGRAM", er.toString().trim());

            // 8. COMPONENT
            StringBuilder comp = new StringBuilder("graph TD\n");
            comp.append("    Client[Client Application Portal] --> Gateway[API Gateway / Security Guard]\n");
            comp.append("    Gateway --> ").append(m1).append("[").append(m1Label).append("]\n");
            comp.append("    Gateway --> ").append(m2).append("[").append(m2Label).append("]\n");
            comp.append("    ").append(m1).append(" --> Queue[(Event Message Queue)]\n");
            comp.append("    Queue --> Worker[Asynchronous Event Worker]\n");
            comp.append("    ").append(m1).append(" --> PrimaryDB[(MySQL Relational Database)]\n");
            map.put("COMPONENT", comp.toString().trim());

            // 9. DEPLOYMENT
            StringBuilder dep = new StringBuilder("graph TD\n");
            dep.append("    subgraph Cloud Infrastructure\n");
            dep.append("        LB[Application Load Balancer]\n");
            dep.append("        subgraph Application Tier\n");
            dep.append("            Pod1[").append(m1Label).append(" Instances]\n");
            dep.append("            Pod2[").append(m2Label).append(" Instances]\n");
            dep.append("        end\n");
            dep.append("        subgraph Database Tier\n");
            dep.append("            DB[(MySQL Primary HA Cluster)]\n");
            dep.append("        end\n");
            dep.append("        LB --> Pod1 & Pod2\n");
            dep.append("        Pod1 & Pod2 --> DB\n");
            dep.append("    end\n");
            dep.append("    Users[Browser / Mobile Clients] --> LB\n");
            map.put("DEPLOYMENT", dep.toString().trim());

            // 10. SYSTEM_ARCHITECTURE
            StringBuilder arch = new StringBuilder("graph TD\n");
            arch.append("    subgraph Presentation Layer\n");
            arch.append("        UI[React 18 Client Portal (").append(a1Label).append(" / ").append(a2Label).append(")]\n");
            arch.append("    end\n");
            arch.append("    subgraph Ingress Layer\n");
            arch.append("        GW[Spring Boot API Gateway & JWT AuthFilter]\n");
            arch.append("    end\n");
            arch.append("    subgraph Business Service Layer\n");
            arch.append("        S1[").append(m1Label).append("]\n");
            arch.append("        S2[").append(m2Label).append("]\n");
            arch.append("        S3[").append(m3Label).append("]\n");
            arch.append("    end\n");
            arch.append("    subgraph Persistence Layer\n");
            arch.append("        DB1[(MySQL Relational Database)]\n");
            arch.append("    end\n");
            arch.append("    UI --> GW --> S1 & S2 & S3\n");
            arch.append("    S1 & S2 & S3 --> DB1\n");
            map.put("SYSTEM_ARCHITECTURE", arch.toString().trim());

            // 11. FLOWCHART
            StringBuilder fc = new StringBuilder("graph TD\n");
            fc.append("    Start([").append(a1Label).append(" Initiates ").append(op1).append("]) --> Validate{Valid Request?}\n");
            fc.append("    Validate -->|No| Prompt[Return Validation Error]\n");
            fc.append("    Validate -->|Yes| Process[Execute Business Logic in ").append(m1Label).append("]\n");
            fc.append("    Process --> Save[Persist ").append(e1).append(" Record to MySQL DB]\n");
            fc.append("    Save --> Dispatch[Trigger Asynchronous ").append(op2).append(" Notification]\n");
            fc.append("    Dispatch --> Done([Operation Completed Successfully])\n");
            map.put("FLOWCHART", fc.toString().trim());

            // 12. STATE_DIAGRAM
            StringBuilder state = new StringBuilder("stateDiagram-v2\n");
            state.append("    [*] --> Draft : ").append(a1Label).append(" Creates ").append(e1).append("\n");
            state.append("    Draft --> PendingReview : Submit for Validation\n");
            state.append("    PendingReview --> Approved : ").append(a2Label).append(" Approves\n");
            state.append("    PendingReview --> Rejected : Validation Failed\n");
            state.append("    Approved --> InProgress : ").append(m1Label).append(" Executes\n");
            state.append("    InProgress --> Completed : ").append(op1).append(" Finalized\n");
            state.append("    Rejected --> Draft : Revise & Resubmit\n");
            state.append("    Completed --> [*]\n");
            map.put("STATE_DIAGRAM", state.toString().trim());

            return map;
        }

        // --- Insights, Suggested Technologies & Future Scope ---
        private static void deriveInsights(ProjectKnowledgeModel m, ParsedSpecDocument doc, String name, String fullText) {
            m.advantages.add("Engineered specifically for " + m.domain + " requirements with modular service separation");
            m.advantages.add("Relational schema guarantees strict data integrity across core domain entities");
            m.advantages.add("Role-based authorization prevents unauthorized cross-boundary access");

            m.limitations.add("Requires reliable database replication for continuous 24/7 uptime");
            m.limitations.add("External integration gateways introduce third-party network dispatch dependencies");

            m.risks.add("Regulatory data privacy risks if sensitive records are not strictly encrypted");
            m.risks.add("High concurrency bottlenecks during peak operational workload spikes");

            if (!doc.futureEnhancements.isEmpty()) {
                m.futureScope.addAll(doc.futureEnhancements);
            } else {
                m.futureScope.add("AI-powered predictive workflow analytics and automated anomaly detection");
                m.futureScope.add("Mobile-native offline client synchronization and push notification channels");
            }

            if (!doc.suggestedTechnologies.isEmpty()) {
                m.techStack.addAll(doc.suggestedTechnologies);
            } else {
                m.techStack.addAll(List.of("React 18 / Vite", "Java 21 / Spring Boot 3", "MySQL 8.0", "Docker"));
            }

            int moduleCount = m.modules.size();
            int entityCount = m.entities.size();
            int estimatedWeeks = Math.max(6, Math.min(18, (moduleCount * 2) + (entityCount)));
            m.effortEstimation = "Estimated delivery time: " + estimatedWeeks + "-" + (estimatedWeeks + 4) + " weeks for a team of " + Math.max(2, moduleCount / 2 + 1) + " full-stack software engineers.";
        }

        private static void enrichDescriptionsInSimpleEnglish(ProjectKnowledgeModel m) {
            for (ReqData r : m.functionalReqs) {
                if (r.description != null && !r.description.contains("Expected result:")) {
                    String act = (r.relatedActor != null && !r.relatedActor.isBlank()) ? r.relatedActor : "User";
                    String mod = (r.relatedModule != null && !r.relatedModule.isBlank()) ? r.relatedModule : "Core";
                    r.description = buildDetailedFrDescription(r.description, act, mod);
                }
            }
            for (ActorData a : m.actors) {
                String actorType = (a.name.toLowerCase().contains("system") || a.name.toLowerCase().contains("gateway")
                        || a.name.toLowerCase().contains("broker") || a.name.toLowerCase().contains("sensor")
                        || a.name.toLowerCase().contains("contract")) ? "External System / Automated Actor" : "Human User Role";
                List<String> relatedFeatures = m.functionalReqs.stream()
                        .filter(r -> r.relatedActor != null && r.relatedActor.equalsIgnoreCase(a.name))
                        .map(r -> r.relatedModule)
                        .distinct()
                        .toList();
                String featureList = relatedFeatures.isEmpty() ? "Core Workspace Features" : String.join(", ", relatedFeatures);
                if (a.description == null || a.description.length() < 120) {
                    a.description = "Actor Type: " + actorType + ". Role Summary: " + (a.description != null ? a.description : a.name + " participates in " + m.projectName + ".")
                            + " Accessible Features: " + featureList + "."
                            + " How this actor interacts with the system: Signs in securely, opens the allowed screens in " + m.projectName + ", submits requests or reviews records, and receives clear feedback or alerts.";
                }
            }

            for (ModuleData mod : m.modules) {
                List<String> users = m.functionalReqs.stream()
                        .filter(r -> r.relatedModule != null && r.relatedModule.equalsIgnoreCase(mod.name))
                        .map(r -> r.relatedActor)
                        .distinct()
                        .toList();
                String interactingUsers = users.isEmpty() ? (m.actors.isEmpty() ? "Authorized Users" : m.actors.get(0).name) : String.join(", ", users);
                if (mod.purpose == null || mod.purpose.length() < 140) {
                    String basePurpose = mod.purpose != null ? mod.purpose : ("Handles " + mod.name.toLowerCase() + " tasks.");
                    mod.purpose = "Introduction & Purpose: The " + mod.name + " module is a core part of " + m.projectName + ". " + basePurpose
                            + " How it works: It receives user actions from the interface, validates the submitted information, applies business rules, and stores updates safely in the database."
                            + " Who uses it: " + interactingUsers + "."
                            + " Expected Outcome: Keeps " + mod.name.toLowerCase() + " operations accurate, organized, and easy to track.";
                }
            }

            for (EntityData ent : m.entities) {
                if (ent.description == null || ent.description.length() < 140) {
                    String baseDesc = ent.description != null ? ent.description : ("Stores " + ent.name + " records.");
                    List<String> pks = ent.attributes.stream().filter(attr -> attr.contains("(PK)")).toList();
                    List<String> fks = ent.attributes.stream().filter(attr -> attr.contains("(FK)")).toList();
                    String pkText = pks.isEmpty() ? "id (Primary Key)" : String.join(", ", pks);
                    String fkText = fks.isEmpty() ? "Standalone core table (or linked via parent records)" : String.join(", ", fks);
                    ent.description = "Purpose & Explanation: " + baseDesc
                            + " Key Identifiers: Primary Key is " + pkText + "; Foreign Keys / Links: " + fkText + "."
                            + " Why this table is needed: Without the " + ent.name + " table, " + m.projectName + " could not reliably save, search, or connect " + ent.name.toLowerCase() + " information across user sessions.";
                }
            }
        }

        public static String buildDetailedDiagramExplanation(String diagramType, String projectName, String domain, List<ActorData> actors, List<ModuleData> modules, List<EntityData> entities) {
            String cleanType = diagramType != null ? diagramType.replace('_', ' ') : "ARCHITECTURE";
            String actorNames = actors.isEmpty() ? "System Users" : String.join(", ", actors.stream().map(a -> a.name).limit(3).toList());
            String moduleNames = modules.isEmpty() ? "Core Modules" : String.join(", ", modules.stream().map(m -> m.name).limit(3).toList());
            String entityNames = entities.isEmpty() ? "Database Tables" : String.join(", ", entities.stream().map(e -> e.name).limit(3).toList());

            return "Diagram Name: " + cleanType + " Diagram for " + projectName + ". "
                    + "Purpose: Shows in a clear visual way how the " + cleanType.toLowerCase() + " structure works for this " + domain + " system. "
                    + "Main Components: Includes key user roles (" + actorNames + "), system modules (" + moduleNames + "), and data records (" + entityNames + "). "
                    + "Relationships & Interactions: Arrows and connections show how requests move from users into the application modules, how data is checked and saved in the database, and how confirmations or alerts flow back. "
                    + "Workflow Represented: Starts when a user initiates an action, passes through validation and core business logic, updates the stored records, and finishes with a clear response.";
        }

        private static String serializeModel(ProjectKnowledgeModel model, ObjectMapper mapper) {
            try {
                ObjectNode root = mapper.createObjectNode();
                root.put("projectDomain", model.domain);

                ArrayNode reqsArray = root.putArray("requirements");
                for (ReqData r : model.functionalReqs) {
                    ObjectNode n = reqsArray.addObject();
                    n.put("type", "FUNCTIONAL");
                    n.put("description", r.description);
                    n.put("priority", r.priority);
                    n.put("relatedModule", r.relatedModule);
                    n.put("relatedActor", r.relatedActor);
                    n.put("source", r.source);
                    n.put("confidenceScore", r.confidenceScore);
                    n.put("category", r.category);
                }
                for (ReqData r : model.nonFunctionalReqs) {
                    ObjectNode n = reqsArray.addObject();
                    n.put("type", "NON_FUNCTIONAL");
                    n.put("description", r.description);
                    n.put("priority", r.priority);
                    n.put("relatedModule", r.relatedModule);
                    n.put("relatedActor", r.relatedActor);
                    n.put("source", r.source);
                    n.put("confidenceScore", r.confidenceScore);
                    n.put("category", r.category);
                }

                ArrayNode actorsArray = root.putArray("actors");
                for (ActorData a : model.actors) {
                    ObjectNode n = actorsArray.addObject();
                    n.put("name", a.name);
                    n.put("description", a.description);
                }

                ArrayNode ucArray = root.putArray("useCases");
                for (UseCaseData uc : model.useCases) {
                    ObjectNode n = ucArray.addObject();
                    n.put("title", uc.title);
                    n.put("description", uc.description);
                    n.put("actorName", uc.actorName);
                }

                ArrayNode modArray = root.putArray("modules");
                for (ModuleData m : model.modules) {
                    ObjectNode n = modArray.addObject();
                    n.put("name", m.name);
                    n.put("purpose", m.purpose);
                    ArrayNode feats = n.putArray("features");
                    for (String f : m.features) feats.add(f);
                }

                ArrayNode entArray = root.putArray("dbEntities");
                for (EntityData e : model.entities) {
                    ObjectNode n = entArray.addObject();
                    n.put("name", e.name);
                    n.put("description", e.description);
                    ArrayNode attrs = n.putArray("attributes");
                    for (String a : e.attributes) attrs.add(a);
                }

                ArrayNode archArray = root.putArray("architectureOptions");
                for (ArchData a : model.archOptions) {
                    ObjectNode n = archArray.addObject();
                    n.put("type", a.type);
                    n.put("description", a.description);
                    n.put("advantages", a.advantages);
                    n.put("limitations", a.limitations);
                    n.put("complexity", a.complexity);
                    n.put("scalability", a.scalability);
                    n.put("deployment", a.deployment);
                }

                ArrayNode diagArray = root.putArray("diagrams");
                for (Map.Entry<String, String> entry : model.diagrams.entrySet()) {
                    ObjectNode n = diagArray.addObject();
                    n.put("diagramType", entry.getKey());
                    n.put("complexityLevel", "DETAILED");
                    n.put("mermaidCode", entry.getValue());
                    n.put("explanation", buildDetailedDiagramExplanation(entry.getKey(), model.projectName, model.domain, model.actors, model.modules, model.entities));
                }

                ObjectNode insightsNode = root.putObject("insights");
                ArrayNode advArr = insightsNode.putArray("advantages");
                for (String a : model.advantages) advArr.add(a);
                ArrayNode limArr = insightsNode.putArray("limitations");
                for (String l : model.limitations) limArr.add(l);
                ArrayNode riskArr = insightsNode.putArray("risks");
                for (String r : model.risks) riskArr.add(r);
                ArrayNode scopeArr = insightsNode.putArray("futureScope");
                for (String s : model.futureScope) scopeArr.add(s);
                ArrayNode techArr = insightsNode.putArray("techStack");
                for (String t : model.techStack) techArr.add(t);
                insightsNode.put("effortEstimation", model.effortEstimation);

                return mapper.writeValueAsString(root);
            } catch (Exception e) {
                throw new RuntimeException("Failed to serialize universal project model: " + e.getMessage(), e);
            }
        }

        public static String capitalizeWords(String str) {
            if (str == null || str.isEmpty()) return str;
            String[] words = str.trim().split("\\s+");
            StringBuilder sb = new StringBuilder();
            for (String w : words) {
                if (!w.isEmpty()) {
                    sb.append(Character.toUpperCase(w.charAt(0)));
                    if (w.length() > 1) sb.append(w.substring(1).toLowerCase());
                    sb.append(" ");
                }
            }
            return sb.toString().trim();
        }

        public static String sanitizeMermaidId(String name) {
            if (name == null || name.isEmpty()) return "Node";
            String clean = name.replaceAll("[^a-zA-Z0-9]", "");
            return clean.isEmpty() ? "Node" : clean;
        }
    }

    // =========================================================================
    // DETERMINISTIC REQUIREMENT QUALITY & SANITIZATION ENGINE
    // =========================================================================

    public static class RequirementQualityEngine {

        public static void validateAndSanitizeModel(UniversalProjectAnalyzer.ProjectKnowledgeModel model, UniversalProjectAnalyzer.ParsedSpecDocument doc, UniversalProjectAnalyzer.DomainProfile profile) {
            // 1. Remove non-actionable requirements (Overview, Objectives, Tech Stack, Entities, Future Scope)
            model.functionalReqs.removeIf(r -> !UniversalProjectAnalyzer.isActionableRequirement(r.description));

            // 2. Deduplicate requirements
            Set<String> seenReqs = new HashSet<>();
            List<UniversalProjectAnalyzer.ReqData> uniqueReqs = new ArrayList<>();
            for (UniversalProjectAnalyzer.ReqData r : model.functionalReqs) {
                String normalized = r.description.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
                if (seenReqs.add(normalized)) {
                    uniqueReqs.add(r);
                }
            }
            model.functionalReqs = uniqueReqs;

            // 3. Re-validate semantic mapping
            for (UniversalProjectAnalyzer.ReqData r : model.functionalReqs) {
                r.relatedModule = UniversalProjectAnalyzer.scoreAndMapModule(r.description, model.modules, profile);
                r.relatedActor = UniversalProjectAnalyzer.extractSubjectActor(r.description, model.actors);
            }

            // 4. Validate actors (remove verbs / use cases)
            model.actors.removeIf(a -> !UniversalProjectAnalyzer.isValidActor(a.name));
            if (model.actors.isEmpty()) {
                if (profile != null && profile.canonicalActors != null && !profile.canonicalActors.isEmpty()) {
                    model.actors.addAll(profile.canonicalActors);
                } else {
                    model.actors.add(new UniversalProjectAnalyzer.ActorData("Primary Operator", "Executes key project workflows and operations."));
                    model.actors.add(new UniversalProjectAnalyzer.ActorData("System Administrator", "Oversees system security and user roles."));
                }
            }
        }

        public static JsonNode sanitizeAndEnrichJsonTree(JsonNode rootNode, String originalText, String projectName, ObjectMapper mapper) {
            if (rootNode == null || !rootNode.isObject()) return rootNode;
            ObjectNode root = (ObjectNode) rootNode;

            UniversalProjectAnalyzer.ParsedSpecDocument doc = UniversalProjectAnalyzer.parseDocumentSections(originalText, projectName);
            UniversalProjectAnalyzer.DomainProfile profile = UniversalProjectAnalyzer.DomainRegistry.resolveDomain(projectName, originalText, doc);

            // Filter out requirements that are headings, pure tech lists, entity lists, or future scope
            if (root.has("requirements") && root.get("requirements").isArray()) {
                ArrayNode reqs = (ArrayNode) root.get("requirements");
                List<JsonNode> validList = new ArrayList<>();
                Set<String> seen = new HashSet<>();

                for (JsonNode n : reqs) {
                    String desc = n.path("description").asText("");
                    String type = n.path("type").asText("FUNCTIONAL");

                    if (type.equalsIgnoreCase("FUNCTIONAL") && !UniversalProjectAnalyzer.isActionableRequirement(desc)) {
                        continue;
                    }

                    String normalized = desc.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
                    if (seen.add(normalized)) {
                        ObjectNode obj = (ObjectNode) n;
                        // Ensure valid module mapping
                        if (obj.has("relatedModule")) {
                            List<UniversalProjectAnalyzer.ModuleData> mods = new ArrayList<>();
                            if (root.has("modules") && root.get("modules").isArray()) {
                                for (JsonNode m : root.get("modules")) {
                                    mods.add(new UniversalProjectAnalyzer.ModuleData(m.path("name").asText(""), "", List.of()));
                                }
                            }
                            if (!mods.isEmpty()) {
                                obj.put("relatedModule", UniversalProjectAnalyzer.scoreAndMapModule(desc, mods, profile));
                            }
                        }

                        // Ensure valid actor
                        if (obj.has("relatedActor")) {
                            String act = obj.path("relatedActor").asText("");
                            if (!UniversalProjectAnalyzer.isValidActor(act)) {
                                List<UniversalProjectAnalyzer.ActorData> actors = new ArrayList<>();
                                if (root.has("actors") && root.get("actors").isArray()) {
                                    for (JsonNode a : root.get("actors")) {
                                        actors.add(new UniversalProjectAnalyzer.ActorData(a.path("name").asText(""), ""));
                                    }
                                }
                                obj.put("relatedActor", UniversalProjectAnalyzer.extractSubjectActor(desc, actors));
                            }
                        }

                        // Enforce three-tier provenance
                        if (!obj.has("source") || obj.path("source").asText().isEmpty()) {
                            if (type.equalsIgnoreCase("NON_FUNCTIONAL")) {
                                if (desc.contains("1,000") || desc.contains("99.9%") || desc.contains("AES-256") || desc.toLowerCase().contains("recommend")) {
                                    obj.put("source", "AI_RECOMMENDED");
                                } else {
                                    obj.put("source", "EXTRACTED");
                                }
                            } else {
                                obj.put("source", "EXTRACTED");
                            }
                        }

                        if (!obj.has("confidenceScore") || obj.path("confidenceScore").asDouble() == 0.0) {
                            String src = obj.path("source").asText("EXTRACTED");
                            obj.put("confidenceScore", src.equals("EXTRACTED") ? 0.98 : (src.equals("AI_INFERRED") ? 0.90 : 0.80));
                        }

                        if (!obj.has("category")) {
                            obj.put("category", "CORE_ACTION");
                        }

                        validList.add(obj);
                    }
                }

                reqs.removeAll();
                for (JsonNode vn : validList) {
                    reqs.add(vn);
                }
            }

            // Sanitize actors: remove verbs and action titles
            if (root.has("actors") && root.get("actors").isArray()) {
                ArrayNode actors = (ArrayNode) root.get("actors");
                List<JsonNode> validActors = new ArrayList<>();
                Set<String> seenActors = new HashSet<>();

                for (JsonNode a : actors) {
                    String name = a.path("name").asText("");
                    String clean = UniversalProjectAnalyzer.sanitizeActorCandidate(name);
                    if (UniversalProjectAnalyzer.isValidActor(clean) && seenActors.add(clean.toLowerCase())) {
                        ObjectNode ao = (ObjectNode) a;
                        ao.put("name", UniversalProjectAnalyzer.capitalizeWords(clean));
                        validActors.add(ao);
                    }
                }

                // If actors became empty, populate canonical actors from profile
                if (validActors.isEmpty() && profile != null && profile.canonicalActors != null) {
                    for (UniversalProjectAnalyzer.ActorData ca : profile.canonicalActors) {
                        if (seenActors.add(ca.name.toLowerCase())) {
                            ObjectNode n = mapper.createObjectNode();
                            n.put("name", ca.name);
                            n.put("description", ca.description);
                            validActors.add(n);
                        }
                    }
                }

                actors.removeAll();
                for (JsonNode va : validActors) {
                    actors.add(va);
                }
            }

            // Route user-provided future enhancements to insights.futureScope
            if (root.has("insights") && root.get("insights").isObject()) {
                ObjectNode ins = (ObjectNode) root.get("insights");
                if (!doc.futureEnhancements.isEmpty()) {
                    ArrayNode fs = ins.putArray("futureScope");
                    for (String fe : doc.futureEnhancements) fs.add(fe);
                }
                if (!doc.suggestedTechnologies.isEmpty()) {
                    ArrayNode ts = ins.putArray("techStack");
                    for (String t : doc.suggestedTechnologies) ts.add(t);
                }
            }

            return root;
        }

        public static String extractOverviewFromText(String text) {
            if (text == null) return null;
            UniversalProjectAnalyzer.ParsedSpecDocument doc = UniversalProjectAnalyzer.parseDocumentSections(text, "");
            if (!doc.overview.isEmpty()) return doc.overview;
            for (String line : doc.unclassifiedLines) {
                if (line.length() >= 30 && !UniversalProjectAnalyzer.isActionableRequirement(line)) {
                    return line;
                }
            }
            return null;
        }
    }
}
