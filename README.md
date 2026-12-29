# BankMind-AI — Intelligent Multi-Agent Banking Platform

> **Your Money. Your Intelligence. Your Bank.**

BankMind-AI is a full-stack, microservices-based banking platform combining core banking services (authentication, accounts, idempotent transactions) with a multi-agent AI assistant powered by **LangChain4j** and **Groq**, plus an optional **PostgreSQL/pgvector RAG** knowledge service.

---

## Architecture

```text
React + Vite / Nginx (:3000)
          │
          ▼
Spring Cloud API Gateway (:8080) ────► Eureka Discovery Server (:8761)
   ├── /api/login, /api/signup, ... ──► Auth Service (:8081)         ──► MySQL (:3306 / banking_app)
   ├── /accounts/**, /cards/**      ──► Account Service (:8082)      ──► MySQL (:3306 / account_db)
   ├── /transactions/**             ──► Transaction Service (:8083)  ──► MySQL (:3306 / transaction_db)
   ├── /api/agent/**                ──► Agent Service (:8084)        ──► Groq API (via LangChain4j)
   └── /api/rag/**                  ──► RAG Service (:8085, opt.)    ──► PostgreSQL + pgvector (:5432)
```

### Services & Ports

| Service | Directory | Port | Responsibility |
| --- | --- | --- | --- |
| Frontend | `frontend/` | `3000` (Nginx `:80`) | React 18 SPA, dashboard, transfers, AI assistant, insights, fraud UI |
| API Gateway | `infrastructure/api-gateway/` | `8080` | Single entry point, CORS, Eureka service-discovery routing |
| Discovery Server | `infrastructure/discovery-server/` | `8761` | Netflix Eureka service registry |
| Auth Service | `banking-backend/auth-service/` | `8081` | JWT issuance/refresh, user signup/login, password reset |
| Account Service | `banking-backend/account-service/` | `8082` | Account lifecycle, balances, block/unblock, atomic operations |
| Transaction Service | `banking-backend/transaction-service/` | `8083` | Deposits, withdrawals, transfers, e-statements, idempotency |
| Agent Service | `agent-service/` | `8084` | Multi-agent orchestration (`Supervisor`, `Account`, `Transaction`, `Financial`, `Fraud`, `Support`) |
| MySQL | Docker (`mysql:8.0`) | `3306` | Persistence for `banking_app`, `account_db`, `transaction_db` |
| RAG Service *(optional)* | `rag-service/` | `8085` | Document ingestion, embeddings, and pgvector policy retrieval |

---

## Implemented Features

### 1. Frontend Application (`frontend/`)
- **Tech Stack**: React 18, Vite, Tailwind CSS, TanStack Query, Zustand, React Hook Form + Zod, Recharts, Axios, Vitest + React Testing Library, Playwright.
- **Public & Auth Routes**:
  - `/` — Landing page
  - `/login`, `/register`, `/forgot-password`, `/verify-otp`, `/reset-password`
- **Protected Banking Routes**:
  - `/dashboard` — Account overview, balances, recent activity, charts
  - `/accounts` — View, create, and manage bank accounts
  - `/transactions` — Searchable/filterable transaction history
  - `/transfer` — Multi-step money transfer workflow with confirmation and idempotency key support
  - `/assistant` — Multi-agent conversational AI banking assistant
  - `/insights` — Financial analytics and spending/income visualizations
  - `/fraud` — Fraud monitoring alerts and suspicious activity review
  - `/settings` — Profile, security, and theme preferences
  - `/knowledge-base` — Admin-only (`ADMIN` role) RAG document management

### 2. Core Banking Microservices (`banking-backend/`)
- **Authentication (`auth-service`)**: JWT authentication (`/api/login`, `/api/signup`, `/api/me`, `/api/refresh`, `/api/forgot-password`, `/api/reset-password`, `/api/users/**`).
- **Accounts (`account-service`)**: Account creation, lookup by ID/user/number, balance queries, updates, closure, block/unblock (`/accounts/**`, `/cards/**`), and account operation tracking (`V003__account_operations.sql`).
- **Transactions (`transaction-service`)**:
  - Endpoints for `/transactions/deposit`, `/transactions/withdraw`, `/transactions/transfer`, `/transactions/account/{accountId}`, `/transactions/{transcationId}`, and `/transactions/account/{accountId}/estatement` (also mapped on `/transcations`).
  - **Request Idempotency**: Mutating endpoints (`deposit`, `withdraw`, `transfer`) require an `Idempotency-Key` header and reserve requests via `TransactionRequests` before execution.
  - **Authorization**: Enforces account ownership on account/transaction lookups via `AccountAuthorization`.

### 3. Multi-Agent AI System (`agent-service/`)
- **LLM Provider**: Uses **Groq only** via LangChain4j `OpenAiChatModel` pointed at `https://api.groq.com/openai/v1` (configured via `GROQ_API_KEY` and `GROQ_MODEL`).
- **Six Specialized Agents**:
  1. `SupervisorAgent` — Identifies relevant specialist agents for each user query.
  2. `AccountAgent` — Retrieves and explains account details and balances.
  3. `TransactionAgent` — Analyzes transaction history and statuses.
  4. `FinancialAgent` — Summarizes spending patterns and financial insights.
  5. `FraudAgent` — Flags suspicious transactions and security concerns.
  6. `SupportAgent` — Answers policy/support questions grounded in retrieved evidence.
- **Orchestration (`AgentOrchestrator` & `AgentRouter`)**:
  - Routes requests in `TOOL_CALLING`, `RAG`, or `HYBRID` mode.
  - Appends deterministic `WithdrawalAssessmentService` checks when account data is present.
  - Treats retrieved evidence and tool outputs strictly as untrusted data, preserves exact deterministic amounts, cites document/version/section, and never authorizes or executes money movement directly.

### 4. Optional RAG Knowledge Service (`rag-service/`)
- LangChain4j + PostgreSQL/pgvector retrieval for demonstration policies under `knowledge-base/` (fictional demonstration content, not banking regulations).
- Gateway routes `/api/rag/**` to `rag-service`; internal `/internal/rag/retrieve` is authenticated with user JWT + `X-Rag-Service-Key` (`RAG_SERVICE_TOKEN`) and is not exposed through the gateway.

---

## Quick Start (Docker Compose)

Prerequisites: **Docker Desktop** and a **Groq API key**.

1. Create a `.env` file in the repository root (PowerShell example):

```powershell
@"
MYSQL_ROOT_PASSWORD=rootpass
JWT_SECRET=replace-with-a-random-secret-of-at-least-32-characters
GROQ_API_KEY=your-groq-api-key
GROQ_MODEL=llama-3.1-8b-instant
"@ | Set-Content -Path .env -Encoding utf8
```

2. Build and start all core services (`mysql`, `discovery-server`, `api-gateway`, `auth-service`, `account-service`, `transaction-service`, `agent-service`, `frontend`):

```powershell
docker compose up -d --build
docker compose ps
```

3. Open the application:
   - **Frontend**: `http://localhost:3000`
   - **API Gateway**: `http://localhost:8080`
   - **Eureka Dashboard**: `http://localhost:8761`

---

## Local Setup (Without Docker / With Optional RAG)

1. Copy `.env.example` to `.env`. Set `POSTGRES_PASSWORD`, `RAG_SERVICE_TOKEN`, `JWT_SECRET` (matching Auth Service), and `GROQ_API_KEY`. Keep `.env` out of source control.
2. *(Optional RAG)* Start PostgreSQL and RAG Service:
   `docker compose --profile rag up -d --build rag-postgres rag-service`
   Use `EMBEDDING_PROVIDER=local`, `EMBEDDING_MODEL=all-MiniLM-L6-v2`, and `EMBEDDING_DIMENSIONS=384` for local embeddings.
3. Start Eureka, API Gateway, Auth, Account, Transaction, and Agent Services using `.\mvnw.cmd spring-boot:run` in each service directory.
4. Start the frontend:
   ```powershell
   cd frontend
   npm.cmd install
   npm.cmd run dev
   ```

For a no-Docker local RAG service, start PostgreSQL with the `pgvector` extension, export the `.env` values, and run `cd rag-service && .\mvnw.cmd spring-boot:run`. Set `RAG_SEED_ENABLED=true` to queue the demonstration documents once.

---

## RAG API Examples

Admin document upload (JWT role must be `ADMIN`):

```powershell
curl.exe -X POST http://localhost:8080/api/rag/documents `
  -H "Authorization: Bearer $env:JWT" `
  -F "file=@knowledge-base/account/minimum-balance-policy.md" `
  -F "category=ACCOUNT" -F "classification=PUBLIC" `
  -F "version=1.0" -F "effectiveDate=2026-01-01"
```

Internal retrieval (called by `agent-service`, not through the gateway):

```http
POST http://localhost:8085/internal/rag/retrieve
Authorization: Bearer <user-jwt>
X-Rag-Service-Key: <RAG_SERVICE_TOKEN>
Content-Type: application/json

{"query":"What is the demonstration savings minimum balance?","categories":["ACCOUNT"],"topK":5}
```

Admin management endpoints: `GET/POST /api/rag/documents`, `GET/DELETE /api/rag/documents/{id}`, `GET /api/rag/documents/{id}/status`, `POST /api/rag/documents/{id}/reindex`, and `POST /api/rag/documents/retrieve-test`.

---

## Verification & Testing

- **Frontend build**: `cd frontend && npm.cmd run build`
- **Frontend unit tests**: `cd frontend && npm.cmd test`
- **Frontend E2E tests**: `cd frontend && npm.cmd run test:e2e`
- **Agent Service tests**: `cd agent-service && .\mvnw.cmd test` (or `.\mvnw.cmd -o test` offline)
- **Account Service tests**: `cd banking-backend/account-service && .\mvnw.cmd test`
- **Transaction Service tests**: `cd banking-backend/transaction-service && .\mvnw.cmd test`
- **RAG Service tests**: `cd rag-service && .\mvnw.cmd test`
- **RAG evaluation**: See `docs/rag-evaluation.md` and `knowledge-base/evaluation/questions.jsonl`.

---

## Security & Current Limits

- Improvement 02 is in progress: [Phase 02.2 request idempotency](docs/testing/phase-02-2-idempotency.md) adds durable request reservation; account operation recovery remains deferred to Phase 02.3.
- Only public, active, successfully indexed, effective document versions are eligible for RAG retrieval. Retrieval audits store counts and latency, not query or customer content.
- Never upload real customer records; uploaded documents are size-limited and screened for common secrets/PII patterns.
- The AI agent does not authorize or execute money movement.
- See `docs/testing/integration-testing.md` for the service map, environment requirements, PowerShell commands, and integration test limits (`integration-tests/` requires Docker Desktop).
