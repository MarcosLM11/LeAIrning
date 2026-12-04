# AGENTS.md

LeAIrning: open source alternative to NotebookLM, written in Java.

## Stack

Java 27, Spring Boot 4.2, Maven. Each microservice is an independent Maven project.

| Module | Port |
|---|---|
| `api-gateway` | 8080 |
| `user-service` | 8081 |
| `chat-service` | 8082 |
| `notebook-service` | 8083 |
| `source-service` | 8084 |
| `ingestion-service` | 8085 (actuator 9085, local only) |
| MinIO (`compose.yaml`, source files) | 9100 |
| Keycloak (`compose.yaml`) | 9000 |
| PostgreSQL (`compose.yaml`) | 5432 |
| Redis (`compose.yaml`, gateway sessions) | 6379 |
| Mailpit (`compose.yaml`, local mail) | 8025 |
| Kafka (`compose.yaml`) | 9092 |
| Chromium (`compose.yaml`, renders web pages) | 3100 |
| Ollama (`compose.yaml`, local chat model) | 11434 |
| Grafana (`compose.yaml`, observability) | 3000 (OTLP 4318) |

## Security

Keycloak is the identity provider (realm `leairning`, see `keycloak/`). `api-gateway` is the backend for frontend (`oauth2Login`, `TokenRelay`); `ingestion-service` is a Kafka worker without a public API; the other services are stateless JWT resource servers. Each service keeps its rules in its own `SecurityConfig`, validates its audience and checks resource ownership against the `sub` claim.

- `user-service`: security classes live in the `security` package. Profiles are readable and editable only by their owner or the `admin` realm role; listing needs `admin`; `GET /api/v1/users/me` returns the caller's profile. `username` and `email` come from the token and `pictureUrl` is limited to 255 characters. Unverified emails are rejected.
- `chat-service`: needs the `chat` scope; conversations are private to their `sub` and messages are limited to 10,000 characters. A model that fails or does not answer in 120 s (`OLLAMA_READ_TIMEOUT`) answers 502, without retries.
- `notebook-service`: reading needs the `notebooks:read` scope and writing `notebooks:write`; notebooks are private to their `sub`, and someone else's answers 404 (204 on delete, without deleting). Deleting one stores `NotebookDeleted` in an outbox that a scheduled relay sends to `leairning.notebook.events.v1`, and `source-service` then removes its sources and files. Unverified emails are rejected; security classes live in the `security` package.
- `source-service`: reading needs the `sources:read` scope and writing `sources:write`; sources are private to their `sub`, and someone else's answers 404 (204 on delete, without deleting). Listing and registering first ask `notebook-service`, with the caller's token, whether the notebook is theirs. Files are uploaded to MinIO with a presigned URL. Confirming an upload, or creating a `TEXT` (its content is also written to MinIO) or `URL` source, stores `SourceRegistered` in an outbox that a scheduled relay sends to Kafka; `DocumentParsed` moves the source to `INDEXING` and `IngestionFailed` to `FAILED`. Unverified emails are rejected; security classes live in the `security` package.
- `api-gateway`: `/api/**` answers 401 without a session or when its token can no longer be refreshed; refresh tokens are not rotated, because concurrent requests refresh at the same time; a service that does not answer gives 502; logout (`POST /logout` with the `X-XSRF-TOKEN` header) also ends the Keycloak session; sessions and tokens are stored encrypted in Redis.
- No user has the `admin` role by default.

## Ingestion

`ingestion-service` has no security: only actuator (`health`, `deadletters`) listens, on port 9085 bound to `127.0.0.1`. Pending work is listed in `.docs/java-best-practices.md` §18.

- Consumes `SourceRegistered` (`leairning.source.events.v1`): PDF, DOCX, plain text, Markdown, HTML and web addresses. The declared content type is checked against the bytes.
- URLs are downloaded by `UrlFetcher`, which only reaches public addresses and identifies itself as `LeAIrning/0.1`, and the original is stored under `sources/`. Pages that are nearly empty without JavaScript are rendered in the `browser` container.
- Writes the chunks to MinIO under `parsed/` and publishes `DocumentParsed` or `IngestionFailed` (`leairning.ingestion.events.v1`); `IngestionStarted` and `IngestionProgress` go to `leairning.ingestion.progress.v1`. Events carry no CloudEvents headers: the type travels in the `type` field.
- `PermanentIngestionException` is not retried; other failures go through non-blocking retry topics (`leairning.source.events.v1-retry-<n>`, about 26 minutes in total). What fails ends in `leairning.source.events.v1.dlt`; `POST /actuator/deadletters` replays it.
- Jobs (idempotent by source, file hash and pipeline version) and every failed attempt are stored in `ingestion_db`. Bump `PIPELINE_VERSION` when extraction or chunking changes.

## Documentation

- Architecture: `.docs/LeAIrning-Documento-de-Arquitectura.md`
- Java conventions: `.docs/java-best-practices.md`. Follow it for new code and new microservices.

## Repository layout

- `compose.yaml`: PostgreSQL, Redis, Mailpit, MinIO, Kafka, Chromium, Ollama, observability (Grafana, Prometheus, Tempo, Loki) and Keycloak for local development. Its default passwords are public.
- `keycloak/realm.json`: realm, `leairning-bff` client, roles, scopes and audience mappers.
- `postgres/init.sql`: databases and users (`keycloak`, `user_db`, `chat_db`, `notebook_db`, `source_db`, `ingestion_db`).

## Commands

Start PostgreSQL, Redis, MinIO, Kafka, Chromium, Ollama, observability and Keycloak from the repository root. `postgres/init.sql` (one database per service) only runs on a new volume, and `keycloak/realm.json` is only imported when the realm does not exist yet:

```bash
docker compose up -d
```

Keycloak requires a verified email before the first login, and asks for the password after the link is opened. Read the mail in Mailpit (http://localhost:8025). `docker compose down -v` recreates databases and realm, deleting all data.

`ollama-pull` downloads the chat model (`lfm3:1.7b`, about 1.1 GB; override with `OLLAMA_CHAT_MODEL`) on the first start and exits.

`api-gateway` encrypts its sessions and does not start without a key:

```bash
export SESSION_ENCRYPTION_KEY="$(openssl rand -base64 32)"   # keep it to keep sessions across restarts
```

Run inside a module directory:

```bash
mvn test              # integration tests need Docker
mvn spring-boot:run   # needs compose running; chat-service also needs Ollama and source-service needs notebook-service (see each application.yaml)
```

Every service sends metrics and traces over OTLP to the `observability` container (`OTLP_ENDPOINT`; sampling with `TRACING_SAMPLING`, 100 % by default). Browse them in Grafana (http://localhost:3000).

## Rules

- Declare local variables with `var`.
- Commit messages are in English, concise and explanatory.
- Do not add co-author or "Generated with" lines to commits or pull requests.
- Commit or push only when asked.
