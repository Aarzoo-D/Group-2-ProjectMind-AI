package com.analyzer.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;

public class DomainIndependenceTest {

    // =========================================================================
    // 1. HEALTHCARE DOMAIN
    // =========================================================================
    @Test
    @DisplayName("Domain 1: Healthcare - Hospital Management System")
    public void testHealthcareDomain() {
        String input = """
            Project Name: Hospital Care Platform
            Functional Requirements:
            - Patients can view available doctors and book appointments online.
            - Doctors can examine patient clinical history and author digital prescriptions.
            - Administrators manage hospital departments and staff allocations.
            Non-Functional Requirements:
            - System must comply with medical data privacy regulations.
            """;

        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel("Hospital Care Platform", "Healthcare software", input);
        assertNotNull(model);
        assertTrue(model.domain.toLowerCase().contains("hospital") || model.domain.toLowerCase().contains("health"));

        List<String> actorNames = model.actors.stream().map(a -> a.name.toLowerCase()).toList();
        assertTrue(actorNames.contains("patient"));
        assertTrue(actorNames.contains("doctor"));

        List<String> moduleNames = model.modules.stream().map(m -> m.name.toLowerCase()).toList();
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("appointment")));
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("prescription")));

        List<String> entityNames = model.entities.stream().map(e -> e.name.toLowerCase()).toList();
        assertTrue(entityNames.contains("patient"));
        assertTrue(entityNames.contains("appointment"));
    }

    // =========================================================================
    // 2. EDUCATION DOMAIN
    // =========================================================================
    @Test
    @DisplayName("Domain 2: Education - University LMS & Student Information")
    public void testEducationDomain() {
        String input = """
            Project Name: University Campus & LMS Portal
            Functional Requirements:
            - Students can browse the semester course catalog and enroll in available classes.
            - Instructors can create course assignments, track student attendance, and submit final grades.
            - Academic administrators can review curriculum prerequisite rules and audit graduation requirements.
            Non-Functional Requirements:
            - Platform must comply with FERPA educational privacy guidelines.
            """;

        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel("University Campus & LMS Portal", "Higher education software", input);
        assertNotNull(model);
        assertTrue(model.domain.toLowerCase().contains("education") || model.domain.toLowerCase().contains("learning"), "Domain detected: " + model.domain);

        List<String> actorNames = model.actors.stream().map(a -> a.name.toLowerCase()).toList();
        assertTrue(actorNames.contains("student"), "Actors: " + actorNames);
        assertTrue(actorNames.contains("instructor"), "Actors: " + actorNames);
        assertFalse(actorNames.contains("patient"), "Should not contain hospital actors");

        List<String> moduleNames = model.modules.stream().map(m -> m.name.toLowerCase()).toList();
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("course") || m.contains("curriculum")), "Modules: " + moduleNames);
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("grade") || m.contains("assessment")), "Modules: " + moduleNames);

        List<String> entityNames = model.entities.stream().map(e -> e.name.toLowerCase()).toList();
        assertTrue(entityNames.contains("student"), "Entities: " + entityNames);
        assertTrue(entityNames.contains("course"), "Entities: " + entityNames);

        // Check diagrams do not have hospital strings
        String seq = model.diagrams.get("SEQUENCE");
        assertNotNull(seq);
        assertFalse(seq.contains("Appointment"), "Sequence diagram should not reference doctor appointments: " + seq);
    }

    // =========================================================================
    // 3. E-COMMERCE DOMAIN
    // =========================================================================
    @Test
    @DisplayName("Domain 3: E-Commerce - Multi-Vendor Marketplace")
    public void testEcommerceDomain() {
        String input = """
            Project Name: Global Marketplace Engine
            Functional Requirements:
            - Customers can search products by category, filter by price, and add items to shopping cart.
            - Customers can proceed to checkout, apply discount coupons, and complete credit card payments.
            - Merchants can list new product inventory with photos and track order fulfillment status.
            Non-Functional Requirements:
            - Payment processing must strictly comply with PCI-DSS standards.
            """;

        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel("Global Marketplace Engine", "Online shopping platform", input);
        assertNotNull(model);
        assertTrue(model.domain.toLowerCase().contains("e-commerce") || model.domain.toLowerCase().contains("marketplace"), "Domain: " + model.domain);

        List<String> actorNames = model.actors.stream().map(a -> a.name.toLowerCase()).toList();
        assertTrue(actorNames.contains("customer"), "Actors: " + actorNames);

        List<String> moduleNames = model.modules.stream().map(m -> m.name.toLowerCase()).toList();
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("product") || m.contains("catalog") || m.contains("cart")), "Modules: " + moduleNames);
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("order") || m.contains("checkout")), "Modules: " + moduleNames);

        List<String> entityNames = model.entities.stream().map(e -> e.name.toLowerCase()).toList();
        assertTrue(entityNames.contains("product") || entityNames.contains("order"), "Entities: " + entityNames);

        String er = model.diagrams.get("ER_DIAGRAM");
        assertNotNull(er);
        assertFalse(er.contains("PATIENT"), "ER diagram should not contain PATIENT: " + er);
    }

    // =========================================================================
    // 4. BANKING & FINANCE DOMAIN
    // =========================================================================
    @Test
    @DisplayName("Domain 4: Banking & Finance - Core Banking & Fund Transfer")
    public void testBankingDomain() {
        String input = """
            Project Name: Core Banking Transaction Ledger
            Functional Requirements:
            - Account holders can check real-time account balances and view historical transaction statements.
            - Users can initiate inter-bank wire fund transfers with multi-factor authentication.
            - Compliance analysts can review automated fraud detection alerts and flag suspicious accounts.
            Non-Functional Requirements:
            - Double-entry accounting ledger entries must be cryptographically immutable.
            """;

        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel("Core Banking Transaction Ledger", "Financial banking software", input);
        assertNotNull(model);
        assertTrue(model.domain.toLowerCase().contains("bank") || model.domain.toLowerCase().contains("financial"), "Domain: " + model.domain);

        List<String> moduleNames = model.modules.stream().map(m -> m.name.toLowerCase()).toList();
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("transfer") || m.contains("payment")), "Modules: " + moduleNames);
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("ledger") || m.contains("transaction")), "Modules: " + moduleNames);

        List<String> entityNames = model.entities.stream().map(e -> e.name.toLowerCase()).toList();
        assertTrue(entityNames.contains("bankaccount") || entityNames.contains("transaction") || entityNames.contains("account"), "Entities: " + entityNames);
    }

    // =========================================================================
    // 5. LOGISTICS & TRANSPORTATION DOMAIN
    // =========================================================================
    @Test
    @DisplayName("Domain 5: Logistics - Fleet Telematics & Freight Dispatch")
    public void testLogisticsDomain() {
        String input = """
            Project Name: Freight Logistics Dispatcher
            Functional Requirements:
            - Shippers can create freight cargo bookings and generate digital bills of lading.
            - Dispatchers can assign transport vehicles, optimize multi-stop delivery routes, and track fleet drivers.
            - Drivers can log cargo loading events and capture digital recipient signature proof-of-delivery.
            Non-Functional Requirements:
            - System must ingest GPS telematics every 10 seconds during transport.
            """;

        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel("Freight Logistics Dispatcher", "Supply chain routing software", input);
        assertNotNull(model);
        assertTrue(model.domain.toLowerCase().contains("logistics") || model.domain.toLowerCase().contains("supply chain"), "Domain: " + model.domain);

        List<String> actorNames = model.actors.stream().map(a -> a.name.toLowerCase()).toList();
        assertTrue(actorNames.stream().anyMatch(a -> a.contains("driver") || a.contains("shipper") || a.contains("dispatcher")), "Actors: " + actorNames);

        List<String> moduleNames = model.modules.stream().map(m -> m.name.toLowerCase()).toList();
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("route") || m.contains("fleet") || m.contains("dispatch") || m.contains("shipment")), "Modules: " + moduleNames);
    }

    // =========================================================================
    // 6. HR & PAYROLL DOMAIN
    // =========================================================================
    @Test
    @DisplayName("Domain 6: HR & Payroll - Employee Lifecycle & Direct Deposit")
    public void testHrPayrollDomain() {
        String input = """
            Project Name: Enterprise HR & Payroll Suite
            Functional Requirements:
            - Employees can submit digital timesheets and apply for paid time off.
            - HR managers can approve leave requests and conduct quarterly performance reviews.
            - Payroll specialists can execute monthly payroll calculations, calculate tax deductions, and distribute pay stubs.
            Non-Functional Requirements:
            - Salary compensation records must be isolated with strict role privacy.
            """;

        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel("Enterprise HR & Payroll Suite", "Human resources management", input);
        assertNotNull(model);
        assertTrue(model.domain.toLowerCase().contains("hr") || model.domain.toLowerCase().contains("payroll"), "Domain: " + model.domain);

        List<String> actorNames = model.actors.stream().map(a -> a.name.toLowerCase()).toList();
        assertTrue(actorNames.contains("employee"), "Actors: " + actorNames);

        List<String> moduleNames = model.modules.stream().map(m -> m.name.toLowerCase()).toList();
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("payroll") || m.contains("leave") || m.contains("attendance")), "Modules: " + moduleNames);
    }

    // =========================================================================
    // 7. CYBERSECURITY DOMAIN
    // =========================================================================
    @Test
    @DisplayName("Domain 7: Cybersecurity - Automated SIEM & Threat Hunting")
    public void testCybersecurityDomain() {
        String input = """
            Project Name: Sentinel SIEM & Threat Response
            Functional Requirements:
            - Security analysts can ingest syslog event streams and configure correlation rules.
            - Automated responder can quarantine compromised endpoint hosts and terminate malicious processes.
            - Threat hunters can search forensic indicators of compromise across enterprise asset inventory.
            Non-Functional Requirements:
            - All security event logs must be written to tamper-proof WORM storage.
            """;

        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel("Sentinel SIEM & Threat Response", "Security operations software", input);
        assertNotNull(model);
        assertTrue(model.domain.toLowerCase().contains("cybersecurity") || model.domain.toLowerCase().contains("siem") || model.domain.toLowerCase().contains("threat"), "Domain: " + model.domain);

        List<String> actorNames = model.actors.stream().map(a -> a.name.toLowerCase()).toList();
        assertTrue(actorNames.stream().anyMatch(a -> a.contains("analyst") || a.contains("responder") || a.contains("hunter")), "Actors: " + actorNames);

        List<String> moduleNames = model.modules.stream().map(m -> m.name.toLowerCase()).toList();
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("threat") || m.contains("incident") || m.contains("quarantine") || m.contains("event")), "Modules: " + moduleNames);
    }

    // =========================================================================
    // 8. AGRICULTURE DOMAIN
    // =========================================================================
    @Test
    @DisplayName("Domain 8: Agriculture - Precision Irrigation & Drone Crop Telemetry")
    public void testAgricultureDomain() {
        String input = """
            Project Name: AgroDrone Precision Farming
            Functional Requirements:
            - Drone operators can design polygonal GPS flight waypoints and upload multispectral aerial imagery.
            - Agronomists can inspect soil moisture sensor telemetry and view crop health NDVI heatmaps.
            - System can automatically trigger field irrigation valves when soil moisture drops below threshold.
            Non-Functional Requirements:
            - Drone imagery must be archived in high-durability cloud object storage.
            """;

        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel("AgroDrone Precision Farming", "Smart farming telemetry", input);
        assertNotNull(model);
        assertTrue(model.domain.toLowerCase().contains("agri") || model.domain.toLowerCase().contains("farm"), "Domain: " + model.domain);

        List<String> moduleNames = model.modules.stream().map(m -> m.name.toLowerCase()).toList();
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("irrigation") || m.contains("drone") || m.contains("crop") || m.contains("sensor")), "Modules: " + moduleNames);
    }

    // =========================================================================
    // 9. REAL ESTATE DOMAIN
    // =========================================================================
    @Test
    @DisplayName("Domain 9: Real Estate - Property Leasing & Tenant Management")
    public void testRealEstateDomain() {
        String input = """
            Project Name: UrbanProp Real Estate Platform
            Functional Requirements:
            - Prospective tenants can browse commercial property listings, view virtual tours, and schedule showings.
            - Real estate agents can generate standardized digital lease contracts and collect electronic signatures.
            - Tenants can pay monthly rent into escrow accounts and submit plumbing maintenance workorders.
            Non-Functional Requirements:
            - Electronic signatures on tenancy contracts must comply with legal standards.
            """;

        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel("UrbanProp Real Estate Platform", "Property rental software", input);
        assertNotNull(model);
        assertTrue(model.domain.toLowerCase().contains("real estate") || model.domain.toLowerCase().contains("property"), "Domain: " + model.domain);

        List<String> actorNames = model.actors.stream().map(a -> a.name.toLowerCase()).toList();
        assertTrue(actorNames.stream().anyMatch(a -> a.contains("tenant") || a.contains("agent") || a.contains("landlord") || a.contains("owner")), "Actors: " + actorNames);

        List<String> moduleNames = model.modules.stream().map(m -> m.name.toLowerCase()).toList();
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("listing") || m.contains("lease") || m.contains("rent") || m.contains("workorder")), "Modules: " + moduleNames);
    }

    // =========================================================================
    // 10. CLOUD COMPUTING & SAAS DOMAIN
    // =========================================================================
    @Test
    @DisplayName("Domain 10: Cloud Computing - Multi-Tenant Kubernetes SaaS Platform")
    public void testCloudSaaSDomain() {
        String input = """
            Project Name: CloudOrbit SaaS Container Orchestration
            Functional Requirements:
            - Workspace administrators can provision multi-tenant organizations, allocate user seats, and generate API keys.
            - DevOps engineers can deploy container pods, configure auto-scaling rules, and review Prometheus telemetry.
            - Billing managers can monitor metered compute usage and review monthly subscription tier invoices.
            Non-Functional Requirements:
            - Strict multi-tenant schema isolation must prevent cross-tenant data leakage.
            """;

        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel("CloudOrbit SaaS Container Orchestration", "Cloud SaaS platform", input);
        assertNotNull(model);
        assertTrue(model.domain.toLowerCase().contains("cloud") || model.domain.toLowerCase().contains("saas"), "Domain: " + model.domain);

        List<String> actorNames = model.actors.stream().map(a -> a.name.toLowerCase()).toList();
        assertTrue(actorNames.stream().anyMatch(a -> a.contains("devops") || a.contains("administrator") || a.contains("billing")), "Actors: " + actorNames);

        List<String> moduleNames = model.modules.stream().map(m -> m.name.toLowerCase()).toList();
        assertTrue(moduleNames.stream().anyMatch(m -> m.contains("tenant") || m.contains("billing") || m.contains("telemetry") || m.contains("workspace")), "Modules: " + moduleNames);
    }

    // =========================================================================
    // 11. CUSTOM / PREVIOUSLY UNSEEN DOMAIN (EXTREME NOVELTY TEST)
    // =========================================================================
    @Test
    @DisplayName("Domain 11: Custom/Novel Domain - Quantum Cryogenic Experiment Orchestration")
    public void testCustomNovelDomain() {
        String input = """
            Project Name: Quantum Cryogenic Experiment Orchestration & Qubit Lattice Resonance Analyzer
            Project Overview:
            An experimental physics laboratory control platform to manage dilution refrigerators, synchronize microwave pulse generators, and capture transmon qubit state resonance.

            Functional Requirements:
            - Quantum physicists can configure microwave pulse sequences and trigger cryostat temperature sweeps.
            - Hardware technicians can monitor dilution refrigerator millikelvin sensors and calibrate magnetic flux biases.
            - Resonance analyzers can ingest high-speed microwave readout digitizer packets and fit Lorentzian resonance curves.
            - Laboratory directors can archive experimental qubit coherence time benchmarks and export openQASM pulse schedules.

            Non-Functional Requirements:
            - Pulse sequence timing synchronization must achieve sub-nanosecond jitter accuracy.
            - Cryogenic telemetry must trigger emergency heater shutdowns within 500 milliseconds of vacuum loss.

            Suggested Technologies:
            - Python Qiskit, C++ RTOS, InfluxDB, Spring Boot, MySQL

            Expected Database Entities:
            - QubitDevice, PulseSequence, CryostatReading, ReadoutMeasurement, ExperimentRun
            """;

        var model = AiAnalysisService.UniversalProjectAnalyzer.buildModel(
            "Quantum Cryogenic Experiment Orchestration & Qubit Lattice Resonance Analyzer",
            "Quantum laboratory orchestration",
            input
        );

        assertNotNull(model);
        System.out.println("Novel Domain Title Discovered: " + model.domain);
        // Verify it dynamically derived a domain title rather than defaulting to hospital or failing
        assertFalse(model.domain.toLowerCase().contains("hospital"), "Novel domain must not be classified as hospital: " + model.domain);
        assertTrue(model.domain.toLowerCase().contains("quantum") || model.domain.toLowerCase().contains("cryogenic") || model.domain.toLowerCase().contains("platform"), "Discovered domain: " + model.domain);

        // 1. Verify Actors were extracted dynamically from the requirements/text
        List<String> actorNames = model.actors.stream().map(a -> a.name.toLowerCase()).toList();
        System.out.println("Novel Domain Actors Discovered: " + actorNames);
        assertTrue(actorNames.stream().anyMatch(a -> a.contains("physicist") || a.contains("technician") || a.contains("analyzer") || a.contains("director") || a.contains("operator")),
            "Expected quantum personas in actors: " + actorNames);
        assertFalse(actorNames.contains("patient"), "Must not contain patient");
        assertFalse(actorNames.contains("doctor"), "Must not contain doctor");

        // 2. Verify Modules were synthesized dynamically from quantum concepts
        List<String> moduleNames = model.modules.stream().map(m -> m.name.toLowerCase()).toList();
        System.out.println("Novel Domain Modules Discovered: " + moduleNames);
        assertTrue(moduleNames.size() >= 4, "Must synthesize multiple modules: " + moduleNames);

        // 3. Verify Database entities were extracted (explicitly or dynamically)
        List<String> entityNames = model.entities.stream().map(e -> e.name.toLowerCase()).toList();
        System.out.println("Novel Domain Entities Discovered: " + entityNames);
        assertTrue(entityNames.stream().anyMatch(e -> e.contains("qubit") || e.contains("pulse") || e.contains("experiment") || e.contains("cryostat") || e.contains("measurement")),
            "Expected quantum entities in: " + entityNames);

        // 4. Verify entities have PKs and relational schema attributes
        for (var ent : model.entities) {
            assertTrue(ent.attributes.stream().anyMatch(a -> a.contains("PK")), "Entity " + ent.name + " must contain PK attribute");
        }

        // 5. Verify semantic module mapping in requirements
        List<String> assignedMods = model.functionalReqs.stream().map(r -> r.relatedModule).toList();
        System.out.println("Novel Domain Requirements Module Mapping: " + assignedMods);
        assertFalse(assignedMods.isEmpty(), "Functional requirements must be populated");
        long distinctMods = assignedMods.stream().distinct().count();
        assertTrue(distinctMods >= 2, "Requirements must be distributed semantically across modules, found distinct: " + distinctMods);

        // 6. Verify 3-tier NFRs
        assertTrue(model.nonFunctionalReqs.stream().anyMatch(r -> "EXTRACTED".equalsIgnoreCase(r.source)), "Must have user EXTRACTED NFRs");
        assertTrue(model.nonFunctionalReqs.stream().anyMatch(r -> "AI_RECOMMENDED".equalsIgnoreCase(r.source)), "Must have AI_RECOMMENDED NFRs");

        // 7. Verify Mermaid Diagrams
        assertNotNull(model.diagrams.get("SEQUENCE"));
        assertNotNull(model.diagrams.get("ER_DIAGRAM"));
        assertNotNull(model.diagrams.get("CLASS"));
        assertFalse(model.diagrams.get("SEQUENCE").contains("Appointment Booking"), "Sequence diagram should not reference doctor appointment: " + model.diagrams.get("SEQUENCE"));
        assertFalse(model.diagrams.get("ER_DIAGRAM").contains("PATIENT"), "ER diagram should not contain PATIENT: " + model.diagrams.get("ER_DIAGRAM"));
    }
}
