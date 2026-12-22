# FolioMind

> Your Documents. Understood.

Privacy-conscious, AI-powered document workspace: capture, organize, search, explain,
extract structured facts from, and translate a user's documents.

This repository is the implementation of the **FolioMind Documentation Pack v0.3**
(source docs live in `D:\AI\paper\FolioMind_Documentation_v0.3`).

## Repository layout

```text
FolioMind/
  backend/          Spring Boot modular monolith (Java 21, Maven) + Flyway + workers
  mobile/           Kotlin Multiplatform / Compose app (Android-first)
  infra/            Docker Compose and deployment manifests
  docs/             Engineering notes that live with the code
  TASKS.md          Living backlog: done vs. to-do, mapped to the spec
```

## Baseline stack (see docs 00/03/08)

| Area      | Choice                                             |
|-----------|----------------------------------------------------|
| Mobile    | Kotlin Multiplatform, Compose, Android-first       |
| Backend   | Java 21 / Spring Boot modular monolith             |
| Database  | PostgreSQL + Flyway migrations                     |
| Storage   | S3-compatible object storage (MinIO for dev)       |
| AI / OCR  | Provider-agnostic ports + adapters, RAG            |
| Search    | PostgreSQL full-text; vector as bounded capability |
| Billing   | Google Play Billing, server-authoritative          |
| Auth      | OIDC / OAuth2 resource server                      |

## Quick start (local)

```bash
# 1. Start infrastructure (PostgreSQL + MinIO)
cd infra/docker
docker compose up -d

# 2. Run the backend API (dev profile)
cd ../../backend
mvn spring-boot:run

# 3. Health check
curl http://localhost:8080/actuator/health
```

## Status

Phase 1 (Foundation) is being built out. See [`TASKS.md`](./TASKS.md) for the tracked
backlog and current completion state. The backend foundation is buildable and testable;
the mobile app is scaffolded.

## Important caveats (from docs)

- This is a build baseline, not a legal / security / certification audit.
- Never claim "100% accurate OCR", "zero retention", or "E2E encryption" unless implemented and tested.
- AI answers must be grounded in source passages with page/section references; abstain when unsupported.
- Original documents are immutable; translations are derived versions.
- No document content in logs, analytics, or crash reports.
- Keep model providers replaceable; never hard-code one LLM vendor into domain logic.
