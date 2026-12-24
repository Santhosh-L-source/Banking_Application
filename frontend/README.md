# BankMind-AI Frontend

React + TypeScript + Vite frontend for **BankMind-AI — Intelligent Multi-Agent Banking Platform**.

## Prerequisites

- Node.js 20+
- Running backend services via Spring Cloud API Gateway on `http://localhost:8080`

## Environment Configuration

Copy `.env.example` to `.env`:

```env
VITE_API_BASE_URL=http://localhost:8080
VITE_APP_NAME=BankMind-AI
```

## Development

```bash
npm install
npm run dev
```

## Test & Typecheck

```bash
npm run typecheck
npm test
```

## Production Build

```bash
npm run build
```

## Docker Build & Run

```bash
docker build -t bankmind-frontend .
docker run -p 3000:80 bankmind-frontend
```

## Backend Contract Notes

- Auth (`auth-service`): uses Bearer JWT in `Authorization` header (`POST /api/login`, `POST /api/signup`, `POST /api/forgot-password`, `POST /api/reset-password`, `GET /api/me`, `POST /api/refresh`, `PUT /api/users/{userId}`). Standalone OTP verification is validated client-side before `POST /api/reset-password`.
- Accounts (`account-service`): `GET /accounts/user/{userId}/all`, `POST /accounts`, `PUT /accounts/{id}/block`, `PUT /accounts/{id}/unblock`.
- Transactions (`transaction-service`): `GET /transactions/account/{id}`, `POST /transactions/deposit`, `POST /transactions/withdraw`, `POST /transactions/transfer`, `GET /transactions/account/{id}/estatement`.
- AI Agents (`agent-service`): `POST /api/agent/chat` (request-response; no SSE endpoint on backend).
- Fraud reporting & notification preferences: maintained in frontend state where no dedicated backend REST endpoint exists.
