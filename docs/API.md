# CyberShield REST API Reference

Base URL (local): `http://localhost:8080`
Authentication uses HTTP session cookies (`JSESSIONID`). Protected endpoints return `401`/`403` when unauthenticated or lacking the required role.

---

## 1. Authentication (`/api/auth` — Public)

### `POST /api/auth/register`
Creates a user account (`ROLE_USER`), generates a 6-digit verification OTP (5-minute expiry), and sends it via SMTP or server console fallback.

**Request:**
```json
{
  "firstName": "John",
  "lastName": "Kamau",
  "email": "user@example.com",
  "password": "Password@123",
  "confirmPassword": "Password@123"
}
```

**Response (`201 Created`):**
```json
{
  "message": "Account created. A 6-digit verification code was generated...",
  "otpSent": true,
  "deliveryChannel": "CONSOLE_FALLBACK"
}
```

### `POST /api/auth/login`
Validates credentials. When `cybershield.otp.enabled=true`, stores a pending verification marker in `HttpSession` and returns an OTP challenge without issuing an authenticated session yet.

**Request:**
```json
{
  "email": "user@example.com",
  "password": "Password@123"
}
```

**Response (`200 OK`):**
```json
{
  "otpRequired": true,
  "email": "user@example.com",
  "deliveryChannel": "EMAIL",
  "firstLoginVerification": true,
  "message": "Enter the 6-digit verification code sent to your email during registration to finish signing in."
}
```

### `POST /api/auth/verify-otp`
Verifies the 6-digit OTP against the pending `HttpSession` email and saves the authenticated `SecurityContext`.

**Request:**
```json
{
  "email": "user@example.com",
  "otp": "482910"
}
```

**Response (`200 OK`):**
```json
{
  "otpRequired": false,
  "message": "Two-factor verification successful.",
  "email": "user@example.com",
  "roles": "ROLE_USER"
}
```

### `POST /api/auth/resend-otp`
Generates and sends a fresh 6-digit OTP for the pending session (subject to a 30-second cooldown).

### `POST /api/auth/logout`
Invalidates the HTTP session and clears `SecurityContextHolder`.

---

## 2. User Dashboard & Assessments (`/api/user` — `USER` or `ADMIN`)

### `GET /api/user/dashboard`
Returns the authenticated user's email and granted roles.

### `POST /api/user/assessments`
Evaluates submitted facts for a threat category using `InferenceEngine` and generates AI insights via `HybridAiAdvisorService`.

**Request:**
```json
{
  "categoryCode": "PHISHING",
  "facts": {
    "unknown_sender": true,
    "requests_password": false,
    "urgent_language": true,
    "requests_sensitive_information": true
  }
}
```

**Response (`201 Created`):** `AssessmentSubmissionResponse` containing `assessmentId`, `assessmentCode`, `status`, `overallRiskLevel`, `summary`, `matchedRuleCount`, `detectedThreats`, `recommendations`, and `aiAnalysis`.

### `GET /api/user/assessments`
Lists all assessments owned by the current user (`AssessmentHistoryResponse[]`), newest first.

### `GET /api/user/assessments/{id}`
Returns full assessment details (`AssessmentDetailResponse`), including `findings`, `recommendations`, `matchedRules`, `answers`, and `aiAnalysis`.

### `POST /api/user/assessments/{id}/ai-analysis`
Regenerates and persists `AiAnalysisResponse` for an existing assessment owned by the current user.

---

## 3. Administration (`/api/admin` — `ADMIN` only)

### Dashboard & Inference Testing
- `GET /api/admin/dashboard` — Returns current admin identity plus `totalUsers`, `totalAssessments`, `highRiskAssessments`, and `totalRules`.
- `POST /api/admin/inference/evaluate` — Accepts a JSON map of facts (`Map<String, Object>`) and evaluates all active rules across categories via `InferenceEngine`.

### User Management (`/api/admin/users`)
- `GET /api/admin/users?search=` — Lists users (optional email/name filter).
- `PATCH /api/admin/users/{id}/status?active=true|false` — Activates or deactivates a user account.

### Threat Categories (`/api/admin/categories`)
- `GET /api/admin/categories` — Lists all categories.
- `POST /api/admin/categories` — Creates a category (`code`, `name`, `description`).
- `PUT /api/admin/categories/{id}` — Updates a category.
- `PATCH /api/admin/categories/{id}/status?active=true|false` — Toggles active status.

### Knowledge Base Rules (`/api/admin/rules`)
- `GET /api/admin/rules` — Lists all rules with conditions, conclusions, and linked recommendations.
- `POST /api/admin/rules` — Creates a rule (`categoryId`, `ruleCode`, `name`, `description`, `priority`, `conditions[]`, `conclusions[]`, `recommendationIds[]`).
- `PUT /api/admin/rules/{id}` — Updates a rule.
- `PATCH /api/admin/rules/{id}/status?active=true|false` — Toggles active status.

### Recommendations (`/api/admin/recommendations`)
- `GET /api/admin/recommendations` — Lists all recommendations.
- `POST /api/admin/recommendations` — Creates a recommendation (`code`, `title`, `description`, `actionSteps`).
- `PUT /api/admin/recommendations/{id}` — Updates a recommendation.
- `PATCH /api/admin/recommendations/{id}/status?active=true|false` — Toggles active status.

### Assessment Monitoring & Audit Logs
- `GET /api/admin/assessments?search=&category=&riskLevel=&status=` — Filters all user assessments.
- `GET /api/admin/assessments/summary` — Returns assessment monitoring summary counts.
- `GET /api/admin/assessments/{id}` — Full admin assessment inspection.
- `GET /api/admin/audit-logs?search=&action=&entityType=` — Queries audit log records.
