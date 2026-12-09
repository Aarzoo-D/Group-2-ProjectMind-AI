package com.analyzer.controller;

import com.analyzer.entity.Project;
import com.analyzer.repository.ProjectRepository;
import com.analyzer.security.UserDetailsImpl;
import com.analyzer.service.AiToolsService;
import com.analyzer.service.DocumentExportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.NoSuchElementException;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/projects/{projectId}")
public class AiToolsController {

    @Autowired private ProjectRepository projectRepository;
    @Autowired private AiToolsService aiToolsService;
    @Autowired private DocumentExportService documentExportService;

    private Project getOwnedProject(Long projectId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserDetailsImpl userDetails)) {
            throw new AccessDeniedException("Authentication required.");
        }
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new NoSuchElementException("Project not found"));
        if (project.getUser() == null || !project.getUser().getId().equals(userDetails.getId())) {
            throw new AccessDeniedException("You do not have permission to access this project.");
        }
        return project;
    }

    @GetMapping("/tools/{toolId}")
    public ResponseEntity<?> runAiTool(@PathVariable Long projectId, @PathVariable String toolId) {
        Project project = getOwnedProject(projectId);
        return ResponseEntity.ok(aiToolsService.runTool(project, toolId));
    }

    @GetMapping("/export/docx")
    public ResponseEntity<byte[]> exportDocx(
            @PathVariable Long projectId,
            @RequestParam(value = "docType", defaultValue = "SRS") String docType) throws Exception {
        Project project = getOwnedProject(projectId);
        byte[] bytes = documentExportService.generateDocx(project, docType);
        String safeName = (project.getName() != null ? project.getName() : "Project").replaceAll("[^a-zA-Z0-9_-]", "_");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeName + "_" + docType.toUpperCase() + ".docx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .body(bytes);
    }
}

