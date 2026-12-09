package com.analyzer.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;

public class AiAnalysisServiceTest {

    private final ObjectMapper mapper = new ObjectMapper();

    private final String hospitalTestInput = """
            Project Name: Online Hospital Management System
            Project Overview:
            A web-based platform to automate hospital workflows, reduce patient wait times, and provide secure access to medical records.

            Main Objectives:
            - Streamline hospital appointment scheduling.
            - Maintain accurate medical records and prescriptions.
            - Provide role-based access for staff and patients.

            Functional Requirements:
            - Patients can register, log in, view available doctors, and book appointments.
            - Doctors can view their appointment schedule, examine patient history, and create digital prescriptions.
            - Administrators can manage hospital departments, staff profiles, and oversee hospital bed allocations.
            - Patients can view and download their prescribed medications and lab results.
            - System sends SMS and email notifications to patients for upcoming appointment reminders.

            Non-Functional Requirements:
            - System must comply with medical data privacy regulations.
            - The web portal must be accessible 24/7 with minimal downtime.

            Suggested Technologies:
            - React, Spring Boot, MySQL, Docker

            Expected Database Entities:
            - Patient, Doctor, Appointment, Prescription, Department, MedicalRecord, Notification

            Future Enhancements:
            - Telemedicine video calls and AI-based symptom checker.
            """;

    @Test
    public void testHospitalManagementSystemAnalysis() {
        AiAnalysisService.UniversalProjectAnalyzer.ProjectKnowledgeModel model =
                AiAnalysisService.UniversalProjectAnalyzer.buildModel(
                        "Online Hospital Management System",
                        "A web-based platform to automate hospital workflows.",
                        hospitalTestInput
                );

        assertNotNull(model);

        // 1. Verify Project Overview is NOT in functional requirements
        for (var req : model.functionalReqs) {
            String desc = req.description.toLowerCase();
            assertFalse(desc.contains("project overview"), "Project overview heading should not be in FR: " + req.description);
            assertFalse(desc.contains("a web-based platform to automate hospital workflows"), "Overview body should not be in FR: " + req.description);
        }

        // 2. Verify Main Objectives are NOT in functional requirements
        for (var req : model.functionalReqs) {
            String desc = req.description.toLowerCase();
            assertFalse(desc.contains("main objectives"), "Main objectives heading should not be in FR: " + req.description);
            assertFalse(desc.contains("streamline hospital appointment scheduling"), "Objective should not be in FR: " + req.description);
        }

        // 3. Verify Technologies are NOT in functional requirements, but kept in techStack
        for (var req : model.functionalReqs) {
            String desc = req.description.toLowerCase();
            assertFalse(desc.contains("suggested technologies"), "Suggested technologies heading should not be in FR: " + req.description);
            assertFalse(desc.equals("react, spring boot, mysql, docker"), "Tech listing should not be in FR: " + req.description);
        }
        assertTrue(model.techStack.stream().anyMatch(t -> t.toLowerCase().contains("react") || t.toLowerCase().contains("spring boot") || t.toLowerCase().contains("mysql")), "Tech stack must be captured in techStack: " + model.techStack);

        // 4. Verify Future Enhancements are kept separate in futureScope
        for (var req : model.functionalReqs) {
            String desc = req.description.toLowerCase();
            assertFalse(desc.contains("future enhancements"), "Future enhancements heading should not be in FR: " + req.description);
            assertFalse(desc.contains("telemedicine video calls"), "Future scope item should not be in FR: " + req.description);
        }
        assertTrue(model.futureScope.stream().anyMatch(f -> f.toLowerCase().contains("telemedicine") || f.toLowerCase().contains("symptom")), "Future enhancements must be stored in futureScope: " + model.futureScope);

        // 5. Verify Patient, Doctor, Administrator are identified as actors
        List<String> actorNames = model.actors.stream().map(a -> a.name.toLowerCase()).toList();
        assertTrue(actorNames.contains("patient"), "Patient must be an actor. Discovered: " + actorNames);
        assertTrue(actorNames.contains("doctor"), "Doctor must be an actor. Discovered: " + actorNames);
        assertTrue(actorNames.contains("administrator"), "Administrator must be an actor. Discovered: " + actorNames);

        // Verify invalid action words are NOT actors
        for (String a : actorNames) {
            assertFalse(a.contains("registration"), "Registration must NOT be an actor: " + a);
            assertFalse(a.contains("login"), "Login must NOT be an actor: " + a);
            assertFalse(a.contains("can log in"), "Can log in must NOT be an actor: " + a);
        }

        // 6. Verify Appointment booking is mapped to Appointment Management
        var appointmentReq = model.functionalReqs.stream()
                .filter(r -> r.description.toLowerCase().contains("book appointment"))
                .findFirst();
        assertTrue(appointmentReq.isPresent(), "Appointment booking requirement must be present");
        assertEquals("Appointment Management", appointmentReq.get().relatedModule, "Appointment booking must map to Appointment Management");

        // 7. Verify Prescriptions are mapped to Prescription Management
        var prescriptionReq = model.functionalReqs.stream()
                .filter(r -> r.description.toLowerCase().contains("digital prescription") || r.description.toLowerCase().contains("prescribed medication"))
                .findFirst();
        assertTrue(prescriptionReq.isPresent(), "Prescription requirement must be present");
        assertEquals("Prescription Management", prescriptionReq.get().relatedModule, "Prescriptions must map to Prescription Management");

        // 8. Verify AI-generated NFR recommendations are not shown as extracted facts
        var userNfrs = model.nonFunctionalReqs.stream()
                .filter(r -> "EXTRACTED".equalsIgnoreCase(r.source))
                .toList();
        assertFalse(userNfrs.isEmpty(), "User-provided NFRs must be present");
        for (var unfr : userNfrs) {
            assertFalse(unfr.description.contains("1,000 requests/sec"), "Assumed metrics must not be labeled as user EXTRACTED: " + unfr.description);
            assertFalse(unfr.description.contains("AI Architectural Recommendation"), "Recommendations must not be labeled EXTRACTED");
        }

        var aiRecommendedNfrs = model.nonFunctionalReqs.stream()
                .filter(r -> "AI_RECOMMENDED".equalsIgnoreCase(r.source))
                .toList();
        assertFalse(aiRecommendedNfrs.isEmpty(), "AI recommended NFRs must exist in AI_RECOMMENDED source");

        // 9. Verify Database entities are relevant to the domain
        List<String> entityNames = model.entities.stream().map(e -> e.name.toLowerCase()).toList();
        assertTrue(entityNames.contains("patient"), "Patient entity must exist: " + entityNames);
        assertTrue(entityNames.contains("doctor"), "Doctor entity must exist: " + entityNames);
        assertTrue(entityNames.contains("appointment"), "Appointment entity must exist: " + entityNames);
        assertTrue(entityNames.contains("prescription"), "Prescription entity must exist: " + entityNames);
        assertTrue(entityNames.contains("department"), "Department entity must exist: " + entityNames);

        // 10. Verify no repeating module pattern exists
        List<String> assignedModules = model.functionalReqs.stream().map(r -> r.relatedModule).toList();
        System.out.println("Assigned modules in order: " + assignedModules);
        boolean allSame = assignedModules.stream().distinct().count() <= 1;
        assertFalse(allSame, "Modules must not all be identical");

        // Check that modules correspond directly to requirement semantics
        long distinctModules = assignedModules.stream().distinct().count();
        assertTrue(distinctModules >= 3, "Requirements must be mapped semantically across multiple distinct domain modules. Found distinct: " + distinctModules);
    }
}
