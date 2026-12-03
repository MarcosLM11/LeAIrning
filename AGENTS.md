# AGENTS.md

LeAIrning: open source alternative to NotebookLM, written in Java.

## Stack

Java 27, Spring Boot 4.2, Maven. Each microservice is an independent Maven project.

| Module | Port |
|---|---|
| `api-gateway` | 8080 |
| `user-service` | 8081 |
| `chat-service` | 8082 |

## Documentation

- Architecture: `.docs/LeAIrning-Documento-de-Arquitectura.md`
- Java conventions: `.docs/java-best-practices.md`. Follow it for new code and new microservices.

## Commands

Run inside a module directory:

```bash
mvn test              # user-service and chat-service integration tests need Docker
mvn spring-boot:run   # user-service needs PostgreSQL; chat-service also needs Ollama (see each application.yaml)
```

## Rules

- Declare local variables with `var`.
- Commit messages are in English, concise and explanatory.
- Do not add co-author or "Generated with" lines to commits or pull requests.
- Commit or push only when asked.
