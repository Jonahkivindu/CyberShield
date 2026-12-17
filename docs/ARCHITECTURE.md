# CyberShield System Architecture

CyberShield is a **Knowledge-Based System (KBS)** combined with a **Hybrid AI Security Advisor**, built on **Java 21**, **Spring Boot 4.1.2**, and **PostgreSQL 17**.

---

## 1. High-Level Architecture

```mermaid
flowchart TB
    subgraph Client["Static Web Client (src/main/resources/static)"]
        AUTH["login.html / register.html"]
        PORTAL["dashboard.html / assessment.html / result.html / history.html"]
        ADMIN["admin.html"]
    end

    subgraph Security["Spring Security Layer"]
        FILTER["SecurityFilterChain (Session + RBAC)"]
        UDS["CustomUserDetailsService"]
        OTP["OtpService + OtpMailService (5-min 2FA)"]
    end

    subgraph Core["Application & Knowledge-Based Core"]
        CTRL["REST Controllers (/api/auth, /api/user, /api/admin)"]
        AS["AssessmentService"]
        IE["InferenceEngine (Forward Chaining)"]
        KB["KnowledgeBaseService"]
        AI["HybridAiAdvisorService"]
        GEM["GeminiAiProvider (Free Tier REST)"]
        OFF["OfflineHeuristicAiProvider (Local Fallback)"]
    end

    DB[("PostgreSQL 17 (cybershield_db — 14 Tables)")]

    Client --> FILTER
    FILTER --> CTRL
    FILTER --> UDS
    CTRL --> OTP
    CTRL --> AS
    AS --> IE
    AS --> AI
    IE --> KB
    AI --> GEM
    AI --> OFF
    KB --> DB
    AS --> DB
    OTP --> DB
```

---

## 2. Knowledge-Based System (KBS) Design

CyberShield separates **domain knowledge** (rules stored in PostgreSQL) from **reasoning logic** (`InferenceEngine`):

| KBS Component | CyberShield Implementation |
| --- | --- |
| **Knowledge Base** | `ThreatCategory`, `KnowledgeRule`, `RuleCondition`, `RuleConclusion`, and `Recommendation` entities loaded via `KnowledgeBaseService`. |
| **Working Memory** | Mutable `facts` map seeded from user answers and dynamically updated with derived facts (`THREATS`, `RISK_LEVEL`, and `TYPE:VALUE`) during inference. |
| **Inference Engine** | `InferenceEngine.evaluate(...)` and `evaluateForCategory(...)` perform multi-pass forward chaining (`iteration < rules.size() + 1`). |
| **Rule Grouping** | Conditions in the same `conditionGroup` combine with `AND`; multiple groups within a rule combine with `OR`. |
| **Explanation Facility** | `InferenceEngine.buildExplanation(...)` records the matched rule code, condition groups, and actual vs. expected evidence, persisted in `matched_rules`. |
| **Knowledge Acquisition** | Admin Control Centre (`admin.html`) + `/api/admin/categories`, `/api/admin/rules`, `/api/admin/recommendations`, and `/api/admin/inference/evaluate`. |

### Supported Rule Operators (`InferenceEngine`)
`EXISTS`, `NOT_EXISTS`, `EQUALS`, `NOT_EQUALS`, `CONTAINS`, `NOT_CONTAINS`, `GREATER_THAN`, `LESS_THAN`, `GREATER_THAN_OR_EQUAL`, `LESS_THAN_OR_EQUAL`.
- Numeric comparisons use `BigDecimal`.
- Boolean and string comparisons normalize case and whitespace cleanly.
- Risk levels rank deterministically: `LOW` < `MEDIUM` < `HIGH` < `CRITICAL`.

---

## 3. Hybrid AI Security Advisor (`com.cybershield.service.ai`)

The AI module augments—never overrides—the rule engine:

1. `AssessmentService` executes `InferenceEngine.evaluateForCategory(...)` first to obtain authoritative `overallRiskLevel`, `matchedRules`, `detectedThreats`, and `recommendations`.
2. `HybridAiAdvisorService.analyze(AiAnalysisContext)` invokes `GeminiAiProvider` when `cybershield.ai.enabled=true`, `cybershield.ai.provider=gemini`, and `GEMINI_API_KEY` is non-empty.
3. `GeminiAiProvider` sends a structured prompt to `{baseUrl}/models/{model}:generateContent` with `responseMimeType: "application/json"` and `temperature: 0.3`.
4. If `GEMINI_API_KEY` is absent, times out (`cybershield.ai.timeout-seconds=15`), or fails (e.g., HTTP `429`), `HybridAiAdvisorService` automatically falls back to `OfflineHeuristicAiProvider`.
5. Results are persisted on `assessments` (`ai_provider`, `ai_model`, `ai_fallback_used`, `ai_summary`, `ai_risk_explanation`, `ai_action_plan`, `ai_preventive_tips`, `ai_generated_at`).

---

## 4. Authentication & Two-Factor Email OTP (`AuthController`, `OtpService`)

```mermaid
sequenceDiagram
    participant U as User
    participant A as AuthController
    participant O as OtpService
    participant M as OtpMailService
    participant DB as PostgreSQL

    U->>A: POST /api/auth/register
    A->>O: issueRegistrationOtp(user)
    O->>DB: Save BCrypt(otp) + 5-min expiry (emailVerified=false)
    O->>M: Send email via SMTP (or log to console if unconfigured)
    U->>A: POST /api/auth/login (email + password)
    A->>O: prepareLoginOtp(user)
    A-->>U: { otpRequired: true } + pending HttpSession attribute
    U->>A: POST /api/auth/verify-otp (email + 6-digit code)
    A->>O: verifyOtp(user, code)
    O->>DB: Clear OTP, set emailVerified=true
    A-->>U: Save authenticated SecurityContext in HttpSession
```

- **Expiry:** 5 minutes (`cybershield.otp.expiration-minutes=5`).
- **Brute-force protection:** Maximum 5 attempts (`cybershield.otp.max-attempts=5`), after which the OTP is cleared and a new sign-in/code is required.
- **Resend throttling:** 30-second cooldown (`cybershield.otp.resend-cooldown-seconds=30`).
- **Session & RBAC (`SecurityConfig`):**
  - `/api/auth/**` — public
  - `/api/user/**` — `ROLE_USER` or `ROLE_ADMIN`
  - `/api/admin/**` — `ROLE_ADMIN` only
  - Static UI pages & `/` (`RootController` → `/login.html`) — permitted; pages redirect to `/login.html` on `401`/`403`.

---

## 5. Database Schema (`cybershield_db`)

Hibernate manages 14 PostgreSQL tables (`ddl-auto=update`):
- **Identity & Audit:** `users`, `roles`, `user_roles`, `audit_logs`
- **Knowledge Base:** `threat_categories`, `knowledge_rules`, `rule_conditions`, `rule_conclusions`, `recommendations`, `rule_recommendations`
- **Assessments:** `assessments`, `assessment_answers`, `assessment_findings`, `matched_rules`
