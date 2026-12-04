<div align="center">

# 📚 LeAIrning

### Plataforma open source y autoalojable de estudio asistido por IA
**Una alternativa libre a NotebookLM, construida con Java 27, Spring Boot 4 y Spring AI 2 sobre una arquitectura de microservicios dirigida por eventos**

`Java 27` · `Spring Boot 4.1` · `Spring Cloud 2025.1` · `Spring AI 2.0` · `Apache Kafka 4 (KRaft)` · `PostgreSQL 17 + pgvector` · `MinIO` · `OpenTelemetry` · `Docker / Helm`

**Documento de Referencia de Arquitectura (DRA) — v1.0**

</div>

---

| Campo | Valor |
|---|---|
| Proyecto | LeAIrning |
| Tipo de documento | Documento de Referencia de Arquitectura (Software Architecture Document) |
| Estado | Borrador aprobado para implementación (v1.0) |
| Fecha | Noviembre 2026 |
| Licencia del proyecto | Apache License 2.0 |
| Audiencia | Contribuidores, revisores técnicos, reclutadores técnicos, self-hosters |
| Proyectos de inspiración | [SurfSense](https://github.com/MODSetter/SurfSense) · [Open Notebook](https://github.com/lfnovo/open-notebook) |

---

## Índice

1. [Visión del producto](#1-visión-del-producto)
2. [Análisis de referentes y diferenciación](#2-análisis-de-referentes-y-diferenciación)
3. [Alcance funcional](#3-alcance-funcional)
4. [Requisitos no funcionales](#4-requisitos-no-funcionales)
5. [Stack tecnológico](#5-stack-tecnológico)
6. [Arquitectura general](#6-arquitectura-general)
7. [Catálogo de microservicios](#7-catálogo-de-microservicios)
8. [Inteligencia Artificial con Spring AI](#8-inteligencia-artificial-con-spring-ai)
9. [Comunicación asíncrona con Apache Kafka](#9-comunicación-asíncrona-con-apache-kafka)
10. [Comunicación síncrona y resiliencia](#10-comunicación-síncrona-y-resiliencia)
11. [Seguridad](#11-seguridad)
12. [Gestión de datos y almacenamiento](#12-gestión-de-datos-y-almacenamiento)
13. [Servicio de notificaciones](#13-servicio-de-notificaciones)
14. [Observabilidad (incluida observabilidad de IA)](#14-observabilidad)
15. [Documentación del proyecto](#15-documentación-del-proyecto)
16. [Estrategia de testing y calidad](#16-estrategia-de-testing-y-calidad)
17. [Despliegue, CI/CD y operación](#17-despliegue-cicd-y-operación)
18. [Estructura del repositorio](#18-estructura-del-repositorio)
19. [Registro de decisiones de arquitectura (ADR)](#19-registro-de-decisiones-de-arquitectura-adr)
20. [Roadmap](#20-roadmap)
21. [Riesgos y deuda técnica asumida](#21-riesgos-y-deuda-técnica-asumida)
22. [Glosario](#22-glosario)
23. [Referencias](#23-referencias)

---

## 1. Visión del producto

### 1.1 Problema

Estudiantes, opositores, investigadores y profesionales en formación continua acumulan apuntes, PDFs, diapositivas, grabaciones de clase, vídeos y artículos web dispersos. Herramientas como **Google NotebookLM** han demostrado el valor de "conversar con tus propias fuentes", pero:

- **Son cerradas y dependientes de un proveedor**: los documentos se suben a una nube de terceros, algo inaceptable para material confidencial, apuntes de una academia, documentación de empresa o datos sujetos al RGPD.
- **No se pueden autoalojar** en un portátil, un servidor doméstico (homelab) o la infraestructura de un centro educativo.
- **No permiten elegir el modelo**: no hay forma de usar un LLM local (Ollama) o el proveedor que uno ya paga.
- **No están orientadas al aprendizaje a largo plazo**: generan resúmenes y tarjetas, pero no gestionan la repetición espaciada, el progreso ni la planificación del estudio.

### 1.2 Propuesta de valor

> **LeAIrning convierte cualquier colección de fuentes en un entorno de estudio personal, privado y guiado por IA, que se levanta con un único `docker compose up` y funciona incluso 100 % offline con modelos locales.**

| Pilar | Qué significa |
|---|---|
| 🔒 **Privacidad por diseño** | Los datos nunca salen de tu máquina si usas modelos locales. Cifrado de las claves de API de los proveedores. |
| 🏠 **Autoalojable** | Docker Compose para portátil/homelab; Helm chart para Kubernetes (k3s, Talos, etc.). |
| 🧠 **Agnóstico del modelo** | Ollama, OpenAI, Anthropic, Google Gemini, Mistral, DeepSeek, Azure OpenAI, Amazon Bedrock o cualquier servidor compatible con la API de OpenAI (vLLM, LM Studio). |
| 🎓 **Learning-first** | No es solo "chat con PDFs": flashcards con repetición espaciada (FSRS), quizzes con corrección por IA, tutor socrático, planes de estudio y analítica de progreso. |
| 🧩 **Abierto y extensible** | API REST documentada, eventos Kafka documentados con AsyncAPI y servidor **MCP** para usar tus cuadernos desde Claude Desktop, IDEs u otros agentes. |
| 🏗️ **Calidad de ingeniería** | Microservicios, DDD, arquitectura hexagonal, Event-Driven Architecture, outbox, observabilidad completa, contratos y evaluación sistemática de la IA. |

### 1.3 Usuarios objetivo (personas)

| Persona | Necesidad principal | Funcionalidades clave |
|---|---|---|
| **Lucía, opositora** | Memorizar temario extenso durante meses | Flashcards FSRS, plan de estudio con fecha de examen, simulacros tipo test |
| **Marco, estudiante universitario** | Entender apuntes y grabaciones de clase | Transcripción de audio, chat con citas, tutor socrático, podcast para repasar en el transporte |
| **Elena, investigadora** | Sintetizar decenas de papers | Búsqueda híbrida, agente de investigación profunda, línea temporal, mapa conceptual |
| **Dani, self-hoster** | Herramienta privada en su homelab | Docker Compose, Ollama, observabilidad, backups, notificaciones vía ntfy |
| **Academia / centro educativo** | Cuadernos compartidos con alumnos | Multiusuario, roles, cuadernos compartidos, SSO OIDC |

### 1.4 Objetivos del proyecto (como pieza de portfolio)

1. Demostrar dominio del **ecosistema Spring moderno** (Boot 4, Framework 7, Cloud, Security, Authorization Server, Data, Kafka, Modulith, AI).
2. Demostrar criterio de **AI Engineering**: RAG avanzado (híbrido + reranking), structured output, tool calling, MCP, agentes, evaluación y observabilidad de LLMs.
3. Demostrar criterio de **arquitectura distribuida**: bounded contexts, consistencia eventual, sagas, outbox, idempotencia, contratos, resiliencia.
4. Entregar un producto **real, usable y desplegable** que resuelve un problema actual sin necesidad de datos sintéticos: cada usuario trae sus propias fuentes.

---

## 2. Análisis de referentes y diferenciación

### 2.1 SurfSense

SurfSense se presenta como una alternativa open source a NotebookLM y Perplexity con una base de conocimiento propia. Rasgos relevantes para LeAIrning:

- Soporte de más de 50 formatos (PDF, Office, imágenes, audio) procesados con LlamaCloud, Unstructured o Docling (local).
- RAG con **búsqueda híbrida** (semántica + texto completo) usando índices jerárquicos y **Reciprocal Rank Fusion**, con soporte para rerankers.
- Respuestas con citas al estilo Perplexity, podcasts de dos presentadores, presentaciones, conectores externos (Drive, Notion, Slack…) y servidores MCP.
- Stack: Python + FastAPI + LangChain/LangGraph, Next.js, LiteLLM para enrutar modelos, Ollama/vLLM para inferencia local.

### 2.2 Open Notebook

Open Notebook es una implementación open source de NotebookLM centrada en la privacidad. Rasgos relevantes:

- Organización en **múltiples cuadernos** (notebooks), fuentes (PDF, vídeo, audio, web, Office) y **notas** manuales o generadas por IA.
- Chat contextual con **control fino del contexto** que se envía al modelo y citas a fuentes y notas.
- **Transformaciones**: acciones de prompt predefinidas o personalizadas para resumir o extraer ideas.
- **Podcasts multi-locutor (1–4)** con perfiles de episodio y control del guion.
- Más de 20 proveedores de modelos (LLM, embeddings, STT, TTS), API REST completa e integración MCP.
- Stack: Python + FastAPI, Next.js/React, SurrealDB, LangChain; despliegue Docker con dos servicios.

### 2.3 Matriz comparativa

| Capacidad | NotebookLM | SurfSense | Open Notebook | **LeAIrning** |
|---|:---:|:---:|:---:|:---:|
| Open source / autoalojable | ❌ | ✅ | ✅ | ✅ |
| Modelos locales (Ollama) | ❌ | ✅ | ✅ | ✅ |
| Chat RAG con citas | ✅ | ✅ | ✅ | ✅ (citas a página/minuto) |
| Búsqueda híbrida + reranking | ? | ✅ | Parcial | ✅ |
| Podcast multi-locutor | ✅ (2) | ✅ (2) | ✅ (1–4) | ✅ (1–4, guion editable) |
| Transformaciones personalizadas | ❌ | ❌ | ✅ | ✅ |
| Flashcards / Quiz | ✅ | ❌ | ❌ | ✅ |
| **Repetición espaciada (FSRS)** | ❌ | ❌ | ❌ | ✅ |
| **Plan de estudio y analítica de progreso** | ❌ | ❌ | ❌ | ✅ |
| **Tutor socrático / modo examinador** | Parcial | ❌ | ❌ | ✅ |
| Servidor MCP | ❌ | ✅ | ✅ | ✅ |
| Arquitectura | Propietaria | Monolito modular Python | Monolito Python | **Microservicios Java + EDA** |
| Observabilidad de IA integrada | N/A | Parcial | ❌ | ✅ (OTel GenAI, tokens, coste, calidad RAG) |
| Evaluación automática del RAG | N/A | ✅ (`surfsense_evals`) | ❌ | ✅ (Spring AI Evaluators + golden set) |

### 2.4 Diferenciadores de LeAIrning

1. **Primera alternativa a NotebookLM nativa del ecosistema Java/Spring**, con arquitectura empresarial.
2. **Orientada al aprendizaje** y no solo a la consulta: el ciclo completo *ingerir → comprender → practicar → retener → medir*.
3. **Contratos explícitos** (OpenAPI + AsyncAPI + gRPC proto) que permiten que la comunidad construya clientes, integraciones y conectores.
4. **IA observable y evaluada**: cada respuesta tiene traza, coste estimado, documentos recuperados y puntuación de calidad.

---

## 3. Alcance funcional

Las funcionalidades se identifican con un código `F-<área>-<nn>` y una prioridad **MoSCoW** (M = Must, S = Should, C = Could, W = Won't por ahora).

### 3.1 Gestión de cuentas y espacios de trabajo

| ID | Funcionalidad | Prioridad | Servicio |
|---|---|:---:|---|
| F-ACC-01 | Registro e inicio de sesión (usuario/contraseña, OIDC externo: Google, GitHub, Keycloak/Authentik del homelab) | M | auth-server |
| F-ACC-02 | Modo *single-user* para homelab (primer usuario = administrador) | M | auth-server |
| F-ACC-03 | Perfil, idioma preferido, zona horaria, objetivos de estudio | M | user-service |
| F-ACC-04 | Configuración de proveedores de IA por usuario o globales (admin), con claves cifradas | M | user-service |
| F-ACC-05 | Asignación de modelos por tarea (chat, embeddings, STT, TTS, reranking, "modelo rápido") | M | user-service |
| F-ACC-06 | Cuotas y presupuesto de tokens por usuario | S | user-service |
| F-ACC-07 | Tokens de acceso personal (PAT) para API y MCP | S | auth-server |
| F-ACC-08 | Exportación y borrado total de datos (RGPD, derecho al olvido) | M | todos (saga) |

### 3.2 Cuadernos y notas

| ID | Funcionalidad | Prioridad | Servicio |
|---|---|:---:|---|
| F-NB-01 | CRUD de cuadernos (título, descripción, emoji/portada, etiquetas, idioma) | M | notebook-service |
| F-NB-02 | Compartir cuaderno con otros usuarios (VIEWER, EDITOR, OWNER) | S | notebook-service |
| F-NB-03 | Notas manuales en Markdown con enlaces a citas | M | notebook-service |
| F-NB-04 | Guardar una respuesta del chat como nota ("pin to note") | M | notebook-service |
| F-NB-05 | Archivado, papelera con retención de 30 días | S | notebook-service |
| F-NB-06 | Plantillas de cuaderno (asignatura, oposición, investigación) | C | notebook-service |

### 3.3 Fuentes e ingesta

| ID | Funcionalidad | Prioridad | Servicio |
|---|---|:---:|---|
| F-SRC-01 | Subida de ficheros: PDF, DOCX, PPTX, XLSX, ODT, EPUB, TXT, MD, HTML | M | source-service / ingestion-service |
| F-SRC-02 | Subida directa a MinIO mediante URL prefirmada (sin pasar binarios por la API) | M | source-service |
| F-SRC-03 | Ingesta de URL web (extracción de contenido legible) con protección SSRF | M | ingestion-service |
| F-SRC-04 | Ingesta de vídeos de YouTube (transcripción oficial o STT) | S | ingestion-service |
| F-SRC-05 | Audio y vídeo (MP3, M4A, WAV, MP4) → transcripción con marcas de tiempo | M | ingestion-service |
| F-SRC-06 | Imágenes y PDF escaneados → OCR / descripción con modelo multimodal | S | ingestion-service |
| F-SRC-07 | Texto pegado ("pegar fuente") | M | source-service |
| F-SRC-08 | Estado de procesamiento en tiempo real (subida → extracción → indexación → lista) | M | source-service + notification-service |
| F-SRC-09 | **Guía de la fuente** automática: resumen, temas clave, preguntas sugeridas | M | studio-service |
| F-SRC-10 | Reprocesar fuente al cambiar de modelo de embeddings | S | knowledge-service |
| F-SRC-11 | Deduplicación por hash de contenido (SHA-256) | S | source-service |
| F-SRC-12 | Carpeta vigilada / sincronización (Obsidian vault, Nextcloud WebDAV) | C | ingestion-service |

### 3.4 Chat con las fuentes (RAG)

| ID | Funcionalidad | Prioridad | Servicio |
|---|---|:---:|---|
| F-CHAT-01 | Chat en streaming (SSE) fundamentado en las fuentes seleccionadas | M | chat-service |
| F-CHAT-02 | **Citas** numeradas con enlace al fragmento exacto (página de PDF, minuto de audio) | M | chat-service |
| F-CHAT-03 | Selección de fuentes por conversación y nivel de contexto por fuente (completo / solo resumen / excluida) | M | chat-service |
| F-CHAT-04 | Memoria conversacional persistente y múltiples hilos por cuaderno | M | chat-service |
| F-CHAT-05 | Modos: **Q&A**, **Tutor socrático**, **Explicar fácil (ELI5)**, **Examinador**, **Abogado del diablo** | M | chat-service |
| F-CHAT-06 | Respuesta "no lo sé" cuando no hay evidencia suficiente (umbral de similitud) | M | chat-service |
| F-CHAT-07 | Preguntas de seguimiento sugeridas | S | chat-service |
| F-CHAT-08 | **Modo investigación profunda** (agente multi-paso con plan y sub-consultas) | S | chat-service |
| F-CHAT-09 | Búsqueda web opcional (SearXNG autoalojado vía herramienta MCP) | C | chat-service |
| F-CHAT-10 | Valoración de respuestas (👍/👎 + motivo) que alimenta el dataset de evaluación | S | chat-service |

### 3.5 Studio: artefactos de estudio generados por IA

| ID | Funcionalidad | Prioridad | Servicio |
|---|---|:---:|---|
| F-STU-01 | Resumen (corto / extenso / por secciones) | M | studio-service |
| F-STU-02 | Guía de estudio (conceptos, definiciones, preguntas de repaso) | M | studio-service |
| F-STU-03 | Documento informativo (*briefing doc*) | S | studio-service |
| F-STU-04 | FAQ | S | studio-service |
| F-STU-05 | Línea temporal de eventos | S | studio-service |
| F-STU-06 | **Mapa mental** (JSON jerárquico renderizable) | S | studio-service |
| F-STU-07 | Glosario de términos | S | studio-service |
| F-STU-08 | **Generación de flashcards** (anverso/reverso, cloze) con cita a la fuente | M | studio-service → learning-service |
| F-STU-09 | **Generación de quizzes** (opción múltiple, V/F, respuesta abierta) con dificultad configurable | M | studio-service → learning-service |
| F-STU-10 | **Transformaciones** personalizadas: prompts reutilizables definidos por el usuario | M | studio-service |
| F-STU-11 | Exportación de artefactos (Markdown, PDF, Anki `.apkg`, CSV) | S | studio-service |

### 3.6 Audio overviews (podcast)

| ID | Funcionalidad | Prioridad | Servicio |
|---|---|:---:|---|
| F-POD-01 | Generar podcast a partir de un cuaderno o de fuentes seleccionadas | M | podcast-service |
| F-POD-02 | 1 a 4 locutores con perfil (nombre, rol, personalidad, voz) | M | podcast-service |
| F-POD-03 | Perfiles de episodio (debate, entrevista, clase magistral, repaso rápido de 5 min) | S | podcast-service |
| F-POD-04 | Guion editable antes de sintetizar el audio | S | podcast-service |
| F-POD-05 | Idioma configurable y duración objetivo | M | podcast-service |
| F-POD-06 | Reproductor con transcripción sincronizada y capítulos | C | web-app |
| F-POD-07 | Feed RSS privado para escuchar en cualquier app de podcasts | C | podcast-service |

### 3.7 Aprendizaje y retención

| ID | Funcionalidad | Prioridad | Servicio |
|---|---|:---:|---|
| F-LRN-01 | Mazos de flashcards por cuaderno; edición manual | M | learning-service |
| F-LRN-02 | **Repetición espaciada con FSRS** (calificación Again/Hard/Good/Easy) | M | learning-service |
| F-LRN-03 | Sesiones de quiz con corrección automática; respuestas abiertas corregidas por IA con rúbrica | M | learning-service + studio-service |
| F-LRN-04 | **Análisis de lagunas**: detectar temas fallados y sugerir fuentes/fragmentos a repasar | S | learning-service + knowledge-service |
| F-LRN-05 | **Plan de estudio** con fecha de examen, carga diaria y recordatorios | S | learning-service |
| F-LRN-06 | Panel de progreso: racha, retención estimada, tarjetas maduras, tiempo de estudio | S | learning-service (Kafka Streams) |
| F-LRN-07 | Simulacro de examen cronometrado | C | learning-service |
| F-LRN-08 | Importar/exportar mazos Anki | C | learning-service |

### 3.8 Notificaciones

| ID | Funcionalidad | Prioridad | Servicio |
|---|---|:---:|---|
| F-NOT-01 | Notificaciones en tiempo real en la web (SSE) de progreso de ingesta, generación, podcast | M | notification-service |
| F-NOT-02 | Bandeja de notificaciones persistente con leído/no leído | M | notification-service |
| F-NOT-03 | Email (SMTP) con plantillas: bienvenida, podcast listo, resumen diario de repasos | S | notification-service |
| F-NOT-04 | **ntfy** / Gotify (canal ideal para homelab) | S | notification-service |
| F-NOT-05 | Web Push (VAPID) | C | notification-service |
| F-NOT-06 | Preferencias por canal y tipo, horas de silencio | S | notification-service |

### 3.9 Integraciones y API

| ID | Funcionalidad | Prioridad | Servicio |
|---|---|:---:|---|
| F-API-01 | API REST pública versionada y documentada (OpenAPI 3.1) | M | gateway + todos |
| F-API-02 | **Servidor MCP** (Streamable HTTP) con tools, resources y prompts de LeAIrning | M | mcp-server |
| F-API-03 | Cliente MCP: conectar servidores MCP externos como herramientas del agente | S | chat-service |
| F-API-04 | Webhooks salientes (artefacto generado, fuente indexada) | C | notification-service |

### 3.10 Fuera de alcance (Won't, v1)

- Edición colaborativa en tiempo real de notas (CRDT).
- App móvil nativa (la web será PWA responsive).
- Entrenamiento o *fine-tuning* de modelos.
- Facturación/pasarela de pago (el proyecto es gratuito; las cuotas solo protegen el coste de APIs de terceros).

---

## 4. Requisitos no funcionales

| ID | Atributo | Requisito | Cómo se verifica |
|---|---|---|---|
| NFR-01 | **Autoalojamiento** | `docker compose --profile lite up` funcional en una máquina de 16 GB de RAM (sin LLM local) y 32 GB con Ollama | Job de CI "compose smoke test" |
| NFR-02 | **Latencia de chat** | *Time-to-first-token* p95 < 2,5 s con proveedor cloud; retrieval p95 < 300 ms | Métricas Micrometer + Gatling |
| NFR-03 | **Ingesta** | PDF de 100 páginas indexado en < 60 s (embeddings cloud) | Test de rendimiento con dataset público |
| NFR-04 | **Escalabilidad** | Workers (ingestion, studio, podcast) escalan horizontalmente por particiones Kafka | Prueba con 3 réplicas en Kubernetes |
| NFR-05 | **Disponibilidad** | Degradación elegante: si cae el LLM, el resto de la app (notas, flashcards, repaso) sigue funcionando | Chaos test (Toxiproxy) |
| NFR-06 | **Consistencia** | Consistencia eventual entre servicios ≤ 5 s en condiciones normales; ningún evento se pierde (outbox) | Tests de integración + métrica de lag |
| NFR-07 | **Seguridad** | OWASP ASVS nivel 2; OWASP Top 10 for LLM Applications mitigado | Checklist, ZAP en CI, tests de prompt injection |
| NFR-08 | **Privacidad** | Modo 100 % offline; telemetría externa desactivada por defecto | Test con red aislada |
| NFR-09 | **Observabilidad** | 100 % de peticiones con trace ID propagado por HTTP, gRPC y Kafka | Test de trazas end-to-end |
| NFR-10 | **Mantenibilidad** | Cobertura ≥ 80 % en dominio; reglas ArchUnit en CI; sin dependencias cíclicas | SonarQube / JaCoCo / ArchUnit |
| NFR-11 | **Portabilidad** | Imágenes multi-arquitectura `linux/amd64` y `linux/arm64` (Raspberry Pi 5, Apple Silicon) | Buildx en CI |
| NFR-12 | **Calidad de IA** | *Faithfulness* ≥ 0,85 y *answer relevancy* ≥ 0,80 en el golden dataset | Pipeline de evaluación nocturno |
| NFR-13 | **Coste** | Coste estimado por respuesta visible; presupuesto por usuario configurable | Métrica `leairning.ai.cost` |
| NFR-14 | **Internacionalización** | UI y prompts en ES/EN de serie; respuestas en el idioma del usuario | Tests de snapshot de prompts |
| NFR-15 | **Arranque** | Arranque de cada servicio < 3 s usando AOT cache (Project Leyden) | Métrica `application.ready.time` |

---

## 5. Stack tecnológico

### 5.1 Plataforma y frameworks

| Capa | Tecnología | Versión objetivo | Justificación |
|---|---|---|---|
| Lenguaje | **Java** | 27 (GA 15/09/2026) | Requisito del proyecto. Virtual threads, records, pattern matching, sealed types. G1 por defecto en todos los entornos (JEP 523). Ver ADR-002 sobre LTS. |
| Framework base | **Spring Boot** | 4.1.x | Última línea compatible con Spring AI 2.0. Incluye autoconfiguración de gRPC, mitigación SSRF en clientes HTTP y mejoras OpenTelemetry. |
| Core | **Spring Framework** | 7.0.x | Versionado de API nativo, clientes HTTP declarativos (`@HttpExchange`), resiliencia en el core (`@Retryable`, `@ConcurrencyLimit`), null-safety con JSpecify, Jackson 3. |
| Cloud | **Spring Cloud** | 2025.1.x (Oakwood) | Gateway, Config, Netflix Eureka, Circuit Breaker (Resilience4j), LoadBalancer. Compatible con Boot 4.1 desde 2025.1.2. |
| IA | **Spring AI** | 2.0.x | ChatClient, Advisors, RAG modular, VectorStore pgvector, Tool Calling, MCP (SDK 2.0), Structured Output con validación, Evaluators, observabilidad. |
| Seguridad | **Spring Security** 7 + **Spring Authorization Server** | 7.x / integrado | OAuth 2.1 / OIDC, resource servers JWT, BFF en el gateway. |
| Persistencia | **Spring Data JPA** (Hibernate 7), **Spring Data JDBC**, **Flyway** | — | JPA para agregados ricos; JDBC/`JdbcClient` para consultas vectoriales e híbridas. |
| Mensajería | **Spring for Apache Kafka** 4.x + **Kafka Streams** | — | `KafkaTemplate`, `@KafkaListener`, `@RetryableTopic`, transacciones, Streams para analítica. |
| Eventos internos / outbox | **Spring Modulith** 2.x | — | Event Publication Registry (outbox JDBC), externalización de eventos a Kafka, documentación de módulos. |
| RPC interno | **Spring gRPC** | integrado en Boot 4.1 | Retrieval de baja latencia entre chat-service y knowledge-service. |
| Validación | Jakarta Bean Validation 3.1 | — | DTOs y comandos. |
| Mapeo | MapStruct | 1.6+ | Mapeo dominio ↔ DTO sin reflexión. |
| Documentación | springdoc-openapi 3.x, **Springwolf** (AsyncAPI 3), Spring REST Docs (opcional) | — | Contratos HTTP y de eventos. |
| Testing | JUnit 6 / JUnit Jupiter, AssertJ, Mockito, **Testcontainers**, **Spring Cloud Contract**, ArchUnit, Gatling (Java DSL), WireMock | — | Ver §16. |

### 5.2 Infraestructura

| Componente | Tecnología | Uso |
|---|---|---|
| Base de datos | **PostgreSQL 17** + extensión **pgvector** (+ `pg_trgm`, `unaccent`) | Database-per-service (schemas/usuarios separados); vectores HNSW; full-text `tsvector`. |
| Broker | **Apache Kafka 4.x** en modo **KRaft** (sin ZooKeeper) | Bus de eventos de dominio y colas de trabajos. |
| Registro de esquemas | **Apicurio Registry** 3.x | Versionado y compatibilidad de esquemas de eventos (JSON Schema). |
| Object storage | **MinIO** (API S3) | Ficheros originales, texto extraído (*claim check*), audio de podcasts, exportaciones. |
| Caché / rate limiting | **Redis 8** (o Valkey) | Rate limiting en gateway, caché de embeddings de consultas, sesiones del BFF. |
| LLM local | **Ollama** | Chat (p. ej. Qwen3, Llama, Gemma, Mistral), embeddings (`nomic-embed-text`, `bge-m3`). |
| STT / TTS locales | Servidor compatible con la API Audio de OpenAI (p. ej. **Speaches** con faster-whisper + Kokoro/Piper) | Transcripción y síntesis de voz sin nube. |
| Reranker local | **Hugging Face Text Embeddings Inference (TEI)** con `bge-reranker-v2-m3` | Cross-encoder para reranking. |
| Extracción | **Apache Tika** (embebido o servidor), **Tesseract OCR**, opcional **Docling** (contenedor) | Extracción de texto y estructura. |
| Búsqueda web | **SearXNG** (opcional) | Metabuscador autoalojado para el modo investigación. |
| Email dev | **Mailpit** | Captura de emails en desarrollo. |
| Observabilidad | **OpenTelemetry Collector**, **Prometheus**, **Grafana**, **Tempo**, **Loki**, (opcional **Langfuse**) | Métricas, trazas, logs y trazas de LLM. |
| UI de Kafka | **Kafbat UI** (antes Kafka UI) | Inspección de topics en desarrollo. |
| Orquestación | **Docker Compose** (perfiles) · **Helm** (Kubernetes) | Ver §17. |

### 5.3 Frontend (contexto, no núcleo de este documento)

- **React 19 + TypeScript + Vite**, TanStack Query, componentes accesibles (shadcn/ui), PWA.
- Visor PDF con resaltado de citas (PDF.js), reproductor de audio con transcripción, renderizado de mapas mentales (Markmap / React Flow).
- Se sirve como contenido estático detrás del gateway, que actúa como **BFF** (Backend for Frontend) — el navegador nunca maneja tokens.

---

## 6. Arquitectura general

### 6.1 Estilo arquitectónico

LeAIrning combina varios estilos, cada uno aplicado donde aporta valor:

| Estilo | Dónde se aplica | Por qué |
|---|---|---|
| **Microservicios** | Sistema global | Bounded contexts independientes, escalado diferenciado (los workers de IA escalan distinto que el CRUD), despliegue independiente. |
| **Event-Driven Architecture** | Integración entre servicios | Desacoplamiento temporal: la ingesta, la generación de artefactos y los podcasts son procesos largos (segundos a minutos). |
| **Arquitectura hexagonal (Ports & Adapters)** | Interior de cada servicio | El dominio no depende de Spring, Kafka ni del proveedor de IA; los modelos de IA son *adapters* intercambiables. |
| **Domain-Driven Design** | Modelado | Bounded contexts, agregados, eventos de dominio, lenguaje ubicuo. |
| **CQRS ligero** | learning-service, notification-service | Proyecciones de lectura alimentadas por eventos (panel de progreso, bandeja). |
| **Saga (coreografía y orquestación)** | Ingesta, podcast, borrado de cuaderno/usuario | Transacciones distribuidas con compensación. |
| **Claim Check** | Eventos con payloads grandes | El texto extraído vive en MinIO; el evento lleva solo la referencia. |
| **Transactional Outbox** | Todos los productores | Atomicidad entre el cambio de estado y la publicación del evento. |
| **BFF** | Gateway | Seguridad de tokens en aplicaciones SPA. |

### 6.2 Diagrama de contexto (C4 – Nivel 1)

```mermaid
flowchart LR
    student["👩‍🎓 Estudiante / Usuario<br/>(navegador, PWA)"]
    admin["🛠️ Administrador del homelab"]
    agent["🤖 Cliente MCP<br/>(Claude Desktop, IDE, otro agente)"]

    subgraph LeAIrning["LeAIrning (sistema)"]
        sys["Plataforma de estudio asistido por IA"]
    end

    llm["☁️ Proveedores LLM cloud<br/>(OpenAI, Anthropic, Gemini, Mistral...)"]
    ollama["🖥️ Modelos locales<br/>(Ollama, Speaches, TEI)"]
    idp["🔑 IdP externo opcional<br/>(Google, GitHub, Authentik, Keycloak)"]
    smtp["✉️ SMTP / ntfy / Web Push"]
    web["🌐 Web pública<br/>(URLs, YouTube, SearXNG)"]

    student -- "HTTPS (SPA + SSE)" --> sys
    admin -- "Configura proveedores, usuarios, observabilidad" --> sys
    agent -- "MCP Streamable HTTP + PAT" --> sys
    sys -- "Chat, embeddings, STT, TTS" --> llm
    sys -- "Inferencia local" --> ollama
    sys -- "OIDC federation" --> idp
    sys -- "Notificaciones" --> smtp
    sys -- "Descarga de fuentes (con protección SSRF)" --> web
```

### 6.3 Diagrama de contenedores (C4 – Nivel 2)

```mermaid
flowchart TB
    browser["Navegador (React SPA)"]
    mcpclient["Cliente MCP"]

    subgraph edge["Capa de borde"]
        gw["gateway-service<br/>Spring Cloud Gateway<br/>BFF · rate limit · routing"]
        auth["auth-server<br/>Spring Authorization Server"]
    end

    subgraph platform["Plataforma"]
        cfg["config-server<br/>Spring Cloud Config"]
        disc["discovery-server<br/>Eureka"]
    end

    subgraph domain["Servicios de dominio"]
        user["user-service"]
        nb["notebook-service"]
        src["source-service"]
        chat["chat-service"]
        studio["studio-service"]
        pod["podcast-service"]
        learn["learning-service"]
        notif["notification-service"]
        mcp["mcp-server"]
    end

    subgraph workers["Workers / IA"]
        ing["ingestion-service"]
        kn["knowledge-service<br/>REST + gRPC"]
    end

    subgraph infra["Infraestructura"]
        kafka[("Apache Kafka<br/>KRaft")]
        reg[("Apicurio Registry")]
        pg[("PostgreSQL + pgvector")]
        minio[("MinIO S3")]
        redis[("Redis")]
        models["Ollama · Speaches · TEI<br/>o proveedores cloud"]
    end

    browser --> gw
    mcpclient --> mcp
    gw --> auth
    gw --> user & nb & src & chat & studio & pod & learn & notif
    mcp --> nb & kn & studio & learn
    chat -- gRPC --> kn
    studio -- gRPC --> kn
    pod -- gRPC --> kn
    learn -- REST --> kn

    src & ing & kn & nb & studio & pod & learn & user & chat & notif <--> kafka
    kafka --- reg
    user & nb & src & kn & chat & studio & pod & learn & notif & auth --> pg
    src & ing & pod & studio --> minio
    gw --> redis
    chat & studio & pod & ing & kn --> models
```

> **Nota:** cada servicio tiene su propia base de datos lógica (schema + usuario dedicados) dentro del clúster PostgreSQL. En homelab se usa una única instancia de PostgreSQL por economía de recursos; en Kubernetes puede separarse por servicio sin cambiar código.

### 6.4 Mapa de contextos (DDD Context Map)

```mermaid
flowchart LR
    IAM["Identity & Access<br/>(auth-server)"]
    USR["User & Settings<br/>(user-service)"]
    NBK["Notebook<br/>(notebook-service)"]
    SRC["Source Management<br/>(source-service)"]
    ING["Ingestion<br/>(ingestion-service)"]
    KNW["Knowledge & Retrieval<br/>(knowledge-service)"]
    CON["Conversation<br/>(chat-service)"]
    STU["Studio / Generation<br/>(studio-service)"]
    POD["Audio Overview<br/>(podcast-service)"]
    LRN["Learning & Retention<br/>(learning-service)"]
    NTF["Notification<br/>(notification-service)"]

    IAM -- "OHS/PL: JWT claims" --> USR
    USR -- "PL: ModelSettings (eventos)" --> CON & STU & POD & KNW & ING
    NBK -- "PL: NotebookEvents" --> SRC & CON & STU & LRN & POD
    SRC -- "Customer/Supplier: SourceRegistered" --> ING
    ING -- "Customer/Supplier: DocumentParsed (claim check)" --> KNW
    KNW -- "OHS: Retrieval API (gRPC)" --> CON & STU & POD & LRN
    STU -- "PL: FlashcardsGenerated / QuizGenerated" --> LRN
    LRN -- "Conformist: eventos de todos" --> NTF
    CON & STU & POD & SRC -. "ACL: eventos de progreso" .-> NTF
```

*OHS = Open Host Service · PL = Published Language · ACL = Anti-Corruption Layer.*

### 6.5 Arquitectura interna de un servicio (hexagonal)

Todos los servicios de dominio siguen la misma estructura de paquetes, verificada con **ArchUnit**:

```
com.leairning.<servicio>
├── domain/                 # Núcleo: sin dependencias de Spring (salvo anotaciones JSpecify)
│   ├── model/              # Agregados, entidades, value objects (records), eventos de dominio
│   ├── service/            # Servicios de dominio
│   └── port/
│       ├── in/             # Casos de uso (interfaces): CreateNotebookUseCase...
│       └── out/            # Puertos de salida: NotebookRepository, EventPublisher, ChatModelPort...
├── application/            # Implementación de casos de uso, transacciones, orquestación
├── adapter/
│   ├── in/
│   │   ├── web/            # @RestController, DTOs, mappers, manejo de errores (RFC 9457)
│   │   ├── grpc/           # Servicios gRPC
│   │   └── messaging/      # @KafkaListener
│   └── out/
│       ├── persistence/    # Spring Data JPA/JDBC, entidades JPA
│       ├── messaging/      # Publicación Kafka / externalización Modulith
│       ├── ai/             # Adaptadores Spring AI (ChatClient, EmbeddingModel...)
│       └── storage/        # MinIO (S3 SDK v2)
└── config/                 # @Configuration, propiedades tipadas (@ConfigurationProperties)
```

Reglas ArchUnit obligatorias:

```java
@AnalyzeClasses(packages = "com.leairning.notebook")
class HexagonalArchitectureTest {

    @ArchTest
    static final ArchRule domainIsIndependent = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta.persistence..",
                    "org.apache.kafka..", "..adapter..");

    @ArchTest
    static final ArchRule layered = layeredArchitecture().consideringOnlyDependenciesInLayers()
            .layer("Domain").definedBy("..domain..")
            .layer("Application").definedBy("..application..")
            .layer("Adapters").definedBy("..adapter..")
            .whereLayer("Adapters").mayNotBeAccessedByAnyLayer()
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Adapters")
            .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Adapters");
}
```

### 6.6 Flujo principal de extremo a extremo (vista dinámica)

```mermaid
sequenceDiagram
    autonumber
    actor U as Usuario
    participant GW as gateway
    participant SRC as source-service
    participant S3 as MinIO
    participant K as Kafka
    participant ING as ingestion-service
    participant KN as knowledge-service
    participant ST as studio-service
    participant NT as notification-service
    participant CH as chat-service

    U->>GW: POST /api/v1/notebooks/{id}/sources (metadatos)
    GW->>SRC: TokenRelay
    SRC-->>U: 201 + URL prefirmada PUT
    U->>S3: PUT fichero (directo)
    S3-->>SRC: Bucket notification (webhook) / confirmación del cliente
    SRC->>K: SourceRegistered (outbox)
    K->>ING: SourceRegistered
    ING->>S3: GET original → extracción + chunking
    ING->>S3: PUT parsed/{sourceId}.jsonl (claim check)
    ING->>K: DocumentParsed{uri, chunkCount}
    K->>KN: DocumentParsed
    KN->>KN: embeddings + upsert pgvector + tsvector
    KN->>K: SourceIndexed
    K->>SRC: SourceIndexed → estado READY
    K->>ST: SourceIndexed → genera Guía de la fuente
    K->>NT: SourceIndexed → SSE "Tu fuente está lista"
    NT-->>U: evento SSE
    U->>GW: POST /api/v1/conversations/{id}/messages (stream)
    GW->>CH: TokenRelay (SSE)
    CH->>KN: gRPC Retrieve(query, sources)
    KN-->>CH: fragmentos rerankeados
    CH-->>U: tokens en streaming + citas
```

---

## 7. Catálogo de microservicios

### 7.1 Vista resumen

| # | Servicio | Tipo | Puerto HTTP | Otros | Base de datos | Responsabilidad en una frase |
|---|---|---|:---:|---|---|---|
| 1 | `gateway-service` | Borde | 8080 | — | Redis (sesiones) | Punto de entrada único, BFF OAuth2, routing, rate limiting. |
| 2 | `auth-server` | Borde | 9000 | — | `auth_db` | Servidor de autorización OAuth 2.1 / OIDC, usuarios locales, federación, PATs. |
| 3 | `config-server` | Plataforma | 8888 | — | Git / filesystem | Configuración centralizada y cifrada por entorno. |
| 4 | `discovery-server` | Plataforma | 8761 | — | — | Registro y descubrimiento (Eureka). Desactivable en Kubernetes. |
| 5 | `user-service` | Dominio | 8081 | — | `user_db` | Perfiles, preferencias, proveedores y modelos de IA, cuotas. |
| 6 | `notebook-service` | Dominio | 8082 | — | `notebook_db` | Cuadernos, notas, compartición y permisos. |
| 7 | `source-service` | Dominio | 8083 | — | `source_db` | Registro de fuentes, subidas prefirmadas, ciclo de vida. |
| 8 | `ingestion-service` | Worker | 8084 | — | `ingestion_db` (jobs) | Extracción, OCR, transcripción, limpieza y *chunking*. |
| 9 | `knowledge-service` | Dominio + IA | 8085 | gRPC 9085 | `knowledge_db` (pgvector) | Embeddings, índice vectorial y de texto, retrieval híbrido y reranking. |
| 10 | `chat-service` | Dominio + IA | 8086 | — | `chat_db` | Conversaciones RAG, memoria, citas, modos de tutoría, agente de investigación. |
| 11 | `studio-service` | Worker + IA | 8087 | — | `studio_db` | Artefactos de estudio y transformaciones con salida estructurada. |
| 12 | `podcast-service` | Worker + IA | 8088 | — | `podcast_db` | Guion multi-locutor, TTS, mezcla de audio. |
| 13 | `learning-service` | Dominio | 8089 | — | `learning_db` | Flashcards FSRS, quizzes, planes de estudio, analítica (Kafka Streams). |
| 14 | `notification-service` | Dominio | 8090 | — | `notification_db` | Notificaciones en tiempo real, email, ntfy, push, preferencias. |
| 15 | `mcp-server` | Borde IA | 8091 | — | — (stateless) | Expone LeAIrning como servidor MCP para agentes externos. |
| — | `web-app` | Frontend | 3000 (dev) | — | — | SPA React servida por el gateway. |

Todos los servicios exponen en el puerto de gestión **`+1000`** (p. ej. 9081) los endpoints de Actuator (`/actuator/health`, `/actuator/prometheus`, `/actuator/info`), separados del tráfico de negocio.

### 7.2 Librerías compartidas (no son servicios)

Para evitar el anti-patrón de "monolito distribuido", lo compartido se limita a **contratos y preocupaciones transversales**, nunca a lógica de dominio:

| Módulo | Contenido |
|---|---|
| `leairning-bom` | BOM Maven con versiones de Spring Boot, Spring Cloud, Spring AI, Testcontainers, etc. |
| `leairning-contracts-events` | Esquemas JSON Schema de eventos + clases generadas (records) + envelope CloudEvents. |
| `leairning-contracts-grpc` | Ficheros `.proto` (Retrieval API) y stubs generados. |
| `leairning-starter-security` | Autoconfiguración de resource server, extracción de claims, `@CurrentUser`, permisos de cuaderno. |
| `leairning-starter-observability` | Convenciones de observación, tags comunes, propagación en Kafka, filtros de logs (redacción de PII). |
| `leairning-starter-messaging` | Configuración Kafka común: serdes, idempotencia de consumidores, DLT, cabeceras CloudEvents. |
| `leairning-starter-ai` | Resolución dinámica de modelos por usuario, advisors comunes (métricas de coste, guardrails), plantillas de prompts versionadas. |
| `leairning-test-support` | Contenedores Testcontainers reutilizables y *fixtures*. |

---

### 7.3 `gateway-service`

**Propósito:** único punto de entrada HTTP. Implementa el patrón **BFF**: el navegador se autentica con una cookie de sesión `HttpOnly; Secure; SameSite=Strict` y el gateway intercambia y almacena los tokens OAuth2, reenviándolos a los servicios con `TokenRelay`.

**Tecnología:** Spring Cloud Gateway (variante **WebFlux**, por su manejo eficiente de miles de conexiones SSE de larga duración), Spring Security OAuth2 Client, Spring Session Data Redis, Resilience4j, Redis Rate Limiter.

**Responsabilidades:**

- Routing por prefijo y versión (`/api/v1/notebooks/** → lb://notebook-service`).
- `oauth2Login()` con PKCE contra `auth-server`; refresco transparente de tokens.
- **Rate limiting** por usuario (token bucket en Redis): más estricto en endpoints de IA (`/messages`, `/artifacts`, `/podcasts`).
- **Circuit breaker** y *fallbacks* por ruta.
- Protección CSRF (cookie `XSRF-TOKEN` para la SPA), CORS, cabeceras de seguridad (CSP, HSTS).
- Propagación de `traceparent` y `X-Request-Id`.
- Agregación de la documentación OpenAPI de todos los servicios en `/docs` (Swagger UI con selector de servicio).
- Servir los estáticos de la SPA.

**Ejemplo de rutas (`application.yml`):**

```yaml
spring:
  cloud:
    gateway:
      server:
        webflux:
          default-filters:
            - TokenRelay=
            - SaveSession
            - name: RequestRateLimiter
              args:
                redis-rate-limiter.replenishRate: 20
                redis-rate-limiter.burstCapacity: 40
                key-resolver: "#{@principalKeyResolver}"
          routes:
            - id: chat
              uri: lb://chat-service
              predicates:
                - Path=/api/v1/conversations/**
              filters:
                - name: RequestRateLimiter
                  args:
                    redis-rate-limiter.replenishRate: 2
                    redis-rate-limiter.burstCapacity: 5
                    key-resolver: "#{@principalKeyResolver}"
                - name: CircuitBreaker
                  args:
                    name: chat
                    fallbackUri: forward:/fallback/ai-unavailable
            - id: notebooks
              uri: lb://notebook-service
              predicates:
                - Path=/api/v1/notebooks/**
```

---

### 7.4 `auth-server`

> **Sustituido por Keycloak (ADR-007).** No hay microservicio `auth-server` propio: ver `compose.yaml` y `keycloak/`. El resto de esta sección describe el diseño descartado.

**Propósito:** proveedor de identidad propio basado en **Spring Authorization Server**, de modo que el proyecto sea 100 % ecosistema Spring y funcione offline.

**Responsabilidades:**

- Endpoints OAuth 2.1 / OIDC: `/oauth2/authorize`, `/oauth2/token`, `/oauth2/jwks`, `/userinfo`, `/.well-known/openid-configuration`.
- Clientes registrados: `leairning-bff` (authorization_code + PKCE), `leairning-mcp` (para clientes MCP con OAuth), `service-*` (client_credentials para llamadas máquina-a-máquina).
- Usuarios locales con contraseña (Argon2id), MFA TOTP opcional, verificación de email.
- **Federación OIDC** ("Iniciar sesión con Google/GitHub/Authentik/Keycloak") para homelabs que ya tienen SSO.
- **Personal Access Tokens** (PAT) con scopes y caducidad, para la API y el servidor MCP (tokens opacos con introspección).
- Personalización de claims del JWT (`sub`, `roles`, `locale`, `tenant`).
- Rotación de claves de firma (JWK set con `kid`).
- Publica `UserRegistered` y `UserDeletionRequested` en Kafka.

**Scopes definidos:** `notebooks:read`, `notebooks:write`, `sources:write`, `chat`, `studio`, `learning`, `admin`, `mcp`.

> **Alternativa documentada (ADR-007):** sustituir `auth-server` por Keycloak con un cambio de configuración (`issuer-uri`), ya que todos los servicios son resource servers estándar.

---

### 7.5 `config-server` y `discovery-server`

- **config-server:** Spring Cloud Config con backend Git (repositorio `leairning-config`) o `native` (filesystem) para homelab. Propiedades sensibles cifradas con `{cipher}` (clave simétrica o par RSA). Perfiles: `local`, `compose`, `k8s`, `test`.
- **discovery-server:** Eureka para Docker Compose. En Kubernetes se desactiva (`eureka.client.enabled=false`) y se usa `spring-cloud-kubernetes-discoveryclient` o DNS de servicios, sin cambiar el código gracias a `lb://`.

---

### 7.6 `user-service`

**Bounded context:** User & Settings.

**Agregados:** `UserProfile`, `AiProviderConfig`, `ModelAssignment`, `UsageQuota`.

**Responsabilidades:**

- Perfil (nombre visible, avatar, idioma, zona horaria, objetivos de estudio).
- **Registro de proveedores de IA**: tipo (`OLLAMA`, `OPENAI`, `ANTHROPIC`, `GEMINI`, `MISTRAL`, `OPENAI_COMPATIBLE`…), URL base, clave de API cifrada con **cifrado envolvente** (AES-256-GCM con DEK por registro, KEK desde config/Vault).
- **Asignación de modelos por tarea**: `CHAT`, `CHAT_FAST`, `EMBEDDING`, `RERANK`, `STT`, `TTS`, `VISION`.
- Validación de conexión ("probar proveedor") con una llamada mínima.
- Cuotas de tokens diarias/mensuales; consume `AiUsageRecorded` para contabilizar.
- Publica `ModelSettingsChanged` (sin secretos) para que los servicios de IA invaliden caché.

**API (extracto):**

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/v1/me` | Perfil del usuario actual |
| PATCH | `/api/v1/me` | Actualizar perfil |
| GET | `/api/v1/me/ai/providers` | Listar proveedores (claves enmascaradas) |
| POST | `/api/v1/me/ai/providers` | Registrar proveedor |
| POST | `/api/v1/me/ai/providers/{id}/test` | Probar conectividad |
| PUT | `/api/v1/me/ai/models` | Asignar modelos a tareas |
| GET | `/api/v1/me/usage` | Consumo de tokens y coste estimado |
| GET | `/internal/v1/users/{id}/ai-runtime` | **Interno** (client_credentials): credenciales descifradas para servicios de IA, nunca expuesto por el gateway |

**Eventos:** produce `ModelSettingsChanged`, `QuotaExceeded`; consume `UserRegistered`, `AiUsageRecorded`, `UserDeletionRequested`.

---

### 7.7 `notebook-service`

**Bounded context:** Notebook.

**Agregados:** `Notebook` (raíz) con `Collaborator`; `Note` (agregado independiente referenciado por `notebookId`).

**Reglas de negocio:**

- Un cuaderno tiene exactamente un `OWNER`; puede tener N `EDITOR`/`VIEWER`.
- Solo `OWNER` puede borrar o compartir; `EDITOR` puede añadir fuentes, notas y generar artefactos.
- El borrado es lógico (papelera 30 días) y luego dispara la **saga de borrado** (§9.8).
- Las notas pueden contener **referencias a citas** (`citationId`) que apuntan a fragmentos de knowledge-service.

**API (extracto):**

| Método | Ruta | Descripción |
|---|---|---|
| GET/POST | `/api/v1/notebooks` | Listar (paginado, filtros por etiqueta) / crear |
| GET/PATCH/DELETE | `/api/v1/notebooks/{id}` | Detalle / editar / mover a papelera |
| POST | `/api/v1/notebooks/{id}/collaborators` | Compartir |
| GET/POST | `/api/v1/notebooks/{id}/notes` | Notas |
| POST | `/api/v1/notebooks/{id}/notes/from-message` | Guardar respuesta del chat como nota |
| GET | `/internal/v1/notebooks/{id}/permissions/{userId}` | **Interno**: rol efectivo (cacheado por los demás servicios) |

**Eventos:** produce `NotebookCreated`, `NotebookUpdated`, `NotebookShared`, `NotebookTrashed`, `NotebookDeleted`, `NoteCreated`, `NoteUpdated`; consume `UserDeletionRequested`, `ArtifactGenerated` (para notas automáticas).

**Proyección de permisos:** los demás servicios mantienen una **réplica local de permisos** (`notebook_acl`) alimentada por `NotebookShared`/`NotebookDeleted`, evitando una llamada síncrona por petición (autorización local, consistencia eventual acotada).

---

### 7.8 `source-service`

**Bounded context:** Source Management.

**Agregado:** `Source` con una **máquina de estados** explícita:

```mermaid
stateDiagram-v2
    [*] --> PENDING_UPLOAD: registrar (fichero)
    [*] --> REGISTERED: registrar (URL / texto / YouTube)
    PENDING_UPLOAD --> REGISTERED: subida confirmada
    PENDING_UPLOAD --> EXPIRED: URL prefirmada caducada (TTL 15 min)
    REGISTERED --> EXTRACTING: IngestionStarted
    EXTRACTING --> INDEXING: DocumentParsed
    EXTRACTING --> FAILED: IngestionFailed
    INDEXING --> READY: SourceIndexed
    INDEXING --> FAILED: IndexingFailed
    FAILED --> REGISTERED: reintentar
    READY --> REINDEXING: cambio de modelo de embeddings
    REINDEXING --> READY: SourceIndexed
    READY --> DELETING: eliminar
    DELETING --> [*]: SourcePurged (compensación completada)
```

**Responsabilidades:**

- Registrar fuentes de tipo `FILE`, `URL`, `YOUTUBE`, `TEXT`, `AUDIO`, `VIDEO`, `IMAGE`.
- Generar **URLs prefirmadas** de MinIO (PUT, 15 min, tamaño máximo y `Content-Type` restringidos) para que los binarios no atraviesen la API.
- Confirmar subida (callback del cliente + verificación `HEAD` del objeto, o notificación de bucket de MinIO vía webhook).
- Validar tipo MIME real (magic bytes con Tika), tamaño y **escaneo antivirus opcional** (ClamAV) antes de pasar a `REGISTERED`.
- Deduplicación por `sha256` dentro del mismo cuaderno.
- Mantener el estado agregando eventos de progreso de ingestion/knowledge.

**API (extracto):**

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/v1/notebooks/{nbId}/sources` | Registrar fuente → devuelve `uploadUrl` si es fichero |
| POST | `/api/v1/sources/{id}/upload-complete` | Confirmar subida |
| GET | `/api/v1/notebooks/{nbId}/sources` | Listar con estado |
| GET | `/api/v1/sources/{id}` | Detalle + guía de la fuente |
| GET | `/api/v1/sources/{id}/content` | URL prefirmada GET del original (visor PDF) |
| POST | `/api/v1/sources/{id}/retry` | Reintentar ingesta fallida |
| DELETE | `/api/v1/sources/{id}` | Eliminar (saga) |

**Eventos:** produce `SourceRegistered`, `SourceDeletionRequested`, `SourceReindexRequested`; consume `IngestionStarted`, `IngestionProgress`, `DocumentParsed`, `IngestionFailed`, `SourceIndexed`, `IndexingFailed`, `SourceChunksPurged`, `NotebookDeleted`.

---

### 7.9 `ingestion-service`

**Bounded context:** Ingestion. **No expone API pública**: es un worker dirigido por eventos (solo endpoints de administración internos).

**Pipeline (patrón Pipes & Filters, implementado sobre la API ETL de Spring AI — `DocumentReader` → `DocumentTransformer` → `DocumentWriter`):**

```mermaid
flowchart LR
    A["SourceRegistered"] --> B{"Tipo de fuente"}
    B -- "PDF / Office / EPUB" --> C["Extractor<br/>Tika · PDFBox (por página)<br/>Docling opcional (tablas)"]
    B -- "URL" --> D["Fetcher seguro (SSRF-safe)<br/>+ Readability / Jsoup"]
    B -- "YouTube" --> E["Transcripción oficial<br/>o descarga audio + STT"]
    B -- "Audio / Vídeo" --> F["FFmpeg → WAV 16 kHz<br/>STT con timestamps"]
    B -- "Imagen / escaneado" --> G["OCR Tesseract<br/>o modelo multimodal"]
    C & D & E & F & G --> H["Normalización<br/>limpieza, des-hyphenation,<br/>detección de idioma"]
    H --> I["Chunking estructural<br/>por títulos/secciones → TokenTextSplitter<br/>(512 tokens, solape 64)"]
    I --> J["Enriquecimiento de metadatos<br/>página, timestamp, sección, idioma"]
    J --> K["Escritura claim-check<br/>MinIO parsed/{sourceId}/v{n}.jsonl.zst"]
    K --> L["DocumentParsed"]
```

**Decisiones clave:**

- **Chunking estructural + por tokens**: primero se respeta la estructura (títulos, párrafos, diapositivas, segmentos de transcripción); después se subdivide con `TokenTextSplitter`. Cada chunk conserva `page`, `startTimeMs/endTimeMs`, `sectionPath` (p. ej. `Tema 3 > 3.2 Derivadas`) para citas precisas.
- **Chunks padre-hijo** (*parent document retrieval*): se indexan chunks pequeños (precisión) pero se guarda la referencia al bloque padre (contexto) para enviarlo al LLM.
- **Idempotencia**: clave `sourceId + contentHash + pipelineVersion`; reprocesar el mismo evento no duplica trabajo.
- **Concurrencia**: virtual threads para I/O; un *semaphore* (`@ConcurrencyLimit` de Spring Framework 7) limita las tareas CPU-intensivas (OCR, FFmpeg).
- **Protección SSRF**: el fetcher de URLs usa el cliente HTTP con la mitigación SSRF de Spring Boot 4.1 más una política propia: solo `http/https`, resolución DNS previa, bloqueo de rangos privados/link-local/metadata (`169.254.169.254`), límite de redirecciones, tamaño y tiempo.

**Eventos:** consume `SourceRegistered`, `SourceReindexRequested`; produce `IngestionStarted`, `IngestionProgress` (porcentaje por etapa), `DocumentParsed`, `IngestionFailed`.

---

### 7.10 `knowledge-service`

**Bounded context:** Knowledge & Retrieval. Es el **corazón del RAG** y el único servicio que conoce cómo se almacenan los vectores.

**Responsabilidades:**

- Consumir `DocumentParsed`, leer el JSONL desde MinIO y generar **embeddings en lotes** (batching configurable según proveedor) con `EmbeddingModel` de Spring AI.
- Persistir en **pgvector** (`HNSW`, distancia coseno) y en columna `tsvector` (configuración de idioma por chunk) para **búsqueda híbrida**.
- Exponer la **Retrieval API** por **gRPC** (interna, baja latencia) y REST (búsqueda global para la UI).
- Ejecutar el pipeline de retrieval: *query transformation → búsqueda vectorial ∥ búsqueda full-text → fusión RRF → filtrado por permisos/fuentes → reranking cross-encoder → compresión de contexto*.
- Soportar **múltiples espacios de embeddings** (una tabla/partición por `embeddingModelId` + dimensión), permitiendo migrar de modelo sin downtime (indexado en sombra + *switch*).
- Purgar chunks al borrar fuente/cuaderno (`SourceChunksPurged`).
- Mantener la caché de embeddings de consultas frecuentes (Redis, clave = hash(modelo + texto)).

**Contrato gRPC (`retrieval.proto`):**

```protobuf
syntax = "proto3";
package leairning.knowledge.v1;

service RetrievalService {
  rpc Retrieve (RetrieveRequest) returns (RetrieveResponse);
  rpc GetChunks (GetChunksRequest) returns (GetChunksResponse);
  rpc GetSourceDigest (GetSourceDigestRequest) returns (SourceDigest);
}

message RetrieveRequest {
  string user_id = 1;
  string notebook_id = 2;
  repeated string source_ids = 3;      // vacío = todas las fuentes del cuaderno
  string query = 4;
  repeated string expanded_queries = 5; // multi-query generadas por el cliente
  int32 top_k = 6;                      // tras reranking
  double similarity_threshold = 7;
  bool rerank = 8;
  bool include_parent_context = 9;
  string language = 10;
}

message RetrievedChunk {
  string chunk_id = 1;
  string source_id = 2;
  string source_title = 3;
  string text = 4;
  string parent_text = 5;
  optional int32 page = 6;
  optional int64 start_time_ms = 7;
  optional int64 end_time_ms = 8;
  string section_path = 9;
  double vector_score = 10;
  double keyword_score = 11;
  double fused_score = 12;
  double rerank_score = 13;
}

message RetrieveResponse {
  repeated RetrievedChunk chunks = 1;
  RetrievalDiagnostics diagnostics = 2; // tiempos por etapa, candidatos, etc.
}

message RetrievalDiagnostics {
  int32 vector_candidates = 1;
  int32 keyword_candidates = 2;
  int64 vector_ms = 3;
  int64 keyword_ms = 4;
  int64 rerank_ms = 5;
}
```

**API REST (extracto):**

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/v1/search` | Búsqueda híbrida global (todos los cuadernos del usuario) |
| GET | `/api/v1/chunks/{id}` | Detalle de un fragmento (para abrir una cita) |
| POST | `/api/v1/admin/reindex` | Reindexar con un nuevo modelo de embeddings (admin) |

**Eventos:** consume `DocumentParsed`, `SourceDeletionRequested`, `NotebookDeleted`, `ModelSettingsChanged`; produce `SourceIndexed`, `IndexingFailed`, `SourceChunksPurged`, `AiUsageRecorded`.

---

### 7.11 `chat-service`

**Bounded context:** Conversation.

**Agregados:** `Conversation` (cuaderno, modo, fuentes seleccionadas, configuración de contexto), `Message` (rol, contenido, citas, métricas, feedback).

**Responsabilidades:**

- Endpoint de chat en **streaming SSE** (`text/event-stream`) con eventos tipados: `token`, `citation`, `tool_call`, `suggestions`, `done`, `error`.
- Orquestar el RAG con la cadena de **Advisors** de Spring AI (§8.5): memoria → guardrails → transformación de consulta → retrieval (gRPC a knowledge-service) → augmentación → modelo → validación de citas.
- **Modos de conversación** implementados como `SystemPromptTemplate` + configuración de advisors (Q&A, socrático, ELI5, examinador, abogado del diablo).
- **Memoria** con `MessageWindowChatMemory` sobre `JdbcChatMemoryRepository` + resumen progresivo de conversaciones largas.
- **Agente de investigación profunda**: planificación, sub-preguntas, herramientas (`searchNotebook`, `readChunk`, `webSearch` vía MCP), síntesis con citas.
- **Cliente MCP**: conecta servidores MCP externos configurados por el admin (SearXNG, Wikipedia, sistemas de ficheros…).
- Registro de feedback de usuario y publicación de `AnswerRated` para el pipeline de evaluación.

**API (extracto):**

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/v1/notebooks/{nbId}/conversations` | Crear conversación (modo, fuentes) |
| GET | `/api/v1/notebooks/{nbId}/conversations` | Listar |
| POST | `/api/v1/conversations/{id}/messages` | Enviar mensaje → `text/event-stream` |
| GET | `/api/v1/conversations/{id}/messages` | Historial paginado |
| PATCH | `/api/v1/conversations/{id}/context` | Cambiar fuentes y nivel de contexto |
| POST | `/api/v1/messages/{id}/feedback` | 👍/👎 + comentario |
| POST | `/api/v1/conversations/{id}/research` | Lanzar investigación profunda (asíncrona, resultado por evento) |

**Eventos:** produce `MessageAnswered` (métricas, sin contenido), `AnswerRated`, `ResearchCompleted`, `AiUsageRecorded`; consume `NotebookDeleted`, `SourceDeletionRequested` (marca citas como huérfanas), `ModelSettingsChanged`.

---

### 7.12 `studio-service`

**Bounded context:** Studio / Generation.

**Agregados:** `Artifact` (tipo, estado, contenido estructurado, fuentes usadas, versión de prompt), `Transformation` (prompt definido por el usuario, variables, formato de salida).

**Tipos de artefacto** (`ArtifactType`): `SOURCE_GUIDE`, `SUMMARY`, `STUDY_GUIDE`, `BRIEFING`, `FAQ`, `TIMELINE`, `MIND_MAP`, `GLOSSARY`, `FLASHCARDS`, `QUIZ`, `CUSTOM_TRANSFORMATION`.

**Responsabilidades:**

- Recibir solicitudes (REST → comando Kafka `GenerateArtifactRequested`) y procesarlas como **jobs asíncronos** con reintentos.
- Estrategia **map-reduce** para cuadernos grandes: resumen por fuente/sección (*map*) en paralelo con virtual threads, y síntesis final (*reduce*), respetando la ventana de contexto del modelo elegido.
- **Salida estructurada tipada** con `ChatClient.entity(Class)` y el `StructuredOutputValidationAdvisor` de Spring AI 2.0 (autocorrección ante JSON inválido) — ver §8.7.
- Cada elemento generado (flashcard, pregunta, evento de la línea temporal) **lleva su cita** a `chunkId`.
- Corrección de respuestas abiertas de quizzes con **LLM-as-judge** y rúbrica (servido a learning-service).
- Generar automáticamente la **Guía de la fuente** al recibir `SourceIndexed`.
- Exportaciones (Markdown, PDF con OpenPDF/Flying Saucer, Anki `.apkg`, CSV).

**API (extracto):**

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/v1/notebooks/{nbId}/artifacts` | Solicitar artefacto (`type`, `sourceIds`, `options`) → 202 + `artifactId` |
| GET | `/api/v1/notebooks/{nbId}/artifacts` | Listar |
| GET | `/api/v1/artifacts/{id}` | Contenido + estado |
| GET | `/api/v1/artifacts/{id}/export?format=pdf` | Exportar |
| CRUD | `/api/v1/transformations` | Transformaciones personalizadas |
| POST | `/internal/v1/grading` | **Interno**: corregir respuesta abierta con rúbrica |

**Eventos:** consume `GenerateArtifactRequested`, `SourceIndexed`, `NotebookDeleted`; produce `ArtifactGenerationStarted`, `ArtifactGenerated`, `ArtifactGenerationFailed`, `FlashcardsGenerated`, `QuizGenerated`, `AiUsageRecorded`.

---

### 7.13 `podcast-service`

**Bounded context:** Audio Overview. Actúa como **orquestador de una saga** de varios pasos largos.

**Agregados:** `Podcast` (estado, guion, segmentos, audio final), `SpeakerProfile`, `EpisodeProfile`.

**Pipeline:**

```mermaid
flowchart LR
    R["PodcastRequested"] --> O["Outline<br/>(estructura y beats)<br/>ChatClient + entity(Outline)"]
    O --> S["Guion por segmento<br/>ChatClient + entity(Script)<br/>diálogo 1–4 locutores"]
    S --> E{"¿Revisión manual<br/>activada?"}
    E -- "sí" --> W["Estado AWAITING_REVIEW<br/>usuario edita guion"]
    W --> T
    E -- "no" --> T["TTS por línea en paralelo<br/>(virtual threads + límite de concurrencia)<br/>voz por locutor"]
    T --> M["Mezcla FFmpeg<br/>normalización loudness EBU R128<br/>silencios, intro/outro, capítulos"]
    M --> U["Subida a MinIO<br/>podcasts/{id}.mp3 + .vtt"]
    U --> D["PodcastReady"]
```

**Responsabilidades:**

- Perfiles de locutor (nombre, rol — presentador, experto, escéptico, estudiante —, personalidad, voz TTS, idioma).
- Perfiles de episodio (formato, duración objetivo, tono, nivel académico).
- Generar **transcripción WebVTT** sincronizada y capítulos.
- Persistir el progreso de cada paso para **reanudar** tras un fallo (cada segmento TTS es idempotente: `podcastId + lineIndex + voiceHash`).
- Feed RSS privado con token firmado.

**API (extracto):** `POST /api/v1/notebooks/{nbId}/podcasts`, `GET /api/v1/podcasts/{id}`, `PUT /api/v1/podcasts/{id}/script`, `POST /api/v1/podcasts/{id}/synthesize`, `GET /api/v1/podcasts/{id}/audio`, CRUD de `/api/v1/speaker-profiles` y `/api/v1/episode-profiles`.

**Eventos:** consume `PodcastRequested`, `NotebookDeleted`; produce `PodcastScriptReady`, `PodcastProgress`, `PodcastReady`, `PodcastFailed`, `AiUsageRecorded`.

---

### 7.14 `learning-service`

**Bounded context:** Learning & Retention. Es el gran diferenciador de LeAIrning frente a sus referentes.

**Agregados:** `Deck`, `Flashcard` (con `FsrsState`), `ReviewLog`, `Quiz`, `QuizAttempt`, `StudyPlan`.

**Responsabilidades:**

- Consumir `FlashcardsGenerated` / `QuizGenerated` y crear mazos/quizzes (el usuario puede revisarlos antes de activarlos).
- **Algoritmo FSRS** (Free Spaced Repetition Scheduler) implementado en el dominio como código Java puro: parámetros `stability`, `difficulty`, `retrievability`; cálculo del próximo intervalo según la calificación y la retención deseada (por defecto 0,9). Optimización de parámetros por usuario a partir de su historial (job nocturno).
- Cola de repaso diaria (`/review/queue`) con límites de tarjetas nuevas y repasos.
- Sesiones de quiz: corrección determinista (opción múltiple, V/F) y **corrección por IA** de respuestas abiertas delegada a studio-service.
- **Análisis de lagunas**: agrega fallos por `sectionPath`/tema y pide a knowledge-service los fragmentos más relevantes para recomendar un repaso dirigido.
- **Plan de estudio**: dada una fecha de examen y el volumen de material, distribuye tarjetas nuevas y sesiones; publica `ReviewsDue` diariamente para notificar.
- **Analítica con Kafka Streams**: topología que agrega `ReviewRecorded` y `QuizCompleted` en ventanas diarias → racha, retención real, tiempo de estudio; materializa *state stores* consultables (*Interactive Queries*) y publica `LearningStatsUpdated`.

**Topología Kafka Streams (simplificada):**

```java
@Bean
KStream<String, ReviewRecorded> learningStatsTopology(StreamsBuilder builder) {
    KStream<String, ReviewRecorded> reviews = builder.stream("leairning.learning.reviews.v1");

    reviews
        .groupByKey()                                        // key = userId
        .windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofDays(1)))
        .aggregate(DailyStats::empty,
                   (userId, review, stats) -> stats.add(review),
                   Materialized.<String, DailyStats, WindowStore<Bytes, byte[]>>as("daily-stats-store")
                               .withValueSerde(jsonSerde(DailyStats.class)))
        .toStream()
        .map((windowedKey, stats) -> KeyValue.pair(windowedKey.key(), stats.toEvent(windowedKey.window())))
        .to("leairning.learning.stats.v1");

    return reviews;
}
```

**API (extracto):**

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/v1/notebooks/{nbId}/decks` | Mazos del cuaderno |
| GET | `/api/v1/review/queue` | Cola de repaso del día (todas las asignaturas) |
| POST | `/api/v1/flashcards/{id}/reviews` | Registrar calificación (`AGAIN`, `HARD`, `GOOD`, `EASY`, tiempo de respuesta) |
| POST | `/api/v1/quizzes/{id}/attempts` | Iniciar intento |
| POST | `/api/v1/attempts/{id}/answers` | Responder pregunta |
| GET | `/api/v1/attempts/{id}/report` | Resultado + lagunas detectadas |
| CRUD | `/api/v1/study-plans` | Planes de estudio |
| GET | `/api/v1/stats` | Panel de progreso (Interactive Queries) |
| POST | `/api/v1/decks/{id}/export/anki` | Exportar a Anki |

**Eventos:** consume `FlashcardsGenerated`, `QuizGenerated`, `NotebookDeleted`, `UserDeletionRequested`; produce `ReviewRecorded`, `QuizCompleted`, `ReviewsDue`, `StudyStreakAchieved`, `LearningStatsUpdated`.

---

### 7.15 `notification-service`

Detallado en la [sección 13](#13-servicio-de-notificaciones).

---

### 7.16 `mcp-server`

**Propósito:** exponer LeAIrning como **servidor MCP** (Model Context Protocol) para que agentes externos — Claude Desktop, IDEs, otros agentes — consulten y generen material de estudio sobre los cuadernos del usuario.

**Tecnología:** Spring AI MCP Server (MCP Java SDK 2.0, transporte **Streamable HTTP**, modo *stateless* para escalar horizontalmente), modelo de programación por anotaciones (`@McpTool`, `@McpResource`, `@McpPrompt`), seguridad OAuth2 (resource server) y PATs.

**Capacidades expuestas:**

| Tipo | Nombre | Descripción |
|---|---|---|
| Tool | `list_notebooks` | Lista los cuadernos del usuario |
| Tool | `search_notebook` | Búsqueda híbrida en un cuaderno; devuelve fragmentos con cita |
| Tool | `ask_notebook` | Pregunta RAG completa con respuesta citada |
| Tool | `create_note` | Crea una nota en un cuaderno |
| Tool | `generate_flashcards` | Genera flashcards sobre un tema y las añade a un mazo |
| Tool | `get_review_queue` | Devuelve las tarjetas pendientes de repaso hoy |
| Resource | `leairning://notebooks/{id}` | Metadatos y lista de fuentes |
| Resource | `leairning://sources/{id}/digest` | Guía de la fuente |
| Prompt | `study_session` | Plantilla de sesión de estudio guiada sobre un cuaderno |
| Prompt | `explain_like_teacher` | Plantilla de explicación pedagógica |

```java
@Component
@RequiredArgsConstructor
class NotebookMcpTools {

    private final RetrievalClient retrieval;
    private final NotebookClient notebooks;

    @McpTool(name = "search_notebook",
             description = "Busca fragmentos relevantes en un cuaderno de LeAIrning y devuelve texto con su cita (fuente, página o minuto).")
    SearchResult searchNotebook(
            @McpToolParam(description = "ID del cuaderno") String notebookId,
            @McpToolParam(description = "Consulta en lenguaje natural") String query,
            @McpToolParam(description = "Número de resultados (1-20)", required = false) Integer topK) {

        var user = CurrentUser.require();               // del token OAuth2 / PAT
        notebooks.assertCanRead(notebookId, user.id()); // autorización explícita
        return retrieval.retrieve(user.id(), notebookId, query, topK == null ? 8 : Math.min(topK, 20));
    }
}
```

**Seguridad específica MCP:** scope `mcp` obligatorio; límite de tasa propio; cada tool vuelve a verificar permisos (no se confía en el cliente); auditoría de cada invocación (`McpToolInvoked`).

---

## 8. Inteligencia Artificial con Spring AI

> Spring AI 2.0 aporta las abstracciones portables (`ChatClient`, `ChatModel`, `EmbeddingModel`, `VectorStore`, `Advisor`, `ToolCallback`, MCP) que permiten que **ningún servicio dependa de un proveedor concreto**. Los fragmentos de código de esta sección son ilustrativos y siguen la API de Spring AI 2.0; los nombres exactos de algunas clases pueden variar entre versiones menores.

### 8.1 Mapa de capacidades de IA por servicio

| Capacidad | Abstracción Spring AI | Servicio(s) |
|---|---|---|
| Chat conversacional con streaming | `ChatClient` · `.stream()` | chat-service |
| RAG modular | `RetrievalAugmentationAdvisor`, `QueryTransformer`, `QueryExpander`, `DocumentRetriever`, `DocumentPostProcessor`, `QueryAugmenter` | chat-service, studio-service |
| Embeddings | `EmbeddingModel` (batch) | knowledge-service |
| Almacén vectorial | `PgVectorStore` + consultas híbridas propias con `JdbcClient` | knowledge-service |
| ETL de documentos | `DocumentReader` (Tika, PDF por páginas, Markdown, JSON), `TokenTextSplitter`, `KeywordMetadataEnricher`, `SummaryMetadataEnricher` | ingestion-service |
| Memoria conversacional | `ChatMemory` (`MessageWindowChatMemory`) + `JdbcChatMemoryRepository`, `MessageChatMemoryAdvisor` | chat-service |
| Salida estructurada | `.entity(Class<T>)`, `BeanOutputConverter`, `StructuredOutputValidationAdvisor` | studio-service, podcast-service, chat-service |
| Tool calling | `@Tool`, `ToolCallback`, `ToolCallingAdvisor`, límites de llamadas a herramientas | chat-service (agente) |
| MCP servidor | `@McpTool`, `@McpResource`, `@McpPrompt` | mcp-server |
| MCP cliente | `McpSyncClient` → `ToolCallbackProvider` | chat-service |
| Transcripción (STT) | `TranscriptionModel` (OpenAI-compatible: Whisper) | ingestion-service |
| Síntesis de voz (TTS) | `TextToSpeechModel` (OpenAI-compatible: Kokoro/Piper/OpenAI) | podcast-service |
| Multimodalidad | `UserMessage` con `Media` (imágenes) | ingestion-service |
| Guardrails | `SafeGuardAdvisor` + advisors propios | chat-service, mcp-server |
| Evaluación | `RelevancyEvaluator`, `FactCheckingEvaluator`, evaluadores propios | eval-runner (módulo de test) |
| Observabilidad | Micrometer Observations `gen_ai.*`, `SimpleLoggerAdvisor` | todos los servicios de IA |

### 8.2 Abstracción multi-proveedor y resolución dinámica de modelos

LeAIrning permite que **cada usuario** elija su proveedor y modelo por tarea. Como Spring AI autoconfigura beans de modelo por proveedor de forma estática, el starter `leairning-starter-ai` añade una capa de **resolución dinámica**:

```mermaid
flowchart LR
    REQ["Petición (userId, tarea=CHAT)"] --> RES["ModelResolver"]
    RES --> CACHE{"Caché Caffeine<br/>(userId, tarea)"}
    CACHE -- "miss" --> US["user-service /internal/ai-runtime<br/>(client_credentials, mTLS opcional)"]
    US --> FAC["ChatModelFactory<br/>OLLAMA · OPENAI · ANTHROPIC · GEMINI ·<br/>MISTRAL · OPENAI_COMPATIBLE"]
    CACHE -- "hit" --> CC
    FAC --> CC["ChatClient configurado<br/>(advisors comunes + opciones)"]
    INV["ModelSettingsChanged (Kafka)"] -. "invalida" .-> CACHE
```

```java
public sealed interface ProviderSpec
        permits ProviderSpec.Ollama, ProviderSpec.OpenAi, ProviderSpec.Anthropic,
                ProviderSpec.Gemini, ProviderSpec.OpenAiCompatible {
    record Ollama(URI baseUrl, String model) implements ProviderSpec {}
    record OpenAi(String apiKey, String model) implements ProviderSpec {}
    record Anthropic(String apiKey, String model) implements ProviderSpec {}
    record Gemini(String apiKey, String model) implements ProviderSpec {}
    record OpenAiCompatible(URI baseUrl, String apiKey, String model) implements ProviderSpec {}
}

@Component
class ChatModelFactory {

    ChatModel create(ProviderSpec spec, ObservationRegistry observations) {
        return switch (spec) {
            case ProviderSpec.Ollama o -> OllamaChatModel.builder()
                    .ollamaApi(OllamaApi.builder().baseUrl(o.baseUrl().toString()).build())
                    .defaultOptions(OllamaChatOptions.builder().model(o.model()).build())
                    .observationRegistry(observations)
                    .build();
            case ProviderSpec.OpenAi oa -> OpenAiChatModel.builder()
                    .openAiApi(OpenAiApi.builder().apiKey(oa.apiKey()).build())
                    .defaultOptions(OpenAiChatOptions.builder().model(oa.model()).build())
                    .observationRegistry(observations)
                    .build();
            case ProviderSpec.Anthropic a -> AnthropicChatModel.builder()
                    .anthropicApi(AnthropicApi.builder().apiKey(a.apiKey()).build())
                    .defaultOptions(AnthropicChatOptions.builder().model(a.model()).build())
                    .observationRegistry(observations)
                    .build();
            case ProviderSpec.Gemini g -> geminiFactory.create(g, observations);
            case ProviderSpec.OpenAiCompatible c -> OpenAiChatModel.builder()
                    .openAiApi(OpenAiApi.builder().baseUrl(c.baseUrl().toString()).apiKey(c.apiKey()).build())
                    .defaultOptions(OpenAiChatOptions.builder().model(c.model()).build())
                    .observationRegistry(observations)
                    .build();
        };
    }
}
```

> El *pattern matching* exhaustivo sobre una `sealed interface` garantiza en compilación que añadir un proveedor obliga a soportarlo en la factoría.

**Perfil por defecto "100 % local"** (homelab sin coste):

| Tarea | Modelo sugerido | Servidor |
|---|---|---|
| CHAT | Qwen3 8B/14B, Llama 3.x 8B, Gemma 3 12B (según GPU) | Ollama |
| CHAT_FAST (clasificación, reescritura de consultas) | Qwen3 1.7B–4B | Ollama |
| EMBEDDING | `bge-m3` (multilingüe, 1024 dim) o `nomic-embed-text` | Ollama |
| RERANK | `bge-reranker-v2-m3` | TEI |
| STT | `faster-whisper` (large-v3 / distil) | Speaches |
| TTS | Kokoro / Piper | Speaches |

### 8.3 Pipeline de ingesta (ETL) con Spring AI

```java
@Component
@RequiredArgsConstructor
class DocumentExtractionPipeline {

    private final ObjectStorage storage;
    private final ChunkingStrategyRegistry chunking;
    private final LanguageDetector languageDetector;

    ParsedDocument run(SourceRegistered event) {
        Resource original = storage.asResource(event.objectKey());

        List<Document> pages = switch (event.mediaType()) {
            case PDF -> new PagePdfDocumentReader(original, PdfDocumentReaderConfig.builder()
                            .withPagesPerDocument(1)                 // 1 Document = 1 página → cita precisa
                            .build()).get();
            case MARKDOWN -> new MarkdownDocumentReader(original, MarkdownDocumentReaderConfig.defaultConfig()).get();
            default -> new TikaDocumentReader(original).get();       // DOCX, PPTX, EPUB, HTML...
        };

        List<Document> normalized = new TextNormalizer().apply(pages);   // limpieza, guiones, espacios
        String lang = languageDetector.detect(normalized);

        List<Document> chunks = chunking.forMediaType(event.mediaType())  // estructural + TokenTextSplitter
                                        .apply(normalized);

        List<Document> enriched = chunks.stream()
                .map(d -> d.mutate()
                        .metadata("sourceId", event.sourceId())
                        .metadata("notebookId", event.notebookId())
                        .metadata("lang", lang)
                        .build())
                .toList();

        return ParsedDocument.of(event.sourceId(), lang, enriched);
    }
}
```

Parámetros de *chunking* por tipo de fuente (configurables):

| Tipo | Estrategia | Tamaño objetivo | Solape | Metadatos de cita |
|---|---|---|---|---|
| PDF / Office | Por página → secciones por títulos → tokens | 512 tokens | 64 | `page`, `sectionPath` |
| Presentaciones | 1 chunk por diapositiva (+ notas del orador) | ≤ 512 | 0 | `slide` |
| Markdown / web | Por encabezados H1–H3 → tokens | 512 | 64 | `sectionPath`, `url#anchor` |
| Transcripciones | Por segmentos de habla agrupados en ventanas de ~60 s | ~400 | 1 segmento | `startTimeMs`, `endTimeMs`, `speaker` |
| Texto libre | Tokens | 512 | 64 | `offset` |

### 8.4 Retrieval híbrido con fusión RRF y reranking

La búsqueda puramente vectorial falla con términos exactos (fórmulas, artículos de ley, nombres propios, siglas), muy frecuentes en material de estudio. Por eso knowledge-service implementa **retrieval híbrido**:

```mermaid
flowchart LR
    Q["Consulta + consultas expandidas"] --> E["Embedding de consulta<br/>(caché Redis)"]
    Q --> FTS["Full-text PostgreSQL<br/>websearch_to_tsquery + ts_rank_cd<br/>(config por idioma, unaccent)"]
    E --> VEC["pgvector HNSW<br/>cosine, ef_search=64<br/>filtro notebook/sources"]
    VEC --> RRF["Reciprocal Rank Fusion<br/>score = Σ 1/(k + rank), k=60"]
    FTS --> RRF
    RRF --> ACL["Filtro de permisos y<br/>fuentes seleccionadas"]
    ACL --> RR["Reranking cross-encoder (TEI)<br/>top 50 → top 8"]
    RR --> TH{"rerank_score ≥ umbral?"}
    TH -- "sí" --> PC["Expansión a contexto padre<br/>+ deduplicación"]
    TH -- "no" --> NO["Sin evidencia suficiente → 'no lo sé'"]
    PC --> OUT["Fragmentos con metadatos de cita"]
```

Consulta SQL híbrida (simplificada) ejecutada con `JdbcClient`:

```sql
WITH vector_hits AS (
    SELECT c.id, ROW_NUMBER() OVER (ORDER BY c.embedding <=> :queryEmbedding) AS rnk
    FROM knowledge.chunk_bge_m3 c
    WHERE c.notebook_id = :notebookId
      AND (cardinality(:sourceIds::uuid[]) = 0 OR c.source_id = ANY(:sourceIds))
    ORDER BY c.embedding <=> :queryEmbedding
    LIMIT 50
),
keyword_hits AS (
    SELECT c.id, ROW_NUMBER() OVER (ORDER BY ts_rank_cd(c.tsv, q) DESC) AS rnk
    FROM knowledge.chunk_bge_m3 c,
         websearch_to_tsquery(CAST(:tsConfig AS regconfig), unaccent(:query)) q
    WHERE c.notebook_id = :notebookId
      AND (cardinality(:sourceIds::uuid[]) = 0 OR c.source_id = ANY(:sourceIds))
      AND c.tsv @@ q
    ORDER BY ts_rank_cd(c.tsv, q) DESC
    LIMIT 50
)
SELECT id,
       COALESCE(1.0 / (60 + v.rnk), 0) + COALESCE(1.0 / (60 + k.rnk), 0) AS rrf_score
FROM vector_hits v
FULL OUTER JOIN keyword_hits k USING (id)
ORDER BY rrf_score DESC
LIMIT 50;
```

El reranker se integra en el pipeline modular de Spring AI como un `DocumentPostProcessor` propio:

```java
@Component
@RequiredArgsConstructor
class CrossEncoderReranker implements DocumentPostProcessor {

    private final RerankClient tei;          // @HttpExchange contra TEI /rerank
    private final RerankProperties props;

    @Override
    public List<Document> process(Query query, List<Document> documents) {
        if (documents.isEmpty()) return documents;
        var scores = tei.rerank(new RerankRequest(query.text(), documents.stream().map(Document::getText).toList()));
        return scores.stream()
                .filter(s -> s.score() >= props.minScore())
                .sorted(Comparator.comparingDouble(RerankScore::score).reversed())
                .limit(props.topK())
                .map(s -> documents.get(s.index()).mutate().score(s.score()).build())
                .toList();
    }
}
```

### 8.5 Cadena de Advisors del chat RAG

```mermaid
flowchart TB
    IN["Mensaje del usuario"] --> A1["① GuardrailAdvisor<br/>SafeGuardAdvisor + detector de prompt injection"]
    A1 --> A2["② MessageChatMemoryAdvisor<br/>últimos N mensajes + resumen"]
    A2 --> A3["③ RetrievalAugmentationAdvisor"]
    subgraph RAG["RAG modular"]
        direction LR
        T1["CompressionQueryTransformer<br/>(historial → consulta autónoma)"] --> T2["RewriteQueryTransformer"]
        T2 --> T3["TranslationQueryTransformer<br/>(idioma de las fuentes)"]
        T3 --> X1["MultiQueryExpander (3)"]
        X1 --> R1["GrpcDocumentRetriever<br/>→ knowledge-service"]
        R1 --> J1["DocumentJoiner + dedupe"]
        J1 --> P1["CrossEncoderReranker"]
        P1 --> AUG["ContextualQueryAugmenter<br/>(allowEmptyContext=false → 'no lo sé')"]
    end
    A3 --- RAG
    A3 --> A4["④ CitationAdvisor<br/>numera fragmentos [1..n], exige citas"]
    A4 --> A5["⑤ UsageMetricsAdvisor<br/>tokens, coste, latencia → Micrometer + Kafka"]
    A5 --> LLM["ChatModel (proveedor del usuario)"]
    LLM --> A6["⑥ CitationValidationAdvisor<br/>verifica que cada [n] existe y es pertinente"]
    A6 --> OUT["Stream SSE: token · citation · suggestions · done"]
```

```java
@Configuration
class ChatAdvisorsConfig {

    @Bean
    RetrievalAugmentationAdvisor ragAdvisor(ChatClient.Builder fastModelBuilder,
                                            GrpcDocumentRetriever retriever,
                                            CrossEncoderReranker reranker,
                                            PromptCatalog prompts) {
        ChatClient.Builder fast = fastModelBuilder.clone();   // modelo pequeño para reescrituras

        return RetrievalAugmentationAdvisor.builder()
                .queryTransformers(
                        CompressionQueryTransformer.builder().chatClientBuilder(fast).build(),
                        RewriteQueryTransformer.builder().chatClientBuilder(fast).build())
                .queryExpander(MultiQueryExpander.builder()
                        .chatClientBuilder(fast).numberOfQueries(3).includeOriginal(true).build())
                .documentRetriever(retriever)
                .documentPostProcessors(reranker)
                .queryAugmenter(ContextualQueryAugmenter.builder()
                        .promptTemplate(prompts.get("rag/augment", "v3"))
                        .emptyContextPromptTemplate(prompts.get("rag/no-context", "v2"))
                        .allowEmptyContext(false)
                        .build())
                .build();
    }
}
```

Uso en el caso de uso de envío de mensaje:

```java
public Flux<ChatStreamEvent> answer(SendMessageCommand cmd) {
    Conversation conv = conversations.require(cmd.conversationId());
    ChatClient chat = modelResolver.chatClient(cmd.userId(), AiTask.CHAT);

    return chat.prompt()
            .system(s -> s.text(prompts.get(conv.mode().systemPromptKey(), conv.mode().promptVersion()))
                          .param("language", cmd.locale().getDisplayLanguage())
                          .param("notebookTitle", conv.notebookTitle()))
            .user(cmd.text())
            .advisors(a -> a
                    .param(ChatMemory.CONVERSATION_ID, conv.id().toString())
                    .param(RetrievalContext.NOTEBOOK_ID, conv.notebookId())
                    .param(RetrievalContext.SOURCE_IDS, conv.selectedSourceIds())
                    .param(RetrievalContext.USER_ID, cmd.userId()))
            .stream()
            .chatResponse()
            .transform(citationStreamMapper::toEvents);   // tokens + eventos de citas + métricas
}
```

### 8.6 Citas verificables

Las citas son el núcleo de la confianza en una herramienta de estudio. Mecanismo:

1. El `CitationAdvisor` inyecta el contexto como bloques numerados: `[1] (Tema 3, pág. 14) …texto…`.
2. El *system prompt* obliga a citar cada afirmación con `[n]` y prohíbe usar conocimiento externo en modo Q&A estricto.
3. El `CitationValidationAdvisor`, al finalizar el stream, comprueba:
   - que todos los `[n]` existen en el contexto entregado;
   - opcionalmente (modo "estricto"), que la frase citada es **coherente con el fragmento** usando un `FactCheckingEvaluator` con el modelo rápido.
4. Se emite un evento SSE `citation` por cada referencia con `chunkId`, `sourceId`, `page`/`startTimeMs` y un *snippet*, que la UI usa para abrir el PDF en la página exacta o el audio en el segundo exacto.
5. Las respuestas sin ninguna cita válida se marcan como `UNGROUNDED` en métricas (indicador de calidad).

### 8.7 Salida estructurada: flashcards, quizzes, mapas mentales

Todos los artefactos se modelan como **records de Java** con validación Bean Validation; Spring AI genera el JSON Schema y el `StructuredOutputValidationAdvisor` reintenta con el error de validación si el modelo devuelve JSON inválido.

```java
public record FlashcardSet(
        @NotEmpty @Size(max = 50) List<@Valid Flashcard> cards) {

    public record Flashcard(
            @NotBlank String front,
            @NotBlank String back,
            @NotNull CardType type,                 // BASIC, CLOZE, REVERSIBLE
            @NotNull Difficulty difficulty,         // EASY, MEDIUM, HARD
            @NotEmpty List<String> citationChunkIds,
            List<String> tags) {}
}

public record Quiz(
        @NotBlank String title,
        @NotEmpty List<@Valid Question> questions) {

    public sealed interface Question permits MultipleChoice, TrueFalse, OpenEnded {}

    public record MultipleChoice(String prompt, List<String> options, int correctIndex,
                                 String explanation, List<String> citationChunkIds) implements Question {}
    public record TrueFalse(String statement, boolean correct, String explanation,
                            List<String> citationChunkIds) implements Question {}
    public record OpenEnded(String prompt, String modelAnswer, List<RubricCriterion> rubric,
                            List<String> citationChunkIds) implements Question {}
}

public record MindMap(@NotBlank String root, @NotEmpty List<Node> children) {
    public record Node(String label, String summary, List<String> citationChunkIds, List<Node> children) {}
}
```

```java
FlashcardSet generateFlashcards(GenerationContext ctx, FlashcardOptions opts) {
    return modelResolver.chatClient(ctx.userId(), AiTask.CHAT).prompt()
            .system(prompts.get("studio/flashcards", "v4"))
            .user(u -> u.text(prompts.userTemplate("studio/flashcards"))
                        .param("count", opts.count())
                        .param("difficulty", opts.difficulty())
                        .param("language", ctx.language())
                        .param("context", ctx.numberedChunks()))
            .advisors(new StructuredOutputValidationAdvisor(validator, 2))   // hasta 2 reintentos de autocorrección
            .call()
            .entity(FlashcardSet.class);
}
```

**Deduplicación semántica:** antes de publicar `FlashcardsGenerated`, studio-service calcula embeddings del anverso de cada tarjeta y descarta las que tienen similitud coseno > 0,92 con tarjetas existentes del mismo mazo.

### 8.8 Map-reduce para documentos grandes

Para resúmenes y guías de estudio de cuadernos que exceden la ventana de contexto del modelo:

```mermaid
flowchart LR
    S["N fuentes / M secciones"] --> P["Particionado por presupuesto de tokens<br/>(TokenCountEstimator)"]
    P --> M1["Map: resumen sección 1"]
    P --> M2["Map: resumen sección 2"]
    P --> M3["Map: resumen sección …"]
    M1 & M2 & M3 --> C{"¿Cabe en la ventana?"}
    C -- "no" --> R1["Reduce intermedio (recursivo)"] --> C
    C -- "sí" --> R2["Reduce final con plantilla del artefacto<br/>+ conservación de citas"]
    R2 --> OUT["Artefacto"]
```

La fase *map* se ejecuta en paralelo con **virtual threads** y un límite de concurrencia por proveedor (para respetar los *rate limits* de APIs cloud o la capacidad de la GPU local).

### 8.9 Modos pedagógicos del chat

| Modo | Comportamiento | Implementación |
|---|---|---|
| **Q&A estricto** | Responde solo con lo que dicen las fuentes, siempre con citas; si no hay evidencia, lo dice. | `allowEmptyContext=false`, umbral de reranking alto. |
| **Tutor socrático** | No da la respuesta directamente: hace preguntas guía, da pistas graduales y valida el razonamiento del alumno. | *System prompt* específico + estado de "nivel de pista" en metadatos de la conversación. |
| **Explicar fácil (ELI5)** | Reformula con analogías y lenguaje simple, manteniendo citas. | Plantilla + temperatura moderada. |
| **Examinador** | Formula preguntas sobre las fuentes, evalúa la respuesta del usuario con rúbrica y registra el resultado en learning-service. | Tool calling: `recordQuizAnswer`, `getWeakTopics`. |
| **Abogado del diablo** | Contraargumenta las afirmaciones del usuario usando evidencia de las fuentes. | Plantilla + citas obligatorias. |

### 8.10 Agente de investigación profunda (tool calling + MCP)

Para preguntas complejas ("Compara las tres teorías del tema 4 y su evolución histórica"), el modo investigación usa un **agente con planificación**:

```mermaid
sequenceDiagram
    autonumber
    participant U as Usuario
    participant AG as ResearchAgent (chat-service)
    participant LLM as ChatModel
    participant T as Tools
    participant KN as knowledge-service
    participant MCP as MCP externo (SearXNG)

    U->>AG: Pregunta compleja
    AG->>LLM: Planificar → entity(ResearchPlan)
    LLM-->>AG: Plan: 4 sub-preguntas
    loop Por cada sub-pregunta (límite de iteraciones y de tool calls)
        AG->>LLM: Resolver sub-pregunta con tools
        LLM->>T: searchNotebook(query)
        T->>KN: gRPC Retrieve
        KN-->>T: fragmentos
        opt Búsqueda web habilitada
            LLM->>T: webSearch(query) (tool MCP)
            T->>MCP: tools/call
            MCP-->>T: resultados
        end
        T-->>LLM: resultados
        LLM-->>AG: hallazgo parcial con citas
        AG-->>U: SSE progress (paso n/4)
    end
    AG->>LLM: Síntesis final → informe con citas
    AG-->>U: SSE done + opción "guardar como nota"
```

```java
@Component
@RequiredArgsConstructor
class ResearchTools {

    private final RetrievalClient retrieval;

    @Tool(description = "Busca evidencia en las fuentes del cuaderno actual. Devuelve fragmentos numerados con su cita.")
    List<EvidenceSnippet> searchNotebook(
            @ToolParam(description = "Consulta específica y autocontenida") String query,
            ToolContext toolContext) {
        var ctx = ResearchContext.from(toolContext);      // userId y notebookId inyectados, no elegidos por el LLM
        return retrieval.retrieve(ctx.userId(), ctx.notebookId(), query, 6).toSnippets();
    }

    @Tool(description = "Lee el texto completo de un fragmento citado para profundizar.")
    ChunkDetail readChunk(@ToolParam(description = "ID del fragmento") String chunkId, ToolContext toolContext) {
        var ctx = ResearchContext.from(toolContext);
        return retrieval.getChunk(ctx.userId(), chunkId);  // verifica pertenencia al cuaderno
    }
}
```

**Salvaguardas del agente:** máximo de iteraciones y de llamadas a herramientas por ejecución (límites de *tool calls* de Spring AI 2.0.1), presupuesto de tokens, *timeout* global, identificadores de usuario/cuaderno inyectados vía `ToolContext` (nunca decididos por el modelo), y las tools MCP externas se registran por *allowlist* del administrador.

### 8.11 Podcast: guion multi-locutor y TTS

```java
public record PodcastScript(@NotBlank String title, @NotEmpty List<@Valid Segment> segments) {
    public record Segment(@NotBlank String chapter, @NotEmpty List<@Valid Line> lines) {}
    public record Line(@NotBlank String speakerId, @NotBlank String text,
                       Emotion emotion, List<String> citationChunkIds) {}
}
```

1. **Outline** con el modelo de chat (estructura, *beats* narrativos, preguntas que se plantearán).
2. **Guion** por capítulo respetando el perfil de cada locutor y la duración objetivo (≈ 150 palabras/minuto).
3. **Revisión** de coherencia y factualidad contra las fuentes (opcional, con `FactCheckingEvaluator`).
4. **TTS** línea a línea con `TextToSpeechModel`, voz por locutor; caché por hash (texto + voz) para regenerar solo lo editado.
5. **Mezcla** con FFmpeg (normalización EBU R128, silencios naturales entre turnos, intro/outro opcionales) y generación de WebVTT.

### 8.12 Gestión de prompts como código

- Los prompts viven en `src/main/resources/prompts/<dominio>/<nombre>/<versión>.st` (StringTemplate) con **front-matter** (descripción, variables, modelo recomendado, idioma).
- Un `PromptCatalog` los carga, valida variables al arrancar y expone la versión en cada traza y en cada artefacto generado (`promptVersion`), lo que permite **comparar versiones en la evaluación** y reproducir resultados.
- Tests de *snapshot* de prompts renderizados para detectar cambios accidentales.
- Los administradores pueden sobrescribir prompts desde config-server sin recompilar.

### 8.13 Guardrails y seguridad de LLM (OWASP Top 10 for LLM Applications)

| Riesgo | Mitigación en LeAIrning |
|---|---|
| **Prompt injection** (directa e indirecta desde documentos) | El contenido de las fuentes se encapsula como datos delimitados; *system prompt* con jerarquía explícita de instrucciones; detector heurístico + clasificador con modelo rápido para instrucciones incrustadas en documentos; las tools nunca reciben identificadores de seguridad del modelo. |
| **Divulgación de información sensible** | Retrieval siempre filtrado por `userId`/`notebookId` en SQL (no en el prompt); redacción de PII en logs; las claves de API nunca llegan al contexto del modelo. |
| **Manejo inseguro de la salida** | El Markdown generado se sanea en la UI (DOMPurify); la salida estructurada se valida contra esquema antes de persistir. |
| **Agencia excesiva** | Tools de solo lectura por defecto; las tools con efectos (crear nota, generar mazo) requieren confirmación del usuario en la UI; allowlist de servidores MCP. |
| **Consumo ilimitado** | Rate limiting en gateway, cuotas de tokens por usuario, límites de iteraciones del agente, tamaño máximo de entrada, *timeouts*. |
| **Envenenamiento de datos / embeddings** | Las fuentes son privadas por usuario; los cuadernos compartidos muestran el origen de cada fuente; detección de duplicados. |
| **Desinformación / alucinación** | Citas obligatorias y validadas, modo "no lo sé", evaluación continua de *faithfulness*. |
| **Fuga del system prompt** | Los prompts no contienen secretos; se asume que pueden filtrarse. |

### 8.14 Evaluación continua de la IA (LLMOps)

```mermaid
flowchart LR
    GS["Golden dataset versionado<br/>(documentos públicos: apuntes CC-BY,<br/>Wikipedia, BOE, papers arXiv)<br/>+ preguntas/respuestas de referencia"] --> RUN["eval-runner<br/>(JUnit + Testcontainers + modelos)"]
    FB["Feedback 👎 de usuarios<br/>(AnswerRated, opt-in)"] --> CUR["Curación manual"] --> GS
    RUN --> M1["Retrieval: Recall@k, MRR, nDCG"]
    RUN --> M2["Generación: faithfulness,<br/>answer relevancy (RelevancyEvaluator),<br/>citation precision"]
    RUN --> M3["Estructurado: % JSON válido,<br/>% flashcards con cita, duplicados"]
    M1 & M2 & M3 --> REP["Informe HTML + métricas a Prometheus"]
    REP --> GATE{"¿Regresión > umbral?"}
    GATE -- "sí" --> FAIL["Falla el pipeline / bloquea release"]
    GATE -- "no" --> OK["Publica badge de calidad"]
```

- El golden dataset usa **solo contenido real con licencia abierta** (no datos sintéticos): apuntes universitarios CC-BY, artículos de Wikipedia, legislación del BOE, papers de arXiv.
- Se evalúan **combinaciones** (modelo de embeddings × chunking × reranker × prompt) para fundamentar decisiones con datos, y los resultados se publican en la documentación ("¿Qué modelo local da mejores resultados en español?").
- Ejecución: en cada PR que toca `prompts/` o `knowledge-service` (subconjunto rápido con Ollama), y completa cada noche.

### 8.15 Optimización de coste y latencia

| Técnica | Dónde |
|---|---|
| **Modelo rápido** para tareas auxiliares (reescritura de consulta, clasificación, títulos de conversación) | chat-service |
| Caché de embeddings de consultas (Redis) y de resultados de retrieval por (consulta normalizada, fuentes, versión de índice) | knowledge-service |
| *Prompt caching* del proveedor (prefijo estable: system prompt + contexto de fuentes) cuando el proveedor lo soporta | chat-service, studio-service |
| Batching de embeddings y TTS | knowledge-service, podcast-service |
| Compresión de contexto (padres solo si aportan; deduplicación) | knowledge-service |
| Resumen progresivo de la memoria conversacional | chat-service |
| Estimación de coste por modelo (tabla de precios configurable) y presupuesto por usuario | starter-ai + user-service |

---

## 9. Comunicación asíncrona con Apache Kafka

### 9.1 Principios

1. **Eventos de dominio en pasado** (`SourceIndexed`, `ArtifactGenerated`) para hechos; **comandos en imperativo** (`GenerateArtifact`) solo para colas de trabajo con un único consumidor lógico.
2. **Cada evento pertenece a un único servicio propietario** (el que publica); el esquema es su *Published Language*.
3. **At-least-once + consumidores idempotentes** = efectivamente una vez desde el punto de vista del negocio.
4. **Outbox transaccional** en todos los productores: nunca `kafkaTemplate.send()` dentro de una transacción de base de datos sin outbox.
5. **Claim check** para payloads grandes (> 256 KB): el evento lleva una URI de MinIO.
6. **Eventos sin contenido sensible** innecesario: se publican identificadores y metadatos, no el texto de los mensajes de chat.
7. **Compatibilidad hacia atrás** obligatoria (`BACKWARD_TRANSITIVE` en Apicurio); cambios incompatibles = nuevo topic `.v2`.

### 9.2 Topología del clúster

| Entorno | Brokers | Modo | Replication factor | `min.insync.replicas` |
|---|---|---|---|---|
| Homelab (Compose `lite`) | 1 (broker + controller combinados) | KRaft | 1 | 1 |
| Compose `full` | 3 | KRaft | 3 | 2 |
| Kubernetes | 3 (Strimzi operator) | KRaft | 3 | 2 |

Configuración de productores: `acks=all`, `enable.idempotence=true`, `compression.type=zstd`, `linger.ms=10`.

### 9.3 Convención de nombres

```
leairning.<bounded-context>.<tipo-de-flujo>.v<versión>
         │                 │
         │                 └─ events | commands | progress | stats
         └─ source, ingestion, knowledge, notebook, studio, podcast, learning, user, ai, notification
```

Topics derivados: `<topic>-retry-<n>` (reintentos no bloqueantes) y `<topic>.dlt` (dead letter).

### 9.4 Catálogo de topics

| Topic | Productor | Consumidores | Clave (orden) | Particiones | Retención | Tipo |
|---|---|---|---|:---:|---|---|
| `leairning.user.events.v1` | auth-server, user-service | todos | `userId` | 6 | compactado + 30 d | Eventos |
| `leairning.notebook.events.v1` | notebook-service | source, chat, studio, podcast, learning, knowledge, notification | `notebookId` | 12 | 30 d | Eventos |
| `leairning.source.events.v1` | source-service | ingestion, knowledge, chat, notification | `sourceId` | 12 | 30 d | Eventos |
| `leairning.ingestion.events.v1` | ingestion-service | source, knowledge | `sourceId` | 12 | 14 d | Eventos |
| `leairning.ingestion.progress.v1` | ingestion-service | source, notification | `sourceId` | 6 | 1 d | Progreso |
| `leairning.knowledge.events.v1` | knowledge-service | source, studio, notification | `sourceId` | 12 | 30 d | Eventos |
| `leairning.studio.commands.v1` | studio-service (API) | studio-service (workers) | `notebookId` | 12 | 7 d | Comandos |
| `leairning.studio.events.v1` | studio-service | learning, notebook, notification | `notebookId` | 12 | 30 d | Eventos |
| `leairning.podcast.commands.v1` | podcast-service (API) | podcast-service (orquestador) | `podcastId` | 6 | 7 d | Comandos |
| `leairning.podcast.events.v1` | podcast-service | notification | `podcastId` | 6 | 30 d | Eventos |
| `leairning.chat.events.v1` | chat-service | notification, eval-collector | `conversationId` | 6 | 30 d | Eventos |
| `leairning.learning.reviews.v1` | learning-service | learning-service (Streams) | `userId` | 12 | 365 d | Eventos |
| `leairning.learning.events.v1` | learning-service | notification | `userId` | 6 | 30 d | Eventos |
| `leairning.learning.stats.v1` | learning-service (Streams) | learning-service, notification | `userId` | 6 | compactado | Estadísticas |
| `leairning.ai.usage.v1` | todos los servicios de IA | user-service (cuotas), analytics | `userId` | 6 | 90 d | Eventos |
| `leairning.notification.commands.v1` | cualquier servicio | notification-service | `userId` | 6 | 7 d | Comandos |
| `leairning.gdpr.erasure.v1` | user-service (orquestador) | todos | `userId` | 3 | 30 d | Saga |
| `leairning.gdpr.erasure-ack.v1` | todos | user-service | `userId` | 3 | 30 d | Saga |

**Grupos de consumidores:** `<servicio>.<propósito>` (p. ej. `notification-service.realtime`, `knowledge-service.indexer`). Un servicio puede tener varios grupos sobre el mismo topic si necesita procesamientos independientes.

### 9.5 Envelope de eventos (CloudEvents 1.0)

Todos los eventos usan el formato **CloudEvents** en *binary mode* (atributos en cabeceras Kafka, `data` en el valor):

| Cabecera Kafka | Ejemplo | Propósito |
|---|---|---|
| `ce_specversion` | `1.0` | Versión CloudEvents |
| `ce_id` | `01JDX...` (UUIDv7/ULID) | Identificador único → **idempotencia** |
| `ce_source` | `/leairning/knowledge-service` | Servicio productor |
| `ce_type` | `com.leairning.knowledge.SourceIndexed.v1` | Tipo de evento (enrutado del consumidor) |
| `ce_subject` | `source/7f3a...` | Agregado afectado |
| `ce_time` | `2026-11-28T10:15:30.123Z` | Momento del hecho |
| `ce_dataschema` | `apicurio://leairning/SourceIndexed/1` | Esquema |
| `ce_leairninguserid` | `u_123` | Usuario (extensión) |
| `ce_leairningcorrelationid` | `corr_...` | Correlación de saga |
| `traceparent` | `00-...-...-01` | Propagación W3C Trace Context |

Ejemplo de `data` para `SourceIndexed`:

```json
{
  "sourceId": "7f3a2c1e-...",
  "notebookId": "c19d...",
  "ownerId": "u_123",
  "embeddingModel": "ollama/bge-m3",
  "embeddingDimensions": 1024,
  "chunkCount": 214,
  "tokenCount": 98112,
  "language": "es",
  "indexVersion": 3,
  "durationMs": 18234
}
```

Ejemplo de `DocumentParsed` con **claim check**:

```json
{
  "sourceId": "7f3a2c1e-...",
  "notebookId": "c19d...",
  "contentUri": "s3://leairning-parsed/7f3a2c1e/v3.jsonl.zst",
  "contentSha256": "9b1c...",
  "chunkCount": 214,
  "pageCount": 96,
  "language": "es",
  "pipelineVersion": "2.3.0",
  "extractor": "tika+pdfbox"
}
```

### 9.6 Catálogo de eventos de dominio

| Evento | Propietario | Significado | Consumidores y reacción |
|---|---|---|---|
| `UserRegistered` | auth-server | Alta de usuario | user-service crea perfil; notification envía bienvenida |
| `UserDeletionRequested` | user-service | Inicio de borrado RGPD | Todos: inician su parte de la saga de borrado |
| `ModelSettingsChanged` | user-service | Cambio de proveedor/modelo | Servicios de IA invalidan caché; knowledge evalúa reindexado |
| `QuotaExceeded` | user-service | Se agotó el presupuesto | notification avisa; servicios de IA rechazan nuevas peticiones |
| `NotebookCreated` / `Updated` | notebook-service | Ciclo de vida | Proyecciones locales (título, idioma) |
| `NotebookShared` | notebook-service | Cambio de ACL | Réplicas locales de permisos |
| `NotebookDeleted` | notebook-service | Borrado definitivo | Saga de borrado en cascada (§9.8) |
| `NoteCreated` | notebook-service | Nota creada | (futuro) indexado de notas como fuente |
| `SourceRegistered` | source-service | Fuente lista para procesar | ingestion inicia el pipeline |
| `SourceDeletionRequested` | source-service | Eliminar fuente | knowledge purga chunks; chat marca citas huérfanas |
| `SourceReindexRequested` | source-service | Reprocesar | ingestion/knowledge reprocesan |
| `IngestionStarted` / `IngestionProgress` | ingestion-service | Progreso | source actualiza estado; notification SSE |
| `DocumentParsed` | ingestion-service | Texto y chunks disponibles (claim check) | knowledge genera embeddings |
| `IngestionFailed` | ingestion-service | Error no recuperable | source → `FAILED`; notification avisa con causa legible |
| `SourceIndexed` | knowledge-service | Fuente consultable | source → `READY`; studio genera guía; notification |
| `IndexingFailed` | knowledge-service | Error de indexado | source → `FAILED` |
| `SourceChunksPurged` | knowledge-service | Compensación completada | source finaliza borrado |
| `GenerateArtifactRequested` | studio-service | Comando de generación | workers de studio |
| `ArtifactGenerated` / `Failed` | studio-service | Resultado | notification; notebook (nota automática opcional) |
| `FlashcardsGenerated` / `QuizGenerated` | studio-service | Material de práctica listo | learning crea mazos/quizzes |
| `PodcastRequested` | podcast-service | Comando | orquestador de podcast |
| `PodcastProgress` / `PodcastReady` / `PodcastFailed` | podcast-service | Progreso/resultado | notification |
| `MessageAnswered` | chat-service | Métricas de una respuesta (sin contenido) | analítica, evaluación |
| `AnswerRated` | chat-service | Feedback del usuario | eval-collector |
| `ReviewRecorded` | learning-service | Repaso de tarjeta | Kafka Streams (estadísticas) |
| `QuizCompleted` | learning-service | Fin de intento | Streams; notification (resultado) |
| `ReviewsDue` | learning-service | Hay repasos pendientes hoy | notification (resumen diario) |
| `StudyStreakAchieved` | learning-service | Logro | notification |
| `AiUsageRecorded` | servicios de IA | Tokens y coste de una llamada | user-service (cuotas) |

### 9.7 Transactional Outbox con Spring Modulith

Cada servicio usa el **Event Publication Registry** de Spring Modulith (tabla `event_publication`) para garantizar que el evento se persiste en la **misma transacción** que el cambio de estado, y la **externalización** de eventos para enviarlos a Kafka:

```java
@Externalized("leairning.source.events.v1::#{sourceId()}")   // topic::clave de partición
public record SourceRegistered(UUID sourceId, UUID notebookId, String ownerId,
                               SourceType type, MediaType mediaType, String objectKey,
                               long sizeBytes, String sha256) implements DomainEvent {}
```

```java
@Service
@RequiredArgsConstructor
class ConfirmUploadService implements ConfirmUploadUseCase {

    private final SourceRepository sources;
    private final ObjectStorage storage;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional
    public void confirm(UUID sourceId, UserId user) {
        Source source = sources.requireOwnedBy(sourceId, user);
        ObjectMetadata meta = storage.head(source.objectKey());   // verifica que existe y su tamaño
        source.markRegistered(meta.size(), meta.sha256());        // transición de estado (dominio)
        sources.save(source);
        events.publishEvent(source.registeredEvent());            // se guarda en event_publication (misma TX)
    }
}
```

Tras el *commit*, Modulith publica el evento en Kafka y marca la publicación como completada. Si Kafka no está disponible, las publicaciones incompletas se **reintentan al arrancar y periódicamente** (`spring.modulith.events.republish-outstanding-events-on-restart=true` + job programado). Las publicaciones completadas se purgan tras 7 días.

> **Alternativa evaluada (ADR-005):** Debezium + Kafka Connect leyendo el WAL de PostgreSQL. Se descarta para homelab por coste operativo (un componente más con estado), pero se documenta como evolución para producción a gran escala.

### 9.8 Consumidores idempotentes, reintentos y DLT

```java
@Component
@RequiredArgsConstructor
class DocumentParsedListener {

    private final IndexSourceUseCase indexSource;
    private final ProcessedEventStore processed;   // tabla processed_event(consumer_group, event_id) PK

    @RetryableTopic(
            attempts = "5",
            backoff = @Backoff(delay = 2_000, multiplier = 3.0, maxDelay = 120_000),
            exclude = { InvalidEventException.class, SourceNotFoundException.class },
            dltStrategy = DltStrategy.FAIL_ON_ERROR,
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE)
    @KafkaListener(topics = "leairning.ingestion.events.v1",
                   groupId = "knowledge-service.indexer",
                   filter = "cloudEventTypeFilter:com.leairning.ingestion.DocumentParsed.v1")
    @Transactional
    void on(DocumentParsed event, @Header("ce_id") String eventId) {
        if (!processed.markIfNew("knowledge-service.indexer", eventId)) {
            return;                                 // duplicado: ya procesado
        }
        indexSource.index(event);
    }

    @DltHandler
    void onDlt(DocumentParsed event, @Header(KafkaHeaders.EXCEPTION_MESSAGE) String error) {
        indexSource.markFailed(event.sourceId(), error);   // publica IndexingFailed → la UI muestra el error
    }
}
```

| Clase de error | Ejemplo | Tratamiento |
|---|---|---|
| Transitorio | Timeout del proveedor de IA, 429, BD no disponible | Reintentos no bloqueantes con *backoff* exponencial (`-retry-n`) |
| Permanente de datos | Esquema inválido, fuente inexistente | Directo a DLT, sin reintentos |
| Permanente de negocio | PDF protegido con contraseña, idioma no soportado | Evento de fallo de negocio (`IngestionFailed`) con causa legible, sin DLT |
| *Poison pill* (deserialización) | Bytes corruptos | `ErrorHandlingDeserializer` → DLT |

**Operación de DLT:** endpoint de administración `POST /internal/admin/dlt/{topic}/replay` y panel en Grafana con mensajes en DLT por topic (alerta si > 0 durante 10 min).

### 9.9 Sagas

#### 9.9.1 Saga de ingesta (coreografía)

```mermaid
sequenceDiagram
    autonumber
    participant SRC as source-service
    participant K as Kafka
    participant ING as ingestion-service
    participant KN as knowledge-service
    participant ST as studio-service
    participant NT as notification-service

    SRC->>K: SourceRegistered
    K->>ING: SourceRegistered
    ING->>K: IngestionStarted
    K->>SRC: estado EXTRACTING
    ING->>K: IngestionProgress (extracción 40 %, chunking 80 %)
    K->>NT: SSE progreso
    alt Éxito
        ING->>K: DocumentParsed (claim check)
        K->>SRC: estado INDEXING
        K->>KN: DocumentParsed
        KN->>K: SourceIndexed
        K->>SRC: estado READY
        K->>ST: genera SOURCE_GUIDE
        K->>NT: "Fuente lista"
    else Fallo de extracción
        ING->>K: IngestionFailed {reason: PASSWORD_PROTECTED}
        K->>SRC: estado FAILED (+ motivo)
        K->>NT: "No se pudo procesar: el PDF está protegido"
    else Fallo de indexado
        KN->>K: IndexingFailed
        K->>SRC: estado FAILED (reintentable)
    end
```

#### 9.9.2 Saga de borrado de cuaderno (coreografía con compensación)

```mermaid
sequenceDiagram
    autonumber
    participant NB as notebook-service
    participant K as Kafka
    participant SRC as source-service
    participant KN as knowledge-service
    participant CH as chat-service
    participant ST as studio-service
    participant LR as learning-service
    participant PD as podcast-service

    NB->>K: NotebookDeleted (tras 30 días en papelera o borrado definitivo)
    par Reacciones independientes e idempotentes
        K->>SRC: borra objetos MinIO (originales + parsed) y registros
        K->>KN: DELETE chunks WHERE notebook_id
        K->>CH: borra conversaciones y memoria
        K->>ST: borra artefactos y exportaciones
        K->>LR: borra mazos, historial de repaso
        K->>PD: borra audios
    end
    Note over SRC,PD: Cada servicio publica *Purged; un job de reconciliación<br/>detecta datos huérfanos y re-dispara la limpieza.
```

#### 9.9.3 Saga de derecho al olvido RGPD (orquestación)

El `user-service` actúa como **orquestador**: publica `UserDeletionRequested` en `leairning.gdpr.erasure.v1`, espera un `ErasureAcknowledged` de cada servicio registrado en `leairning.gdpr.erasure-ack.v1`, reintenta a los que no respondan en 24 h y, cuando todos confirman, ordena al auth-server eliminar la identidad y genera un **certificado de borrado** (registro auditable sin datos personales).

#### 9.9.4 Saga de podcast (orquestación con estado persistido)

El podcast-service persiste el estado de cada paso (`OUTLINE_DONE`, `SCRIPT_DONE`, `TTS_IN_PROGRESS(37/120)`, `MIXING`, `READY`) y es **reanudable**: si el pod se reinicia, retoma desde el último paso confirmado gracias a que cada paso es idempotente y sus resultados intermedios se guardan en MinIO.

### 9.10 Gobierno de esquemas

- Los esquemas JSON Schema viven en `contracts/events/` junto a ejemplos válidos e inválidos.
- En CI: validación de los ejemplos, generación de records Java (`jsonschema2pojo` o generador propio a records) y comprobación de compatibilidad contra **Apicurio Registry** (`BACKWARD_TRANSITIVE`).
- En runtime: el serializador registra/valida el esquema; el consumidor ignora campos desconocidos (*tolerant reader*).
- Documentación AsyncAPI 3.0 generada con **Springwolf** a partir de los `@KafkaListener` y publicadores (§15).

### 9.11 Ordenación, particionado y concurrencia

- La **clave de partición** se elige por el agregado cuyo orden importa: `sourceId` para el ciclo de vida de una fuente, `userId` para repasos y estadísticas, `notebookId` para comandos de studio (evita generar dos artefactos del mismo cuaderno concurrentemente si se desea).
- `concurrency` del contenedor del listener ≤ número de particiones; los workers de IA usan *virtual threads* dentro de cada mensaje, pero procesan las particiones con `max.poll.records` bajo (1–5) y `max.poll.interval.ms` alto (10 min) porque cada mensaje puede tardar minutos.
- Para trabajos muy largos (podcast), el consumidor confirma el comando rápido tras persistir el job y la ejecución continúa de forma asíncrona y reanudable, evitando *rebalances* por exceso de `max.poll.interval.ms`.

---

## 10. Comunicación síncrona y resiliencia

### 10.1 Cuándo síncrono y cuándo asíncrono

| Interacción | Estilo | Motivo |
|---|---|---|
| SPA → servicios | REST/JSON vía gateway | Interacción de usuario, respuesta inmediata |
| Chat → knowledge (retrieval) | **gRPC** unario | Ruta crítica de latencia, contrato fuertemente tipado, HTTP/2 |
| studio/podcast → knowledge | gRPC | Idem |
| learning → studio (corrección con rúbrica) | REST interno (`@HttpExchange`) | Respuesta necesaria para continuar el quiz |
| Servicios de IA → user-service (credenciales) | REST interno + caché | Lectura poco frecuente, cacheada |
| Todo lo demás entre servicios | **Kafka** | Desacoplamiento, procesos largos, *fan-out* |

### 10.2 Clientes HTTP declarativos (Spring Framework 7)

```java
@HttpExchange("/internal/v1")
public interface NotebookPermissionsClient {

    @GetExchange("/notebooks/{notebookId}/permissions/{userId}")
    NotebookPermission permission(@PathVariable UUID notebookId, @PathVariable String userId);
}

@Configuration
@ImportHttpServices(group = "notebook", types = NotebookPermissionsClient.class)
class HttpClientsConfig {
    // baseUrl, OAuth2 client_credentials y timeouts por grupo en application.yml:
    // spring.http.serviceclient.notebook.base-url=lb://notebook-service
}
```

### 10.3 Versionado de API

Se usa el **versionado de API nativo de Spring Framework 7** con estrategia de *path segment* (`/api/v1/...`) para la API pública, y deprecación documentada:

```java
@RestController
@RequestMapping("/api/{version}/notebooks")
class NotebookController {

    @GetMapping(version = "1")
    Page<NotebookSummaryV1> listV1(Pageable pageable) { ... }

    @GetMapping(version = "2")      // v2 añade estadísticas de aprendizaje embebidas
    Page<NotebookSummaryV2> listV2(Pageable pageable) { ... }
}
```

Respuestas de error homogéneas con **Problem Details (RFC 9457)**:

```json
{
  "type": "https://docs.leairning.dev/errors/quota-exceeded",
  "title": "Cuota de IA agotada",
  "status": 429,
  "detail": "Has consumido el 100 % de tu presupuesto mensual de tokens.",
  "instance": "/api/v1/conversations/3f2.../messages",
  "traceId": "4bf92f3577b34da6a3ce929d0e0e4736",
  "resetAt": "2026-12-01T00:00:00Z"
}
```

### 10.4 Patrones de resiliencia

| Patrón | Implementación | Aplicación |
|---|---|---|
| **Timeouts** | Configurados por cliente (conexión 2 s; lectura según operación) | Todas las llamadas salientes |
| **Retry con backoff + jitter** | `@Retryable` de Spring Framework 7 / Resilience4j | Llamadas idempotentes; proveedores de IA ante 429/503 |
| **Circuit breaker** | Spring Cloud Circuit Breaker + Resilience4j | gateway → servicios; servicios → proveedores de IA; chat → knowledge |
| **Bulkhead / límite de concurrencia** | `@ConcurrencyLimit` (Framework 7) / Resilience4j Bulkhead | Llamadas a GPU local, OCR, FFmpeg |
| **Fallback** | Respuestas degradadas | Si falla el reranker → se usa el orden RRF; si falla el LLM → mensaje claro y el resto de la app sigue operativa |
| **Rate limiting** | Redis token bucket (gateway) + límite por proveedor (cliente) | Protección de costes y de la GPU |
| **Health checks y readiness** | Actuator `liveness`/`readiness` con grupos | Kubernetes / Compose `depends_on: condition: service_healthy` |
| **Graceful shutdown** | `server.shutdown=graceful` + parada ordenada de listeners Kafka | Despliegues sin pérdida de trabajo |

```java
@Component
@RequiredArgsConstructor
class ResilientRetrievalClient implements RetrievalClient {

    private final RetrievalServiceGrpc.RetrievalServiceBlockingStub stub;

    @Override
    @CircuitBreaker(name = "knowledge", fallbackMethod = "keywordOnlyFallback")
    @Retryable(maxRetries = 2, delay = 100, multiplier = 2, jitter = 50,
               includes = StatusRuntimeException.class)
    public RetrieveResponse retrieve(RetrieveRequest request) {
        return stub.withDeadlineAfter(800, TimeUnit.MILLISECONDS).retrieve(request);
    }

    RetrieveResponse keywordOnlyFallback(RetrieveRequest request, Throwable cause) {
        return RetrieveResponse.newBuilder()
                .setDiagnostics(RetrievalDiagnostics.newBuilder().build())
                .build();   // la conversación informa de que la búsqueda está degradada
    }
}
```

---

## 11. Seguridad

### 11.1 Modelo de autenticación (BFF + resource servers)

```mermaid
sequenceDiagram
    autonumber
    participant B as Navegador (SPA)
    participant GW as gateway (BFF, OAuth2 Client)
    participant AS as auth-server
    participant RS as Servicio (Resource Server)

    B->>GW: GET /app
    GW-->>B: 302 → /oauth2/authorization/leairning
    B->>AS: /oauth2/authorize (code + PKCE S256)
    AS-->>B: Login (local u OIDC federado) → consentimiento
    AS-->>B: 302 → gateway /login/oauth2/code?code=...
    B->>GW: code
    GW->>AS: POST /oauth2/token (code + verifier)
    AS-->>GW: access_token (JWT, 5 min) + refresh_token
    GW-->>B: Set-Cookie SESSION (HttpOnly, Secure, SameSite=Strict)
    B->>GW: GET /api/v1/notebooks (cookie + X-XSRF-TOKEN)
    GW->>RS: Authorization: Bearer <JWT> (TokenRelay)
    RS->>RS: valida firma (JWKS cacheado), iss, aud, exp, scopes
    RS-->>GW: 200
    GW-->>B: 200
```

- **Ningún token llega al navegador** (mitiga robo de tokens por XSS).
- Access tokens de vida corta (5 min) y revocación. Sin *refresh token rotation*: el gateway es un cliente confidencial que guarda los tokens cifrados, y con rotación las peticiones concurrentes reutilizaban el mismo refresh token y Keycloak cerraba la sesión.
- Los resource servers validan `aud` específica por servicio (`aud: notebook-service`), evitando la reutilización de tokens entre servicios.
- **Llamadas servicio-a-servicio:** `client_credentials` con scopes `internal:*`; los endpoints `/internal/**` no se enrutan en el gateway y exigen esos scopes. En Kubernetes se añade **mTLS** (service mesh opcional, p. ej. Linkerd) y `NetworkPolicies`.
- **Propagación de identidad en eventos:** el `userId` viaja como extensión CloudEvents; los consumidores no confían ciegamente en él para autorizar acciones de usuario, solo para atribuir datos ya autorizados en origen.

### 11.2 Autorización

| Nivel | Mecanismo |
|---|---|
| Rol global | `ROLE_USER`, `ROLE_ADMIN` (claim `roles`) |
| Scope OAuth2 | `@PreAuthorize("hasAuthority('SCOPE_notebooks:write')")` |
| Recurso (ABAC) | `@PreAuthorize("@notebookAcl.canEdit(#notebookId, authentication)")` con réplica local de ACL alimentada por eventos |
| Datos | Toda consulta incluye `owner_id`/`notebook_id`; las consultas vectoriales filtran en SQL, nunca solo en la aplicación |
| Fila (defensa en profundidad, opcional) | PostgreSQL Row-Level Security con `SET app.current_user` por transacción |

### 11.3 Protección de secretos y datos

- **Claves de API de proveedores de IA:** cifrado envolvente AES-256-GCM; KEK desde `config-server` cifrado o HashiCorp Vault / OpenBao (perfil `vault`); nunca se registran en logs ni trazas (filtro de redacción en `leairning-starter-observability`).
- **MinIO:** buckets privados, cifrado SSE-S3, URLs prefirmadas de corta duración, política de *lifecycle* para borrar subidas incompletas.
- **Contraseñas:** Argon2id (`Argon2PasswordEncoder`).
- **Datos en tránsito:** TLS en el borde (Caddy/Traefik delante del gateway en homelab, con certificados automáticos); TLS interno opcional.
- **Backups cifrados** (pgBackRest / `pg_dump` + restic) documentados en el runbook.

### 11.4 Seguridad de la aplicación

| Amenaza | Mitigación |
|---|---|
| SSRF al ingerir URLs | Mitigación SSRF de Spring Boot 4.1 en clientes HTTP + validador propio de destinos (DNS pinning, bloqueo de IPs privadas y metadata), allowlist de esquemas |
| Ficheros maliciosos | Verificación de tipo por *magic bytes*, límites de tamaño, ClamAV opcional, procesamiento en contenedor sin red saliente (ingestion-worker *sandbox* en Kubernetes) |
| Zip bombs / PDFs patológicos | Límites de páginas, de tiempo de extracción y de memoria por tarea |
| XSS | CSP estricta, saneado del Markdown generado por la IA |
| CSRF | Cookie `XSRF-TOKEN` + cabecera en la SPA |
| Enumeración / fuerza bruta | Rate limiting en login, bloqueo progresivo, MFA |
| Dependencias vulnerables | OWASP Dependency-Check / Trivy, Renovate, SBOM CycloneDX firmado |
| Imágenes | Imágenes *distroless* o Paketo, usuario no root, `readOnlyRootFilesystem`, firmadas con cosign |

### 11.5 Modelo de amenazas (STRIDE resumido)

| Activo | S | T | R | I | D | E |
|---|---|---|---|---|---|---|
| Fuentes del usuario (MinIO) | OAuth2 + presigned | SHA-256 + versionado | Auditoría | Buckets privados | Cuotas de almacenamiento | ACL por cuaderno |
| Claves de proveedores IA | — | AES-GCM (autenticado) | Auditoría de cambios | Cifrado envolvente | — | Endpoint interno con scope |
| Retrieval (pgvector) | JWT | — | Trazas | Filtro SQL obligatorio | Rate limit | ABAC |
| Servidor MCP | PAT/OAuth | — | Log de cada tool | Revalidación de permisos | Rate limit propio | Scope `mcp` |
| Bus Kafka | SASL/SCRAM (perfil full) | ACLs por topic | Inmutabilidad del log | Sin PII innecesaria | Cuotas de productor | ACLs de escritura por servicio |

---

## 12. Gestión de datos y almacenamiento

### 12.1 Database-per-service

| Servicio | Base de datos / schema | Tecnología de acceso | Datos principales |
|---|---|---|---|
| auth-server | `auth` | Spring Data JDBC + esquema de Spring Authorization Server | Usuarios locales, clientes, autorizaciones, consentimientos, PATs |
| user-service | `users` | JPA | Perfiles, proveedores IA (cifrados), asignaciones de modelos, consumo |
| notebook-service | `notebooks` | JPA | Cuadernos, colaboradores, notas |
| source-service | `sources` | JPA | Fuentes, estados, metadatos de objetos |
| ingestion-service | `ingestion` | JDBC | Jobs, intentos, versiones del pipeline |
| knowledge-service | `knowledge` | **JdbcClient** + pgvector | Chunks, embeddings, `tsvector`, índices por modelo |
| chat-service | `chat` | JPA + `JdbcChatMemoryRepository` | Conversaciones, mensajes, citas, feedback, memoria |
| studio-service | `studio` | JPA (JSONB para contenido) | Artefactos, transformaciones, jobs |
| podcast-service | `podcast` | JPA | Podcasts, guiones (JSONB), perfiles, estado de pasos |
| learning-service | `learning` | JPA + JDBC | Mazos, tarjetas FSRS, logs de repaso, quizzes, intentos, planes |
| notification-service | `notifications` | JPA | Bandeja, preferencias, plantillas, suscripciones push |

Cada servicio: usuario de BD propio con permisos solo sobre su schema, migraciones **Flyway** versionadas en el propio servicio, tablas `event_publication` (outbox) y `processed_event` (idempotencia).

### 12.2 Modelo de datos de knowledge-service

```mermaid
erDiagram
    EMBEDDING_SPACE ||--o{ CHUNK : contiene
    CHUNK ||--o| CHUNK : "parent_id"
    EMBEDDING_SPACE {
        uuid id PK
        string model_id "ollama/bge-m3"
        int dimensions "1024"
        string distance "cosine"
        string status "ACTIVE | BUILDING | RETIRED"
        string table_name "chunk_bge_m3"
    }
    CHUNK {
        uuid id PK
        uuid source_id
        uuid notebook_id
        string owner_id
        uuid parent_id FK
        int ordinal
        text content
        vector embedding "vector(1024)"
        tsvector tsv "GENERATED"
        string lang
        int page
        bigint start_time_ms
        bigint end_time_ms
        string section_path
        int token_count
        int index_version
        jsonb metadata
        timestamptz created_at
    }
```

```sql
CREATE TABLE knowledge.chunk_bge_m3 (
    id             uuid PRIMARY KEY,
    source_id      uuid        NOT NULL,
    notebook_id    uuid        NOT NULL,
    owner_id       text        NOT NULL,
    parent_id      uuid        REFERENCES knowledge.chunk_bge_m3(id) ON DELETE CASCADE,
    ordinal        int         NOT NULL,
    content        text        NOT NULL,
    embedding      vector(1024),
    lang           regconfig   NOT NULL DEFAULT 'simple',
    tsv            tsvector GENERATED ALWAYS AS (to_tsvector(lang, unaccent_immutable(content))) STORED,
    page           int,
    start_time_ms  bigint,
    end_time_ms    bigint,
    section_path   text,
    token_count    int         NOT NULL,
    index_version  int         NOT NULL,
    metadata       jsonb       NOT NULL DEFAULT '{}',
    created_at     timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX chunk_bge_m3_embedding_hnsw ON knowledge.chunk_bge_m3
    USING hnsw (embedding vector_cosine_ops) WITH (m = 16, ef_construction = 128);
CREATE INDEX chunk_bge_m3_tsv_gin   ON knowledge.chunk_bge_m3 USING gin (tsv);
CREATE INDEX chunk_bge_m3_notebook  ON knowledge.chunk_bge_m3 (notebook_id, source_id);
```

> Se usa **una tabla por espacio de embeddings** porque las dimensiones de `vector(n)` son fijas por columna y los índices HNSW son específicos. El cambio de modelo se hace con un **reindexado en sombra**: se construye la nueva tabla (`BUILDING`), se conmuta de forma atómica (`ACTIVE`) y se retira la antigua.

### 12.3 Modelo de datos de learning-service

```mermaid
erDiagram
    DECK ||--o{ FLASHCARD : contiene
    FLASHCARD ||--o{ REVIEW_LOG : registra
    QUIZ ||--o{ QUESTION : contiene
    QUIZ ||--o{ QUIZ_ATTEMPT : tiene
    QUIZ_ATTEMPT ||--o{ ANSWER : contiene
    STUDY_PLAN ||--o{ DECK : incluye

    DECK {
        uuid id PK
        uuid notebook_id
        string owner_id
        string title
        double desired_retention
    }
    FLASHCARD {
        uuid id PK
        uuid deck_id FK
        text front
        text back
        string type
        string[] citation_chunk_ids
        double stability
        double difficulty
        string state "NEW|LEARNING|REVIEW|RELEARNING"
        timestamptz due
        int reps
        int lapses
    }
    REVIEW_LOG {
        uuid id PK
        uuid flashcard_id FK
        string rating "AGAIN|HARD|GOOD|EASY"
        int elapsed_days
        int scheduled_days
        int response_time_ms
        timestamptz reviewed_at
    }
    QUIZ {
        uuid id PK
        uuid notebook_id
        string title
        string difficulty
    }
    QUESTION {
        uuid id PK
        uuid quiz_id FK
        string kind
        jsonb payload
        string[] citation_chunk_ids
        string section_path
    }
    QUIZ_ATTEMPT {
        uuid id PK
        uuid quiz_id FK
        string user_id
        double score
        timestamptz started_at
        timestamptz finished_at
    }
    ANSWER {
        uuid id PK
        uuid attempt_id FK
        uuid question_id
        jsonb response
        double score
        text feedback
    }
    STUDY_PLAN {
        uuid id PK
        string user_id
        date exam_date
        int daily_new_cards
        int daily_minutes
    }
```

### 12.4 Object storage (MinIO)

| Bucket | Contenido | Escribe | Lee | Ciclo de vida |
|---|---|---|---|---|
| `leairning-sources` | Ficheros originales (`{ownerId}/{notebookId}/{sourceId}/original.ext`) | Cliente (presigned PUT) | ingestion, UI (presigned GET) | Hasta borrado; subidas incompletas eliminadas a las 24 h |
| `leairning-parsed` | Texto extraído y chunks (`{sourceId}/v{n}.jsonl.zst`) — claim check | ingestion | knowledge, studio | Se conservan las 2 últimas versiones |
| `leairning-media` | Audio normalizado intermedio | ingestion | ingestion | 7 días |
| `leairning-podcasts` | MP3 finales, segmentos TTS, WebVTT | podcast | UI (presigned GET), RSS | Hasta borrado; segmentos 30 días |
| `leairning-exports` | PDF, Anki, CSV generados | studio, learning | UI | 7 días |
| `leairning-backups` | Dumps de PostgreSQL | job de backup | operador | Retención configurable (GFS) |

Acceso mediante **AWS SDK for Java v2** (cliente S3 apuntando a MinIO con *path-style*), encapsulado en el puerto `ObjectStorage` → en Kubernetes con un S3 real se cambia solo la configuración.

### 12.5 Consistencia y reconciliación

- Consistencia **fuerte dentro de un agregado** (transacción local), **eventual entre servicios** (eventos).
- **Jobs de reconciliación** nocturnos: detectan objetos MinIO sin fuente, chunks de fuentes borradas, fuentes atascadas en `EXTRACTING` > 1 h (re-disparan o marcan `FAILED`).
- **Read models locales** (réplicas de títulos de cuaderno, ACL, idioma) para evitar llamadas síncronas y *joins* distribuidos.

---

## 13. Servicio de notificaciones

### 13.1 Responsabilidades

`notification-service` es el **único** servicio que habla con el usuario fuera de una petición HTTP. Centraliza canales, plantillas, preferencias, deduplicación y entregas.

```mermaid
flowchart LR
    subgraph IN["Entradas (Kafka)"]
        E1["Eventos de dominio<br/>SourceIndexed, ArtifactGenerated,<br/>PodcastReady, ReviewsDue, QuotaExceeded..."]
        E2["Comandos explícitos<br/>SendNotification"]
        E3["Progreso efímero<br/>IngestionProgress, PodcastProgress"]
    end

    subgraph NS["notification-service"]
        R["Router de eventos<br/>(tipo → regla de notificación)"]
        P["Motor de preferencias<br/>canales, horas de silencio, frecuencia"]
        D["Deduplicación y agregación<br/>(ventanas, digest diario)"]
        T["Plantillas Thymeleaf<br/>i18n ES/EN"]
        O[("Outbox de entregas<br/>reintentos por canal")]
    end

    subgraph OUT["Canales"]
        C1["SSE in-app<br/>(tiempo real)"]
        C2["Bandeja persistente"]
        C3["Email SMTP<br/>(Mailpit en dev)"]
        C4["ntfy / Gotify<br/>(homelab)"]
        C5["Web Push (VAPID)"]
        C6["Webhooks salientes<br/>(firmados HMAC)"]
    end

    E1 & E2 --> R --> P --> D --> T --> O
    E3 --> C1
    O --> C1 & C2 & C3 & C4 & C5 & C6
```

### 13.2 Canal en tiempo real (SSE)

- Endpoint `GET /api/v1/notifications/stream` (`text/event-stream`) a través del gateway, con *heartbeat* cada 25 s y soporte de `Last-Event-ID` para reanudar sin perder eventos.
- **Escalado horizontal:** varias réplicas de notification-service mantienen conexiones SSE distintas. Cada réplica consume con un **grupo de consumidores único por instancia** (`notification-service.realtime-${HOSTNAME}`) los topics de progreso y entrega a las conexiones locales del usuario; alternativamente, Redis Pub/Sub como *backplane*. La bandeja persistente se procesa con un grupo compartido (una sola entrega).
- Tipos de evento SSE: `notification`, `progress`, `badge` (contador de no leídas).

```java
@GetMapping(path = "/api/v1/notifications/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
Flux<ServerSentEvent<NotificationView>> stream(@CurrentUser UserId user,
                                               @RequestHeader(value = "Last-Event-ID", required = false) String lastId) {
    Flux<ServerSentEvent<NotificationView>> missed = inbox.since(user, lastId).map(this::toSse);
    Flux<ServerSentEvent<NotificationView>> live = realtimeHub.subscribe(user).map(this::toSse);
    Flux<ServerSentEvent<NotificationView>> heartbeat = Flux.interval(Duration.ofSeconds(25))
            .map(i -> ServerSentEvent.<NotificationView>builder().comment("keep-alive").build());
    return Flux.concat(missed, Flux.merge(live, heartbeat));
}
```

### 13.3 Reglas de notificación (ejemplos)

| Evento | Canales por defecto | Plantilla | Agregación |
|---|---|---|---|
| `SourceIndexed` | SSE + bandeja | "«{title}» está lista para estudiar" | Si llegan > 3 en 1 min → "5 fuentes listas en «{notebook}»" |
| `IngestionFailed` | SSE + bandeja | Causa legible + acción sugerida | — |
| `ArtifactGenerated` | SSE + bandeja | "Tu {type} de «{notebook}» está listo" | — |
| `PodcastReady` | SSE + bandeja + email + ntfy | Enlace al reproductor | — |
| `ReviewsDue` | Email/ntfy (resumen diario a la hora elegida) | "Tienes {n} tarjetas para repasar hoy (~{min} min)" | Digest diario |
| `StudyStreakAchieved` | SSE + bandeja | "🔥 ¡{n} días seguidos!" | — |
| `QuotaExceeded` | SSE + bandeja + email | Consumo y fecha de reinicio | Máx. 1/día |
| `UserRegistered` | Email | Bienvenida + guía de inicio | — |

### 13.4 Garantías

- **Idempotencia** por `(eventId, channel, userId)`.
- **Reintentos por canal** con *backoff* (un fallo de SMTP no bloquea el SSE).
- **Horas de silencio** y zona horaria del usuario (proyección local desde `user.events`).
- **Baja con un clic** (enlace firmado) en emails, conforme a buenas prácticas anti-spam.
- Métricas: entregas por canal, fallos, latencia evento→entrega, conexiones SSE activas.

---

## 14. Observabilidad

### 14.1 Arquitectura de observabilidad

```mermaid
flowchart LR
    subgraph SVC["Servicios Spring Boot 4"]
        MIC["Micrometer Observation API<br/>métricas + trazas"]
        LOG["Logback JSON estructurado<br/>(ECS) + traceId/spanId"]
        AI["Observaciones Spring AI<br/>gen_ai.* (modelo, tokens, latencia)"]
    end

    MIC -- "OTLP" --> COL["OpenTelemetry Collector<br/>batch · tail sampling · redacción PII"]
    AI -- "OTLP" --> COL
    LOG -- "OTLP logs" --> COL

    COL --> PROM[("Prometheus<br/>métricas")]
    COL --> TEMPO[("Grafana Tempo<br/>trazas")]
    COL --> LOKI[("Grafana Loki<br/>logs")]
    COL -. "opcional" .-> LF[("Langfuse<br/>trazas de LLM")]

    PROM & TEMPO & LOKI --> GRAF["Grafana<br/>dashboards · alertas · correlación<br/>métrica → traza → log"]
    KEXP["Kafka exporter / JMX"] --> PROM
    PGEXP["postgres_exporter"] --> PROM
    MINIOM["MinIO metrics"] --> PROM
```

- **Spring Boot 4** emite métricas y trazas vía OpenTelemetry (OTLP) y lee la mayoría de variables de entorno estándar `OTEL_*`.
- **Propagación de contexto** W3C `traceparent` por HTTP, gRPC y **cabeceras Kafka** (observación habilitada en `KafkaTemplate` y listeners: `spring.kafka.template.observation-enabled=true`, `spring.kafka.listener.observation-enabled=true`), de modo que una sola traza cubre *subida → extracción → embeddings → notificación*.
- **Exemplars** en métricas Prometheus para saltar de un pico de latencia a la traza concreta.
- **Tail sampling** en el collector: 100 % de trazas con error o latencia > 2 s; 10 % del resto.

### 14.2 Observabilidad de IA

Spring AI instrumenta `ChatClient`, `ChatModel`, `EmbeddingModel`, `VectorStore`, advisors y tools con Micrometer siguiendo las convenciones semánticas **GenAI de OpenTelemetry**. LeAIrning añade métricas de negocio propias:

| Métrica | Tipo | Tags | Uso |
|---|---|---|---|
| `gen_ai.client.token.usage` | Histograma | `gen_ai.request.model`, `gen_ai.token.type` (input/output), `leairning.task` | Consumo por modelo y tarea |
| `gen_ai.client.operation.duration` | Histograma | modelo, operación | Latencia de proveedor |
| `leairning.ai.cost` | Contador (USD estimados) | modelo, tarea, `tenant` | Coste por funcionalidad |
| `leairning.chat.ttft` | Timer | modelo, modo | *Time-to-first-token* |
| `leairning.rag.retrieval.duration` | Timer | etapa (`vector`, `keyword`, `rerank`) | Cuellos de botella del retrieval |
| `leairning.rag.retrieved.chunks` | Distribución | — | Tamaño del contexto |
| `leairning.rag.top_score` | Distribución | — | Calidad de la evidencia |
| `leairning.rag.no_context.answers` | Contador | notebook language | Tasa de "no lo sé" |
| `leairning.rag.ungrounded.answers` | Contador | modelo | Respuestas sin cita válida |
| `leairning.structured.validation.retries` | Contador | tipo de artefacto, modelo | Fiabilidad del JSON por modelo |
| `leairning.feedback` | Contador | `rating` (up/down), modo, modelo | Satisfacción |
| `leairning.agent.tool.calls` | Contador | tool, resultado | Uso de herramientas del agente |
| `leairning.eval.faithfulness` | Gauge | dataset, versión de prompt | Resultado de la evaluación nocturna |

**Contenido de prompts y respuestas:** desactivado por defecto en trazas (privacidad). Se puede activar por entorno (`spring.ai.chat.observations.log-prompt=true` / `log-completion`) o enviar a **Langfuse** autoalojado para depurar sesiones concretas con consentimiento explícito.

### 14.3 Dashboards de Grafana (provisionados como código)

| Dashboard | Paneles principales |
|---|---|
| **Visión general del sistema** | RED (Rate, Errors, Duration) por servicio, disponibilidad, saturación de JVM (heap, GC, virtual threads, CPU) |
| **IA y RAG** | Tokens/min por modelo, coste diario, TTFT p50/p95, latencia por etapa de retrieval, tasa de "no lo sé", respuestas sin cita, feedback 👍/👎, reintentos de salida estructurada |
| **Pipeline de ingesta** | Fuentes por estado, tiempo de ingesta por tipo y tamaño, errores por causa, throughput de embeddings |
| **Kafka** | *Consumer lag* por grupo, mensajes en DLT, tasa de reintentos, publicaciones pendientes en outbox |
| **Aprendizaje (producto)** | Repasos diarios, retención real vs. deseada, usuarios activos, artefactos generados por tipo |
| **Notificaciones** | Entregas por canal, fallos, conexiones SSE activas |
| **Infraestructura** | PostgreSQL (conexiones, *slow queries*, tamaño de índices HNSW), MinIO (capacidad), Redis |

### 14.4 SLOs y alertas

| SLO | Objetivo | Alerta (burn rate) |
|---|---|---|
| Disponibilidad de la API (gateway, 5xx) | 99,5 % mensual | Burn rate 14,4× en 1 h / 6× en 6 h |
| TTFT del chat p95 | < 2,5 s | p95 > 4 s durante 10 min |
| Ingesta completada en < 5 min | 95 % | > 10 % de fuentes en `FAILED` en 1 h |
| Consumer lag de `knowledge-service.indexer` | < 100 mensajes | > 1000 durante 15 min |
| Mensajes en DLT | 0 | > 0 durante 10 min |
| Outbox pendiente | < 50 publicaciones | > 500 durante 5 min |
| Coste diario de IA | < presupuesto configurado | 80 % y 100 % del presupuesto |

Alertas enrutadas con Grafana Alerting hacia **ntfy**, email o Telegram (homelab-friendly). Cada alerta enlaza a su **runbook** (§15).

### 14.5 Logging

- JSON estructurado (formato ECS de Spring Boot) con `traceId`, `spanId`, `userId` (seudonimizado), `notebookId`, `service`, `version`.
- Niveles configurables en caliente vía Actuator `/loggers`.
- Redacción automática de PII y secretos (emails, claves `sk-...`, tokens) en el layout y en el collector.
- Logs de auditoría separados (`audit` logger): inicios de sesión, cambios de permisos, cambios de proveedor IA, invocaciones MCP, borrados RGPD.

### 14.6 Health, info y operación

- Actuator con grupos `liveness` y `readiness`; *readiness* incluye conexión a BD, Kafka y — para servicios de IA — un *health indicator* del proveedor configurado (con caché para no consumir tokens).
- `/actuator/info` con versión Git, commit, versión de pipeline de ingesta y versiones de prompts activas.
- **Spring Boot Admin** (opcional) para homelabs que prefieran una UI única de gestión.

---

## 15. Documentación del proyecto

La documentación es un entregable de primera clase y se trata como código (*docs-as-code*).

### 15.1 Mapa de documentación

| Artefacto | Herramienta | Ubicación | Generación |
|---|---|---|---|
| Sitio de documentación | **Docusaurus** o **MkDocs Material** | `docs/` → GitHub Pages (`docs.leairning.dev`) | CI en cada *merge* a `main` |
| Este documento (DRA) | Markdown + Mermaid | `docs/architecture/reference.md` | Manual, revisado en PR |
| Diagramas C4 | **Structurizr DSL** (+ Mermaid embebido) | `docs/architecture/c4/workspace.dsl` | Render en CI (PNG/SVG) |
| API REST | **springdoc-openapi** (OpenAPI 3.1) | `/v3/api-docs` por servicio; agregado en gateway `/docs` | Runtime + export estático en CI |
| API de eventos | **Springwolf** (AsyncAPI 3.0) | `/springwolf/asyncapi-ui.html` por servicio; agregado en el sitio | Runtime + export estático |
| Contratos gRPC | `.proto` + **protoc-gen-doc** | `contracts/grpc/` | CI |
| Esquemas de eventos | JSON Schema + ejemplos | `contracts/events/` | CI (validación) |
| Decisiones de arquitectura | **ADRs** (formato MADR) | `docs/adr/NNNN-titulo.md` | Manual (PR) |
| Módulos internos | **Spring Modulith Documenter** | `target/spring-modulith-docs` | Test de documentación |
| Runbooks operativos | Markdown | `docs/runbooks/` (enlazados desde alertas) | Manual |
| Guía de self-hosting | Markdown | `docs/self-hosting/` | Manual + verificado por *smoke test* |
| Guía de contribución | `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, plantillas de issues/PR | Raíz | Manual |
| Changelog | **Conventional Commits** + release-please | `CHANGELOG.md` | Automático |
| Informes de evaluación de IA | HTML generado por eval-runner | `docs/evals/` | Nocturno |
| Javadoc | Javadoc | Publicado por módulo | CI |

### 15.2 OpenAPI: convenciones

- Cada endpoint con `@Operation`, `@ApiResponse` incluyendo `ProblemDetail`, ejemplos y `@Tag` por agregado.
- Esquema de seguridad `oauth2` (authorization code + PKCE) y `bearer` (PAT).
- *Linting* del OpenAPI exportado con **Spectral** en CI (naming, paginación, errores).
- Detección de **cambios incompatibles** entre versiones con **oasdiff** en cada PR.

```java
@Operation(summary = "Enviar mensaje y recibir respuesta en streaming",
           description = "Devuelve un flujo SSE con eventos `token`, `citation`, `suggestions` y `done`.")
@ApiResponse(responseCode = "200", content = @Content(mediaType = "text/event-stream",
             schema = @Schema(implementation = ChatStreamEvent.class)))
@ApiResponse(responseCode = "429", description = "Cuota de IA agotada",
             content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
@PostMapping(path = "/{id}/messages", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
Flux<ServerSentEvent<ChatStreamEvent>> send(@PathVariable UUID id, @Valid @RequestBody SendMessageRequest body) { ... }
```

### 15.3 AsyncAPI con Springwolf

```java
@AsyncPublisher(operation = @AsyncOperation(
        channelName = "leairning.knowledge.events.v1",
        description = "Se publica cuando todos los chunks de una fuente se han indexado y la fuente es consultable.",
        headers = @AsyncOperation.Headers(schemaName = "CloudEventHeaders", values = {
                @AsyncOperation.Headers.Header(name = "ce_type", value = "com.leairning.knowledge.SourceIndexed.v1")
        })))
@KafkaAsyncOperationBinding
void publish(SourceIndexed event) { ... }
```

El sitio de documentación incluye un **catálogo navegable de eventos** (qué servicio publica, quién consume, esquema, ejemplo), generado a partir de los AsyncAPI de todos los servicios.

### 15.4 Estructura del sitio de documentación

```
docs/
├── index.md                     # Qué es LeAIrning, capturas, demo
├── getting-started/
│   ├── quickstart-compose.md    # 5 minutos con Docker Compose
│   ├── local-models.md          # Ollama, Speaches, TEI: qué modelos según tu hardware
│   └── cloud-providers.md       # Configurar OpenAI, Anthropic, Gemini...
├── user-guide/                  # Cuadernos, fuentes, chat, studio, podcast, repaso
├── self-hosting/
│   ├── hardware-requirements.md
│   ├── compose-profiles.md
│   ├── kubernetes-helm.md
│   ├── reverse-proxy-tls.md     # Caddy / Traefik / Cloudflare Tunnel
│   ├── sso.md                   # Authentik, Keycloak, Google
│   └── backup-restore.md
├── architecture/
│   ├── reference.md             # Este documento
│   ├── c4/
│   ├── events-catalog.md        # Generado desde AsyncAPI
│   └── ai-pipeline.md
├── api/                         # OpenAPI + AsyncAPI + gRPC
├── adr/
├── runbooks/
├── evals/                       # Resultados de evaluación por modelo
└── contributing/
```

---

## 16. Estrategia de testing y calidad

### 16.1 Pirámide de tests

```mermaid
flowchart TB
    E2E["🔺 E2E (Playwright)<br/>flujos críticos: subir PDF → chatear con cita → generar flashcards → repasar"]
    PERF["⚡ Rendimiento (Gatling Java DSL) · Caos (Toxiproxy)"]
    EVAL["🧠 Evaluación de IA (golden dataset)"]
    CT["📜 Contratos<br/>Spring Cloud Contract (HTTP + mensajería Kafka) · gRPC proto checks"]
    IT["🔗 Integración con Testcontainers<br/>PostgreSQL+pgvector · Kafka · MinIO · Redis · Ollama (modelos pequeños)"]
    UT["🧱 Unitarios del dominio (JUnit, AssertJ)<br/>FSRS, máquina de estados de Source, RRF, chunking, validación de citas"]
    ARCH["🏛️ Arquitectura (ArchUnit, Spring Modulith verify)"]

    E2E --- PERF --- EVAL --- CT --- IT --- UT --- ARCH
```

| Nivel | Herramientas | Alcance | Cuándo |
|---|---|---|---|
| Arquitectura | ArchUnit, `ApplicationModules.verify()` | Reglas hexagonales, ciclos, nombres | Cada build |
| Unitarios | JUnit Jupiter, AssertJ, Mockito, **jqwik** (property-based) | Dominio puro (FSRS, RRF, chunking) | Cada build |
| Slices | `@WebMvcTest`, `@DataJpaTest`, `@JsonTest` | Adaptadores aislados | Cada build |
| Integración | **Testcontainers** (`@ServiceConnection`), `@SpringBootTest`, `@EmbeddedKafka` solo para casos simples | Servicio completo con infraestructura real | Cada PR |
| IA determinista | Modelos *mock* (`ChatModel` stub), respuestas grabadas (WireMock) | Advisors, parsing, citas, salida estructurada | Cada PR |
| IA real | Ollama en Testcontainers con modelos pequeños (p. ej. Qwen3 0.6B–1.7B, `all-minilm`) | Pipeline RAG de extremo a extremo | PR con etiqueta `ai` + nocturno |
| Contratos | **Spring Cloud Contract** (productor genera stubs HTTP y de mensajería) | Consumidor ↔ productor | Cada PR |
| Evaluación | eval-runner + `RelevancyEvaluator` / `FactCheckingEvaluator` | Calidad RAG y artefactos | Nocturno + cambios de prompts |
| Rendimiento | **Gatling** (Java DSL) | Chat (SSE), retrieval gRPC, ingesta concurrente | Semanal / antes de release |
| Caos | **Toxiproxy** (Testcontainers) | Latencia/caída de Kafka, BD, proveedor IA | Semanal |
| E2E | **Playwright** (Java o TS) | Flujos de usuario en Compose | Antes de release |
| Seguridad | OWASP ZAP baseline, Trivy, Dependency-Check, tests de prompt injection | API, imágenes, dependencias, LLM | Cada PR / nocturno |

### 16.2 Ejemplos

**Test de integración del retrieval híbrido con Testcontainers:**

```java
@SpringBootTest
@Testcontainers
class HybridRetrievalIT {

    @Container @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:pg17").asCompatibleSubstituteFor("postgres"));

    @Autowired HybridRetriever retriever;
    @Autowired TestCorpus corpus;   // fragmentos reales con licencia CC-BY

    @Test
    void exactLegalReferenceIsFoundByKeywordBranchEvenIfVectorMisses() {
        corpus.index("constitucion-espanola-1978");

        var result = retriever.retrieve(query("¿Qué dice el artículo 27.1?"));

        assertThat(result.chunks()).first()
                .satisfies(c -> assertThat(c.text()).contains("Todos tienen el derecho a la educación"))
                .satisfies(c -> assertThat(c.keywordScore()).isPositive());
    }
}
```

**Test de contrato de mensajería (productor: knowledge-service):**

```groovy
Contract.make {
    label 'source_indexed'
    input { triggeredBy('emitSourceIndexed()') }
    outputMessage {
        sentTo 'leairning.knowledge.events.v1'
        headers {
            header('ce_type', 'com.leairning.knowledge.SourceIndexed.v1')
            header('ce_specversion', '1.0')
        }
        body(sourceId: $(anyUuid()), notebookId: $(anyUuid()), chunkCount: $(anyPositiveInt()),
             embeddingModel: $(anyNonBlankString()), language: 'es')
    }
}
```

**Test de propiedades del algoritmo FSRS (jqwik):**

```java
@Property
void intervalNeverDecreasesWhenRatingIsEasyAfterGood(@ForAll("reviewHistories") ReviewHistory history) {
    var afterGood = Fsrs.schedule(history, Rating.GOOD);
    var afterEasy = Fsrs.schedule(history, Rating.EASY);
    assertThat(afterEasy.intervalDays()).isGreaterThanOrEqualTo(afterGood.intervalDays());
}
```

**Test de evaluación de la IA:**

```java
@Tag("eval")
@ParameterizedTest(name = "{0}")
@MethodSource("goldenQuestions")
void answersAreRelevantAndFaithful(GoldenCase golden) {
    ChatResponse response = chatEngine.answer(golden.notebookId(), golden.question());

    var request = new EvaluationRequest(golden.question(), response.retrievedDocuments(), response.text());
    assertThat(relevancyEvaluator.evaluate(request).isPass()).isTrue();
    assertThat(factCheckingEvaluator.evaluate(request).isPass()).isTrue();
    assertThat(response.citations()).isNotEmpty();
    evalReport.record(golden, response);   // agrega métricas para el informe y Prometheus
}
```

### 16.3 Puertas de calidad (quality gates)

| Puerta | Umbral |
|---|---|
| Cobertura de líneas (dominio + aplicación) | ≥ 80 % (JaCoCo) |
| Mutation testing del dominio crítico (FSRS, RRF, estados) | ≥ 70 % (PIT) |
| SonarQube / SonarCloud | Quality Gate "Sonar way", 0 *blockers* |
| Vulnerabilidades | 0 críticas / altas sin excepción documentada |
| OpenAPI | Sin cambios incompatibles no versionados (oasdiff) |
| Esquemas de eventos | Compatibilidad `BACKWARD_TRANSITIVE` |
| Evaluación IA | Sin regresión > 3 puntos en *faithfulness* / *relevancy* |

---

## 17. Despliegue, CI/CD y operación

### 17.1 Perfiles de Docker Compose

| Perfil | Componentes | RAM aprox. | Para quién |
|---|---|---|---|
| `core` (siempre) | gateway, auth, user, notebook, source, ingestion, knowledge, chat, studio, podcast, learning, notification, mcp, PostgreSQL, Kafka (1 nodo), MinIO, Redis | ~9–10 GB | Todos |
| `ai-local` | Ollama, Speaches (STT/TTS), TEI (reranker) | +6–16 GB (según modelos; GPU recomendada) | Homelab 100 % offline |
| `observability` | OTel Collector, Prometheus, Grafana, Tempo, Loki | +1,5 GB | Quien quiera operar en serio |
| `platform` | config-server, discovery-server, Apicurio Registry | +1 GB | Despliegue "completo" que muestra el ecosistema Spring Cloud |
| `extras` | ClamAV, SearXNG, Docling, Langfuse | +2–3 GB | Funcionalidades opcionales |
| `dev` | Mailpit, Kafbat UI, pgAdmin | +0,5 GB | Desarrollo |

> En el perfil `core` sin `platform`, los servicios usan URLs estáticas de Compose y configuración local, de forma que la instalación mínima no depende de Eureka ni de Config Server. Esta flexibilidad la proporcionan los perfiles de Spring (`compose-lite` vs. `compose-platform`).

**Requisitos de hardware recomendados:**

| Escenario | CPU | RAM | GPU | Disco |
|---|---|---|---|---|
| Mínimo (proveedores cloud) | 4 núcleos | 16 GB | — | 20 GB + fuentes |
| Homelab offline (modelo 8B) | 8 núcleos | 32 GB | 8 GB VRAM (NVIDIA/AMD) o Apple Silicon | 60 GB |
| Pequeño centro educativo (30 usuarios) | 16 núcleos | 64 GB | 24 GB VRAM | 500 GB |

**Extracto de `compose.yaml`:**

```yaml
name: leairning

x-java-service: &java-service
  restart: unless-stopped
  environment:
    SPRING_PROFILES_ACTIVE: compose
    JAVA_TOOL_OPTIONS: >-
      -XX:MaxRAMPercentage=75 -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError
    OTEL_EXPORTER_OTLP_ENDPOINT: http://otel-collector:4318
  depends_on:
    postgres: { condition: service_healthy }
    kafka:    { condition: service_healthy }
  deploy:
    resources:
      limits: { memory: 640m }

services:
  gateway:
    <<: *java-service
    image: ghcr.io/leairning/gateway-service:${LEAIRNING_VERSION:-latest}
    ports: ["8080:8080"]

  knowledge-service:
    <<: *java-service
    image: ghcr.io/leairning/knowledge-service:${LEAIRNING_VERSION:-latest}
    deploy:
      resources:
        limits: { memory: 1g }

  postgres:
    image: pgvector/pgvector:pg17
    environment:
      POSTGRES_PASSWORD_FILE: /run/secrets/pg_password
    volumes:
      - pgdata:/var/lib/postgresql/data
      - ./infra/postgres/init:/docker-entrypoint-initdb.d:ro   # schemas y usuarios por servicio
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres"]
      interval: 5s

  kafka:
    image: apache/kafka:4.1.0
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: broker,controller
      KAFKA_LISTENERS: PLAINTEXT://:9092,CONTROLLER://:9093
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092
      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@kafka:9093
      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
    healthcheck:
      test: ["CMD-SHELL", "/opt/kafka/bin/kafka-broker-api-versions.sh --bootstrap-server localhost:9092"]
      interval: 10s

  minio:
    image: minio/minio:latest
    command: server /data --console-address ":9001"
    volumes: [miniodata:/data]

  ollama:
    profiles: ["ai-local"]
    image: ollama/ollama:latest
    volumes: [ollama:/root/.ollama]
    deploy:
      resources:
        reservations:
          devices: [{ driver: nvidia, count: all, capabilities: [gpu] }]

volumes: { pgdata: {}, miniodata: {}, ollama: {} }
```

> Las versiones de imágenes de infraestructura se fijarán por *digest* y se actualizarán con Renovate; las de este extracto son orientativas.

**Arranque:**

```bash
git clone https://github.com/<org>/leairning && cd leairning
cp .env.example .env                      # dominio, contraseñas, proveedor IA por defecto
docker compose --profile ai-local --profile observability up -d
open http://localhost:8080                # el primer usuario registrado es administrador
```

### 17.2 Kubernetes (Helm)

- Chart *umbrella* `leairning` con subcharts por servicio y dependencias opcionales (Bitnami/CloudNativePG para PostgreSQL, **Strimzi** para Kafka, MinIO Operator, kube-prometheus-stack).
- `HorizontalPodAutoscaler` por CPU para servicios síncronos y **KEDA** por *consumer lag* para workers (ingestion, studio, podcast, knowledge-indexer).
- `PodDisruptionBudget`, `NetworkPolicy` (deny-all + allow explícitos), `securityContext` restrictivo, secretos vía External Secrets / SealedSecrets.
- Probes `startup` / `liveness` / `readiness` mapeadas a Actuator.
- Compatible con k3s, Talos, MicroK8s y clusters gestionados.

### 17.3 Imágenes y arranque rápido

- Construcción con **Jib** (sin Dockerfile, capas reproducibles) sobre una base JRE 27 mínima (Temurin JRE o *distroless*), multi-arquitectura `amd64`/`arm64`.
- **AOT cache de Project Leyden** generado en un *training run* durante el build para reducir el tiempo de arranque y el *warm-up* (NFR-15).
- Spring AOT (`process-aot`) habilitado; **GraalVM Native Image** documentado como experimento para servicios pequeños (gateway, notification, mcp) — no por defecto, por compatibilidad con librerías de extracción.

### 17.4 Pipeline CI/CD (GitHub Actions)

```mermaid
flowchart LR
    PR["Pull Request"] --> B["Build Maven<br/>(caché, toolchain JDK 27)"]
    B --> Q["Calidad<br/>ArchUnit · tests unitarios · slices"]
    Q --> IT["Integración<br/>Testcontainers (matriz por servicio,<br/>solo módulos afectados)"]
    IT --> CT["Contratos<br/>Spring Cloud Contract · oasdiff ·<br/>compatibilidad de esquemas"]
    CT --> SEC["Seguridad<br/>Trivy · Dependency-Check · CodeQL ·<br/>secret scanning"]
    SEC --> SON["SonarCloud quality gate"]
    SON --> EV{"¿Cambios en prompts /<br/>knowledge / chat?"}
    EV -- "sí" --> EVAL["Evaluación IA rápida<br/>(Ollama, subset)"]
    EV -- "no" --> DONE["✅ PR listo"]
    EVAL --> DONE

    MAIN["Merge a main"] --> IMG["Jib multi-arch → GHCR<br/>SBOM CycloneDX · firma cosign"]
    IMG --> SMOKE["Smoke test<br/>docker compose up + E2E Playwright"]
    SMOKE --> DOCS["Publicar docs<br/>(OpenAPI, AsyncAPI, sitio)"]
    DOCS --> REL["release-please<br/>tag semver + changelog"]
    REL --> HELM["Publicar Helm chart (OCI)"]
    HELM --> DEMO["Despliegue demo pública<br/>(Argo CD / GitOps)"]
```

- **Build incremental**: detección de módulos afectados para no ejecutar los tests de los 15 servicios en cada PR.
- **Renovate** para dependencias (agrupando el *release train* de Spring).
- **Conventional Commits** obligatorios (commitlint) → versionado semántico automático.
- **Demo pública** de solo lectura/efímera (cuentas que se borran cada 24 h, modelo con cuota estricta) para enlazar desde el portfolio.

### 17.5 Operación

| Tarea | Mecanismo |
|---|---|
| Backups | `pg_dump` por schema + `mc mirror` de MinIO, cifrados con restic; job programado; restauración probada mensualmente (runbook) |
| Actualizaciones | Migraciones Flyway compatibles hacia atrás (*expand/contract*); despliegues *rolling*; eventos versionados |
| Reindexado | `POST /api/v1/admin/reindex` con progreso en la UI y conmutación atómica de espacio de embeddings |
| Gestión de DLT | Panel + endpoint de *replay* |
| Rotación de claves | JWKS con múltiples `kid`; rotación de KEK con re-cifrado en segundo plano |
| Purga RGPD | Saga orquestada con certificado de borrado |

---

## 18. Estructura del repositorio

Monorepo **Maven multi-módulo** (un único repositorio facilita la revisión del portfolio, los cambios atómicos de contratos y la CI incremental; cada servicio sigue siendo desplegable de forma independiente).

```
leairning/
├── pom.xml                              # parent: Java 27, plugins, módulos
├── bom/                                 # leairning-bom
├── contracts/
│   ├── events/                          # JSON Schema + ejemplos + generador de records
│   ├── grpc/                            # retrieval.proto, ...
│   └── openapi/                         # OpenAPI exportados (para oasdiff)
├── libs/
│   ├── starter-security/
│   ├── starter-observability/
│   ├── starter-messaging/
│   ├── starter-ai/
│   └── test-support/
├── services/
│   ├── gateway-service/
│   ├── auth-server/
│   ├── config-server/
│   ├── discovery-server/
│   ├── user-service/
│   ├── notebook-service/
│   ├── source-service/
│   ├── ingestion-service/
│   ├── knowledge-service/
│   ├── chat-service/
│   ├── studio-service/
│   ├── podcast-service/
│   ├── learning-service/
│   ├── notification-service/
│   └── mcp-server/
├── web-app/                             # React + TypeScript + Vite
├── evals/
│   ├── golden-dataset/                  # documentos con licencia abierta + Q&A de referencia
│   └── eval-runner/
├── e2e/                                 # Playwright
├── perf/                                # Gatling
├── infra/
│   ├── compose/                         # compose.yaml + perfiles + .env.example
│   ├── postgres/init/                   # schemas y usuarios por servicio
│   ├── kafka/topics.yaml                # definición declarativa de topics
│   ├── observability/                   # otel-collector, prometheus, grafana dashboards (JSON), loki, tempo
│   └── helm/leairning/
├── config-repo/                         # configuración para Spring Cloud Config (perfil native)
├── docs/                                # sitio de documentación, ADRs, runbooks, C4
├── .github/
│   ├── workflows/
│   ├── ISSUE_TEMPLATE/
│   └── PULL_REQUEST_TEMPLATE.md
├── CONTRIBUTING.md
├── CODE_OF_CONDUCT.md
├── SECURITY.md
├── LICENSE                              # Apache-2.0
└── README.md
```

---

## 19. Registro de decisiones de arquitectura (ADR)

### 19.1 Índice de ADRs

| ADR | Decisión | Estado | Alternativas descartadas |
|---|---|---|---|
| ADR-001 | **Microservicios** con bounded contexts DDD | Aceptada | Monolito modular (Spring Modulith) |
| ADR-002 | **Java 27** como versión objetivo, con compatibilidad verificada en Java 25 LTS | Aceptada | Solo Java 25 LTS |
| ADR-003 | **Spring Boot 4.1.x** fijado por compatibilidad con Spring AI 2.0 | Aceptada | Boot 4.2 (pendiente de soporte de Spring AI) |
| ADR-004 | **PostgreSQL + pgvector** como almacén vectorial | Aceptada | Qdrant, Milvus, Weaviate, Elasticsearch/OpenSearch |
| ADR-005 | **Outbox con Spring Modulith** Event Publication Registry | Aceptada | Debezium CDC, publicación directa |
| ADR-006 | **gRPC** para la Retrieval API interna | Aceptada | REST/JSON, RSocket |
| ADR-007 | **Keycloak** como proveedor de identidad | Aceptada | Spring Authorization Server propio (descartado por su complejidad), Authentik, Auth0 |
| ADR-008 | **Apache Kafka (KRaft)** como bus de eventos | Aceptada | RabbitMQ, NATS, Redis Streams |
| ADR-009 | **CloudEvents + JSON Schema + Apicurio** | Aceptada | Avro + Confluent Schema Registry, Protobuf |
| ADR-010 | Gateway en variante **WebFlux** | Aceptada | Gateway Server Web MVC |
| ADR-011 | **Claim check** en MinIO para contenido extraído | Aceptada | Payload completo en Kafka (mensajes grandes) |
| ADR-012 | **FSRS** como algoritmo de repetición espaciada | Aceptada | SM-2 (Anki clásico), Leitner |
| ADR-013 | **Database-per-service** en un clúster PostgreSQL compartido (schemas aislados) | Aceptada | Una instancia por servicio, BD compartida |
| ADR-014 | Patrón **BFF**: tokens solo en el servidor | Aceptada | Tokens en la SPA (PKCE público) |
| ADR-015 | **Búsqueda híbrida + reranking** por defecto | Aceptada | Solo vectorial |
| ADR-016 | **Prompts versionados como código** | Aceptada | Prompts en BD editables sin versionado |

### 19.2 ADR-001 (ejemplo completo en formato MADR)

> **Título:** Arquitectura de microservicios para LeAIrning
> **Estado:** Aceptada · **Fecha:** 2026-11 · **Decisores:** mantenedores del proyecto

**Contexto y problema.** LeAIrning debe ser autoalojable en hardware modesto, pero también servir como demostración de arquitectura distribuida de nivel profesional y permitir escalar de forma independiente cargas muy distintas: CRUD ligero (cuadernos, notas), workers intensivos en CPU/GPU (extracción, embeddings, TTS) y conexiones de larga duración (chat SSE, notificaciones).

**Factores de decisión.** Escalado diferenciado · aislamiento de fallos (un PDF patológico no debe tumbar el chat) · despliegue independiente · claridad de límites de dominio · coste de recursos en homelab · complejidad operativa · objetivo formativo y de portfolio.

**Opciones consideradas.**
1. Monolito modular con Spring Modulith.
2. Microservicios por bounded context con comunicación por eventos.
3. Monolito + workers separados (híbrido).

**Decisión.** Opción 2, microservicios por bounded context.

**Consecuencias positivas.** Escalado por consumer lag de los workers; aislamiento de fallos; límites de dominio impuestos por la red; contratos explícitos (OpenAPI/AsyncAPI/proto) que facilitan contribuciones externas; demuestra patrones distribuidos (outbox, sagas, idempotencia).

**Consecuencias negativas y mitigaciones.**
- *Mayor consumo de memoria (≈ 15 JVM)* → perfiles de Compose, límites de memoria ajustados, AOT cache, servicios de plataforma opcionales.
- *Consistencia eventual* → réplicas locales de lectura, estados explícitos en la UI ("procesando…"), reconciliación nocturna.
- *Complejidad operativa* → observabilidad completa desde el día 1, runbooks, `docker compose up` como única instrucción.
- *Riesgo de "monolito distribuido"* → las librerías compartidas solo contienen contratos y preocupaciones transversales; prohibido compartir entidades de dominio (regla ArchUnit).

**Nota.** Cada servicio está construido internamente como un módulo hexagonal verificable con Spring Modulith, por lo que una futura consolidación (p. ej. una edición "LeAIrning Lite" de 3 procesos) sería viable agrupando módulos sin reescribir el dominio.

### 19.3 ADR-002 (resumen): Java 27 no-LTS

Java 27 es la segunda versión no-LTS tras Java 25. Se adopta porque es un requisito del proyecto y aporta las últimas mejoras de rendimiento y seguridad (G1 por defecto en todos los entornos, intercambio de claves híbrido post-cuántico en TLS 1.3). **Mitigación:** la CI ejecuta también la suite contra **Java 25 LTS** y el código evita *preview features* en el camino crítico (p. ej. Structured Concurrency, aún en preview, se usa solo detrás de una abstracción con implementación alternativa basada en `ExecutorService` de virtual threads). Plan de actualización: seguir cada versión de seis meses con Renovate y migrar a la próxima LTS cuando esté disponible.

### 19.4 ADR-004 (resumen): pgvector frente a una base vectorial dedicada

**pgvector** permite combinar en **una única consulta SQL** filtros relacionales estrictos (propietario, cuaderno, fuentes), búsqueda vectorial HNSW y full-text, con transacciones y backups ya conocidos — y un componente menos en el homelab. Para el volumen esperado (cientos de miles a pocos millones de chunks por instalación) el rendimiento es suficiente. El puerto `VectorIndex` del dominio permite añadir un adaptador Qdrant si una instalación lo necesitara.

---

## 20. Roadmap

```mermaid
gantt
    title Roadmap de LeAIrning (orientativo)
    dateFormat  YYYY-MM-DD
    axisFormat  %b %Y

    section Fase 0 · Fundaciones
    Monorepo, BOM, starters, CI, Compose base        :f0, 2026-12-01, 21d
    auth-server + gateway BFF + resource servers      :f0b, after f0, 14d

    section Fase 1 · MVP RAG
    notebook + source + MinIO presigned               :f1, after f0b, 14d
    ingestion (PDF, DOCX, URL, texto) + Kafka outbox  :f1b, after f1, 21d
    knowledge (pgvector, híbrido, gRPC)               :f1c, after f1b, 21d
    chat RAG con citas + SSE + memoria                :f1d, after f1c, 21d
    Observabilidad base (OTel, Grafana)               :f1e, after f0b, 60d

    section Fase 2 · Aprendizaje
    studio (guía, resumen, flashcards, quiz)          :f2, after f1d, 28d
    learning (FSRS, quizzes, panel Streams)           :f2b, after f2, 28d
    notification (SSE, bandeja, email)                :f2c, after f2, 21d

    section Fase 3 · Multimedia
    Audio/vídeo/YouTube + STT                         :f3, after f2b, 21d
    podcast multi-locutor + TTS                       :f3b, after f3, 28d

    section Fase 4 · Agentes e integración
    mcp-server + cliente MCP                          :f4, after f3b, 21d
    Agente de investigación profunda                  :f4b, after f4, 21d

    section Fase 5 · Endurecimiento v1.0
    Evaluación IA pública + golden dataset            :f5, after f2, 90d
    Helm, KEDA, seguridad, rendimiento                :f5b, after f4b, 28d
    Release v1.0 + demo pública                       :milestone, m1, after f5b, 0d
```

| Fase | Entregable verificable | Qué demuestra en el portfolio |
|---|---|---|
| 0 | `docker compose up` con login OIDC funcionando | Spring Security moderno, BFF, plataforma |
| 1 | Subir un PDF y chatear con citas a la página exacta | RAG híbrido, EDA con outbox, gRPC, SSE |
| 2 | Generar flashcards de un tema y repasarlas con FSRS | Salida estructurada, Kafka Streams, dominio rico |
| 3 | Convertir un cuaderno en podcast de 3 voces | Orquestación de sagas largas, pipelines multimedia |
| 4 | Usar LeAIrning desde Claude Desktop vía MCP | MCP servidor/cliente, agentes con tools |
| 5 | Informe público de evaluación por modelo + demo | LLMOps, calidad medible, operación |

**Más allá de v1.0:** colaboración en tiempo real en notas, conectores (Google Drive, Nextcloud, Moodle), modo clase (profesor comparte cuaderno y ve analítica agregada y anónima), app móvil con repaso offline, *GraphRAG* (grafo de conceptos extraído de las fuentes).

---

## 21. Riesgos y deuda técnica asumida

| Riesgo | Probabilidad | Impacto | Mitigación |
|---|:---:|:---:|---|
| Consumo de recursos excesivo para homelabs modestos | Alta | Alto | Perfiles, límites de memoria, AOT cache, documentación de hardware; edición Lite futura (ADR-001) |
| Calidad de modelos locales pequeños insuficiente en español | Media | Alto | Evaluación pública por modelo, recomendaciones según hardware, soporte de proveedores cloud |
| Cambios de API en Spring AI 2.x | Media | Medio | Adaptadores aislados en `adapter/out/ai`, `starter-ai` como capa anticorrupción, tests de contrato |
| Ciclo corto de soporte de Java 27 (no-LTS) | Alta | Bajo | CI con Java 25 LTS, Renovate, sin preview features en el camino crítico |
| Complejidad de depuración distribuida | Media | Medio | Trazas end-to-end incluidas las de Kafka, correlation IDs, runbooks |
| Prompt injection vía documentos | Media | Medio | Guardrails, tools sin identificadores controlados por el modelo, confirmación de acciones |
| Coste de APIs cloud en la demo pública | Media | Medio | Cuotas estrictas, modelo económico, rate limiting, cuentas efímeras |
| Licencias de contenido del golden dataset | Baja | Medio | Solo fuentes con licencias abiertas verificadas y registradas |
| Extracción de PDFs complejos (tablas, fórmulas) | Alta | Medio | Docling opcional, extractor intercambiable, feedback por fuente |

---

## 22. Glosario

| Término | Definición |
|---|---|
| **Advisor** | Componente de Spring AI que intercepta y enriquece peticiones/respuestas del `ChatClient` (memoria, RAG, guardrails, métricas). |
| **AsyncAPI** | Especificación para documentar APIs dirigidas por eventos (equivalente a OpenAPI para mensajería). |
| **BFF** | *Backend for Frontend*: servidor que gestiona la sesión y los tokens en nombre de la SPA. |
| **Bounded context** | Límite explícito dentro del cual un modelo de dominio es coherente (DDD). |
| **Chunk** | Fragmento de una fuente que se indexa y recupera de forma independiente. |
| **Claim check** | Patrón de integración en el que el mensaje lleva una referencia a un payload almacenado externamente. |
| **CloudEvents** | Especificación de la CNCF para describir eventos de forma homogénea. |
| **Cross-encoder / reranker** | Modelo que puntúa la relevancia de pares (consulta, documento) con más precisión que la similitud de embeddings. |
| **DLT** | *Dead Letter Topic*: topic donde acaban los mensajes que no se pudieron procesar. |
| **Embedding** | Representación vectorial de un texto que captura su significado. |
| **FSRS** | *Free Spaced Repetition Scheduler*: algoritmo moderno de repetición espaciada basado en un modelo de memoria (estabilidad, dificultad, recuperabilidad). |
| **HNSW** | *Hierarchical Navigable Small World*: índice para búsqueda aproximada de vecinos más cercanos. |
| **KRaft** | Modo de Kafka que gestiona los metadatos con Raft, sin ZooKeeper. |
| **MCP** | *Model Context Protocol*: protocolo abierto para conectar aplicaciones de IA con herramientas, recursos y prompts. |
| **Outbox** | Patrón que persiste los eventos en la misma transacción que el cambio de estado para publicarlos después de forma fiable. |
| **PAT** | *Personal Access Token*. |
| **RAG** | *Retrieval-Augmented Generation*: generación de respuestas fundamentadas en documentos recuperados. |
| **RRF** | *Reciprocal Rank Fusion*: técnica para combinar rankings de varios buscadores. |
| **Saga** | Secuencia de transacciones locales coordinadas mediante eventos, con acciones de compensación. |
| **SSE** | *Server-Sent Events*: canal HTTP unidireccional servidor→cliente para streaming. |
| **TTFT** | *Time To First Token*: latencia hasta el primer token de una respuesta en streaming. |

---

## 23. Referencias

**Proyectos de inspiración**
- SurfSense — https://github.com/MODSetter/SurfSense
- Open Notebook — https://github.com/lfnovo/open-notebook

**Plataforma**
- Java 27 (JDK 27) — https://openjdk.org/projects/jdk/27/
- Spring Boot — https://spring.io/projects/spring-boot
- Spring Cloud — https://spring.io/projects/spring-cloud
- Spring AI (documentación de referencia) — https://docs.spring.io/spring-ai/reference/
- Spring Authorization Server — https://spring.io/projects/spring-authorization-server
- Spring for Apache Kafka — https://spring.io/projects/spring-kafka
- Spring Modulith — https://spring.io/projects/spring-modulith
- Springwolf (AsyncAPI) — https://www.springwolf.dev/
- springdoc-openapi — https://springdoc.org/

**Datos y mensajería**
- Apache Kafka — https://kafka.apache.org/
- pgvector — https://github.com/pgvector/pgvector
- MinIO — https://min.io/
- Apicurio Registry — https://www.apicur.io/registry/
- CloudEvents — https://cloudevents.io/

**IA**
- Model Context Protocol — https://modelcontextprotocol.io/
- Ollama — https://ollama.com/
- FSRS (algoritmo) — https://github.com/open-spaced-repetition
- OWASP Top 10 for LLM Applications — https://genai.owasp.org/
- OpenTelemetry GenAI semantic conventions — https://opentelemetry.io/docs/specs/semconv/gen-ai/

**Arquitectura y documentación**
- Modelo C4 — https://c4model.com/
- Structurizr — https://structurizr.com/
- MADR (ADR) — https://adr.github.io/madr/
- RFC 9457 Problem Details — https://www.rfc-editor.org/rfc/rfc9457
- Patrones de microservicios (outbox, saga, claim check) — https://microservices.io/patterns/

---

<div align="center">

**LeAIrning** — *Estudia con tus fuentes, en tu máquina, con el modelo que tú elijas.*

Licencia Apache 2.0 · Contribuciones bienvenidas

</div>
