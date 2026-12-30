# AGENTS.md — LearnSphere Engineering & Workflow Rules

This file is the authoritative instruction guide for any engineer or AI agent working inside the LearnSphere repository.

---

## 1. Core Architectural Guardrails

1. **Database-per-service strictly:** Every business microservice accesses ONLY its own MySQL schema with its own isolated DB user. Never share tables, schemas, JPA entities, or repositories across services.
2. **Zero circular dependencies:** Respect the strict DAG defined in `ARCHITECTURE.md` §4:
   - Layer 0: `user-service`
   - Layer 1: `auth-service`, `course-service`
   - Layer 2: `enrollment-service`
   - Layer 3: `content-service`, `assessment-service`
   - Layer 4: `certificate-service`
   - Higher layers may call lower layers via OpenFeign; lower layers must NEVER call higher layers.
3. **Pure DTO boundaries:** Never expose JPA `@Entity` objects from controllers or Feign clients. Use explicit stateless mappers between `entity` and `dto`.
4. **Layered package structure:** Every business service maintains `controller`, `service`, `repository`, `entity`, `dto`, `mapper`, `config`, `security`, `exception`, and (where needed) `client`.
5. **No business code in `learnsphere-common`:** Only technical cross-cutting helpers (error/page DTOs, base exceptions, JWT verifier, correlation-ID filter, internal-key filter, OpenAPI helper).

---

## 2. Security & Configuration Rules

1. **Zero hardcoded secrets:** Never hardcode passwords, JWT secrets, MinIO keys, DB credentials, or internal service keys in Java, YAML, TypeScript, SQL, or Dockerfiles. Use environment variables documented in `.env.example`.
2. **Gateway + defense-in-depth:**
   - Gateway uses Spring Cloud `2025.0.1` reactive starter `spring-cloud-starter-gateway-server-webflux` and property prefix `spring.cloud.gateway.server.webflux.*`.
   - Gateway strips incoming `X-User-*` and `X-Internal-Service-Key` headers and blocks `/internal/**`.
   - Every downstream service independently validates JWTs and enforces `@PreAuthorize` plus **service-layer resource ownership checks**.
   - `/internal/**` endpoints require constant-time validation of `X-Internal-Service-Key`.
3. **Secrets & PII hygiene:** Never log passwords, JWTs, refresh tokens, internal keys, or binary file contents.
4. **Input & file validation:** Apply Jakarta Bean Validation (`@Valid`) on all request bodies and query constraints. Validate uploaded files by extension, MIME type, content inspection where applicable, and size limit. Sanitize filenames before generating MinIO object keys.
5. **No answer-key leaks:** Student-facing quiz endpoints must never return `isCorrect` or `explanation` before an attempt is submitted/graded.

---

## 3. Data & Migration Rules

1. **Flyway only:** `spring.jpa.hibernate.ddl-auto=validate` in all services. Never use `update` or `create-drop`.
2. **Forward-only migrations:** Never edit an already-committed Flyway migration once applied; add a new `V{n+1}__...sql`.
3. **No mock data in migrations:** Only DDL and immutable reference lookup rows (roles, default categories). Bootstrap admin runs conditionally from `ADMIN_BOOTSTRAP_EMAIL` / `ADMIN_BOOTSTRAP_PASSWORD`.
4. **Transactions & idempotency:** Use `@Transactional` on write workflows, `@Version` on mutable aggregates, and `UNIQUE` constraints for natural-key idempotency (`enrollments`, `reviews`, `lesson_progress`, `certificates`).

---

## 4. API & Frontend Quality Rules

1. **Standard envelopes:** All errors return `ApiErrorResponse`; all list endpoints return `PageResponse<T>`.
2. **Pagination & filtering:** Never return unbounded lists for user-growing collections. Whitelist `sort` property names to avoid invalid/arbitrary property errors.
3. **No mock data, TODOs, or dead controls:** Never leave placeholder functions, `TODO` comments, hardcoded sample arrays, or nonfunctional buttons in final application code.
4. **Frontend token security:** Keep access tokens in memory only; rely on `HttpOnly` refresh cookies with single-flight Axios refresh retries.

---

## 5. Development & Verification Protocol

1. **Follow `PROJECT_PLAN.md` phases sequentially** as instructed by the user. Do not auto-advance to the next phase without user approval.
2. **Keep `IMPLEMENTATION_STATUS.md` updated** at the end of every phase.
3. **Windows PowerShell note:** Host shell is Windows PowerShell 5.1; avoid `&&`/`||` chaining (use `;` and check `$LASTEXITCODE`).
4. **End-of-phase checklist:**
   - Build all implemented modules (`mvn clean verify` / `npm run build`).
   - Run applicable unit & integration tests (explicitly note if Docker daemon is stopped and Testcontainers ITs could not execute).
   - Fix all build/test failures before reporting completion.
   - Verify acceptance criteria.
   - Update documentation (`IMPLEMENTATION_STATUS.md`, plus `API_CONTRACTS.md`/`DATABASE_DESIGN.md` if anything changed).
   - Report completed files, implemented endpoints, test commands + actual results, and remaining issues honestly.
   - **Never claim a test passed unless it was actually executed in this environment.**
