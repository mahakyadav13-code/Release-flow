# ReleaseFlow

Live Project Link : https://releaseflow-production.up.railway.app/#/

> Enterprise Automated Release Management Platform — deploy, monitor, rollback,
> and audit your releases with full role-based workflow automation.

ReleaseFlow is a multi-tenant Spring Boot + React application for orchestrating
software deployments across DEV / STAGING / PROD environments with a clear
lifecycle, rollback flow, and append-only audit trail.

## Stack

| Layer        | Tech                                                         |
|--------------|--------------------------------------------------------------|
| Backend      | Java 17 · Spring Boot 3.2 · Spring Security · Spring Data JPA · Hibernate |
| Persistence  | MySQL 8 (production) · H2 (tests)                             |
| Auth         | JWT (HS256) — access + refresh tokens, BCrypt hashing         |
| API docs     | springdoc-openapi (Swagger UI at `/swagger-ui.html`)          |
| Frontend     | React 18 · TypeScript · Vite · Tailwind · shadcn-style UI · Framer Motion · Recharts |
| Tests        | JUnit 5 · Mockito · AssertJ                                   |
| Build / Deploy | Maven (with `mvnw` wrapper) · Docker · Railway              |

## Project structure

```
miniarm/                   <- repo root (legacy folder name retained)
├── pom.xml                <- artifactId: releaseflow
├── Dockerfile             <- multi-stage, runs as non-root
├── railway.toml           <- Railway deploy config
├── DEPLOYMENT.md          <- step-by-step deploy guide
├── src/main/java/com/miniarm/   <- Java packages kept stable for source compatibility
├── src/main/resources/
│   ├── application.properties        <- defaults (MySQL releaseflow DB)
│   └── application-prod.properties   <- Railway prod profile
├── src/test/...                       <- JUnit 5 + Mockito (26 tests)
└── frontend/                          <- Vite + React + Tailwind app
```

> Note: the Maven `groupId` is `com.miniarm` and the Java package root is
> `com.miniarm.*`. These are kept stable on purpose to avoid invalidating
> references during the rename. Everything user-facing — Maven artifact name,
> JWT issuer, Spring config prefix, Swagger metadata, frontend storage keys,
> branding — is `releaseflow`.

## Running locally

### Backend

Prerequisites: JDK 17 and a MySQL server on `localhost:3306`.

```powershell
# 1. Create the database (one-time)
mysql -uroot -p -e "CREATE DATABASE releaseflow CHARACTER SET utf8mb4"

# 2. Boot the API
.\mvnw.cmd spring-boot:run
```

The app comes up on http://localhost:8080. If 8080 is taken on Windows (PEM,
XAMPP, etc.), run on another port:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8090"
```

### Frontend

```powershell
cd frontend
npm install
npm run dev
```

Vite serves on http://localhost:5173 and proxies `/api/**` to the backend.

## Endpoints

| URL                                | What                              |
|------------------------------------|-----------------------------------|
| `http://localhost:5173/`           | Public landing page               |
| `http://localhost:5173/login`      | Sign in                           |
| `http://localhost:5173/register`   | Create organization (first user becomes ADMIN) |
| `http://localhost:5173/dashboard`  | Authenticated app shell           |
| `http://localhost:8080/swagger-ui.html` | OpenAPI explorer with `bearerAuth` security scheme |
| `http://localhost:8080/v3/api-docs` | OpenAPI JSON                     |

## Configuration

Configuration uses the `releaseflow.*` namespace plus standard Spring keys.
Override any of these via environment variables (the defaults work for local
dev):

| Variable                  | Default                                 |
|---------------------------|-----------------------------------------|
| `DB_URL`                  | `jdbc:mysql://localhost:3306/releaseflow?...` |
| `DB_USERNAME`             | `root`                                  |
| `DB_PASSWORD`             | (required — supply via env or local `.env`)        |
| `JWT_SECRET`              | (insecure dev default — must override in prod) |
| `JWT_ACCESS_EXP`          | `3600000` (1h)                          |
| `JWT_REFRESH_EXP`         | `604800000` (7d)                        |
| `OPENAPI_SERVER_URL`      | `http://localhost:8080`                 |
| `PORT`                    | `8080`                                  |

The frontend stores tokens under `releaseflow.token`, `releaseflow.refresh`,
`releaseflow.user`. UI state lives under `releaseflow.theme`,
`releaseflow.sidebar.collapsed`, `releaseflow.search`. A one-time auto-migration
copies any legacy `miniarm.*` keys to the new namespace and removes the old
ones.

## Tests

```powershell
.\mvnw.cmd test
```

26 service-layer unit tests (Mockito) covering auth, deployment lifecycle and
state transitions, rollback flow, environment CRUD, and tenant isolation. Tests
run against H2 (test scope dependency).

## Deployment

See [DEPLOYMENT.md](./DEPLOYMENT.md) for the full Railway + Docker walkthrough.

## License

MIT.
