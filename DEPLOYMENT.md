# ReleaseFlow — Deployment Guide

This document covers building ReleaseFlow locally with Docker and deploying it to
[Railway](https://railway.app/).

## 1. Prerequisites

- Java 17 (Temurin recommended)
- Maven 3.9+ (or use the bundled `./mvnw` wrapper)
- Docker (optional, for local containerized runs)
- A Railway account + the [Railway CLI](https://docs.railway.app/develop/cli)

## 2. Local build

```bash
./mvnw -DskipTests package
java -jar target/releaseflow.jar
```

Default profile boots against MySQL on `localhost:3306/releaseflow`. Set
`DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` if you use different values.

- API docs: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

## 3. Local Docker build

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

## 4. Railway deployment

### 4.1 Create the project

```bash
railway login
railway init
railway link    # link the local checkout to the project
```

Push the repo to GitHub and connect it in the Railway UI, or deploy directly with
`railway up`. Railway picks up the `Dockerfile` because `railway.toml` declares
`builder = "dockerfile"`.

### 4.2 Provision MySQL

In the Railway UI: **+ New → Database → MySQL**. Once provisioned, copy these
values into the service variables:

| Service variable | Source                     |
|------------------|----------------------------|
| `DB_URL`         | `${MYSQL_URL}` (re-formatted as JDBC, see below) |
| `DB_USERNAME`    | `${MYSQLUSER}`             |
| `DB_PASSWORD`    | `${MYSQLPASSWORD}`         |

Railway's `MYSQL_URL` is `mysql://user:pass@host:port/db`. Convert it to a JDBC
URL once and store it in `DB_URL`:

```
jdbc:mysql://${MYSQLHOST}:${MYSQLPORT}/${MYSQLDATABASE}?useSSL=false&serverTimezone=UTC
```

### 4.3 Required environment variables

Set these on the Railway service (see `.env.example`):

| Variable                  | Required | Notes                                          |
|---------------------------|----------|------------------------------------------------|
| `SPRING_PROFILES_ACTIVE`  | Yes      | Set to `prod`                                  |
| `DB_URL`                  | Yes      | JDBC URL                                       |
| `DB_USERNAME`             | Yes      |                                                |
| `DB_PASSWORD`             | Yes      |                                                |
| `JWT_SECRET`              | Yes      | Base64, ≥ 32 bytes (`openssl rand -base64 64`) |
| `JWT_ACCESS_EXP`          | No       | Default 3,600,000 ms (1 hour)                  |
| `JWT_REFRESH_EXP`         | No       | Default 604,800,000 ms (7 days)                |
| `OPENAPI_SERVER_URL`      | No       | Public URL of the deployed service             |
| `PORT`                    | Auto     | Railway injects this; do not override          |

### 4.4 Deploy

```bash
railway up
```

Railway streams build logs. Once the container is healthy, hit the public URL:

```
GET https://<your-app>.up.railway.app/v3/api-docs
```

### 4.5 Post-deploy smoke test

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

# 2. Save the accessToken and call a protected endpoint
TOKEN=...
curl https://<your-app>.up.railway.app/api/environments \
  -H "Authorization: Bearer $TOKEN"
```

## 5. Operations notes

- The container runs as a non-root user (`app`) for safety.
- The JVM uses `-XX:MaxRAMPercentage=75` so it sizes the heap from the container's
  memory limit instead of the host's.
- Hibernate runs `ddl-auto=update` on prod for now. Switch to Flyway or Liquibase
  before you have real production data.
- `springdoc` (Swagger UI) is reachable in prod at `/swagger-ui.html`. Lock it down
  behind an admin guard or VPN once the app is public.
- Logs go to stdout in JSON-friendly format and Railway will surface them in the
  service's Logs tab.

## 6. Internal note on naming

The Java packages remain `com.miniarm.*` — they are an internal implementation
detail kept stable to avoid breaking the build during the rebrand. Everything
user-facing (Maven artifact `releaseflow.jar`, Spring property prefix
`releaseflow.jwt.*`, JWT issuer `releaseflow`, Swagger title, frontend storage
keys) is now ReleaseFlow.
