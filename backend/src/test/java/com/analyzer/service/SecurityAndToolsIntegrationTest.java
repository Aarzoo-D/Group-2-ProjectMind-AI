package com.analyzer.service;

import com.analyzer.entity.Project;
import com.analyzer.entity.User;
import com.analyzer.repository.ProjectRepository;
import com.analyzer.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class SecurityAndToolsIntegrationTest {

    @Autowired private AiAnalysisService aiAnalysisService;
    @Autowired private AiToolsService aiToolsService;
    @Autowired private DocumentExportService documentExportService;
    @Autowired private DocumentParserService documentParserService;
    @Autowired private UserRepository userRepository;
    @Autowired private ProjectRepository projectRepository;

    @Test
    void testDocumentParserRejectsUnsupportedAndEmptyFiles() {
        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> documentParserService.extractText(emptyFile));

        MockMultipartFile exeFile = new MockMultipartFile("file", "bad.exe", "application/octet-stream", "abc".getBytes(StandardCharsets.UTF_8));
        assertThrows(IllegalArgumentException.class, () -> documentParserService.extractText(exeFile));

        MockMultipartFile validTxt = new MockMultipartFile("file", "spec.txt", "text/plain", "Patients can book appointments.".getBytes(StandardCharsets.UTF_8));
        assertDoesNotThrow(() -> {
            String text = documentParserService.extractText(validTxt);
            assertEquals("Patients can book appointments.", text);
        });
    }

    @Test
    void testAll15AiToolsAndDocxExportOnAnalyzedProject() throws Exception {
        User user = new User();
        user.setName("QA Tester");
        user.setEmail("qa_test_" + System.nanoTime() + "@projectmind.ai");
        user.setPassword("$2a$10$dummyhashedpasswordforintegrationtestonly");
        user = userRepository.save(user);

        Project project = new Project();
        project.setUser(user);
        project.setName("Smart Campus Energy Grid");
        project.setDescription("IoT solar microgrid monitoring and automated load balancing.");
        project.setStatus("PROCESSING");
        project = projectRepository.save(project);

        String spec = "1. Functional Requirements:\n" +
                "- Facility managers can monitor real-time solar inverter output.\n" +
                "- Automated battery controller dispatches stored energy during peak tariff hours.\n" +
                "- Operators receive instant anomaly alerts when voltage drops.\n" +
                "2. Non-Functional Requirements:\n" +
                "- Telemetry ingestion must handle 10,000 events/sec.\n" +
                "- All API communication must use TLS 1.3.";

        aiAnalysisService.analyzeAndSave(project, spec);

        List<String> toolIds = List.of(
                "QUALITY_ANALYZER", "DUPLICATE_DETECTOR", "COMPLETENESS_CHECKER",
                "RISK_ANALYZER", "TEST_CASE_GENERATOR", "USER_STORY_GENERATOR",
                "ACCEPTANCE_CRITERIA_GENERATOR", "ESTIMATION_ASSISTANT", "ROADMAP_GENERATOR",
                "TECH_STACK_RECOMMENDER", "DB_SCHEMA_DESIGNER", "API_SPEC_GENERATOR",
                "ARCHITECTURE_RECOMMENDER", "TRACEABILITY_MATRIX", "DOCUMENTATION_ASSISTANT"
        );

        for (String toolId : toolIds) {
            Map<String, Object> res = aiToolsService.runTool(project, toolId);
            assertNotNull(res, "Tool response null for " + toolId);
            assertEquals(toolId, res.get("toolId"));
            assertNotNull(res.get("data"), "Tool data null for " + toolId);
        }

        byte[] docx = documentExportService.generateDocx(project, "SRS");
        assertNotNull(docx);
        assertTrue(docx.length > 1000, "Generated DOCX should be a valid non-empty document");
    }
}

