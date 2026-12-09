package com.analyzer.service;

import com.analyzer.entity.*;
import com.analyzer.entity.Module;
import com.analyzer.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class UniversalRegressionTest {

    @Autowired private AiAnalysisService aiAnalysisService;
    @Autowired private AiToolsService aiToolsService;
    @Autowired private DocumentExportService documentExportService;
    @Autowired private UserRepository userRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private RequirementRepository reqRepo;
    @Autowired private ActorRepository actorRepo;
    @Autowired private UseCaseRepository ucRepo;
    @Autowired private ModuleRepository modRepo;
    @Autowired private DbEntityRepository dbRepo;
    @Autowired private ArchitectureOptionRepository archRepo;
    @Autowired private DiagramRepository diagRepo;

    record DomainCase(String name, String description, String spec) {}

    @Test
    void testNineSubstantiallyDifferentDomainsEndToEnd() throws Exception {
        User user = new User();
        user.setName("Universal Regression QA");
        user.setEmail("universal_qa_" + System.nanoTime() + "@projectmind.ai");
        user.setPassword("$2a$10$dummyhashedpasswordforregressiontest");
        user = userRepository.save(user);

        List<DomainCase> cases = List.of(
            new DomainCase(
                "SmartCare Nexus",
                "Hospital management and telemedicine platform",
                """
                Functional Requirements:
                - Patients can book doctor appointments and join encrypted video consultations.
                - Doctors can review EHR clinical history and issue digital prescriptions.
                - Pharmacists can verify prescriptions and dispatch medications.
                Non-Functional Requirements:
                - All medical records must comply with HIPAA privacy rules.
                """
            ),
            new DomainCase(
                "FinVault Core Ledger",
                "Digital banking and inter-bank wire transfer platform",
                """
                Functional Requirements:
                - Account holders can check real-time balances and transfer funds via wire.
                - Compliance officers can inspect fraud detection alerts and freeze accounts.
                Non-Functional Requirements:
                - Double-entry ledger transactions must be ACID compliant and immutable.
                """
            ),
            new DomainCase(
                "EduSphere Academy",
                "University e-learning and course management platform",
                """
                Functional Requirements:
                - Students can enroll in courses, submit assignments, and view grades.
                - Instructors can publish lecture modules, grade exams, and track attendance.
                Non-Functional Requirements:
                - Platform must support 5,000 concurrent exam submissions.
                """
            ),
            new DomainCase(
                "ShopPulse Marketplace",
                "Multi-vendor e-commerce retail and checkout platform",
                """
                Functional Requirements:
                - Customers can browse the product catalog, add items to cart, and complete checkout.
                - Merchants can manage SKU inventory, pricing, and order fulfillment.
                Non-Functional Requirements:
                - Payment checkout must comply with PCI-DSS security standards.
                """
            ),
            new DomainCase(
                "SwiftHaul Freight",
                "Logistics, fleet telematics, and supply chain dispatch",
                """
                Functional Requirements:
                - Shippers can create cargo bookings and print digital waybills.
                - Dispatchers can assign fleet vehicles and optimize multi-stop delivery routes.
                - Drivers can upload recipient proof-of-delivery signatures.
                Non-Functional Requirements:
                - GPS telematics ingestion must process updates every 10 seconds.
                """
            ),
            new DomainCase(
                "WanderLux Concierge",
                "Travel booking, hotel reservation, and itinerary management",
                """
                Functional Requirements:
                - Travelers can search flights, reserve hotel rooms, and build multi-day itineraries.
                - Concierge agents can modify airline bookings and issue digital boarding passes.
                Non-Functional Requirements:
                - Room inventory locks must prevent double-booking under concurrent traffic.
                """
            ),
            new DomainCase(
                "ForgeFlow MES",
                "Manufacturing execution system and industrial automation",
                """
                Functional Requirements:
                - Plant operators can monitor CNC assembly line telemetry and log quality defects.
                - Maintenance engineers can schedule predictive equipment servicing on robotic arms.
                Non-Functional Requirements:
                - Sensor anomaly alerts must trigger within 200 milliseconds.
                """
            ),
            new DomainCase(
                "CivicPulse E-Gov",
                "Municipal government citizen services and permit portal",
                """
                Functional Requirements:
                - Citizens can apply for municipal building permits and track grievance tickets.
                - Civic officers can review license applications and issue digitally signed approvals.
                Non-Functional Requirements:
                - Public records audit trails must be retained for 7 years.
                """
            ),
            new DomainCase(
                "AstroBio Mars Hydroponics",
                "Custom unseen domain: Martian habitat hydroponic nutrient and oxygen loop controller",
                """
                Functional Requirements:
                - Botanists can adjust nutrient solution pH levels and LED photoperiod schedules.
                - Habitat engineers can monitor closed-loop oxygen scrubbers and water reclamation pumps.
                Non-Functional Requirements:
                - Life-support telemetry must operate offline during Earth-Mars communication blackouts.
                """
            )
        );

        for (DomainCase dc : cases) {
            Project p = new Project();
            p.setUser(user);
            p.setName(dc.name());
            p.setDescription(dc.description());
            p.setStatus("PROCESSING");
            p = projectRepository.save(p);

            aiAnalysisService.analyzeAndSave(p, dc.spec());

            List<Requirement> reqs = reqRepo.findByProjectId(p.getId());
            List<Actor> actors = actorRepo.findByProjectId(p.getId());
            List<UseCase> useCases = ucRepo.findByProjectId(p.getId());
            List<Module> modules = modRepo.findByProjectId(p.getId());
            List<DbEntity> entities = dbRepo.findByProjectId(p.getId());
            List<ArchitectureOption> archs = archRepo.findByProjectId(p.getId());
            List<Diagram> diagrams = diagRepo.findByProjectId(p.getId());

            assertFalse(reqs.isEmpty(), dc.name() + ": requirements empty");
            assertTrue(reqs.stream().anyMatch(r -> "FUNCTIONAL".equals(r.getType())), dc.name() + ": missing FR");
            assertTrue(reqs.stream().anyMatch(r -> "NON_FUNCTIONAL".equals(r.getType())), dc.name() + ": missing NFR");
            assertFalse(actors.isEmpty(), dc.name() + ": actors empty");
            assertFalse(useCases.isEmpty(), dc.name() + ": useCases empty");
            assertFalse(modules.isEmpty(), dc.name() + ": modules empty");
            assertFalse(entities.isEmpty(), dc.name() + ": entities empty");
            assertFalse(archs.isEmpty(), dc.name() + ": architecture options empty");
            assertEquals(12, diagrams.size(), dc.name() + ": expected 12 UML/architecture diagrams");

            Map<String, Object> testCasesRes = aiToolsService.runTool(p, "TEST_CASE_GENERATOR");
            List<?> testCases = (List<?>) testCasesRes.get("data");
            assertFalse(testCases.isEmpty(), dc.name() + ": test cases empty");

            Map<String, Object> traceRes = aiToolsService.runTool(p, "TRACEABILITY_MATRIX");
            List<?> traceRows = (List<?>) traceRes.get("data");
            assertEquals(reqs.size(), traceRows.size(), dc.name() + ": traceability matrix row mismatch");

            byte[] srsDocx = documentExportService.generateDocx(p, "SRS");
            assertTrue(srsDocx.length > 1000, dc.name() + ": SRS DOCX too small");

            System.out.printf(
                "REGRESSION PASS | %-26s | Domain: %-45s | Actors: %2d | FR/NFR: %2d | UC: %2d | Mod: %2d | Ent: %2d | Arch: %d | Diag: %2d | Tests: %2d | Trace: %2d | SRS: %d bytes%n",
                dc.name(), p.getDomain(), actors.size(), reqs.size(), useCases.size(),
                modules.size(), entities.size(), archs.size(), diagrams.size(),
                testCases.size(), traceRows.size(), srsDocx.length
            );
        }
    }

    @Test
    void testUnfamiliarSparseInputTriggersClarificationsAndAssumptions() {
        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel(
            "Apiary Hive Tracker",
            "Track beehives",
            "Track beehives and honey harvest."
        );
        assertNotNull(model);
        assertFalse(model.clarifications.isEmpty(), "Sparse unfamiliar input must produce clarification questions");
        assertFalse(model.assumptions.isEmpty(), "Sparse input without actors must record assumptions");
        System.out.println("Sparse/Unfamiliar Clarifications: " + model.clarifications);
        System.out.println("Sparse/Unfamiliar Assumptions: " + model.assumptions);
    }
}

