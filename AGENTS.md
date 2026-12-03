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

## Security

Keycloak is the identity provider (realm `leairning`, see `keycloak/`). `api-gateway` is the backend for frontend (`oauth2Login`, `TokenRelay`); the other services are stateless JWT resource servers. Each service keeps its rules in its own `SecurityConfig`.

## Documentation

- Architecture: `.docs/LeAIrning-Documento-de-Arquitectura.md`
- Java conventions: `.docs/java-best-practices.md`. Follow it for new code and new microservices.

## Commands

Start Keycloak from the repository root (`realm.json` is only imported when the realm does not exist yet):

```bash
docker compose up -d
```

Run inside a module directory:

```bash
mvn test              # user-service and chat-service integration tests need Docker
mvn spring-boot:run   # api-gateway needs Keycloak; user-service needs PostgreSQL; chat-service also needs Ollama (see each application.yaml)
```

## Rules

- Declare local variables with `var`.
- Commit messages are in English, concise and explanatory.
- Do not add co-author or "Generated with" lines to commits or pull requests.
- Commit or push only when asked.
