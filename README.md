<p align="center">
  <img src="https://img.shields.io/badge/AlterX-User_Service-0F172A?style=for-the-badge" alt="AlterX User Service" />
</p>

<h1 align="center">User Service</h1>

<p align="center">
  <strong>Identity, Roles &amp; Profile Management for the AlterX Platform</strong>
</p>

<p align="center">
  <a href="https://git.io/typing-svg">
    <img src="https://readme-typing-svg.demolab.com?font=Fira+Code&weight=600&size=20&pause=1200&color=38BDF8&center=true&vCenter=true&width=650&lines=Hexagonal+Architecture+%26+CQRS;Keycloak-Backed+Identity+Lifecycle;Event-Driven+Outbox+%2B+Kafka;S3-Compatible+Object+Storage+for+Avatars;Self-Service+Profile%2C+Admin-Governed+Roles" alt="User Service Feature Stream" />
  </a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Spring_Boot-3.5.15-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot 3.5.15" />
  <img src="https://img.shields.io/badge/PostgreSQL-17-4169E1?style=flat-square&logo=postgresql&logoColor=white" alt="PostgreSQL" />
  <img src="https://img.shields.io/badge/Apache_Kafka-Outbox_Pattern-231F20?style=flat-square&logo=apachekafka&logoColor=white" alt="Kafka" />
  <img src="https://img.shields.io/badge/Keycloak-OIDC-4D4D4D?style=flat-square&logo=keycloak&logoColor=white" alt="Keycloak" />
  <img src="https://img.shields.io/badge/MinIO-S3_Compatible-C72E49?style=flat-square&logo=minio&logoColor=white" alt="MinIO" />
  <img src="https://img.shields.io/badge/License-Proprietary-475569?style=flat-square" alt="License" />
</p>

---

## Table of Contents

- [Overview](#overview)
- [Key Engineering Highlights](#key-engineering-highlights)
- [Technology Stack](#technology-stack)
- [System Architecture](#system-architecture)
  - [Hexagonal Layering](#hexagonal-layering)
  - [Repository Structure](#repository-structure)
  - [Cross-Service Communication](#cross-service-communication)
- [Domain Capabilities](#domain-capabilities)
- [Identity &amp; Authorization](#identity--authorization)
- [Profile Pictures — Object Storage](#profile-pictures--object-storage)
- [Observability](#observability)
- [Use Case Diagram](#use-case-diagram)
- [Local Development](#local-development)
- [Database &amp; Migrations](#database--migrations)
- [Testing](#testing)
- [API Documentation](#api-documentation)

---

## Overview

**User Service** is the identity and workforce-management backbone of the AlterX platform. It owns the full lifecycle of a user account — creation, profile updates, role assignment, soft/hard deletion — and keeps that state synchronized with **Keycloak**, the platform's identity provider. It is the system of record that every other AlterX microservice (`org-service`, `alterx-change-service`, `incident-service`) queries to resolve *who* is acting and *what* they are allowed to do.

The service is built as an isolated, framework-agnostic domain wrapped in thin infrastructure adapters — Hexagonal Architecture (Ports &amp; Adapters) combined with CQRS, so every use case is a small, independently testable vertical slice.

---

## Key Engineering Highlights

| Capability | Engineering Design | Business Value |
| :--- | :--- | :--- |
| **Framework-Free Domain** | The `User` aggregate has zero Spring/Jakarta/Lombok dependencies — pure Java, a Step Builder, and domain events | Business rules are testable in microseconds, independent of any framework upgrade |
| **CQRS Vertical Slices** | Every command/query is its own folder — controller, handler, ports, tests — under `features/` | New use cases ship without touching unrelated code; zero merge conflicts across features |
| **Transactional Outbox** | Domain events are written to an `outbox_events` table in the same transaction as the aggregate, then relayed to Kafka by a separate job | Guarantees at-least-once delivery — no dual-write inconsistency between the DB and the broker |
| **Self-Service Identity** | Profile picture upload/removal is owner-only, resolved from the JWT subject — never trusted from the URL alone | A user can only ever touch their own account, even without a dedicated role check |
| **Resilient Cross-Service Reads** | Feign + Resilience4j (circuit breaker, retry, rate limiter) wrap every call to `org-service` | A team-hierarchy lookup failure degrades gracefully instead of failing the whole request |
| **Clustered Scheduling** | ShedLock guards both the outbox relay and the hard-delete purge job | Safe to run N replicas — no duplicate Kafka publishes, no double identity-provider deletes |

---

## Technology Stack

| Domain | Technology | Version | Purpose |
| :--- | :--- | :--- | :--- |
| Language | Java | `21` | Records, pattern matching, virtual-thread-ready runtime |
| Framework | Spring Boot | `3.5.15` | Web, Data JPA, Validation, Actuator, OAuth2 Resource Server |
| Database | PostgreSQL | `17` | System of record for users, roles, outbox events |
| Migrations | Flyway | — | Versioned, forward-only schema evolution |
| Messaging | Apache Kafka | — | Outbox relay target — `user.notification-event.v1` |
| Identity Provider | Keycloak Admin Client | `26.0.9` | Account creation, role sync, enable/disable, email verification |
| Object Storage | MinIO client (S3 API) | `8.6.0` | Profile picture storage — S3-compatible, swaps to OCI Object Storage in production with zero code change |
| Query Generation | QueryDSL | — | Type-safe, composable predicates for `FilterUsers` |
| Mapping | MapStruct | `1.6.3` | Compile-time domain ⇄ JPA entity mapping |
| Resilience | Resilience4j + OpenFeign | — | Circuit breaker / retry / rate limiter around `org-service` calls |
| Clustering | ShedLock | `5.13.0` | Distributed lock for scheduled jobs across replicas |
| API Docs | springdoc-openapi | — | OpenAPI 3 + Swagger UI, OAuth2 Authorization Code flow |
| Logging | Logstash Logback Encoder | `7.4` | Structured JSON logs in every non-local profile |
| Testing | JUnit 5, Mockito, Testcontainers | — | Unit handlers in isolation, `@DataJpaTest` against real Postgres |

---

## System Architecture

### Hexagonal Layering

Every feature follows the same shape, so once you've read one, you've read them all:

```text
features/{commands|queries}/<use-case>/
├── adapter/
│   ├── in/web/          # REST controller — HTTP ⇄ command/query translation
│   └── out/             # JPA / Keycloak / storage adapters implementing an output port
├── application/
│   ├── <UseCase>Handler.java     # orchestration — no Spring, no SQL, no HTTP
│   ├── <UseCase>Command.java     # or ...Query.java — immutable input
│   └── port/{in,out}/            # interfaces the handler depends on
```

- **Domain layer** (`user/domain/`) — the `User` aggregate, value objects (`Email`, `PhoneNumber`, `ExternalAuthId`, …), domain events. No annotations from any framework.
- **Application layer** — one handler per use case, auto-registered as a Spring bean by `ApplicationLayerScannerConfig` (classpath scan by marker interface, not `@Service`) and auto-wrapped in a transaction by `TransactionalDecoratorProcessor`.
- **Adapter layer** — the only place that knows about Spring MVC, JPA, Keycloak, or MinIO.

### Repository Structure

```text
user-service/
├── src/main/java/org/dxc/userservice/
│   ├── config/                  # Security, Keycloak admin client, Kafka, scanner config
│   ├── shared/                  # Cross-feature ports (IFileStorage, IEventPublisher…), storage adapter,
│   │                             #   correlation-id filter, global exception handler
│   ├── user/
│   │   ├── domain/               # User aggregate, value objects, domain events — framework-free
│   │   ├── application/port/out/ # IIdentityProviderPort (Keycloak contract)
│   │   ├── adapter/out/identity/ # KeycloakIdentityProviderAdapter — the ONLY class that knows Keycloak
│   │   └── features/
│   │       ├── commands/         # create_user, update_user, delete_user, restore_user,
│   │       │                     #   assign_role, revoke_role, reset_password, import_users,
│   │       │                     #   set_profile_picture, remove_profile_picture …
│   │       ├── queries/          # filter_users, get_user_by_id, get_current_user,
│   │       │                     #   get_user_hierarchy, get_user_access_context, get_deleted_users …
│   │       └── scheduled/        # UserHardDeleteScheduler (ShedLock-guarded nightly purge)
│   └── outbox/                   # Transactional outbox relay to Kafka
├── src/main/resources/
│   ├── db/migration/              # Flyway (V1 … V9)
│   ├── application.yml            # Base config (env-var driven)
│   ├── application-local.yml      # Local defaults
│   └── logback-spring.xml         # JSON logs (prod) / colored console (local)
└── src/test/java/…                # Mirrors main — handler unit tests + @DataJpaTest integration tests
```

### Cross-Service Communication

```mermaid
graph LR
    UI[alterx-ui] -->|JWT| GW[APISIX Gateway]
    GW --> US[user-service]
    US -->|Feign + Resilience4j| OS[org-service]
    OS -->|Feign| US
    CS[alterx-change-service] -->|GET /users/me,/access-context| GW
    IS[incident-service] -->|via change-service| CS
    US -->|Admin REST API| KC[(Keycloak)]
    US -->|Outbox → Kafka| KF[(Kafka)]
    US -->|SQL| DB[(PostgreSQL)]
    US -->|S3 API| OBJ[(MinIO / OCI Object Storage)]
```

`user-service` is a Feign **client** of `org-service` (team hierarchy, campus resolution) and a Feign **server** for both `org-service` and `alterx-change-service`, which call back into it for user lookups and access-context validation.

---

## Domain Capabilities

| Group | Use Cases |
| :--- | :--- |
| **Lifecycle** | Create, update, activate, deactivate, soft-delete, restore, bulk CSV import |
| **Roles** | Assign / revoke realm roles (`ADMIN` is exclusive — cannot combine with any other role) |
| **Credentials** | Admin-triggered password reset email via Keycloak |
| **Profile Picture** | Owner-only set / remove, backed by S3-compatible object storage — see [below](#profile-pictures--object-storage) |
| **Read Models** | Filtered/paginated listing, get by id, current-session profile (`/me`), team hierarchy traversal, cross-service access-context, soft-deleted listing |
| **Housekeeping** | Nightly hard-delete purge of users past the soft-delete retention window — removes the DB row, the Keycloak identity, and the orphaned profile picture object |

---

## Identity &amp; Authorization

- **Resource Server** — every request carries a Keycloak-issued JWT, validated for signature, issuer, expiry, **and audience** (a token minted for `org-service` is rejected here, even if otherwise valid).
- **Role-Based Access Control** — `realm_access.roles` → `ROLE_*` Spring Security authorities, enforced with `@RolesAllowed` at the method level. No implicit trust: every admin endpoint states its required role in its own controller.
- **Self-Service Boundary** — profile-picture endpoints carry no role requirement at all; the handler resolves the caller's own user record from the JWT subject and rejects (403) any attempt to act on someone else's account.
- **Uniform Error Contract** — every failure, including an unauthenticated request (401), returns the same JSON shape:

```json
{
  "status": 401,
  "message": "Full authentication is required to access this resource.",
  "errors": null,
  "timestamp": "2026-01-01T00:00:00Z",
  "correlationId": "b6b1c2b0-....-...."
}
```

---

## Profile Pictures — Object Storage

Profile pictures reuse the same S3-compatible storage mechanism as `alterx-change-service`'s attachments:

- **Local dev**: MinIO. **Production**: OCI Object Storage — same client, zero code change (both speak the S3 API).
- The database never stores a usable URL — only an opaque storage key (`<uuid>/<filename>`). Every read response resolves that key into a **short-lived presigned URL** (15 minutes) at request time.
- The bucket is private by design — a raw object URL is unusable without a valid signature.
- `PUT /api/v1/users/{userId}/profile-picture` (multipart) and `DELETE /api/v1/users/{userId}/profile-picture` are **owner-only**, idempotent, and clean up the previous object on replace.
- The nightly hard-delete job removes the stored object as a best-effort step, after the Keycloak identity and the DB row — never on a reversible soft-delete.

---

## Observability

- **Structured JSON logs** in every profile except `local` (`logback-spring.xml`, Logstash encoder) — one JSON object per line, ready for ELK/Loki.
- **Request correlation** — `MdcCorrelationIdFilter` accepts or generates an `X-Correlation-ID`, threads it through SLF4J's MDC for the whole request, echoes it back in the response header, and logs a `HTTP {method} {path} completed status=… durationMs=…` summary line per request.
- Every error response (including 401/403/404/409/422/500) carries the same `correlationId`, so a support engineer can trace one client-visible error back to the exact log lines that produced it.

---

## Use Case Diagram

<p align="center">
  <img src="docs/assets/user_service_use_case.jpg" alt="User Service Use Case Diagram" width="100%" /> 
</p>

---

## Local Development

### Prerequisites
- JDK 21
- PostgreSQL 17 (or Docker)
- Apache Kafka (or Docker)
- A running Keycloak realm (see `.env.example` for the expected client/realm shape)
- MinIO (or any S3-compatible endpoint) for profile-picture uploads

### Configuration

```bash
cp .env.example .env
# then adjust DB / Kafka / Keycloak / object-storage values
```

### Running locally

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

The service starts on **`http://localhost:8082`**.

---

## Database &amp; Migrations

Schema evolves exclusively through Flyway migrations in `src/main/resources/db/migration`. Never edit a shipped migration — add a new `V{n}__description.sql`. `spring.jpa.hibernate.ddl-auto` is `validate`: Hibernate checks the schema matches the entities but never generates DDL itself.

---

## Testing

```bash
./mvnw test
```

- **Handler tests** — plain Mockito unit tests, no Spring context, sub-second.
- **Controller tests** — `@WebMvcTest` slices with a mocked handler bean, real Spring Security filter chain (so 401/403 behavior is genuinely exercised).
- **Repository tests** — `@DataJpaTest` against a real Testcontainers PostgreSQL instance.

---

## API Documentation

Once running, the full OpenAPI 3 contract is available at:

- Swagger UI — `http://localhost:8082/swagger-ui.html`
- Raw spec — `http://localhost:8082/api-docs`
