# ProjectMind AI — Next-Gen AI Software Architecture & Engineering Blueprint Platform

An award-winning, enterprise-grade AI SaaS platform that ingests raw software specifications (PDF, DOCX, TXT) and transforms them into comprehensive engineering blueprints: categorized functional & non-functional requirements, system actors & use cases, decomposed modules, relational database schemas, 6-pattern architectural trade-off comparisons, 11 dynamic interactive Mermaid UML diagrams, real-time inline editing, and formal PDF specification export.

### 🎨 Visual Design References & Aesthetics
- **Landing Page Direction**: Inspired by *Nexora — Next-Gen SaaS AI Platform Hero Section* by Floeb Studio on Dribbble (atmospheric obsidian background, aurora violet-indigo glows, floating 3D blueprint panels, and interactive constellation nodes).
- **Dashboard Direction**: Inspired by *AI Insights & Performance Tracking Dashboard* by MaMuN AhAmEd on Dribbble (collapsible glass sidebar, contextual AI greeting banner, real-time metric visualizations, and interactive domain-tagged project cards).

---

## 🏛️ System Architecture

```mermaid
graph TD
    Client["React 18 / Vite SPA (Port 5173)"] -->|JWT Bearer REST / CORS| Gateway["Spring Boot 3.2 Security Filter Chain (Port 8080)"]
    Gateway --> AuthCtrl["AuthController (/api/auth)"]
    Gateway --> ProjCtrl["ProjectController (/api/projects)"]
    
    ProjCtrl --> DocParser["DocumentParserService (Apache PDFBox & Apache POI)"]
    ProjCtrl --> AIService["AiAnalysisService (Gemini API + Jackson JSON Sanitizer)"]
    AIService -.->|Fail-Safe Fallback| FallbackEngine["UniversalProjectAnalyzer (Deterministic NLP Engine)"]
    
    AuthCtrl --> UserRepo["UserRepository"]
    ProjCtrl --> JPA["Spring Data JPA / Hibernate"]
    JPA --> MySQL[("MySQL Database: project_analyzer")]
```

---

## 🚀 Key Features

1. **Multi-Format Ingestion**: Automatic parsing of PDF (`.pdf`), Microsoft Word (`.docx`), and plain text (`.txt`) documents using Apache PDFBox 2.0 and Apache POI 5.2.
2. **Domain-Agnostic Multi-Domain Analysis**: Verified across Healthcare/Telemedicine (HIPAA), FinTech/Algorithmic Arbitrage, IoT Drone Fleets, E-Commerce, and Supply Chain.
3. **Resilient AI Pipeline**: High-performance Jackson JSON mapper configured with `JsonReadFeature.ALLOW_UNESCAPED_CONTROL_CHARS`, unescaped control character sanitization, and automatic fail-safe fallback to `UniversalProjectAnalyzer`.
4. **11 Dynamic Diagram Types**:
   - `USE_CASE` (Actors, operations, boundaries)
   - `CLASS` (Classes, attributes, methods, inheritance)
   - `SEQUENCE` (Asynchronous and synchronous request lifecycles)
   - `ACTIVITY` (Business logic decision forks and join nodes)
   - `DFD_LEVEL_0` (Context Data Flow Diagram)
   - `DFD_LEVEL_1` (Decomposed process-level DFD)
   - `ER_DIAGRAM` (Relational entities, attributes, primary keys, cardinalities)
   - `COMPONENT` (Component dependencies and interfaces)
   - `DEPLOYMENT` (Hardware nodes, containers, cloud infrastructure)
   - `SYSTEM_ARCHITECTURE` (Microservices/Monolith topology, gateways, queues)
   - `FLOWCHART` (Detailed functional step-by-step logic)
5. **Diagram Studio & Variant Complexity**:
   - Three distinct complexity variants: `SIMPLE`, `DETAILED`, and `ALTERNATIVE`.
   - Live Mermaid code editor with synchronized rendering.
   - Zoom In / Zoom Out / Reset controls.
   - Fullscreen presentation studio mode.
6. **6-Pattern Architecture Explorer**:
   - Monolithic Architecture
   - Modular Monolith
   - Microservices Architecture
   - Cloud-Native Serverless
   - Event-Driven Architecture
   - Service-Oriented Architecture (SOA)
   - Each pattern evaluated for Complexity, Scalability, Deployment, Advantages, and Limitations.
7. **Production Inline Editing & CRUD**:
   - Requirements: Add custom requirement, edit description/priority/type, delete.
   - Actors: Edit name and responsibility, delete.
   - Modules: Edit purpose and features, delete.
   - Database Entities: Edit attributes and schema, delete.
   - Edited items receive a distinct `[User Edited]` badge.
8. **Executive PDF Blueprint Export**: Client-side PDF rendering using `html2pdf.js` with formal corporate styling.

---

## 🛠️ Tech Stack

- **Backend**: Java 21, Spring Boot 3.2.3, Spring Security 6 (JWT / JJWT 0.11.5), Spring Data JPA, Hibernate, Jackson 2.15 (with relaxed control character parsing).
- **Parsers**: Apache PDFBox 2.0.30, Apache POI 5.2.5 (poi-ooxml).
- **Database**: MySQL 9.4 (Database: `project_analyzer`).
- **Frontend**: React 18, Vite 5.2, React Router v6, Axios, Lucide React, Mermaid 10.9, html2pdf.js.
- **Styling**: Premium Vercel/Linear dark theme with CSS custom properties, glassmorphism, responsive grid, and KaTeX math formatting.

---

## ⚙️ Prerequisites & Environment Setup

### 1. Requirements
- **Java**: JDK 21+ (`C:\Program Files\Java\jdk-21.0.11`)
- **Maven**: 3.8+
- **Node.js**: v18+ & npm v9+
- **MySQL**: 8.0+ or 9.x running on `localhost:3306`

### 2. Configure Database Credentials
Edit `backend/src/main/resources/application.properties` (or supply environment variables):
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/project_analyzer?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=root
```

### 3. Configure Gemini AI API Key (Optional)
If a valid Gemini API key is supplied, live LLM generation is utilized. If absent, expired, or rate-limited, the system seamlessly and automatically activates the internal deterministic `UniversalProjectAnalyzer` engine.
```powershell
$env:GEMINI_API_KEY="your-gemini-api-key"
```

---

## 🏃 Running the Application

### 1. Build and Run Backend
```powershell
cd C:\Users\HP\Downloads\files\project-analyzer\backend
$env:JAVA_HOME="C:\Program Files\Java\jdk-21.0.11"
mvn clean package -DskipTests
java -jar target/project-analyzer-0.0.1-SNAPSHOT.jar
```
*Backend server starts at: `http://localhost:8080`*

### 2. Build and Run Frontend
```powershell
cd C:\Users\HP\Downloads\files\project-analyzer\frontend
npm install
npm run dev
```
*Frontend application starts at: `http://localhost:5173`*

---

## 🧪 Default Test Accounts & Evaluator Credentials

The existing database contains pre-configured test users ready for evaluation:

| Email | Password | Role |
| :--- | :--- | :--- |
| `demo@projectmind.ai` | `Password123!` | ⚡ Instant 1-Click Demo Account |
| `test@example.com` | `TestUser123!` | Test Evaluator |
| `aarzoodadhore230942@acropolis.in` | *(Existing User)* | Original Owner |

*(Alternatively, register a new account on `/signup` with instant activation).*

---

## 📦 Deliverables

- **Standalone Archive**: `ProjectMind-AI-Premium-UI.zip` (located in root directory and parent folder).
- **Frontend Source**: `frontend/src` (React 18 + Vite).
- **Backend Source**: `backend/src` (Spring Boot 3 + Java 21).

---

## 📡 REST API Reference

### Authentication Endpoints (`/api/auth`)
- `POST /api/auth/register`: Create user account (`name`, `email`, `password`).
- `POST /api/auth/login`: Authenticate and receive signed JWT token (`email`, `password`).

### Project Endpoints (`/api/projects`)
- `GET /api/projects`: List all project specifications for current authenticated user.
- `POST /api/projects/upload`: Multipart upload of document (`file`, `name`, `description`).
- `POST /api/projects/{id}/analyze`: Execute AI architecture deconstruction (`extractedText`).
- `GET /api/projects/{id}/full`: Retrieve complete architecture model (requirements, actors, modules, entities, architecture options, diagrams, insights).
- `DELETE /api/projects/{id}`: Delete project specification and all cascaded artifacts.

### Inline Editing & CRUD Endpoints
- `PUT /api/projects/{id}/requirements/{reqId}`: Update requirement text, type, and priority.
- `DELETE /api/projects/{id}/requirements/{reqId}`: Delete requirement.
- `POST /api/projects/{id}/requirements`: Add custom requirement.
- `PUT /api/projects/{id}/actors/{actorId}`: Update actor name and description.
- `DELETE /api/projects/{id}/actors/{actorId}`: Delete actor.
- `PUT /api/projects/{id}/modules/{moduleId}`: Update module name, purpose, and features.
- `DELETE /api/projects/{id}/modules/{moduleId}`: Delete module.
- `PUT /api/projects/{id}/db-entities/{entityId}`: Update database entity and attributes.
- `DELETE /api/projects/{id}/db-entities/{entityId}`: Delete database entity.
- `PUT /api/projects/{id}/architecture/{archId}`: Update architectural pattern details.
- `POST /api/projects/{id}/diagrams/generate`: Generate or regenerate specific diagram type (`diagramType`, `complexityLevel`).

---

## 🛡️ Robustness & Security Highlights

1. **Relaxed Jackson Parser**: Prevents `Illegal unquoted character ((CTRL-CHAR, code 10))` parsing exceptions by sanitizing unescaped newline control characters in LLM responses and enabling `ALLOW_UNESCAPED_CONTROL_CHARS`.
2. **CORS & Preflight**: Full `CorsConfigurationSource` supporting all HTTP verbs (`GET`, `POST`, `PUT`, `DELETE`, `OPTIONS`) and permitting preflight checks.
3. **Password Security**: BCrypt password hashing, case-insensitive email lookups, and clear user-facing feedback for bad credentials vs unregistered emails.
4. **Session Resilience**: Interceptor auto-detects expired JWTs (401) and gracefully prompts for re-authentication without application crashes.
