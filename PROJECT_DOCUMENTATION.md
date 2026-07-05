# ReleaseFlow — Project Documentation

> Enterprise Automated Release Management Platform — deploy, monitor, roll back,
> and audit your software releases with full role-based workflow automation.

---

## Table of Contents

1. [Project Overview](#1-project-overview)
2. [Features](#2-features)
3. [Tech Stack](#3-tech-stack)
4. [Architecture](#4-architecture)
5. [Database Design](#5-database-design)
6. [API Reference](#6-api-reference)
7. [Security](#7-security)
8. [Deployment](#8-deployment)
9. [Project Structure](#9-project-structure)
10. [Testing](#10-testing)
11. [Configuration Reference](#11-configuration-reference)

---

## 1. Project Overview

**ReleaseFlow** is a multi-tenant, full-stack release management platform that
orchestrates software deployments across `DEV` / `STAGING` / `PROD`
environments. It models the full deployment lifecycle (pending → in progress →
success/failed → optional rolled-back), enforces strict role-based access
control inside each tenant organization, and writes an append-only audit trail
of every meaningful action.

The system is built as a single Spring Boot REST API with a React + TypeScript
single-page frontend. It is designed to be:

- **Multi-tenant** — every user, environment, deployment, and audit record is
  scoped to an `Organization`. Tenant isolation is enforced at the service
  layer using the authenticated principal's organization id.
- **Stateless** — JWT-based authentication. No server-side sessions; horizontal
  scale only requires a shared database.
- **Auditable** — every significant action (login, deployment trigger, status
  change, rollback, user CRUD) is logged with actor, target, IP, and metadata.
- **Container-friendly** — multi-stage Docker builds for backend and frontend,
  ready to deploy to Railway, Render, Netlify, Vercel, or any other Docker host.

### Primary use cases

- Track and trigger deployments to multiple environments from a unified UI.
- Restrict who can deploy to production via role-based permissions.
- Roll back a failed or regressed release to a previous good version.
- Observe deployment health: success rate, average duration, recent failures.
- Investigate incidents using the audit trail.

---

## 2. Features

### Authentication and team management
- Self-service organization sign-up. The first user becomes that org's `ADMIN`.
- Email + password login issuing short-lived access tokens and longer-lived
  refresh tokens.
- Refresh-token rotation endpoint for transparent re-auth.
- Tenant-scoped team management: list, create, change role, activate or
  deactivate, and delete users (`ADMIN` only for write operations).
- Three roles (`ADMIN`, `DEVELOPER`, `VIEWER`) with method-level enforcement
  via `@PreAuthorize`.

### Environments
- Create `DEV`, `STAGING`, or `PROD` environments per organization.
- Track health status: `HEALTHY`, `DEGRADED`, `DOWN`.
- Optional endpoint URL for each environment.
- Filter and paginate by type and status.
- Unique environment name per organization (DB-enforced).

### Deployments
- Trigger deployments to a target environment with service name, version,
  commit SHA, and free-form notes.
- Status lifecycle with strict transitions:
  ```
  PENDING -> IN_PROGRESS
  IN_PROGRESS -> SUCCESS | FAILED
  SUCCESS | FAILED -> ROLLED_BACK
  ```
- Persisted timing — `startedAt`, `completedAt`, `durationMs` — populated on
  terminal transitions.
- Filter and paginate by environment and status.
- Self-referential rollback: `rollback_of_id` links a rollback record to its
  origin deployment.
- Aggregate stats endpoint: total count, success rate, average duration,
  counts by status, and recent failures.

### Audit
- Append-only log of every significant action (`USER_REGISTERED`,
  `USER_LOGGED_IN`, `DEPLOY_TRIGGERED`, `DEPLOY_STATUS_CHANGED`,
  `DEPLOY_SUCCEEDED`, `DEPLOY_FAILED`, `ROLLBACK_TRIGGERED`,
  `ENVIRONMENT_CREATED`, etc.).
- Each entry stores actor, target type and id, IP address, and a JSON metadata
  blob.
- Searchable and paginated read-only API, restricted to `ADMIN`.

### Frontend
- Marketing landing page with hero, feature highlights, workflow diagram, and
  CTA.
- Auth flow: register, login, persistent token storage, automatic redirect
  for guest-only and protected routes.
- Authenticated app shell with collapsible sidebar, top bar, and theme toggle
  (light / dark).
- Pages: Dashboard (stats and pie charts), Deployments, Environments, Team
  (`ADMIN` only), Audit (`ADMIN` only).
- shadcn-style UI primitives built on Radix, animated with Framer Motion,
  charts via Recharts.

### Operations
- OpenAPI 3 spec and Swagger UI with grouped tabs (`auth`, `core`, `audit`)
  and a `bearerAuth` security scheme so you can authorize and exercise the API
  directly in the browser.
- Standardized JSON error envelope across all endpoints, with per-field
  validation messages on `400` responses.
- Stateless CORS configuration with sensible defaults for local dev plus
  `*.up.railway.app`, `*.vercel.app`, `*.netlify.app`.
- Containerized backend (JRE) and frontend (Nginx) images, both running as
  non-root.

---

## 3. Tech Stack

### Backend

| Concern              | Choice                                                  |
|----------------------|---------------------------------------------------------|
| Language / runtime   | Java 17 (Temurin)                                       |
| Framework            | Spring Boot 3.2.5                                       |
| HTTP / validation    | `spring-boot-starter-web`, `spring-boot-starter-validation` |
| Persistence          | Spring Data JPA + Hibernate                             |
| Database (prod)      | MySQL 8 (`mysql-connector-j`)                           |
| Database (tests)     | H2 in-memory                                            |
| Connection pool      | HikariCP                                                |
| Security             | `spring-boot-starter-security`, JJWT 0.12.5 (HS256)     |
| Password hashing     | BCrypt                                                  |
| API documentation    | springdoc-openapi 2.5 (Swagger UI)                      |
| Build               | Maven 3.9 (with `mvnw` wrapper)                          |
| Boilerplate          | Lombok 1.18                                             |
| Tests                | JUnit 5, Mockito, AssertJ, Spring Security Test         |

### Frontend

| Concern              | Choice                                                  |
|----------------------|---------------------------------------------------------|
| Language             | TypeScript 5.6                                          |
| UI library           | React 18                                                |
| Build tool           | Vite 5                                                  |
| Styling              | Tailwind CSS 3 + tailwindcss-animate                    |
| UI primitives        | Radix UI (Dialog, Dropdown, Select, Label, Tooltip, Slot) |
| Component pattern    | shadcn-style (cva + tailwind-merge + clsx)              |
| Routing              | react-router-dom 6 (HashRouter for static hosting)      |
| HTTP client          | axios                                                   |
| Animation            | Framer Motion                                           |
| Charts               | Recharts                                                |
| Icons                | lucide-react                                            |
| Date utilities       | date-fns                                                |

### Infrastructure / DevOps

- Docker (multi-stage) for both backend and frontend.
- Nginx for serving the SPA with SPA-aware routing fallback.
- Railway for managed hosting (config in `railway.toml`); also configured for
  Netlify (`netlify.toml`) and Render (`render.yaml`).
- Procfile for Heroku-style platforms.

---

## 4. Architecture

### High-level

```
+-----------------------------+        HTTPS / JSON       +-----------------------------+
|  React SPA (Vite + Nginx)   |  <----------------------> |  Spring Boot REST API       |
|  - HashRouter               |       Bearer JWT          |  - Stateless, JWT-secured   |
|  - Auth context             |                            |  - @PreAuthorize RBAC       |
|  - axios interceptor        |                            |  - Tenant-scoped services   |
+-----------------------------+                            +--------------+--------------+
                                                                          |
                                                                          | JPA / JDBC
                                                                          v
                                                              +-----------+-----------+
                                                              |     MySQL 8           |
                                                              |  (releaseflow schema) |
                                                              +-----------------------+
```

### Backend layering

```
controller (REST + @PreAuthorize)
    |
    v
service (interface)  <- transactional boundary
    |
    v
service.impl  -----> repository (Spring Data JPA)
    |                       |
    |                       v
    |               JPA entities (model)
    |
    +----> util.AuditLogger ----> AuditRepository
    |
    +----> security.CurrentUserProvider  (resolves principal -> userId, orgId)
```

Key conventions:

- **Controllers** are thin: they validate input via `@Valid`, enforce role
  checks via `@PreAuthorize`, and return DTOs only (never JPA entities).
- **Services** are the transactional boundary. They enforce tenant isolation
  by always scoping queries to the current user's organization id via
  `CurrentUserProvider`.
- **Repositories** are Spring Data JPA interfaces. Mapping between entities
  and DTOs lives in dedicated mapper classes under `util/`.
- **Auditing** is invoked from the service layer at the moment a domain
  change is committed. The audit log is written in the same transaction.
- **Errors** flow through `GlobalExceptionHandler` and are normalized into the
  `ApiError` envelope.

### Request flow (authenticated call)

1. Browser sends `Authorization: Bearer <jwt>` to a `/api/**` endpoint.
2. `JwtAuthenticationFilter` extracts and validates the token, rejects
   non-access tokens, and resolves the user via `CustomUserDetailsService`.
3. Spring Security populates the `SecurityContext` with a `UserPrincipal`.
4. The route is matched by `SecurityFilterChain`; method-level
   `@PreAuthorize` checks the role.
5. The controller invokes the service, which reads the current user's
   organization id from `CurrentUserProvider` and applies it to every query.
6. The service calls `AuditLogger` for any state-changing action.
7. The controller returns a DTO; Spring serializes it to JSON.

### Frontend architecture

- `App.tsx` defines the route tree wrapped in `ThemeProvider`, `ToastProvider`,
  and `AuthProvider`.
- `RequireAuth` and `RequireRole` are route guards.
- `lib/api.ts` is a single axios instance with an interceptor that attaches
  the access token and refreshes on 401.
- `lib/token-store.ts` persists `accessToken`, `refreshToken`, and `user`
  under the `releaseflow.*` namespace, with a one-time migration from a
  legacy `miniarm.*` namespace.

---

## 5. Database Design

All entities extend `BaseEntity`, which provides:

- `id` — `CHAR(36)` UUID, primary key, generated by Hibernate's `@UuidGenerator`.
- `created_at`, `updated_at` — populated by Spring Data JPA auditing.

### Entity-relationship diagram

```
        +------------------+
        |  organizations   |
        +------------------+
        | id (PK)          |
        | name             |
        | slug (UQ)        |
        | plan             |
        | status           |
        +------------------+
            ^      ^      ^
            |      |      |
   1..*     |      | 1..*
    +-------+      +-------+
    |                      |
+-----------+        +--------------+
|  users    |        | environments |
+-----------+        +--------------+
| id (PK)   |        | id (PK)      |
| full_name |        | name         |
| email     |        | type         |
| password_ |        | status       |
|   hash    |        | endpoint_url |
| role      |        | org_id (FK)  |
| enabled   |        +------+-------+
| org_id(FK)|               |
+-----+-----+               | 1..*
      |                     v
      |         +----------------------+
      | 1..*    | deployment_requests  |
      +-------> +----------------------+
                | id (PK)              |
                | service_name         |
                | version              |
                | commit_sha           |
                | notes                |
                | status               |
                | started_at           |
                | completed_at         |
                | duration_ms          |
                | rollback_of_id (FK,  |
                |    self-reference)   |
                | org_id (FK)          |
                | environment_id (FK)  |
                | triggered_by (FK)    |
                +----------+-----------+
                           |
                           v
                +----------------------+
                |     audit_logs       |
                +----------------------+
                | id (PK)              |
                | action               |
                | target_type          |
                | target_id            |
                | metadata (JSON-ish)  |
                | ip_address           |
                | org_id (FK)          |
                | user_id (FK)         |
                +----------------------+
```

### Tables

#### `organizations`
| Column      | Type           | Notes                                         |
|-------------|----------------|-----------------------------------------------|
| `id`        | `CHAR(36)`     | UUID, PK                                      |
| `name`      | `VARCHAR(120)` | Display name                                  |
| `slug`      | `VARCHAR(64)`  | URL-safe, **unique** (`uk_org_slug`)          |
| `plan`      | `VARCHAR(24)`  | `FREE` / `PRO` / `ENTERPRISE`                 |
| `status`    | `VARCHAR(24)`  | `ACTIVE` / `SUSPENDED` / `DELETED`            |
| `created_at`, `updated_at` | `TIMESTAMP` | auditing                       |

Indexes: `idx_org_status`, `idx_org_slug`.

#### `users`
| Column            | Type           | Notes                                  |
|-------------------|----------------|----------------------------------------|
| `id`              | `CHAR(36)`     | PK                                     |
| `full_name`       | `VARCHAR(80)`  |                                        |
| `email`           | `VARCHAR(160)` | Unique within an org                   |
| `password_hash`   | `VARCHAR(100)` | BCrypt; never returned to clients      |
| `role`            | `VARCHAR(24)`  | `ADMIN` / `DEVELOPER` / `VIEWER`       |
| `enabled`         | `BOOLEAN`      | Soft-disable without deletion          |
| `organization_id` | `CHAR(36)`     | FK → `organizations.id`                |

Constraints: unique `(email, organization_id)` (`uk_user_email_org`).
Indexes: `idx_user_email`, `idx_user_org`, `idx_user_role`.

> Same email may exist in two different organizations. Look-up during
> authentication is therefore by `(email, organization)` or by id.

#### `environments`
| Column            | Type           | Notes                                  |
|-------------------|----------------|----------------------------------------|
| `id`              | `CHAR(36)`     | PK                                     |
| `name`            | `VARCHAR(80)`  | Unique per org (`uk_env_name_org`)     |
| `type`            | `VARCHAR(24)`  | `DEV` / `STAGING` / `PROD`             |
| `status`          | `VARCHAR(24)`  | `HEALTHY` / `DEGRADED` / `DOWN`        |
| `endpoint_url`    | `VARCHAR(255)` | Optional                               |
| `organization_id` | `CHAR(36)`     | FK → `organizations.id`                |

Indexes: `idx_env_org`, `idx_env_type`, `idx_env_status`.

#### `deployment_requests`
| Column                | Type           | Notes                                            |
|-----------------------|----------------|--------------------------------------------------|
| `id`                  | `CHAR(36)`     | PK                                               |
| `service_name`        | `VARCHAR(120)` |                                                  |
| `version`             | `VARCHAR(60)`  | Validated against `^[A-Za-z0-9._+\-]+$`          |
| `commit_sha`          | `VARCHAR(80)`  | Optional                                         |
| `notes`               | `VARCHAR(500)` | Optional                                         |
| `status`              | `VARCHAR(24)`  | `PENDING` / `IN_PROGRESS` / `SUCCESS` / `FAILED` / `ROLLED_BACK` |
| `started_at`          | `TIMESTAMP`    | Set when transitioning to `IN_PROGRESS`          |
| `completed_at`        | `TIMESTAMP`    | Set on terminal transition                       |
| `duration_ms`         | `BIGINT`       | Persisted for fast stats queries                 |
| `rollback_of_id`      | `CHAR(36)`     | Self-FK; non-null on rollback rows               |
| `organization_id`     | `CHAR(36)`     | FK                                               |
| `environment_id`      | `CHAR(36)`     | FK                                               |
| `triggered_by_user_id`| `CHAR(36)`     | FK to `users.id` (nullable)                      |

Indexes: `idx_dep_org`, `idx_dep_env`, `idx_dep_status`, `idx_dep_started`,
composite `idx_dep_org_status`.

State machine:

```
PENDING ───▶ IN_PROGRESS ───▶ SUCCESS ───┐
                       └───▶ FAILED ─────┤──▶ ROLLED_BACK
```

Disallowed transitions throw `InvalidDeploymentStateException`.

#### `audit_logs`
| Column            | Type           | Notes                                       |
|-------------------|----------------|---------------------------------------------|
| `id`              | `CHAR(36)`     | PK                                          |
| `action`          | `VARCHAR(40)`  | `AuditAction` enum                          |
| `target_type`     | `VARCHAR(60)`  | Loose pointer (e.g., `"deployment"`)        |
| `target_id`       | `CHAR(36)`     | Loose pointer (no FK by design)             |
| `metadata`        | `VARCHAR(1000)`| JSON snippet                                |
| `ip_address`      | `VARCHAR(45)`  | IPv4 or IPv6                                |
| `organization_id` | `CHAR(36)`     | FK                                          |
| `user_id`         | `CHAR(36)`     | FK; nullable for system events              |

Indexes: `idx_audit_org`, `idx_audit_user`, `idx_audit_action`,
composite `idx_audit_target` and `idx_audit_org_action`.

Audit logs are **append-only**. The application never updates or deletes
existing rows.

### Schema management

- Hibernate runs with `ddl-auto=update` in both default and `prod` profiles
  for now. The `DEPLOYMENT.md` note flags this as a temporary stance — switch
  to Flyway or Liquibase before storing real production data.

---

## 6. API Reference

Base path: `/api`. All non-public endpoints require an
`Authorization: Bearer <accessToken>` header.

OpenAPI:
- Swagger UI: `GET /swagger-ui.html`
- OpenAPI JSON: `GET /v3/api-docs`

The Swagger UI is grouped into three sections: `auth`, `core` (environments,
deployments, users), and `audit`.

### Standard error envelope

```json
{
  "timestamp": "2026-01-15T12:34:56Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/deployments",
  "fieldErrors": [
    { "field": "version", "rejectedValue": "1.0 beta", "message": "must match ..." }
  ]
}
```

### Auth — `/api/auth` (public)

| Method | Path                | Body                  | Response          | Description                                 |
|--------|---------------------|-----------------------|-------------------|---------------------------------------------|
| POST   | `/register`         | `RegisterRequest`     | `201 AuthResponse`| Create an organization and its first ADMIN  |
| POST   | `/login`            | `LoginRequest`        | `200 AuthResponse`| Exchange credentials for tokens             |
| POST   | `/refresh`          | `RefreshTokenRequest` | `200 AuthResponse`| Exchange a refresh token for a new access   |

`AuthResponse` carries `accessToken`, `refreshToken`, `tokenType` (`"Bearer"`),
`expiresInSeconds`, plus the user's id, name, email, role, and organization
id and slug.

### Deployments — `/api/deployments`

| Method | Path             | Auth roles               | Description                                          |
|--------|------------------|--------------------------|------------------------------------------------------|
| POST   | `/`              | `ADMIN`, `DEVELOPER`     | Trigger a new deployment                              |
| GET    | `/`              | all roles                | List with `environmentId`, `status`, pageable filters |
| GET    | `/stats`         | all roles                | Aggregate stats (counts, success rate, avg duration)  |
| GET    | `/{id}`          | all roles                | Fetch a single deployment                             |
| PUT    | `/{id}/status`   | `ADMIN`, `DEVELOPER`     | Transition lifecycle status                           |
| POST   | `/{id}/rollback` | `ADMIN`, `DEVELOPER`     | Roll back a `SUCCESS` or `FAILED` deployment          |

`DeploymentRequestDTO`:
```json
{
  "environmentId": "uuid",
  "serviceName": "checkout-svc",
  "version": "1.4.2",
  "commitSha": "abc123",
  "notes": "Hotfix for cart bug"
}
```

`DeploymentResponseDTO` mirrors the entity and includes timing, environment
name, triggering user id, and `rollbackOfId` (when applicable).

`DeploymentStatsResponseDTO`:
```json
{
  "total": 152,
  "successRate": 0.87,
  "averageDurationMs": 41200.0,
  "countsByStatus": { "SUCCESS": 132, "FAILED": 12, "IN_PROGRESS": 3, "PENDING": 1, "ROLLED_BACK": 4 },
  "recentFailures": [ /* up to N most recent failed deployments */ ]
}
```

### Environments — `/api/environments`

| Method | Path           | Auth roles               | Description                                       |
|--------|----------------|--------------------------|---------------------------------------------------|
| GET    | `/`            | all roles                | List with `type`, `status` filters and pagination |
| GET    | `/{id}`        | all roles                | Get one                                           |
| POST   | `/`            | `ADMIN`, `DEVELOPER`     | Create a new environment                          |
| PUT    | `/{id}/status` | `ADMIN`, `DEVELOPER`     | Update health status                              |
| DELETE | `/{id}`        | `ADMIN`                  | Delete an environment                             |

`EnvironmentRequest`:
```json
{
  "name": "prod-eu",
  "type": "PROD",
  "status": "HEALTHY",
  "endpointUrl": "https://api.eu.example.com"
}
```

### Users (team) — `/api/users`

| Method | Path            | Auth roles               | Description                            |
|--------|-----------------|--------------------------|----------------------------------------|
| GET    | `/`             | all roles                | List members in the caller's org       |
| POST   | `/`             | `ADMIN`                  | Add a member                            |
| PUT    | `/{id}/role`    | `ADMIN`                  | Change role                             |
| PUT    | `/{id}/status`  | `ADMIN`                  | Activate or deactivate                  |
| DELETE | `/{id}`         | `ADMIN`                  | Delete a member                         |

### Audit — `/api/audit`

| Method | Path | Auth roles | Description                                                     |
|--------|------|------------|-----------------------------------------------------------------|
| GET    | `/`  | `ADMIN`    | Search audit log; filter by `action`, `user_id`; paginated      |

### Pagination and sorting

Standard Spring Data parameters:

```
?page=0&size=20&sort=createdAt,DESC
```

Default page size is 20 (50 for users and audit). Default sort is
`createdAt DESC` (`createdAt ASC` for users).

---

## 7. Security

### Authentication
- **JWT (HS256)** issued and verified with a shared secret loaded from
  `releaseflow.jwt.secret` (env `JWT_SECRET`). The secret is base64-decoded
  when possible, otherwise used as raw bytes; if shorter than 32 bytes it is
  padded with a warning. **Always supply a 32+ byte (256+ bit) base64 secret in
  production** (`openssl rand -base64 64`).
- Two token types: `access` (short-lived, default **1 hour**) and `refresh`
  (long-lived, default **7 days**). Both expirations are env-configurable.
- Access tokens carry: `sub` (user id), `iss=releaseflow`, `iat`, `exp`,
  `role`, `orgId`, `email`, and `tokenType=access`.
- Refresh tokens carry only the subject and `tokenType=refresh`. They are
  rejected by `JwtAuthenticationFilter` so they cannot be used as access
  tokens.

### Authorization
- Role enum: `ADMIN`, `DEVELOPER`, `VIEWER`. Mapped to Spring Security
  authorities as `ROLE_<name>` via `UserPrincipal`.
- Method-level enforcement with `@PreAuthorize` on every protected controller
  method.
- Role matrix:

  | Capability                                | ADMIN | DEVELOPER | VIEWER |
  |-------------------------------------------|:-----:|:---------:|:------:|
  | View environments / deployments / stats   |   ✓   |     ✓     |   ✓    |
  | Create / update environments              |   ✓   |     ✓     |        |
  | Delete environments                       |   ✓   |           |        |
  | Trigger deployments / change status       |   ✓   |     ✓     |        |
  | Trigger rollback                          |   ✓   |     ✓     |        |
  | Manage team (create/update/delete users)  |   ✓   |           |        |
  | Read audit log                            |   ✓   |           |        |

### Tenant isolation
- Every service resolves the caller's organization id from
  `CurrentUserProvider` and adds it to repository queries. Cross-tenant access
  raises `UnauthorizedEnvironmentAccessException` (HTTP 403).

### Password handling
- Passwords hashed with **BCrypt** (Spring Security default cost). The
  `password_hash` column is excluded from the `User` entity's `toString` and
  is never present in any DTO.

### CORS
- Stateless CORS configured in `SecurityConfig.corsConfigurationSource()`.
- Default allowed origin patterns: `http://localhost:5173`,
  `http://localhost:3000`, `http://localhost:4173`,
  `https://*.up.railway.app`, `https://*.vercel.app`,
  `https://*.netlify.app`.
- Override via `RELEASEFLOW_CORS_ORIGINS` (comma-separated) for any extra
  custom domains.
- Allowed methods: `GET, POST, PUT, PATCH, DELETE, OPTIONS`. Credentials
  enabled.

### Other security posture
- **CSRF disabled** because the API is stateless and consumed only with bearer
  tokens (no cookies).
- **Stateless session** policy: no `JSESSIONID`, no server-side state.
- **`spring.jpa.open-in-view=false`** to avoid lazy loading outside
  transactions.
- **`spring.web.resources.add-mappings=false`** plus
  `spring.mvc.throw-exception-if-no-handler-found=true` so unknown paths return
  a real 404 (instead of the static-resource fallback).
- All write operations go through the audit logger, including authentication
  events.
- Containers run as non-root users (`app` for the JRE image, the default
  `nginx` user for the SPA image).
- A custom `RestAuthenticationEntryPoint` returns a JSON `ApiError` for
  unauthenticated requests instead of redirecting to a login page.

### Threats explicitly mitigated
- Tenant data leakage — service-layer org-scoping and `@PreAuthorize`.
- Privilege escalation — all `ADMIN`-only operations gated at the method
  level.
- Token replay across types — `tokenType` claim required on access tokens.
- Weak JWT secrets — runtime warning if shorter than 256 bits.
- Verbose error leakage — `GlobalExceptionHandler` returns sanitized,
  uniform `ApiError` payloads.

---

## 8. Deployment

ReleaseFlow ships with a multi-stage backend Dockerfile, a multi-stage
frontend Dockerfile, and platform configs for Railway, Netlify, Render, and
Heroku-style platforms (Procfile).

### Backend container

`Dockerfile` at the repo root:

- **Build stage** uses `maven:3.9.6-eclipse-temurin-17`, copies `pom.xml`
  first to cache dependency resolution, then builds the fat jar
  (`releaseflow.jar`).
- **Runtime stage** uses `eclipse-temurin:17-jre-jammy`, creates a non-root
  `app` user, copies the jar, exposes `8080`, sets
  `SPRING_PROFILES_ACTIVE=prod`, and runs
  `java -jar /app/app.jar --server.port=${PORT}`.

Build and run locally:

```bash
docker build -t releaseflow:local .
docker run --rm -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_URL="jdbc:mysql://host.docker.internal:3306/releaseflow?useSSL=false&serverTimezone=UTC" \
  -e DB_USERNAME=root \
  -e DB_PASSWORD=secret \
  -e JWT_SECRET="$(openssl rand -base64 64)" \
  releaseflow:local
```

### Frontend container

`frontend/Dockerfile`:

- **Build stage** runs `npm ci` and `npm run build` on `node:22-alpine`.
  Accepts `VITE_API_BASE_URL` as a build arg so the SPA bakes in the right
  API origin.
- **Runtime stage** is `nginx:1.27-alpine` serving `/usr/share/nginx/html`.
  `nginx.conf` is templated — Railway-injected `$PORT` substitutes at
  container start. SPA-aware fallback (`try_files $uri $uri/ /index.html`)
  ensures React Router works for any path.

### Railway

`railway.toml` pins:

```toml
[build]
builder = "dockerfile"
dockerfilePath = "Dockerfile"

[deploy]
healthcheckPath = "/v3/api-docs"
healthcheckTimeout = 30
restartPolicyType = "ON_FAILURE"
restartPolicyMaxRetries = 5
numReplicas = 1
```

Provision a managed MySQL plugin in the Railway UI, then set service variables:

| Variable                  | Required | Source / Notes                            |
|---------------------------|:--------:|-------------------------------------------|
| `SPRING_PROFILES_ACTIVE`  |    ✓     | `prod`                                    |
| `DB_URL`                  |    ✓     | JDBC URL built from MySQL plugin vars     |
| `DB_USERNAME`             |    ✓     | `${MYSQLUSER}`                            |
| `DB_PASSWORD`             |    ✓     | `${MYSQLPASSWORD}`                        |
| `JWT_SECRET`              |    ✓     | `openssl rand -base64 64`                 |
| `JWT_ACCESS_EXP`          |          | default 3,600,000 (1h)                    |
| `JWT_REFRESH_EXP`         |          | default 604,800,000 (7d)                  |
| `OPENAPI_SERVER_URL`      |          | public URL of the deployed service        |
| `RELEASEFLOW_CORS_ORIGINS`|          | extra origins (custom domains, SPA host)  |
| `PORT`                    | auto     | injected by Railway, do not override      |

Deploy:

```bash
railway login
railway init
railway link
railway up
```

After deploy, sanity-check:

```bash
# 1. Register the first organization + admin
curl -X POST https://<your-app>.up.railway.app/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
        "fullName": "Ada Lovelace",
        "email": "ada@releaseflow.test",
        "password": "supersecret123",
        "organizationName": "Acme",
        "organizationSlug": "acme"
      }'

# 2. Use the access token against a protected route
curl https://<your-app>.up.railway.app/api/environments \
  -H "Authorization: Bearer $TOKEN"
```

### Other targets

- **Netlify** — `frontend/netlify.toml` configures a Vite static build with
  SPA redirects (`public/_redirects`).
- **Render** — `frontend/render.yaml` defines a static site service.
- **Heroku-style** — `Procfile` (`web: java -jar target/releaseflow.jar`) lets
  buildpack-based platforms run the API.
- **Vercel** — Use the SPA build artifact; set `VITE_API_BASE_URL` to the
  public API URL during the build.

### Operations notes

- The runtime container runs as a non-root user.
- JVM flag recommendation: `-XX:MaxRAMPercentage=75` so heap sizing follows
  the container's memory limit.
- Hibernate `ddl-auto=update` is fine for the demo; switch to **Flyway** or
  **Liquibase** before holding real production data.
- Swagger UI is reachable in prod at `/swagger-ui.html`. Lock it down behind
  an admin guard or VPN once the API is exposed publicly.
- Logs are emitted to stdout; Railway surfaces them in the service's Logs
  tab.

---

## 9. Project Structure

```
miniarm/                         # repo root
├── pom.xml                      # Maven build (artifactId: releaseflow)
├── Dockerfile                   # backend multi-stage image
├── railway.toml                 # Railway deploy config
├── Procfile                     # heroku-style platforms
├── DEPLOYMENT.md                # deploy walkthrough
├── README.md                    # quick-start
├── .env.example                 # env-var template
├── src/main/java/com/miniarm/   # Java packages (kept stable for source compat)
│   ├── MiniArmApplication.java
│   ├── config/                  # SecurityConfig, OpenApiConfig, JwtProperties, AppConfig
│   ├── controller/              # AuthController, DeploymentController, EnvironmentController, UserController, AuditController
│   ├── dto/
│   │   ├── request/             # *Request records (validated input)
│   │   └── response/            # *Response records, ApiError
│   ├── exception/               # GlobalExceptionHandler + domain exceptions
│   ├── model/
│   │   ├── BaseEntity.java
│   │   ├── Organization.java, User.java, Environment.java,
│   │   ├── DeploymentRequest.java, AuditLog.java
│   │   └── enums/               # Role, DeploymentStatus, EnvironmentType, EnvironmentStatus, OrganizationPlan, OrganizationStatus, AuditAction
│   ├── repository/              # Spring Data JPA repositories
│   ├── security/                # JwtUtil, JwtAuthenticationFilter, UserPrincipal, CurrentUserProvider, CustomUserDetailsService
│   ├── service/                 # service interfaces
│   │   └── impl/                # service implementations
│   └── util/                    # mappers + AuditLogger
├── src/main/resources/
│   ├── application.properties        # default profile (local MySQL)
│   └── application-prod.properties   # Railway prod profile
├── src/test/java/com/miniarm/        # JUnit 5 + Mockito service-layer tests
└── frontend/                          # React + TypeScript + Vite + Tailwind SPA
    ├── package.json
    ├── Dockerfile, nginx.conf
    ├── netlify.toml, render.yaml, railway.toml
    └── src/
        ├── App.tsx, main.tsx, index.css
        ├── components/
        │   ├── ui/             # shadcn-style primitives (button, card, dialog, ...)
        │   ├── layout/         # app-shell, sidebar, topbar
        │   ├── landing/        # hero, features, workflow, cta, footer
        │   └── ...             # pipeline-card, stat-card, deployment-pie, etc.
        ├── lib/                # api, auth-context, theme-context, token-store, types, utils
        └── pages/              # landing, login, register, dashboard, deployments, environments, team, audit
```

> The Java root package is intentionally kept as `com.miniarm.*` for source
> stability across the rebrand. Everything user-facing — Maven artifact name,
> JWT issuer, Spring property prefix (`releaseflow.*`), Swagger metadata, and
> frontend storage keys — is `releaseflow`.

---

## 10. Testing

### Backend
Run the suite:

```powershell
./mvnw test
```

- 26 service-layer unit tests using JUnit 5, Mockito, and AssertJ.
- Cover authentication (`AuthServiceImplTest`), deployment lifecycle and state
  transitions plus rollback (`DeploymentServiceImplTest`), and environment
  CRUD with tenant isolation (`EnvironmentServiceImplTest`).
- Tests run against H2 in-memory (test-scope dependency) with an isolated
  `application.properties` under `src/test/resources`.
- Test fixtures live in `support/TestFixtures.java`.

### Frontend
- `npm run lint` runs ESLint.
- `npm run build` performs `tsc -b` then `vite build` — TypeScript errors
  fail the build.

---

## 11. Configuration Reference

All backend settings use the `releaseflow.*` namespace plus standard Spring
keys. Override via env vars; defaults work for local dev.

| Variable                  | Default                                                                                            | Notes                                            |
|---------------------------|----------------------------------------------------------------------------------------------------|--------------------------------------------------|
| `PORT`                    | `8080`                                                                                             | Port the JVM binds                                |
| `DB_URL`                  | `jdbc:mysql://localhost:3306/releaseflow?useSSL=false&serverTimezone=UTC&...`                      | JDBC URL                                          |
| `DB_USERNAME`             | `root`                                                                                             |                                                  |
| `DB_PASSWORD`             | *(empty — must override)*                                                                          | Provide via env or local `.env`                   |
| `JWT_SECRET`              | insecure dev default in `application.properties`                                                   | **Must override** in prod (`openssl rand -base64 64`) |
| `JWT_ACCESS_EXP`          | `3600000` (1h)                                                                                     | ms                                                |
| `JWT_REFRESH_EXP`         | `604800000` (7d)                                                                                   | ms                                                |
| `OPENAPI_SERVER_URL`      | `http://localhost:8080`                                                                            | Public URL of deployed API                        |
| `RELEASEFLOW_CORS_ORIGINS`| dev defaults + `*.up.railway.app`, `*.vercel.app`, `*.netlify.app`                                 | Comma-separated origin patterns                   |
| `SPRING_PROFILES_ACTIVE`  | (none)                                                                                             | Set to `prod` in production                       |

The frontend persists state under the `releaseflow.*` namespace in
`localStorage`:

| Key                            | Purpose                              |
|--------------------------------|--------------------------------------|
| `releaseflow.token`            | Access token                          |
| `releaseflow.refresh`          | Refresh token                         |
| `releaseflow.user`             | Cached profile                        |
| `releaseflow.theme`            | `light` / `dark`                      |
| `releaseflow.sidebar.collapsed`| Sidebar UI state                      |
| `releaseflow.search`           | Last search input                     |

A one-time migration on app boot copies any legacy `miniarm.*` keys to the
new namespace and removes the old ones.

---

## License

MIT.
