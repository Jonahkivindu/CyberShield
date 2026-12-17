# CyberShield Development Guide

---

## 1. Prerequisites
- **Java 21** (Eclipse Temurin or compatible JDK 21+)
- **PostgreSQL 13+** (tested with PostgreSQL 17)
- **Git**

*(Maven does not need to be installed globally; the repository includes the Maven Wrapper `mvnw` / `mvnw.cmd` configured for Apache Maven 3.10.0.)*

---

## 2. Database Setup

Create the local database:
```sql
CREATE DATABASE cybershield_db;
```

Set your PostgreSQL password via environment variable (see `.env.example`):
```powershell
$env:DB_PASSWORD="your-postgres-password"
```

Start the application once so Hibernate (`spring.jpa.hibernate.ddl-auto=update`) creates all 14 tables, then import the reference knowledge base:
```powershell
psql -h localhost -U postgres -d cybershield_db -f database/seed.sql
```

`database/seed.sql` is idempotent (`ON CONFLICT DO NOTHING`) and populates `roles`, `threat_categories`, `knowledge_rules`, `rule_conditions`, `rule_conclusions`, `recommendations`, and `rule_recommendations`.

---

## 3. Optional Integrations

### Google Gemini Free Tier AI
Without an API key, CyberShield uses `OfflineHeuristicAiProvider` automatically. To enable live Gemini responses:
```powershell
$env:GEMINI_API_KEY="your-free-gemini-api-key"
# Optional override (default: gemini-2.5-flash)
$env:GEMINI_MODEL="gemini-2.5-flash"
```

### SMTP Email Delivery for 2FA OTP
Without SMTP credentials, 6-digit OTP codes are printed directly in the Spring Boot console log (`[CYBERSHIELD OTP]`). To send real emails (for example, using a Gmail App Password):
```powershell
$env:MAIL_HOST="smtp.gmail.com"
$env:MAIL_PORT="587"
$env:MAIL_USERNAME="your-email@gmail.com"
$env:MAIL_PASSWORD="your-app-password"
$env:MAIL_FROM="your-email@gmail.com"
```

---

## 4. Running & Testing

### Start the Server
```powershell
.\mvnw.cmd spring-boot:run
```
Open `http://localhost:8080/` (redirects to `/login.html`).

### Run Unit Tests Only (No PostgreSQL Required)
```powershell
.\mvnw.cmd test -Dtest="InferenceEngineTest,HybridAiAdvisorServiceTest,GeminiAiProviderTest,OtpServiceTest"
```

### Run Full Test Suite (Requires Local PostgreSQL)
```powershell
$env:DB_PASSWORD="your-postgres-password"
.\mvnw.cmd test
```

### Continuous Integration (GitHub Actions)
Pushes and pull requests to `main` automatically trigger `.github/workflows/ci.yml`:
- Spins up a `postgres:17` service container (`cybershield_db`).
- Sets up JDK 21 (`actions/setup-java@v5`) with Maven caching.
- Runs `./mvnw -B test` across all unit and integration tests.
