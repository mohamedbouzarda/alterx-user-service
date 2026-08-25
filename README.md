# user-service

User identity microservice for the **AlterX** platform — manages user accounts, roles, and lifecycle (activation, deactivation, soft delete) through a hexagonal, CQRS-based Spring Boot API, backed by Keycloak for authentication.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)
![Maven](https://img.shields.io/badge/build-Maven-blue)

## Table of Contents

- [Features](#features)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
- [Usage](#usage)
- [Configuration](#configuration)
- [API Reference](#api-reference)
- [Running Tests](#running-tests)
- [Project Structure](#project-structure)
- [Contributing](#contributing)
- [License](#license)

## Features

- **Full user lifecycle** — create, update, activate/deactivate, soft-delete, restore, and hard-delete (scheduled) users, with role assignment/revocation.
- **Hexagonal architecture (Ports & Adapters) + CQRS** — every feature is a self-contained vertical slice (`domain / application / adapter/in / adapter/out`), with commands and queries fully separated.
- **Keycloak-backed identity** — user accounts are provisioned in Keycloak via its Admin REST API; JWT bearer auth validates every request against the `alterx` realm.
- **Bulk user import** — upload a `.csv` or `.json` file to create many users in one request (capped at `user-import.max-rows`).
- **Account lifecycle emails via Kafka** — this service consumes its own `USER_CREATED` and `PASSWORD_RESET_REQUESTED` events from `user.notification-event.v1` to trigger Keycloak required actions.
- **Domain events over Kafka via the transactional Outbox pattern** — state changes and an outbox record commit atomically. A scheduled relay publishes the record to `user.notification-event.v1` with an `eventType` header, so downstream services can consume only the event types they own.
- **Inter-service integration** — a Feign client (with Resilience4j circuit breaker, retry, and rate limiter) calls `org-service` to resolve team/department/campus hierarchy for a user.
- **Typed, filterable queries** — QueryDSL-backed filtering and pagination on every list endpoint.
- **OpenAPI/Swagger UI** with OAuth2 PKCE login for interactive testing.
- **Observability** — Actuator health/info + Prometheus metrics, with tracing sampling enabled.

## Prerequisites

| Tool | Version |
|---|---|
| Java (JDK) | 21 |
| Maven | 3.9+ (or use the bundled `./mvnw`) |
| Docker Compose | for the shared AlterX local platform environment |

## Installation

```bash
# 1. Clone the repository
git clone <repository-url>
cd user-service

# 2. Copy environment variables
cp .env.example .env
# adjust DB_*/KEYCLOAK_* values in .env if needed

# 3. Start the shared local platform environment from the sibling repository
cd ../alterx-platform/local
docker compose up -d
cd ../../alterx-user-service

# 4. Build the project
./mvnw clean install
```

## Usage

The Spring Boot application runs outside Docker, against the shared local platform environment.

```bash
./mvnw spring-boot:run
```

The API is served on **http://localhost:8082**.

### Minimal example — create a user and fetch it back

```bash
# Create a user (requires an ADMIN JWT — see Configuration)
curl -X POST http://localhost:8082/api/v1/users \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"firstName": "Fatima", "lastName": "Ait Talebali", "email": "fatima@alterx.local"}'

# Fetch a user by email
curl "http://localhost:8082/api/v1/users/by-email?email=fatima@alterx.local" \
  -H "Authorization: Bearer $TOKEN"
```

### Bulk import example

```bash
curl -X POST http://localhost:8082/api/v1/users/import \
  -H "Authorization: Bearer $TOKEN" \
  -F "file=@users.csv"
```

### Interactive testing via Swagger UI

Open **http://localhost:8082/swagger-ui.html**, click **Authorize**, and log in through the `swagger-ui` OAuth2/PKCE client configured in the Keycloak realm.

## Configuration

All configuration is externalized via environment variables (see `src/main/resources/application.yml`).

| Variable | Description | Default |
|---|---|---|
| `DB_HOST` | PostgreSQL host | — (required) |
| `DB_PORT` | PostgreSQL port | — (required) |
| `DB_NAME` | PostgreSQL database name | — (required) |
| `DB_USER` | PostgreSQL login role | — (required) |
| `DB_PASSWORD` | PostgreSQL password | — (required) |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka broker address | — (required) |
| `KEYCLOAK_ISSUER_URI` | Keycloak realm issuer URI (JWT validation) | — (required) |
| `KEYCLOAK_BASE_URL` | Keycloak base URL (Admin API calls) | — (required) |
| `KEYCLOAK_REALM` | Keycloak realm name | — (required, `alterx`) |
| `KEYCLOAK_USER_SERVICE_CLIENT_ID` | Keycloak client ID used for Admin API calls | — (required, `user-service`) |
| `KEYCLOAK_USER_SERVICE_CLIENT_SECRET` | Secret for the above client | — (required) |
| `ORG_SERVICE_URL` | Base URL of `org-service` (Feign client) | `http://localhost:8083` |

The shared local platform's [local README](https://github.com/pfe-2026-org/alterx-platform/blob/main/local/README.md) documents its service URLs and operational commands.

## API Reference

All endpoints are prefixed with `/api/v1/users` and require the `ADMIN` role. Full interactive documentation is available at `/swagger-ui.html` once the app is running.

| Method | Path | Description |
|---|---|---|
| `POST` | `/` | Create a user |
| `PUT` | `/{id}` | Update a user |
| `DELETE` | `/{id}` | Soft-delete a user |
| `PUT` | `/{id}/restore` | Restore a soft-deleted user |
| `PATCH` | `/{id}/activate` | Activate a user |
| `PATCH` | `/{id}/deactivate` | Deactivate a user |
| `POST` | `/{id}/reset-password` | Trigger a password reset |
| `POST` | `/{id}/roles` | Assign a role |
| `DELETE` | `/{id}/roles/{role}` | Revoke a role |
| `POST` | `/import` | Bulk-create users from a `.csv`/`.json` file |
| `GET` | `/` | Filter users (paginated) |
| `GET` | `/deleted` | List soft-deleted users |
| `GET` | `/{id}` | Get a user by ID |
| `GET` | `/{id}/hierarchy` | Get a user's org hierarchy (team → department → campus → …) |
| `GET` | `/by-email` | Get a user by email |
| `GET` | `/by-role/{role}` | List users by role |
| `GET` | `/by-team-ids` | List users belonging to any of the given teams |

## Running Tests

```bash
./mvnw test
```

Tests cover domain entities/value objects (`UserTest`, `EmailTest`, `BirthdayTest`, `FirstNameTest`, `LastNameTest`, `PhoneNumberTest`, `ExternalAuthIdTest`, `TeamIdTest`) and application handlers/controllers for each feature slice, using JUnit 5, Mockito, and Spring MVC Test.

## Project Structure

```
user-service/
├── src/main/java/org/dxc/userservice/
│   ├── user/
│   │   ├── domain/              # framework-free entities & value objects
│   │   └── features/
│   │       ├── commands/        # create_user, update_user, activate_user,
│   │       │                    # deactivate_user, delete_user, restore_user,
│   │       │                    # assign_role, revoke_role, reset_password,
│   │       │                    # import_users, send_account_action_email
│   │       └── queries/         # filter_users, get_user_by_id, get_user_by_email,
│   │                            # get_user_hierarchy, get_users_by_role,
│   │                            # get_users_by_team_ids, get_deleted_users
│   │           └── <feature>/
│   │               ├── application/      # command/query handlers + ports
│   │               └── adapter/
│   │                   ├── in/web/       # REST controllers
│   │                   ├── in/messaging/ # Kafka consumers
│   │                   └── out/persistence/  # JPA/QueryDSL adapters
│   ├── outbox/                   # transactional outbox domain, relay, persistence, and retention
│   └── shared/                   # cross-cutting config, security, and Feign clients
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/             # Flyway migrations (V1 → V8)
├── src/test/java/                # mirrors main structure
├── scripts/semgrep.sh            # pinned local and CI Semgrep command
└── Dockerfile                    # layered, non-root runtime image
```

Each feature slice follows a consistent hexagonal layout: a pure `domain` layer, an `application` layer exposing input/output ports, and `adapter` implementations for web, messaging, and persistence.

## Contributing

No `CONTRIBUTING.md` is defined yet. If you're working on this repository, follow the existing package-per-feature structure and keep the domain layer free of framework dependencies.

## License

No license file is currently included in this repository.
