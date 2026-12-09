# Project Analyzer API Documentation

Base URL: `http://localhost:8080/api`

## Authentication API

### 1. Register User
- **Endpoint:** `POST /auth/register`
- **Description:** Registers a new user account.
- **Request Body (JSON):**
  ```json
  {
    "name": "John Doe",
    "email": "john@example.com",
    "password": "securepassword"
  }
  ```
- **Success Response:** `200 OK` (MessageResponse)

### 2. Login User
- **Endpoint:** `POST /auth/login`
- **Description:** Authenticates a user and returns a JWT token.
- **Request Body (JSON):**
  ```json
  {
    "email": "john@example.com",
    "password": "securepassword"
  }
  ```
- **Success Response:** `200 OK` (JwtResponse)
  ```json
  {
    "token": "eyJhbGciOi...",
    "type": "Bearer",
    "id": 1,
    "name": "John Doe",
    "email": "john@example.com"
  }
  ```

---

## Project API
*(Requires Authorization Header: `Bearer <token>`)*

### 3. Get User Projects
- **Endpoint:** `GET /projects`
- **Description:** Retrieves all projects associated with the authenticated user.
- **Success Response:** `200 OK` (Array of Project objects)

### 4. Upload Requirement Document
- **Endpoint:** `POST /projects/upload`
- **Description:** Uploads a PDF/DOCX/TXT file or plain text, parses it, and creates a draft project.
- **Content-Type:** `multipart/form-data`
- **Form Data:**
  - `file`: (File) The requirement document (or a txt blob).
  - `name`: (String) Project name.
  - `description`: (String) Optional description.
- **Success Response:** `200 OK`
  ```json
  {
    "message": "Project uploaded successfully",
    "projectId": 1,
    "extractedText": "Raw text extracted from the document..."
  }
  ```

### 5. Trigger AI Analysis
- **Endpoint:** `POST /projects/{id}/analyze`
- **Description:** Triggers the Gemini API to analyze the extracted text.
- **Request Body (JSON):**
  ```json
  {
    "extractedText": "Raw text passed from the upload response..."
  }
  ```
- **Success Response:** `200 OK`
  ```json
  {
    "message": "Analysis completed"
  }
  ```

### 6. Get Full Project Analysis Results
- **Endpoint:** `GET /projects/{id}/full`
- **Description:** Fetches the project metadata alongside all normalized AI analysis data (Requirements, Actors, Modules, Diagrams, etc.).
- **Success Response:** `200 OK`
  ```json
  {
    "project": { ... },
    "analysis": {
      "requirements": [ ... ],
      "actors": [ ... ],
      "useCases": [ ... ],
      "modules": [ ... ],
      "dbEntities": [ ... ],
      "architectureOptions": [ ... ],
      "diagrams": [ ... ],
      "insights": { ... }
    }
  }
  ```
