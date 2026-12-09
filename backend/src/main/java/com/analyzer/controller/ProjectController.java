package com.analyzer.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.analyzer.entity.Actor;
import com.analyzer.entity.ArchitectureOption;
import com.analyzer.entity.DbEntity;
import com.analyzer.entity.Diagram;
import com.analyzer.entity.Insight;
import com.analyzer.entity.Module;
import com.analyzer.entity.Project;
import com.analyzer.entity.Requirement;
import com.analyzer.entity.UseCase;
import com.analyzer.entity.User;
import com.analyzer.repository.*;
import com.analyzer.security.UserDetailsImpl;
import com.analyzer.service.AiAnalysisService;
import com.analyzer.service.DocumentParserService;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    @Autowired private ProjectRepository projectRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private DocumentParserService documentParserService;
    @Autowired private AiAnalysisService aiAnalysisService;

    @Autowired private RequirementRepository reqRepo;
    @Autowired private ActorRepository actorRepo;
    @Autowired private UseCaseRepository ucRepo;
    @Autowired private ModuleRepository modRepo;
    @Autowired private DbEntityRepository dbRepo;
    @Autowired private ArchitectureOptionRepository archRepo;
    @Autowired private DiagramRepository diagRepo;
    @Autowired private InsightRepository insightRepo;

    private UserDetailsImpl currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserDetailsImpl userDetails)) {
            throw new AccessDeniedException("Authentication required.");
        }
        return userDetails;
    }

    private Project getOwnedProject(Long projectId) {
        UserDetailsImpl userDetails = currentUser();
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new NoSuchElementException("Project not found"));
        if (project.getUser() == null || !project.getUser().getId().equals(userDetails.getId())) {
            throw new AccessDeniedException("You do not have permission to access this project.");
        }
        return project;
    }

    @GetMapping
    public ResponseEntity<?> getUserProjects() {
        UserDetailsImpl userDetails = currentUser();
        List<Project> projects = projectRepository.findByUserIdOrderByUpdatedAtDesc(userDetails.getId());
        return ResponseEntity.ok(projects);
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getDashboardStats() {
        UserDetailsImpl userDetails = currentUser();
        List<Project> projects = projectRepository.findByUserIdOrderByUpdatedAtDesc(userDetails.getId());
        long totalProjects = projects.size();
        long completedProjects = projects.stream().filter(p -> "COMPLETED".equalsIgnoreCase(p.getStatus())).count();
        long totalRequirements = 0;
        long totalDiagrams = 0;
        long totalModules = 0;
        for (Project p : projects) {
            totalRequirements += reqRepo.findByProjectId(p.getId()).size();
            totalDiagrams += diagRepo.findByProjectId(p.getId()).size();
            totalModules += modRepo.findByProjectId(p.getId()).size();
        }
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalProjects", totalProjects);
        stats.put("completedProjects", completedProjects);
        stats.put("totalRequirements", totalRequirements);
        stats.put("totalDiagrams", totalDiagrams);
        stats.put("totalModules", totalModules);
        return ResponseEntity.ok(stats);
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadProject(
            @RequestParam("file") MultipartFile file,
            @RequestParam("name") String name,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "domain", required = false) String domain) {

        UserDetailsImpl userDetails = currentUser();
        User user = userRepository.findById(userDetails.getId()).orElseThrow();

        if (name == null || name.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Project title is required."));
        }

        try {
            String extractedText = documentParserService.extractText(file);

            Project project = new Project();
            project.setUser(user);
            project.setName(name.trim());
            project.setDescription(description != null ? description.trim() : null);
            if (domain != null && !domain.trim().isEmpty() && !"AUTO".equalsIgnoreCase(domain.trim())) {
                project.setDomain(domain.trim());
            }
            project.setStatus("PROCESSING");

            Project savedProject = projectRepository.save(project);

            return ResponseEntity.ok(Map.of(
                "message", "Project uploaded successfully",
                "projectId", savedProject.getId(),
                "extractedText", extractedText
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/analyze")
    public ResponseEntity<?> analyzeProject(
            @PathVariable Long id,
            @RequestBody Map<String, String> payload) {

        Project project = getOwnedProject(id);
        String extractedText = payload != null ? payload.get("extractedText") : null;

        try {
            aiAnalysisService.analyzeAndSave(project, extractedText);
            project.setStatus("COMPLETED");
            projectRepository.save(project);

            return ResponseEntity.ok(Map.of("message", "Analysis completed"));
        } catch (Exception e) {
            project.setStatus("FAILED");
            projectRepository.save(project);
            return ResponseEntity.badRequest().body(Map.of("error", "Analysis failed: " + e.getMessage()));
        }
    }

    @GetMapping("/{id}/full")
    public ResponseEntity<?> getFullAnalysis(@PathVariable Long id) {
        Project project = getOwnedProject(id);

        Map<String, Object> analysis = new HashMap<>();
        analysis.put("requirements", reqRepo.findByProjectId(id));
        analysis.put("actors", actorRepo.findByProjectId(id));
        analysis.put("useCases", ucRepo.findByProjectId(id));
        analysis.put("modules", modRepo.findByProjectId(id));
        analysis.put("dbEntities", dbRepo.findByProjectId(id));
        analysis.put("architectureOptions", archRepo.findByProjectId(id));
        analysis.put("diagrams", diagRepo.findByProjectId(id));

        insightRepo.findByProjectId(id).ifPresent(i -> analysis.put("insights", i));

        return ResponseEntity.ok(Map.of("project", project, "analysis", analysis));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateProject(
            @PathVariable Long id,
            @RequestBody Map<String, String> payload) {
        Project project = getOwnedProject(id);
        if (payload.containsKey("name") && payload.get("name") != null && !payload.get("name").trim().isEmpty()) {
            project.setName(payload.get("name").trim());
        }
        if (payload.containsKey("description")) {
            project.setDescription(payload.get("description"));
        }
        if (payload.containsKey("domain") && payload.get("domain") != null) {
            project.setDomain(payload.get("domain").trim());
        }
        if (payload.containsKey("status") && payload.get("status") != null) {
            project.setStatus(payload.get("status").trim());
        }
        return ResponseEntity.ok(projectRepository.save(project));
    }

    @Transactional
    @PostMapping("/{id}/duplicate")
    public ResponseEntity<?> duplicateProject(@PathVariable Long id) {
        Project source = getOwnedProject(id);

        Project copy = new Project();
        copy.setUser(source.getUser());
        copy.setName(source.getName() + " (Copy)");
        copy.setDomain(source.getDomain());
        copy.setDescription(source.getDescription());
        copy.setStatus(source.getStatus());
        Project savedCopy = projectRepository.save(copy);

        for (Requirement r : reqRepo.findByProjectId(id)) {
            Requirement nr = new Requirement();
            nr.setProject(savedCopy);
            nr.setType(r.getType());
            nr.setDescription(r.getDescription());
            nr.setPriority(r.getPriority());
            nr.setRelatedModule(r.getRelatedModule());
            nr.setRelatedActor(r.getRelatedActor());
            nr.setSource(r.getSource());
            nr.setConfidenceScore(r.getConfidenceScore());
            nr.setCategory(r.getCategory());
            nr.setStatus(r.getStatus());
            nr.setAcceptanceCriteria(r.getAcceptanceCriteria());
            nr.setIsUserEdited(r.getIsUserEdited());
            reqRepo.save(nr);
        }

        Map<Long, Actor> actorMap = new HashMap<>();
        for (Actor a : actorRepo.findByProjectId(id)) {
            Actor na = new Actor();
            na.setProject(savedCopy);
            na.setName(a.getName());
            na.setDescription(a.getDescription());
            na.setIsUserEdited(a.getIsUserEdited());
            actorMap.put(a.getId(), actorRepo.save(na));
        }

        for (UseCase uc : ucRepo.findByProjectId(id)) {
            UseCase nuc = new UseCase();
            nuc.setProject(savedCopy);
            nuc.setTitle(uc.getTitle());
            nuc.setDescription(uc.getDescription());
            if (uc.getActor() != null && actorMap.containsKey(uc.getActor().getId())) {
                nuc.setActor(actorMap.get(uc.getActor().getId()));
            }
            ucRepo.save(nuc);
        }

        for (Module m : modRepo.findByProjectId(id)) {
            Module nm = new Module();
            nm.setProject(savedCopy);
            nm.setName(m.getName());
            nm.setPurpose(m.getPurpose());
            nm.setFeatures(m.getFeatures());
            nm.setIsUserEdited(m.getIsUserEdited());
            modRepo.save(nm);
        }

        for (DbEntity e : dbRepo.findByProjectId(id)) {
            DbEntity ne = new DbEntity();
            ne.setProject(savedCopy);
            ne.setName(e.getName());
            ne.setDescription(e.getDescription());
            ne.setAttributesJson(e.getAttributesJson());
            ne.setIsUserEdited(e.getIsUserEdited());
            dbRepo.save(ne);
        }

        for (ArchitectureOption ao : archRepo.findByProjectId(id)) {
            ArchitectureOption nao = new ArchitectureOption();
            nao.setProject(savedCopy);
            nao.setType(ao.getType());
            nao.setDescription(ao.getDescription());
            nao.setAdvantages(ao.getAdvantages());
            nao.setLimitations(ao.getLimitations());
            nao.setComplexity(ao.getComplexity());
            nao.setScalability(ao.getScalability());
            nao.setDeployment(ao.getDeployment());
            nao.setIsUserEdited(ao.getIsUserEdited());
            archRepo.save(nao);
        }

        for (Diagram d : diagRepo.findByProjectId(id)) {
            Diagram nd = new Diagram();
            nd.setProject(savedCopy);
            nd.setDiagramType(d.getDiagramType());
            nd.setComplexityLevel(d.getComplexityLevel());
            nd.setMermaidCode(d.getMermaidCode());
            nd.setExplanation(d.getExplanation());
            diagRepo.save(nd);
        }

        insightRepo.findByProjectId(id).ifPresent(ins -> {
            Insight ni = new Insight();
            ni.setProject(savedCopy);
            ni.setAdvantagesJson(ins.getAdvantagesJson());
            ni.setLimitationsJson(ins.getLimitationsJson());
            ni.setRisksJson(ins.getRisksJson());
            ni.setFutureScopeJson(ins.getFutureScopeJson());
            ni.setTechStackJson(ins.getTechStackJson());
            ni.setEffortEstimationJson(ins.getEffortEstimationJson());
            insightRepo.save(ni);
        });

        return ResponseEntity.ok(savedCopy);
    }

    @Transactional
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProject(@PathVariable Long id) {
        Project project = getOwnedProject(id);

        try { insightRepo.findByProjectId(id).ifPresent(insightRepo::delete); } catch (Exception ignored) {}
        try { diagRepo.deleteAll(diagRepo.findByProjectId(id)); } catch (Exception ignored) {}
        try { archRepo.deleteAll(archRepo.findByProjectId(id)); } catch (Exception ignored) {}
        try { dbRepo.deleteAll(dbRepo.findByProjectId(id)); } catch (Exception ignored) {}
        try { modRepo.deleteAll(modRepo.findByProjectId(id)); } catch (Exception ignored) {}
        try { ucRepo.deleteAll(ucRepo.findByProjectId(id)); } catch (Exception ignored) {}
        try { actorRepo.deleteAll(actorRepo.findByProjectId(id)); } catch (Exception ignored) {}
        try { reqRepo.deleteAll(reqRepo.findByProjectId(id)); } catch (Exception ignored) {}

        projectRepository.delete(project);
        return ResponseEntity.ok(Map.of("message", "Project deleted successfully"));
    }

    // --- Inline Editing Endpoints (Ownership Verified) ---

    @PutMapping("/{projectId}/requirements/{reqId}")
    public ResponseEntity<?> updateRequirement(
            @PathVariable Long projectId,
            @PathVariable Long reqId,
            @RequestBody Requirement updatedReq) {

        getOwnedProject(projectId);
        Requirement req = reqRepo.findById(reqId).orElseThrow();
        if (!req.getProject().getId().equals(projectId)) {
            throw new AccessDeniedException("Requirement does not belong to this project.");
        }

        if (updatedReq.getDescription() != null) req.setDescription(updatedReq.getDescription());
        if (updatedReq.getType() != null) req.setType(updatedReq.getType());
        if (updatedReq.getPriority() != null) req.setPriority(updatedReq.getPriority());
        if (updatedReq.getRelatedModule() != null) req.setRelatedModule(updatedReq.getRelatedModule());
        if (updatedReq.getRelatedActor() != null) req.setRelatedActor(updatedReq.getRelatedActor());
        if (updatedReq.getSource() != null) req.setSource(updatedReq.getSource());
        if (updatedReq.getCategory() != null) req.setCategory(updatedReq.getCategory());
        if (updatedReq.getConfidenceScore() != null) req.setConfidenceScore(updatedReq.getConfidenceScore());
        if (updatedReq.getStatus() != null) req.setStatus(updatedReq.getStatus());
        if (updatedReq.getAcceptanceCriteria() != null) req.setAcceptanceCriteria(updatedReq.getAcceptanceCriteria());
        req.setIsUserEdited(true);

        return ResponseEntity.ok(reqRepo.save(req));
    }

    @DeleteMapping("/{projectId}/requirements/{reqId}")
    public ResponseEntity<?> deleteRequirement(@PathVariable Long projectId, @PathVariable Long reqId) {
        getOwnedProject(projectId);
        Requirement req = reqRepo.findById(reqId).orElseThrow();
        if (!req.getProject().getId().equals(projectId)) {
            throw new AccessDeniedException("Requirement does not belong to this project.");
        }
        reqRepo.deleteById(reqId);
        return ResponseEntity.ok(Map.of("message", "Requirement deleted"));
    }

    @PostMapping("/{projectId}/requirements")
    public ResponseEntity<?> createRequirement(@PathVariable Long projectId, @RequestBody Requirement newReq) {
        Project project = getOwnedProject(projectId);
        newReq.setProject(project);
        newReq.setIsUserEdited(true);
        if (newReq.getStatus() == null || newReq.getStatus().isEmpty()) {
            newReq.setStatus("DRAFT");
        }
        return ResponseEntity.ok(reqRepo.save(newReq));
    }

    @PutMapping("/{projectId}/actors/{actorId}")
    public ResponseEntity<?> updateActor(
            @PathVariable Long projectId,
            @PathVariable Long actorId,
            @RequestBody Actor updatedActor) {

        getOwnedProject(projectId);
        Actor actor = actorRepo.findById(actorId).orElseThrow();
        if (!actor.getProject().getId().equals(projectId)) {
            throw new AccessDeniedException("Actor does not belong to this project.");
        }
        actor.setName(updatedActor.getName());
        actor.setDescription(updatedActor.getDescription());
        actor.setIsUserEdited(true);

        return ResponseEntity.ok(actorRepo.save(actor));
    }

    @DeleteMapping("/{projectId}/actors/{actorId}")
    public ResponseEntity<?> deleteActor(@PathVariable Long projectId, @PathVariable Long actorId) {
        getOwnedProject(projectId);
        Actor actor = actorRepo.findById(actorId).orElseThrow();
        if (!actor.getProject().getId().equals(projectId)) {
            throw new AccessDeniedException("Actor does not belong to this project.");
        }
        actorRepo.deleteById(actorId);
        return ResponseEntity.ok(Map.of("message", "Actor deleted"));
    }

    @PutMapping("/{projectId}/modules/{moduleId}")
    public ResponseEntity<?> updateModule(
            @PathVariable Long projectId,
            @PathVariable Long moduleId,
            @RequestBody Module updatedModule) {

        getOwnedProject(projectId);
        Module module = modRepo.findById(moduleId).orElseThrow();
        if (!module.getProject().getId().equals(projectId)) {
            throw new AccessDeniedException("Module does not belong to this project.");
        }
        module.setName(updatedModule.getName());
        module.setPurpose(updatedModule.getPurpose());
        if (updatedModule.getFeatures() != null) {
            module.setFeatures(updatedModule.getFeatures());
        }
        module.setIsUserEdited(true);

        return ResponseEntity.ok(modRepo.save(module));
    }

    @DeleteMapping("/{projectId}/modules/{moduleId}")
    public ResponseEntity<?> deleteModule(@PathVariable Long projectId, @PathVariable Long moduleId) {
        getOwnedProject(projectId);
        Module module = modRepo.findById(moduleId).orElseThrow();
        if (!module.getProject().getId().equals(projectId)) {
            throw new AccessDeniedException("Module does not belong to this project.");
        }
        modRepo.deleteById(moduleId);
        return ResponseEntity.ok(Map.of("message", "Module deleted"));
    }

    @PutMapping("/{projectId}/db-entities/{entityId}")
    public ResponseEntity<?> updateDbEntity(
            @PathVariable Long projectId,
            @PathVariable Long entityId,
            @RequestBody DbEntity updatedEntity) {

        getOwnedProject(projectId);
        DbEntity ent = dbRepo.findById(entityId).orElseThrow();
        if (!ent.getProject().getId().equals(projectId)) {
            throw new AccessDeniedException("Database entity does not belong to this project.");
        }
        ent.setName(updatedEntity.getName());
        ent.setDescription(updatedEntity.getDescription());
        if (updatedEntity.getAttributesJson() != null) {
            ent.setAttributesJson(updatedEntity.getAttributesJson());
        }
        ent.setIsUserEdited(true);

        return ResponseEntity.ok(dbRepo.save(ent));
    }

    @DeleteMapping("/{projectId}/db-entities/{entityId}")
    public ResponseEntity<?> deleteDbEntity(@PathVariable Long projectId, @PathVariable Long entityId) {
        getOwnedProject(projectId);
        DbEntity ent = dbRepo.findById(entityId).orElseThrow();
        if (!ent.getProject().getId().equals(projectId)) {
            throw new AccessDeniedException("Database entity does not belong to this project.");
        }
        dbRepo.deleteById(entityId);
        return ResponseEntity.ok(Map.of("message", "DB Entity deleted"));
    }

    @PutMapping("/{projectId}/architecture/{archId}")
    public ResponseEntity<?> updateArchitecture(
            @PathVariable Long projectId,
            @PathVariable Long archId,
            @RequestBody ArchitectureOption updatedArch) {

        getOwnedProject(projectId);
        ArchitectureOption arch = archRepo.findById(archId).orElseThrow();
        if (!arch.getProject().getId().equals(projectId)) {
            throw new AccessDeniedException("Architecture option does not belong to this project.");
        }
        arch.setType(updatedArch.getType());
        arch.setDescription(updatedArch.getDescription());
        arch.setAdvantages(updatedArch.getAdvantages());
        arch.setLimitations(updatedArch.getLimitations());
        arch.setComplexity(updatedArch.getComplexity());
        arch.setScalability(updatedArch.getScalability());
        arch.setDeployment(updatedArch.getDeployment());
        arch.setIsUserEdited(true);

        return ResponseEntity.ok(archRepo.save(arch));
    }

    @PostMapping("/{projectId}/diagrams/generate")
    public ResponseEntity<?> generateDiagram(
            @PathVariable Long projectId,
            @RequestBody Map<String, String> payload) {

        Project project = getOwnedProject(projectId);
        String diagramType = payload.getOrDefault("diagramType", "USE_CASE");
        String complexityLevel = payload.getOrDefault("complexityLevel", "SIMPLE");

        Diagram diag = aiAnalysisService.generateSingleDiagram(project, diagramType, complexityLevel);

        return ResponseEntity.ok(diag);
    }

    @PutMapping("/{projectId}/diagrams/{diagramId}")
    public ResponseEntity<?> updateDiagram(
            @PathVariable Long projectId,
            @PathVariable Long diagramId,
            @RequestBody Map<String, String> payload) {

        getOwnedProject(projectId);
        Diagram diag = diagRepo.findById(diagramId).orElseThrow();
        if (!diag.getProject().getId().equals(projectId)) {
            throw new AccessDeniedException("Diagram does not belong to this project.");
        }
        if (payload.containsKey("mermaidCode") && payload.get("mermaidCode") != null) {
            diag.setMermaidCode(payload.get("mermaidCode"));
        }
        if (payload.containsKey("explanation")) {
            diag.setExplanation(payload.get("explanation"));
        }
        if (payload.containsKey("complexityLevel")) {
            diag.setComplexityLevel(payload.get("complexityLevel"));
        }
        return ResponseEntity.ok(diagRepo.save(diag));
    }
}
