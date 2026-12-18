# 🛡️ AI-Driven Personal Data Privacy Assistant

[![Java](https://img.shields.io/badge/Java-21-orange.svg?style=for-the-badge&logo=openjdk)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.0.11-6DB33F.svg?style=for-the-badge&logo=springboot)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring_AI-2.0.3-00A86B.svg?style=for-the-badge&logo=spring)](https://spring.io/projects/spring-ai)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15%2B-336791.svg?style=for-the-badge&logo=postgresql)](https://www.postgresql.org/)
[![React](https://img.shields.io/badge/React-18-61DAFB.svg?style=for-the-badge&logo=react)](https://react.dev/)
[![License](https://img.shields.io/badge/License-MIT-green.svg?style=for-the-badge)](LICENSE)

## ℹ️ About Project

The **AI-Driven Personal Data Privacy Assistant** is a full-stack privacy governance and analytics platform that combines **Differential Privacy (DP)** with **Generative AI**. Users can sanitize and redact personally identifiable information (PII) from text, run differentially private numerical queries with a tunable privacy budget ($\varepsilon$), simulate Membership Inference Attacks (MIA), manage AES-256-GCM encrypted datasets and consent rules, interact with a floating AI Privacy Assistant, and export immutable GDPR audit reports as PDFs.

---

## 🌟 Features

- 🔐 **JWT Authentication & RBAC**: Stateless Spring Security authentication with BCrypt (cost 12) password hashing and `USER` / `ADMIN` role separation (`SecurityConfig.java`, `JwtService.java`).
- 🎭 **AI PII Detection & Redaction**: Detects sensitive entities (`name`, `institute`, `location`, `email`, `phone`, `identifier`), replaces them with `[REDACTED_*]` placeholders, and computes a Laplace-protected Privacy Risk Score (`PrivacyRedaction.jsx`, `LocalPiiSanitizer.java`).
- 🔒 **Strict DP Mode**: Optional local pre-masking mode that redacts PII before external LLM calls and hides the true entity count from the response.
- 📐 **Differential Privacy Engine**: Pure-Java implementations of the **Laplace ($\varepsilon$-DP)** and **Gaussian ($(\varepsilon, \delta)$-DP)** mechanisms with sensitivity calibration and strict per-user privacy budget accounting (`DifferentialPrivacyEngine.java`, `PrivacyBudgetService.java`).
- 💬 **Floating Draggable AI Privacy Assistant**: Switchable Spring AI (`ChatClient` + `@Tool`) assistant supporting `local`, `gemini`, and `ollama` profiles with an automatic output leakage filter (`FloatingAiAssistant.jsx`, `PrivacyAssistantTools.java`).
- 📊 **DP Analytics & MIA Simulator**: Interactive Chart.js visualizations for $\varepsilon$-budget consumption and empirical Membership Inference Attack simulations across $\varepsilon \in [0.1, 5.0]$ (`DpAnalyticsAndMia.jsx`, `MembershipAttackSimulator.java`).
- 🗄️ **Encrypted Data Vault & Consent Control**: AES-256-GCM encryption at rest, GDPR Right to Erasure, grant/revoke access policies, and SQL injection protection (`AesEncryptionService.java`, `DataGovernanceService.java`).
- 📄 **Immutable Audit Ledger & PDF Export**: Append-only PostgreSQL audit logs with one-click `audit_report.pdf` generation (`AuditService.java`, `AuditAndPdf.jsx`).
- 🌗 **Dark & Light Theme**: Persistent theme toggle across all pages (`ThemeContext.jsx`).

---

## 📐 System Workflow

```mermaid
flowchart LR
    U["User (React UI)"] --> S["PII Sanitizer & Input Filter"]
    S --> B{"Privacy Budget Check (ε)"}
    B -- "Exhausted" --> X["Block & Notify User"]
    B -- "Available" --> DP["DP Engine (Laplace / Gaussian)"]
    DP --> AI["Spring AI (Local / Gemini / Ollama)"]
    AI --> F["Output Leak Validation Filter"]
    F --> A["Immutable Audit Logger (PostgreSQL)"]
    A --> U
```

---

## 🛠️ Tech Stack & Components

| Layer | Component | Details |
| :--- | :--- | :--- |
| **Frontend** | React 18, Vite, Tailwind CSS v4, Chart.js, Axios | Multi-tab privacy dashboard, Dark/Light theme, draggable floating AI chat assistant. |
| **Backend** | Java 21, Spring Boot 4.0.11, Spring Security | Stateless REST APIs, JWT auth, RBAC, input validation, global exception handling. |
| **AI Orchestration** | Spring AI 2.0.3 (`ChatClient`, `@Tool`) | Switchable Spring profiles: `local` (built-in NLP), `gemini` (Google GenAI), `ollama` (local LLM). |
| **Privacy Engine** | `DifferentialPrivacyEngine`, `MembershipAttackSimulator` | Inverse-CDF Laplace & Gaussian noise calibration, budget ledger, empirical MIA benchmarking. |
| **Security & PDF** | `AesEncryptionService`, OpenPDF 2.0.3 | AES-256-GCM dataset encryption at rest, output leak filtering, PDF compliance report export. |
| **Database** | PostgreSQL 15+ & Flyway | Versioned SQL migrations (`V1__init_schema.sql`), Spring Data JPA repositories. |

---

## 📁 Repository Structure

```text
AI-Driven-Personal-Data-Privacy-Assistant/
├── .vscode/                             # VS Code extensions, settings & Spring profile launch configs
├── src/
│   ├── main/
│   │   ├── java/com/privacyassistant/
│   │   │   ├── ai/                      # Spring AI ChatClient, @Tool surface, PII sanitizer & redaction
│   │   │   ├── audit/                   # Immutable audit ledger, telemetry & OpenPDF report export
│   │   │   ├── common/                  # AES-256-GCM encryption & global exception handling
│   │   │   ├── data/                    # Encrypted datasets, consent policies, SQLi filter & seeder
│   │   │   ├── privacy/                 # Laplace/Gaussian DP engine, budget manager & MIA simulator
│   │   │   ├── security/                # JWT service, filter, Spring Security & auth controller
│   │   │   └── user/                    # User entity & repository
│   │   ├── resources/
│   │   │   ├── db/migration/            # Flyway SQL schema (V1__init_schema.sql)
│   │   │   ├── application.yml          # Base Spring Boot & datasource configuration
│   │   │   ├── application-local.yml    # Built-in offline Privacy NLP profile (default)
│   │   │   ├── application-gemini.yml   # Google Gemini Spring AI profile
│   │   │   └── application-ollama.yml   # Local Ollama Spring AI profile
│   │   └── webapp/                      # React.js + Vite + Tailwind CSS frontend
│   │       ├── index.html
│   │       ├── package.json
│   │       ├── vite.config.js
│   │       └── src/
│   │           ├── api/                 # Axios client & JWT interceptors
│   │           ├── components/          # Layout navbar & draggable FloatingAiAssistant
│   │           ├── context/             # AuthContext & ThemeContext (Dark/Light)
│   │           └── pages/               # PrivacyRedaction, DpAnalyticsAndMia, DataAndConsent, AuditAndPdf, AuthPage
│   └── test/                            # JUnit 5 & MockMvc integration tests (TC-001 through TC-010)
├── docker-compose.yml                   # PostgreSQL 16 & optional Ollama container setup
├── pom.xml                              # Maven build & dependencies
├── .env.example                         # Environment variable template
└── README.md
```

---

## 🚀 Setup & Launch

1. **Start PostgreSQL** *(either local PostgreSQL `privacy_assistant` on port `5432`, or via Docker)*:
   ```bash
   docker compose up -d postgres
   ```
   *(If using Docker Compose on port `5433`, set `DB_URL=jdbc:postgresql://localhost:5433/privacy_assistant`, `DB_USERNAME=privacy_user`, `DB_PASSWORD=privacy_password`.)*

2. **Start the Spring Boot Backend** *(choose `local`, `gemini`, or `ollama` profile)*:
   ```bash
   # Default local privacy NLP profile
   ./mvnw spring-boot:run

   # Or with Google Gemini
   GEMINI_API_KEY="your-key" ./mvnw spring-boot:run -Dspring-boot.run.profiles=gemini

   # Or with local Ollama (ensure `ollama serve` & `ollama pull llama3.2`)
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=ollama
   ```

3. **Start the React Frontend**:
   ```bash
   cd src/main/webapp
   npm install
   npm run dev
   ```

4. **Open in browser**:
   ```text
   http://localhost:5173
   ```

5. **Run Backend Tests**:
   ```bash
   ./mvnw test
   ```

---

## 📄 License
Licensed under the **MIT License**.
