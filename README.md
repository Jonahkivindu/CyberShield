# 🛡️ CyberShield — Knowledge-Based System & Hybrid AI Cybersecurity Platform

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot 4.1.2](https://img.shields.io/badge/Spring%20Boot-4.1.2-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1?style=flat-square&logo=postgresql&logoColor=white)
![Google Gemini AI](https://img.shields.io/badge/Gemini%20AI-Free%20Tier%20%2B%20Offline%20Fallback-4285F4?style=flat-square&logo=googlegemini&logoColor=white)
![Spring Security](https://img.shields.io/badge/Security-Session%20RBAC-1D3557?style=flat-square&logo=springsecurity&logoColor=white)
[![CyberShield CI](https://github.com/Jonahkivindu/CyberShield/actions/workflows/ci.yml/badge.svg)](https://github.com/Jonahkivindu/CyberShield/actions/workflows/ci.yml)
![License: MIT](https://img.shields.io/badge/License-MIT-0EA5E9?style=flat-square)

A full-stack **Knowledge-Based System (KBS)** and cybersecurity risk-assessment expert system built with **Java 21**, **Spring Boot 4.1.2**, and **PostgreSQL**. Originally designed as a deterministic **rule-based knowledge system**, CyberShield pairs its **forward-chaining inference engine** with a **Hybrid AI Security Advisor** (Google Gemini Free Tier + built-in offline heuristic fallback) to detect cyber threats, trace rule evidence, explain risk context, and deliver prioritized remediation plans.

---

## 🚀 Features

- **Guided Threat Assessments** — Interactive risk evaluations across `PHISHING`, `URL_THREAT`, `MALWARE`, `PASSWORD_SECURITY`, and custom admin-configured categories
- **Forward-Chaining Rule Engine (`InferenceEngine`)** — Multi-pass evaluation of submitted facts against active `KnowledgeRule` condition groups (`AND` within a group, `OR` across groups) with 10 supported operators and evidence-backed explanations
- **Hybrid AI Security Advisor (`HybridAiAdvisorService`)** — Works alongside the rulebase using **Google Gemini Free Tier** (`gemini-2.5-flash`) when `GEMINI_API_KEY` is configured, with automatic, zero-cost fallback to `OfflineHeuristicAiProvider` if unconfigured, offline, or rate-limited
- **AI-Enriched Security Reports** — Displays Executive Summary, Why This Matters, Prioritized Action Plan, Preventive Security Tips, provider badge (`Gemini AI` vs. `Offline AI Advisor`), and on-demand **Refresh AI Insights**
- **Assessment History & Persistence** — Saves answers, matched rules, findings, recommendations, and AI insights in PostgreSQL (`assessments`, `assessment_answers`, `matched_rules`, `assessment_findings`)
- **Role-Based Access Control (RBAC) & Email OTP (2FA)** — Session-based Spring Security (`HttpSessionSecurityContextRepository`) with `BCryptPasswordEncoder`, plus two-factor 6-digit email OTP verification (5-minute expiry, 5 max attempts, BCrypt-hashed storage) on registration and every sign-in with SMTP support and automatic local console fallback
- **Admin Control Centre** — Manage users, threat categories, knowledge base rules, recommendations, monitor all assessments, inspect `AuditLog` trails, and test raw facts against the inference engine

---

## 🧠 System Architecture & Evaluation Flow

```mermaid
flowchart LR
    UI["Web UI (HTML / CSS / Vanilla JS)"] --> SEC["Spring Security (Session + RBAC)"]
    SEC --> CTRL["REST Controllers (/api/auth, /api/user, /api/admin)"]
    CTRL --> AS["AssessmentService"]
    AS --> IE["InferenceEngine (Forward Chaining)"]
    AS --> AI["HybridAiAdvisorService"]
    IE --> KB["KnowledgeBaseService"]
    AI --> GEM["GeminiAiProvider (Free Tier REST)"]
    AI --> OFF["OfflineHeuristicAiProvider (Built-in Fallback)"]
    AS --> DB[("PostgreSQL (14 Tables)")]
    KB --> DB
```

### Hybrid Assessment Sequence

```mermaid
sequenceDiagram
    participant U as User (assessment.html)
    participant C as AssessmentController
    participant S as AssessmentService
    participant E as InferenceEngine
    participant AI as HybridAiAdvisorService
    participant DB as PostgreSQL

    U->>C: POST /api/user/assessments (categoryCode + facts)
    C->>S: submitAssessment(email, request)
    S->>E: evaluateForCategory(categoryId, facts)
    E-->>S: overallRiskLevel, matchedRules, conclusions, recommendations
    S->>AI: analyze(category, riskLevel, facts, threats, ruleExplanations)
    alt GEMINI_API_KEY configured & reachable
        AI-->>S: GeminiAiProvider response (JSON)
    else Unconfigured / Timeout / Rate Limit
        AI-->>S: OfflineHeuristicAiProvider response (Zero-cost fallback)
    end
    S->>DB: Persist Assessment + Answers + MatchedRules + Findings + AuditLog + AI fields
    S-->>U: AssessmentSubmissionResponse
```

---

## ⚙️ Knowledge-Based System, Rule Engine & AI Details

### 1. Knowledge-Based System (KBS) Architecture
CyberShield implements the classic components of a rule-based **Knowledge-Based System**:

| KBS Component | Implementation in CyberShield |
| --- | --- |
| **Knowledge Base** | `KnowledgeRule`, `RuleCondition`, `RuleConclusion`, `ThreatCategory`, and `Recommendation` stored in PostgreSQL and loaded via `KnowledgeBaseService` |
| **Working Memory** | Dynamic `facts` map seeded from user answers (`AssessmentAnswer`) and enriched during multi-pass inference with derived facts (`THREATS`, `RISK_LEVEL`, `TYPE:VALUE`) |
| **Inference Engine** | `InferenceEngine` — deterministic forward-chaining evaluator (`evaluate` / `evaluateForCategory`) |
| **Explanation Facility** | `MatchedRule` snapshots and human-readable `buildExplanation(...)` evidence strings citing matched rule codes, condition groups, and actual fact values |
| **Knowledge Acquisition UI** | Admin Control Centre (`/admin.html`) backed by `CategoryManagementController`, `RuleManagementController`, `RecommendationManagementController`, and `InferenceController` |
| **AI Companion Layer** | `HybridAiAdvisorService` (`GeminiAiProvider` + `OfflineHeuristicAiProvider`) translating rule-engine outputs into plain-English executive summaries and prioritized action plans |

### 2. Forward-Chaining Inference (`InferenceEngine`)
- **Multi-pass chaining:** Iterates over active rules (`iteration < rules.size() + 1`), adding derived conclusions (`THREATS`, `RISK_LEVEL`, and `TYPE:VALUE` facts) into working memory so subsequent rules can match derived facts.
- **Condition Groups:** Conditions sharing the same `condition_group` require **all** conditions to pass (`AND`); matching **any** group triggers the rule (`OR`).
- **10 Supported Operators:** `EXISTS`, `NOT_EXISTS`, `EQUALS`, `NOT_EQUALS`, `CONTAINS`, `NOT_CONTAINS`, `GREATER_THAN`, `LESS_THAN`, `GREATER_THAN_OR_EQUAL`, `LESS_THAN_OR_EQUAL` (with `BigDecimal` numeric comparison, boolean normalization, and case-insensitive string matching).
- **Deterministic Risk Ranking:** `LOW` < `MEDIUM` < `HIGH` < `CRITICAL` — the rule engine remains the authoritative source of `overallRiskLevel`.

### 3. Hybrid AI Advisor (`com.cybershield.service.ai`)
- **`GeminiAiProvider`:** Calls `POST {baseUrl}/models/{model}:generateContent` using Spring `RestClient` with configurable timeout (`cybershield.ai.timeout-seconds`), `x-goog-api-key` header, `temperature: 0.3`, and `responseMimeType: application/json`. Instructed never to contradict the rule engine's `overallRiskLevel`.
- **`OfflineHeuristicAiProvider`:** Always-available Java advisor that inspects category, risk level, matched rule explanations, and positive fact flags (e.g., `unknown_sender`, `requests_password`, `uses_http`, `executable_file`, `password_length < 12`) to synthesize tailored summaries, action plans, and preventive tips.

---

## 📚 Default Categories & Seeded Rules (`database/seed.sql`)

| Category Code | Default Facts Evaluated | Seeded Rule Codes |
| --- | --- | --- |
| `PHISHING` | `unknown_sender`, `requests_password`, `urgent_language`, `requests_sensitive_information`, `requests_bank_details` | `PHISH-001` *(inactive)*, `PHISH-002`, `PHISH-003` |
| `URL_THREAT` | `uses_http`, `requests_sensitive_information` | `URL-001` |
| `MALWARE` | `file_from_untrusted_source`, `executable_file` | `MAL-001` |
| `PASSWORD_SECURITY` | `password_length`, `password_is_common` | `PASS-001` |

*(Admin users can also add custom categories such as `SOCIAL_ENGINEERING`, rules, and recommendations dynamically from `/admin.html`.)*

---

## 📄 Sample Assessment API Response

`GET /api/user/assessments/{id}` returns both deterministic rule-engine details and persisted AI insights:

```json
{
  "assessmentId": 14,
  "assessmentCode": "CSA-9F3A1B7C4E12",
  "categoryName": "Phishing Threats",
  "status": "COMPLETED",
  "overallRiskLevel": "MEDIUM",
  "findings": [
    {
      "findingCode": "FND-8B21C409E1AA",
      "title": "Suspicious Message",
      "riskLevel": "MEDIUM"
    }
  ],
  "aiAnalysis": {
    "provider": "GEMINI",
    "model": "gemini-2.5-flash",
    "fallbackUsed": false,
    "executiveSummary": "Your Phishing Threats assessment indicates a MEDIUM risk...",
    "riskExplanation": "Urgent language paired with a request for sensitive data...",
    "prioritizedActions": [
      "Do not reply or click links in the message.",
      "Verify the request via an official channel."
    ],
    "preventiveTips": [
      "Enable phishing-resistant MFA on key accounts."
    ]
  }
}
```

---

## 🏗️ Project Structure

```text
cybershield/
├── .github/
│   └── workflows/
│       └── ci.yml                           # GitHub Actions CI (JDK 21 + PostgreSQL 17 test run)
├── database/
│   └── seed.sql                             # Non-personal reference seed data (roles, categories, rules, recommendations)
├── docs/
│   ├── ARCHITECTURE.md                      # KBS, hybrid AI, 2FA OTP & database architecture
│   ├── API.md                               # Complete REST endpoint & payload reference
│   └── DEVELOPMENT.md                       # Local setup, SMTP/Gemini configuration & testing guide
├── src/
│   ├── main/
│   │   ├── java/com/cybershield/
│   │   │   ├── config/                      # SecurityConfig, AiProperties, OtpProperties
│   │   │   ├── controller/                  # Root, Auth, User, Assessment, Admin, Inference & CRUD controllers
│   │   │   ├── dto/                         # Request/response records (incl. AiAnalysisResponse, VerifyOtpRequest)
│   │   │   ├── entity/                      # 14 JPA entities (Assessment, KnowledgeRule, ThreatCategory, User, AuditLog, etc.)
│   │   │   ├── repository/                  # Spring Data JPA repositories
│   │   │   ├── security/                    # CustomUserDetailsService
│   │   │   ├── service/
│   │   │   │   ├── ai/                      # AiAnalysisProvider, GeminiAiProvider, OfflineHeuristicAiProvider, HybridAiAdvisorService
│   │   │   │   ├── assessment/              # AssessmentService
│   │   │   │   ├── inference/               # InferenceEngine, InferenceResult
│   │   │   │   ├── knowledge/               # KnowledgeBaseService
│   │   │   │   ├── OtpService.java          # 5-minute 2FA OTP generation, hashing & verification
│   │   │   │   ├── OtpMailService.java      # SMTP email delivery with local console fallback
│   │   │   │   └── *ManagementService.java  # Admin dashboard, monitoring, audit & CRUD services
│   │   │   └── CybershieldApplication.java  # Application entry point
│   │   └── resources/
│   │       ├── application.properties       # DB, JPA, server, AI & 5-minute OTP configuration
│   │       └── static/                      # login, register, dashboard, assessment, result, history, admin UI (HTML/CSS/JS)
│   └── test/
│       ├── java/com/cybershield/
│       │   ├── CybershieldApplicationTests.java
│       │   └── service/
│       │       ├── OtpServiceTest.java      # 2FA OTP lifecycle, expiry & attempt-limit tests
│       │       ├── ai/                      # GeminiAiProviderTest, HybridAiAdvisorServiceTest
│       │       └── inference/               # InferenceEngineTest
│       └── auth-tests.http                  # HTTP request collection for auth & admin rule testing
├── .env.example                             # Environment variable template
├── LICENSE                                  # MIT License
├── pom.xml                                  # Maven build & dependencies
├── mvnw / mvnw.cmd                          # Maven Wrapper
└── README.md
```

---

## 🛠️ Tech Stack

### Backend
- **Language & Framework:** Java 21, Spring Boot 4.1.2 (Spring WebMVC, Spring Data JPA, Spring Security, Spring Mail, Bean Validation)
- **Database:** PostgreSQL 17 (`spring.jpa.hibernate.ddl-auto=update`)
- **Inference Engine:** Custom forward-chaining rule evaluator (`InferenceEngine`)
- **AI Integration:** Google Gemini Free Tier REST API (`RestClient` + `HttpClient`) + `OfflineHeuristicAiProvider` fallback
- **Authentication & 2FA:** Session-based Spring Security + `BCryptPasswordEncoder` + `OtpService` / `OtpMailService` (SMTP with console fallback)

### Frontend
- **UI & Design System:** HTML5, CSS3 (`css/theme.css` + page stylesheets), Vanilla ES6+ JavaScript (`src/main/resources/static/`)
- **Typography & Branding:** Google Fonts (`Inter`) with inline SVG CyberShield logo marks and unified light/dark surfaces
- **Pages:** `login.html`, `register.html`, `dashboard.html`, `assessment.html`, `result.html`, `history.html`, `admin.html`

### Build & Testing
- **Build Tool:** Maven Wrapper (`mvnw` / `mvnw.cmd`)
- **Testing:** JUnit 5, Mockito, AssertJ, Spring Boot Test

---

## 🎨 Frontend Architecture & UI

CyberShield serves a dependency-free multi-page frontend directly from `src/main/resources/static/`, unified by [theme.css](src/main/resources/static/css/theme.css) and authenticated via HTTP session cookies (`credentials: "include"`).

| Page | Purpose | Script Module |
| --- | --- | --- |
| `login.html` / `register.html` | Clean enterprise split-layout sign-in & registration with password visibility toggles | `js/app.js`, `js/register.js` |
| `dashboard.html` | User security overview, assessment counters, recent activity, and quick-launch cards | `js/dashboard.js` |
| `assessment.html` | Dynamic category-driven threat questionnaire (`PHISHING`, `URL_THREAT`, `MALWARE`, `PASSWORD_SECURITY`) | `js/assessment.js` |
| `result.html` | Rule-engine risk report, detected threats, recommendations, and **AI Security Advisor** panel with on-demand refresh | `js/result.js` |
| `history.html` | Searchable/filterable assessment history table by risk level (`LOW`–`CRITICAL`) | `js/history.js` |
| `admin.html` | Dark-mode SOC control centre for users, categories, rules, recommendations, assessments, and audit logs | `js/admin*.js` |

### UI Highlights
- **Unified Design Tokens (`css/theme.css`):** Consistent `Inter` typography, `tabular-nums` on counters/tables, accessible keyboard focus rings, and frosted-glass sticky navigation across user pages.
- **Role-Separated Experiences:** Clean high-trust light portal for everyday security assessments paired with a high-contrast dark SOC layout for administrators.
- **Safe DOM Rendering:** Frontend scripts populate dynamic findings, recommendations, and AI output via `textContent` / element builders rather than raw HTML interpolation.

---

## 🗄️ Database Schema

Hibernate manages **14 tables** in PostgreSQL (`cybershield_db`):
- **Identity & Security:** `users`, `roles`, `user_roles`, `audit_logs`
- **Knowledge Base:** `threat_categories`, `knowledge_rules`, `rule_conditions`, `rule_conclusions`, `recommendations`, `rule_recommendations`
- **Assessments & AI Insights:** `assessments` (including `ai_provider`, `ai_model`, `ai_fallback_used`, `ai_summary`, `ai_risk_explanation`, `ai_action_plan`, `ai_preventive_tips`, `ai_generated_at`), `assessment_answers`, `assessment_findings`, `matched_rules`

---

## 🚀 Quick Start

### Prerequisites
- **Java 21+**
- **PostgreSQL 13+** running locally
- *(Optional)* A free **Google Gemini API key** from Google AI Studio

### 1. Create the Database
```sql
CREATE DATABASE cybershield_db;
```

### 2. Configure Environment Variables
Set your PostgreSQL password (and optionally your free Gemini API key):

**Windows (PowerShell):**
```powershell
$env:DB_PASSWORD="your-postgres-password"
# Optional: enable live Gemini AI (omit to use the free built-in Offline AI Advisor)
$env:GEMINI_API_KEY="your-free-gemini-api-key"
```

**Linux / macOS:**
```bash
export DB_PASSWORD="your-postgres-password"
# Optional:
export GEMINI_API_KEY="your-free-gemini-api-key"
```

### 3. Run the Application
```powershell
.\mvnw.cmd spring-boot:run
```
*(Linux/macOS: `./mvnw spring-boot:run`)*

### 4. Seed the Knowledge Base (First-Time Setup)
Once the app starts and Hibernate creates the tables, load `database/seed.sql` to populate roles, threat categories, expert rules, and recommendations:

```powershell
psql -h localhost -U postgres -d cybershield_db -f database/seed.sql
```

### 5. Open the Local UI
- **Root (auto-redirects to Login):** `http://localhost:8080/`
- **Login:** `http://localhost:8080/login.html`
- **Register:** `http://localhost:8080/register.html`
- **User Dashboard:** `http://localhost:8080/dashboard.html`
- **New Assessment:** `http://localhost:8080/assessment.html`
- **Security Report (with AI Advisor):** `http://localhost:8080/result.html`
- **Assessment History:** `http://localhost:8080/history.html`
- **Admin Dashboard:** `http://localhost:8080/admin.html`

---

## 📋 API Endpoints

### Authentication (`/api/auth` — Public)
- `POST /api/auth/register` — Register a new user account and issue an initial 6-digit verification OTP (5-minute expiry)
- `POST /api/auth/login` — Verify credentials and initiate 2FA OTP challenge (`otpRequired: true`)
- `POST /api/auth/verify-otp` — Verify the 6-digit OTP (5 max attempts) and establish an authenticated session
- `POST /api/auth/resend-otp` — Resend a fresh 6-digit OTP (with 30s cooldown)
- `POST /api/auth/logout` — Invalidate session and sign out

### User & Assessments (`/api/user` — `USER` or `ADMIN`)
- `GET /api/user/dashboard` — Current user summary and roles
- `POST /api/user/assessments` — Submit an assessment (runs rule engine + AI advisor)
- `GET /api/user/assessments` — List user's assessment history
- `GET /api/user/assessments/{id}` — Retrieve full report, findings, recommendations, and AI analysis
- `POST /api/user/assessments/{id}/ai-analysis` — Regenerate AI insights on demand

### Administration (`/api/admin` — `ADMIN` only)
- `GET /api/admin/dashboard` — System statistics (users, assessments, high/critical risks, rules)
- `POST /api/admin/inference/evaluate` — Evaluate raw facts directly against the rule engine
- `GET /api/admin/users`, `PATCH /api/admin/users/{id}/status` — Search users and activate/deactivate accounts
- `GET|POST|PUT /api/admin/categories`, `PATCH /api/admin/categories/{id}/status` — Manage threat categories
- `GET|POST|PUT /api/admin/rules`, `PATCH /api/admin/rules/{id}/status` — Manage knowledge base rules
- `GET|POST|PUT /api/admin/recommendations`, `PATCH /api/admin/recommendations/{id}/status` — Manage recommendations
- `GET /api/admin/assessments`, `GET /api/admin/assessments/summary`, `GET /api/admin/assessments/{id}` — Monitor user assessments
- `GET /api/admin/audit-logs` — Search and filter system audit logs

---

## 🔐 Environment Variables

| Variable | Required | Default | Description |
| --- | --- | --- | --- |
| `DB_PASSWORD` | Yes | *(empty)* | PostgreSQL password for `spring.datasource.username=postgres` |
| `GEMINI_API_KEY` | No | *(empty)* | Google Gemini Free Tier API key; if unset, uses the built-in offline AI advisor |
| `GEMINI_MODEL` | No | `gemini-2.5-flash` | Gemini model ID used by `GeminiAiProvider` |
| `MAIL_HOST` | No | `smtp.gmail.com` | SMTP host for sending 2FA OTP emails |
| `MAIL_PORT` | No | `587` | SMTP port |
| `MAIL_USERNAME` | No | *(empty)* | SMTP username; if unset, OTP codes print in the server console for local dev |
| `MAIL_PASSWORD` | No | *(empty)* | SMTP password or app password |
| `MAIL_FROM` | No | `no-reply@cybershield.local` | Sender address for OTP emails |

---

## 🧪 Testing & CI

### Unit Tests (No Database Required)
```powershell
.\mvnw.cmd test -Dtest="InferenceEngineTest,HybridAiAdvisorServiceTest,GeminiAiProviderTest,OtpServiceTest"
```

### Full Test Suite (Requires Local PostgreSQL `cybershield_db`)
```powershell
.\mvnw.cmd test
```

GitHub Actions automatically runs the full suite (using a PostgreSQL 17 service container) on pushes and pull requests to `main` via `.github/workflows/ci.yml`.

---

## 📚 Documentation

- **[System Architecture](docs/ARCHITECTURE.md)** — Knowledge-Based System components, forward-chaining inference, hybrid Gemini/offline AI, 5-minute 2FA OTP flow, and 14-table schema
- **[API Reference](docs/API.md)** — Complete REST endpoint documentation with request/response examples for auth, user assessments, and admin management
- **[Development Guide](docs/DEVELOPMENT.md)** — Database setup, seeding, optional Gemini & SMTP environment variables, and running tests

---

## 📄 License

MIT License — see [LICENSE](LICENSE) for details.

---

## 🤝 Contributing

Contributions and improvements are welcome! Fork the repository, create a feature branch, run the test suite, and open a pull request.

---

**Status:** Rule-Based Inference Engine ✅ | Hybrid Gemini + Offline AI Advisor ✅ | PostgreSQL Seed Script ✅ | CI Pipeline ✅
