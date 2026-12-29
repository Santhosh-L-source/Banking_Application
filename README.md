# BankMind-AI

Improvement 02 is in progress. [Phase 02.2 request idempotency](docs/testing/phase-02-2-idempotency.md) adds durable request reservation. Account operation recovery remains deferred to Phase 02.3.

Multi-service banking demo with LangChain4j agents and a separate LangChain4j + PostgreSQL/pgvector knowledge service. Policies under `knowledge-base/` are fictional demonstration content, not banking regulations.

## Architecture

```text
React (3000, Vite) -> API Gateway (8080) -> Agent Service (8084)
                                           |              |
                                 banking services     rag-service (8085)
                                                          |
                                                  PostgreSQL + pgvector
```

Eureka runs on 8761. The gateway routes `/api/rag/**` to `rag-service`; internal `/internal/rag/retrieve` is not exposed. Agent Service calls retrieval through Eureka-backed OpenFeign. LangChain4j is used for agent generation, embeddings, document splitting and pgvector search.

## Local setup

1. Copy `.env.example` to `.env`. Set a strong `POSTGRES_PASSWORD`, a separate `RAG_SERVICE_TOKEN`, and the same `JWT_SECRET` used by Auth Service. Add `GROQ_API_KEY` or `OPENAI_API_KEY` for agent generation. Keep `.env` out of source control.
2. Start PostgreSQL and RAG Service: `docker compose --profile rag up -d --build rag-postgres rag-service`. Use `EMBEDDING_PROVIDER=local`, `EMBEDDING_MODEL=all-MiniLM-L6-v2`, and `EMBEDDING_DIMENSIONS=384` for local embeddings. OpenAI and Ollama embeddings are configurable; the configured dimensions must match the selected provider/model.
3. Start Eureka, API Gateway, Auth, Account, Transaction, and Agent Services using their existing service run commands. Agent Service and RAG Service need the same `JWT_SECRET`; Agent Service and RAG Service need the same `RAG_SERVICE_TOKEN`.
4. Start the frontend with `cd frontend && npm.cmd run dev`.

For a no-Docker local RAG service, start PostgreSQL with the pgvector extension, set the `.env` values in the process environment, then run `cd rag-service && .\mvnw.cmd spring-boot:run`. Set `RAG_SEED_ENABLED=true` to queue the demonstration documents once. Checksums prevent duplicate copies.

## API examples

Admin document upload (JWT role must be `ADMIN`):

```powershell
curl.exe -X POST http://localhost:8080/api/rag/documents `
  -H "Authorization: Bearer $env:JWT" `
  -F "file=@knowledge-base/account/minimum-balance-policy.md" `
  -F "category=ACCOUNT" -F "classification=PUBLIC" `
  -F "version=1.0" -F "effectiveDate=2026-01-01"
```

Retrieval is an authenticated service API and must be called from Agent Service, not through the gateway:

```http
POST http://localhost:8085/internal/rag/retrieve
Authorization: Bearer <user-jwt>
X-Rag-Service-Key: <RAG_SERVICE_TOKEN>
Content-Type: application/json

{"query":"What is the demonstration savings minimum balance?","categories":["ACCOUNT"],"topK":5}
```

Admin management endpoints: `GET/POST /api/rag/documents`, `GET/DELETE /api/rag/documents/{id}`, `GET /api/rag/documents/{id}/status`, `POST /api/rag/documents/{id}/reindex`, and `POST /api/rag/documents/retrieve-test`.

## Verification

- Frontend: `cd frontend && npm.cmd run build`.
- Frontend tests: `cd frontend && npm.cmd test`.
- Agent Service: `cd agent-service && .\mvnw.cmd test`.
- RAG Service: `cd rag-service && .\mvnw.cmd test`.
- RAG evaluation questions and unmeasured methodology: `docs/rag-evaluation.md` and `knowledge-base/evaluation/questions.jsonl`.

## Security and current limits

Only public, active, successfully indexed, effective document versions are eligible for retrieval. Retrieval audits store counts and latency, not query or customer content. Uploads are size-limited and checked for common secrets/PII patterns; this is a safety screen, not a substitute for administrator review. Never upload customer records. The agent does not authorize or execute money movement. Current hybrid routing coordinates tools and knowledge; a deterministic withdrawal/minimum-balance simulator and the complete Testcontainers/evaluation suite remain future work. Retrieval score defaults to zero until measured against the provided evaluation set.

The Agent Service retains existing account and transaction REST clients. Their service authorization behavior is inherited from the existing project and requires separate hardening before production deployment.

## Integration testing

See `docs/testing/integration-testing.md` for the service map, environment requirements, PowerShell commands and current verification limits. The isolated database checks are in `integration-tests` and require Docker Desktop. Full-system writes require dedicated databases configured for every service. Never point write tests at a development database.
