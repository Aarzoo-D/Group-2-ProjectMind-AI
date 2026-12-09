package com.analyzer.service;

import com.analyzer.entity.*;
import com.analyzer.entity.Module;
import com.analyzer.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.List;

/**
 * Generates real Microsoft Word (.docx) engineering documents (SRS, Proposal, Design Doc, Synopsis, etc.)
 * from persisted MySQL project analysis data using Apache POI.
 */
@Service
public class DocumentExportService {

    @Autowired private RequirementRepository reqRepo;
    @Autowired private ActorRepository actorRepo;
    @Autowired private ModuleRepository modRepo;
    @Autowired private DbEntityRepository dbRepo;
    @Autowired private ArchitectureOptionRepository archRepo;
    @Autowired private InsightRepository insightRepo;

    private final ObjectMapper mapper = new ObjectMapper();

    public byte[] generateDocx(Project project, String docType) throws Exception {
        Long pid = project.getId();
        List<Requirement> reqs = reqRepo.findByProjectId(pid);
        List<Actor> actors = actorRepo.findByProjectId(pid);
        List<Module> modules = modRepo.findByProjectId(pid);
        List<DbEntity> entities = dbRepo.findByProjectId(pid);
        List<ArchitectureOption> archs = archRepo.findByProjectId(pid);
        Insight insight = insightRepo.findByProjectId(pid).orElse(null);

        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            // Title
            XWPFParagraph title = doc.createParagraph();
            title.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun titleRun = title.createRun();
            titleRun.setText(formatDocTitle(docType));
            titleRun.setBold(true);
            titleRun.setFontSize(22);
            titleRun.setColor("1E293B");

            XWPFParagraph sub = doc.createParagraph();
            sub.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun subRun = sub.createRun();
            subRun.setText(project.getName() + " — " + (project.getDomain() != null ? project.getDomain() : "Software System"));
            subRun.setFontSize(13);
            subRun.setColor("4F46E5");

            addHeading(doc, "1. Introduction, Purpose & Project Scope");
            String overview = project.getDescription() != null && !project.getDescription().isBlank()
                    ? project.getDescription()
                    : "This document explains how " + project.getName() + " works in simple, clear language so students, developers, and project stakeholders can easily understand what the software should do.";
            addParagraph(doc, "Project Purpose: " + overview);
            addParagraph(doc, "Project Scope: This specification covers " + reqs.size() + " requirements, " + actors.size() + " user roles, " + modules.size() + " system modules, and " + entities.size() + " database tables designed for the " + (project.getDomain() != null ? project.getDomain() : "Software") + " domain.");

            addHeading(doc, "2. User Classes & System Actors");
            for (Actor a : actors) {
                addBullet(doc, a.getName() + " — " + (a.getDescription() != null ? a.getDescription() : ""));
            }

            addHeading(doc, "3. Functional Requirements");
            int idx = 1;
            for (Requirement r : reqs) {
                if ("FUNCTIONAL".equalsIgnoreCase(r.getType())) {
                    addBullet(doc, "[FR-" + idx++ + " | Priority: " + r.getPriority() + " | Status: " + r.getStatus() + " | Module: " + (r.getRelatedModule() != null ? r.getRelatedModule() : "Core") + "] " + r.getDescription());
                }
            }

            addHeading(doc, "4. Non-Functional Requirements (System Quality Rules)");
            int nIdx = 1;
            for (Requirement r : reqs) {
                if ("NON_FUNCTIONAL".equalsIgnoreCase(r.getType())) {
                    addBullet(doc, "[NFR-" + nIdx++ + " | " + r.getCategory() + " | Source: " + r.getSource() + "] " + r.getDescription());
                }
            }

            addHeading(doc, "5. System Modules & Features");
            for (Module m : modules) {
                addBullet(doc, m.getName() + " — " + (m.getPurpose() != null ? m.getPurpose() : ""));
            }

            addHeading(doc, "6. Database Design & Entities");
            for (DbEntity e : entities) {
                addBullet(doc, e.getName() + " — " + (e.getDescription() != null ? e.getDescription() : "") + " | Fields: " + formatArray(e.getAttributesJson()));
            }

            addHeading(doc, "7. Software Architecture Options");
            for (ArchitectureOption ao : archs) {
                addBullet(doc, ao.getType() + " (Complexity: " + ao.getComplexity() + ", Scalability: " + ao.getScalability() + ") — " + ao.getDescription() + " Benefits: " + ao.getAdvantages() + " Limitations: " + ao.getLimitations());
            }

            if (insight != null) {
                addHeading(doc, "8. Risks, Limitations, Technology Stack & Effort Estimation");
                addParagraph(doc, "Recommended Technologies: " + formatArray(insight.getTechStackJson()));
                addParagraph(doc, "Risks to Watch: " + formatArray(insight.getRisksJson()));
                addParagraph(doc, "Assumptions & Clarifications: " + formatArray(insight.getLimitationsJson()));
                addParagraph(doc, "Estimated Delivery Effort: " + (insight.getEffortEstimationJson() != null ? insight.getEffortEstimationJson() : "N/A"));
            }

            doc.write(out);
            return out.toByteArray();
        }
    }

    private String formatDocTitle(String docType) {
        if (docType == null) return "Software Requirement Specification (SRS)";
        return switch (docType.toUpperCase()) {
            case "PROPOSAL" -> "Project Proposal Document";
            case "DESIGN" -> "Software Design Document (SDD)";
            case "SYNOPSIS" -> "Project Synopsis";
            case "TECHNICAL" -> "Technical Documentation";
            case "REPORT" -> "Comprehensive Project Report";
            case "TEST" -> "Test Documentation & QA Plan";
            case "USER_MANUAL" -> "User Manual & Operations Guide";
            case "API" -> "REST API Documentation";
            default -> "Software Requirement Specification (SRS)";
        };
    }

    private void addHeading(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingBefore(240);
        XWPFRun r = p.createRun();
        r.setText(text);
        r.setBold(true);
        r.setFontSize(14);
        r.setColor("1E293B");
    }

    private void addParagraph(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        XWPFRun r = p.createRun();
        r.setText(text);
        r.setFontSize(11);
    }

    private void addBullet(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setIndentationLeft(360);
        XWPFRun r = p.createRun();
        r.setText("• " + text);
        r.setFontSize(10);
    }

    private String formatArray(String json) {
        if (json == null || json.isBlank()) return "N/A";
        try {
            JsonNode node = mapper.readTree(json);
            if (node.isArray()) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < node.size(); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(node.get(i).asText());
                }
                return sb.toString();
            }
        } catch (Exception ignored) {}
        return json;
    }
}

