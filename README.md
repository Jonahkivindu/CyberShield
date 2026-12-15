# CyberShield

CyberShield is a full-stack cybersecurity risk-assessment and knowledge-based expert system built with **Java 21**, **Spring Boot 4.1.2**, **PostgreSQL**, and a **Hybrid AI Security Advisor** (Google Gemini Free Tier with automatic built-in offline fallback).

It combines deterministic **forward-chaining rule evaluation** with contextual **AI-generated summaries and prioritized remediation plans** so users get both explainable rule-engine findings and plain-English guidance.

---

## Key Features

### User Features
- **Security Assessments:** Guided risk assessments across threat categories (`PHISHING`, `URL_THREAT`, `MALWARE`, `PASSWORD_SECURITY`, and custom admin-defined categories).
- **Forward-Chaining Rule Engine (`InferenceEngine`):** Evaluates submitted facts against active `KnowledgeRule` conditions (`AND` within a condition group, `OR` across groups), derives threats and overall risk level (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`), and matches actionable recommendations.
- **Hybrid AI Security Advisor (`HybridAiAdvisorService`):**
  - Uses **Google Gemini Free Tier** (`gemini-2.5-flash` via REST) when `GEMINI_API_KEY` is configured.
  - Automatically falls back to **OfflineHeuristicAiProvider** (zero-cost, zero-API-key local advisor) if no key is provided or if the external API is unavailable/rate-limited.
  - Displays an **Executive Summary**, **Why This Matters** risk explanation, **Prioritized Action Plan**, and **Preventive Security Tips** directly on the security report page, with an on-demand **Refresh AI Insights** action.
- **Assessment History & Reports:** Users can review past assessments and reopen full reports at any time.

### Administration Control Centre
- **Dashboard Statistics:** Overview of total users, submitted assessments, high/critical risk assessments, and configured rules.
- **Knowledge Base Management:** Create and manage threat categories, expert rules (conditions, conclusions, linked recommendations), and recommendation templates.
- **Inference Testing Endpoint:** Test raw fact payloads directly against the rule engine (`POST /api/admin/inference/evaluate`).
- **User & Assessment Monitoring:** Search/filter assessments, activate/deactivate user accounts, and inspect system `AuditLog` entries.

---

## Tech Stack

- **Backend:** Java 21, Spring Boot 4.1.2 (Spring WebMVC, Spring Data JPA, Spring Security, Validation)
- **Database:** PostgreSQL
- **AI Integration:** Google Gemini REST API (`RestClient`) + Pure Java `OfflineHeuristicAiProvider`
- **Frontend:** HTML5, CSS3, Vanilla JavaScript (`src/main/resources/static/`)
- **Build & Testing:** Maven Wrapper (`mvnw` / `mvnw.cmd`), JUnit 5, Mockito, AssertJ

---

## Project Structure

```text
database/
└── seed.sql                 # Knowledge-base seed data (roles, categories, rules, recommendations)
src/
├── main/
│   ├── java/com/cybershield/
│   │   ├── config/          # SecurityConfig, AiProperties
│   │   ├── controller/      # Auth, User, Assessment, Admin, Inference, CRUD controllers
│   │   ├── dto/             # Request/response records including AiAnalysisResponse
│   │   ├── entity/          # JPA entities (Assessment, KnowledgeRule, ThreatCategory, User, etc.)
│   │   ├── repository/      # Spring Data JPA repositories
│   │   ├── security/        # CustomUserDetailsService
│   │   └── service/
│   │       ├── ai/          # GeminiAiProvider, OfflineHeuristicAiProvider, HybridAiAdvisorService
│   │       ├── assessment/  # AssessmentService
│   │       ├── inference/   # InferenceEngine, InferenceResult
│   │       └── knowledge/   # KnowledgeBaseService
│   └── resources/
│       ├── application.properties
│       └── static/          # login, register, dashboard, assessment, result, history, admin UI
└── test/
    ├── java/com/cybershield/
    │   ├── CybershieldApplicationTests.java
    │   └── service/ai/      # GeminiAiProviderTest, HybridAiAdvisorServiceTest
    └── auth-tests.http
```

---

## Getting Started

### Prerequisites
- **Java 21+**
- **PostgreSQL** running locally (default database: `cybershield_db` on port `5432`)
- *(Optional)* A free **Google Gemini API key** from Google AI Studio

### 1. Create the PostgreSQL Database
```sql
CREATE DATABASE cybershield_db;
```

### 2. Configure Database & AI Settings
Update `src/main/resources/application.properties` (or pass environment variables) with your local PostgreSQL credentials:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/cybershield_db
spring.datasource.username=postgres
spring.datasource.password=<your_postgres_password>
```

### 3. Seed the Knowledge Base (First-Time Setup)
Start the app once so Hibernate creates the tables (`ddl-auto=update`), then run `database/seed.sql` to populate roles, threat categories, rules, and recommendations:

```powershell
psql -h localhost -U postgres -d cybershield_db -f database/seed.sql
```

### 4. Run the Application
Without an API key (uses the free built-in **Offline AI Advisor**):
```powershell
.\mvnw.cmd spring-boot:run
```

With **Google Gemini Free Tier** enabled:
```powershell
$env:GEMINI_API_KEY="your-free-gemini-api-key"
.\mvnw.cmd spring-boot:run
```
*(Linux/macOS: `export GEMINI_API_KEY="your-free-gemini-api-key" && ./mvnw spring-boot:run`)*

### 5. Open the UI
Navigate to:
- **Login:** `http://localhost:8080/login.html`
- **Register:** `http://localhost:8080/register.html`
- **User Dashboard:** `http://localhost:8080/dashboard.html`
- **New Assessment:** `http://localhost:8080/assessment.html`
- **Security Report:** `http://localhost:8080/result.html`
- **History:** `http://localhost:8080/history.html`
- **Admin Dashboard:** `http://localhost:8080/admin.html`

---

## Key API Endpoints

| Area | Endpoint | Access |
| --- | --- | --- |
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout` | Public |
| User Dashboard | `GET /api/user/dashboard` | `USER`, `ADMIN` |
| Assessments | `POST /api/user/assessments`, `GET /api/user/assessments`, `GET /api/user/assessments/{id}` | `USER`, `ADMIN` |
| Refresh AI Insights | `POST /api/user/assessments/{id}/ai-analysis` | `USER`, `ADMIN` |
| Admin Dashboard | `GET /api/admin/dashboard` | `ADMIN` |
| Rule Inference Test | `POST /api/admin/inference/evaluate` | `ADMIN` |
| Admin Management | `/api/admin/users`, `/api/admin/categories`, `/api/admin/rules`, `/api/admin/recommendations`, `/api/admin/assessments`, `/api/admin/audit-logs` | `ADMIN` |

---

## Running Tests

Run the AI module unit tests (no live database required):
```powershell
.\mvnw.cmd test -Dtest="HybridAiAdvisorServiceTest,GeminiAiProviderTest"
```

Run the full test suite (requires PostgreSQL `cybershield_db` running):
```powershell
.\mvnw.cmd test
```
