# AI-Driven Personal Data Privacy Assistant (Differential Privacy & Generative AI)

Full-stack implementation using **Java 21 · Spring Boot 4 · Spring AI 2 · PostgreSQL · React.js**.

## Stack
- **Backend:** Java (compiled targeting Java 21), Spring Boot 4.0.11, Spring Security (JWT + BCrypt cost 12), Spring Data JPA, Flyway, OpenPDF
- **AI Orchestration:** Spring AI 2.0.3 (`ChatClient` + `@Tool` calling) with switchable Spring profiles:
  - `local` — built-in offline privacy NLP & intent router (default, no API key required)
  - `gemini` — Google Gemini (`spring-ai-starter-model-google-genai`, requires `GEMINI_API_KEY`)
  - `ollama` — Local LLM via Ollama (`spring-ai-starter-model-ollama`, `http://localhost:11434`)
- **Differential Privacy Engine:** Pure-Java Laplace ($\varepsilon$-DP) and Gaussian ($(\varepsilon, \delta)$-DP) mechanisms, sensitivity calibration, Privacy Budget accounting, and Membership Inference Attack (MIA) simulator
- **Database:** PostgreSQL (`privacy_assistant`) with AES-256-GCM encryption at rest for personal data assets and immutable audit logging
- **Frontend:** React 18 (Vite), Tailwind CSS, Chart.js, Axios

## Project Structure
- `src/main/java` — Java Spring Boot + Spring AI + Differential Privacy backend
- `src/main/resources` — Spring Boot YAML profiles & Flyway PostgreSQL migrations
- `src/main/webapp` — React.js + Tailwind CSS + Chart.js frontend
- `src/test/java` — Backend JUnit & integration tests

## Running in VS Code
1. Open this folder in VS Code (recommended extensions are listed in `.vscode/extensions.json`).
2. Ensure PostgreSQL is running:
   - Local PostgreSQL (`localhost:5432`, database `privacy_assistant`), **or**
   - Docker Compose: `docker compose up -d postgres` (uses port `5433`, set `DB_URL=jdbc:postgresql://localhost:5433/privacy_assistant`).
3. Start the **Backend** from VS Code **Run and Debug** (`.vscode/launch.json`) choosing:
   - `Backend (Local Privacy Engine)`
   - `Backend (Gemini Profile)` (set `GEMINI_API_KEY` in environment)
   - `Backend (Ollama Local Profile)` (run `ollama serve && ollama pull llama3.2`)
   Or from the project root terminal:
   ```bash
   ./mvnw spring-boot:run
   ```
4. Start the **Frontend**:
   ```bash
   cd src/main/webapp
   npm run dev
   ```
5. Open `http://localhost:5173` and sign in or create a new account.

## Running Tests
```bash
./mvnw test
```
