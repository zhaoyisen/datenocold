# DateNoCold Server

Java backend for the DateNoCold Android app.

## Stack

- Java 17
- Spring Boot 3
- MyBatis-Plus
- PostgreSQL for deployment
- H2 only for isolated integration tests

## Why this exists

The product requirements state that AI API keys must not be stored in the APK. The app should call this server, and this server owns:

- OpenAI-compatible AI proxy calls
- model validation, including thinking-mode compatibility checks
- safety filtering and desensitized audit records
- user profile, person profile, date records, favorites, and generation history
- credit control for official server-hosted models

## Configuration

Runtime configuration is centralized in [server/.env](</D:/devlop/project/datenocold/server/.env>). It is commented and should be edited before deployment.

Important variables:

| Name | Default | Purpose |
| --- | --- | --- |
| `SERVER_HOST_PORT` | `8080` | Host port exposed by Docker Compose |
| `POSTGRES_DB` | `datenocold` | PostgreSQL database name |
| `POSTGRES_USER` | `datenocold` | PostgreSQL database user |
| `POSTGRES_PASSWORD` | `change-me-please` | PostgreSQL database password; must be changed for production |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://datenocold-postgres:5432/datenocold` | Server JDBC URL |
| `SPRING_DATASOURCE_USERNAME` | `datenocold` | Server database username |
| `SPRING_DATASOURCE_PASSWORD` | `change-me-please` | Server database password; keep in sync with `POSTGRES_PASSWORD` |
| `DATENOCOLD_ADMIN_TOKEN` | `change-this-admin-token` | Admin console/API token |
| `DATENOCOLD_AI_BASE_URL` | `https://api.openai.com/v1` | OpenAI-compatible API base URL |
| `DATENOCOLD_AI_API_KEY` | empty | Server-side AI key |
| `DATENOCOLD_AI_MODEL` | `gpt-4o-mini` | Default model |
| `DATENOCOLD_FREE_DAILY_LIMIT` | `20` | Free daily AI generation limit |
| `DATENOCOLD_INITIAL_CREDITS` | `20` | Initial user credits for official models |

## Run

The recommended local/server runtime is Docker Compose with PostgreSQL:

```powershell
docker compose --env-file server/.env -f server/docker-compose.yml up -d
```

Health check:

```http
GET /api/v1/health
```

The Android APK should be built with the server URL injected at build time:

```powershell
$env:DATENOCOLD_SERVER_BASE_URL="https://your-api.example.com"
powershell -ExecutionPolicy Bypass -File tools/build-apk.ps1 -Variant release
```

The server URL is intentionally not a user-facing setting in the APK.

## Implemented API

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/v1/health` | health check |
| `GET` | `/api/v1/ai/models` | official server model catalog and user credit balance |
| `POST` | `/api/v1/ai/generate` | generate structured AI advice through server proxy |
| `POST` | `/api/v1/ai/validate-model` | validate configured OpenAI-compatible model |
| `GET` | `/api/v1/users/{userId}/profile` | get or create user profile |
| `PUT` | `/api/v1/users/{userId}/profile` | update user style/profile |
| `GET` | `/api/v1/users/{userId}/people` | list person profiles |
| `POST` | `/api/v1/users/{userId}/people` | create person profile |
| `PUT` | `/api/v1/users/{userId}/people/{personId}` | update person profile |
| `DELETE` | `/api/v1/users/{userId}/people/{personId}` | delete person profile |
| `GET` | `/api/v1/users/{userId}/date-records` | list date records |
| `POST` | `/api/v1/users/{userId}/date-records` | create date record |
| `DELETE` | `/api/v1/users/{userId}/date-records/{recordId}` | delete date record |
| `GET` | `/api/v1/users/{userId}/favorites` | list favorites |
| `POST` | `/api/v1/users/{userId}/favorites` | create favorite |
| `DELETE` | `/api/v1/users/{userId}/favorites/{favoriteId}` | delete favorite |
| `GET` | `/api/v1/users/{userId}/generations` | list AI generation history |
| `DELETE` | `/api/v1/users/{userId}/generations/{generationId}` | delete generation history item |
| `DELETE` | `/api/v1/users/{userId}` | delete user's personal product data |
| `GET` | `/api/v1/admin/audit-events` | list desensitized safety audit events |
| `POST` | `/api/v1/admin/credits/grant` | grant credits to a user |

## Build and Test

```powershell
mvn -f server/pom.xml test
mvn -f server/pom.xml package
```

The integration tests use an isolated in-memory H2 database and do not call real AI providers.

## Docker Image

Build the server image after each backend change:

```powershell
powershell -ExecutionPolicy Bypass -File tools/build-server-image.ps1 -Latest -Save
```

Default output:

- local image: `datenocold-server:0.1.1`
- optional tar archive: `dist/datenocold-server-0.1.1.tar`

Run with Docker Compose. This starts PostgreSQL and the Spring Boot API:

```powershell
docker compose --env-file server/.env -f server/docker-compose.yml up -d
```

Run only the server against an existing PostgreSQL instance:

```powershell
docker run -d --name datenocold-server `
  --restart unless-stopped `
  -p 8080:8080 `
  -e DATENOCOLD_AI_API_KEY="your-server-side-ai-key" `
  -e SPRING_DATASOURCE_URL="jdbc:postgresql://postgres-host:5432/datenocold" `
  -e SPRING_DATASOURCE_DRIVER="org.postgresql.Driver" `
  -e SPRING_DATASOURCE_USERNAME="datenocold" `
  -e SPRING_DATASOURCE_PASSWORD="strong-password" `
  -e SPRING_SQL_INIT_MODE="always" `
  datenocold-server:0.1.1
```

PostgreSQL data is stored in the `datenocold-postgres-data` Docker volume.
Set `DATENOCOLD_SERVER_IMAGE` in `.env` if you build or pull a differently tagged image.

## Admin Console

Open the model admin page after deployment:

```http
GET /admin
```

Use the value from `DATENOCOLD_ADMIN_TOKEN` to load and save official model configs. Official models are stored in PostgreSQL with `baseUrl`, `modelName`, `thinkingModelName`, `apiKey`, `supportsThinking`, `creditCost`, `enabled`, and display metadata. Public APK APIs never return the model API key.
