# AGENTS.md

LeAIrning: open source alternative to NotebookLM, written in Java.

## Stack

Java 27, Spring Boot 4.2, Maven. Each microservice is an independent Maven project.

| Module | Port |
|---|---|
| `api-gateway` | 8080 |
| `user-service` | 8081 |
| `chat-service` | 8082 |
| Keycloak (`compose.yaml`) | 9000 |
| PostgreSQL (`compose.yaml`) | 5432 |
| Redis (`compose.yaml`, gateway sessions) | 6379 |
| Mailpit (`compose.yaml`, local mail) | 8025 |

## Security

Keycloak is the identity provider (realm `leairning`, see `keycloak/`). `api-gateway` is the backend for frontend (`oauth2Login`, `TokenRelay`); the other services are stateless JWT resource servers. Each service keeps its rules in its own `SecurityConfig`, validates its audience and checks resource ownership against the `sub` claim.

## Documentation

- Architecture: `.docs/LeAIrning-Documento-de-Arquitectura.md`
- Java conventions: `.docs/java-best-practices.md`. Follow it for new code and new microservices.

## Commands

Start PostgreSQL, Redis and Keycloak from the repository root. `postgres/init.sql` (one database per service) only runs on a new volume, and `keycloak/realm.json` is only imported when the realm does not exist yet:

```bash
docker compose up -d
```

Keycloak requires a verified email before the first login; read the mail in Mailpit (http://localhost:8025).

`api-gateway` encrypts its sessions and does not start without a key:

```bash
export SESSION_ENCRYPTION_KEY="$(openssl rand -base64 32)"   # keep it to keep sessions across restarts
```

Run inside a module directory:

```bash
mvn test              # integration tests need Docker
mvn spring-boot:run   # needs compose running; chat-service also needs Ollama (see each application.yaml)
```

## Rules

- Declare local variables with `var`.
- Commit messages are in English, concise and explanatory.
- Do not add co-author or "Generated with" lines to commits or pull requests.
- Commit or push only when asked.
