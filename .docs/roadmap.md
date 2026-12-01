# Roadmap de implementación de LeAIrning

Fecha: 2026-12-01. Fuente: `LeAIrning-Documento-de-Arquitectura.md` (§3, §4, §20) contrastado con el código de `main` (`06a0b47`).
El trabajo se sigue en las [issues de GitHub](https://github.com/MarcosLM11/LeAIrning/issues); este documento fija el orden.
Si una issue y este documento difieren, manda la issue (y después su spec `.docs/NNN-*.md` aprobada).

## 1. Estado actual

| Bloque | Estado |
|---|---|
| config-server, discovery-server, api-gateway WebFlux (001) | Hecho; ruta de configuración rota (#18) |
| Login OIDC y BFF (002) | Hecho; usuarios en memoria |
| Dockerfiles, Compose y CI (003) | Hecho; `compose.yaml` monta rutas inexistentes y el CI no arranca Compose |
| notebook-service (004) | Parcial: crear, listar y ver |
| source-service (005) | Parcial: registrar fichero, confirmar y listar |
| Pruebas automáticas | Ninguna |
| Gate `.factory/bin/checks.sh` | No detecta el stack al no haber POM en la raíz (#19) |
| Kafka, ingestion, knowledge, chat, studio, learning, podcast, notification, user, mcp, web | Sin empezar |

El fallo de montajes de Compose se reprodujo con `docker compose config` (sin levantar contenedores) y el del gate ejecutando `checks.sh` en un worktree (sale con 1, «stack no detectado»).

## 2. Alcance: MVP y finalización

**MVP** = Fase 0 + Fase 1 del §20. Entregable verificable:

> Desde un clon limpio y con `docker compose up`, un usuario se registra, crea un cuaderno, añade un PDF, DOCX, texto o URL y chatea en streaming con citas a la página exacta, o recibe «no lo sé». El CI lo comprueba.

En el MVP el proveedor de IA es global (variables de entorno) y solo el propietario accede a sus cuadernos.

La web mínima (#52, #53, #54) **no está en el §20**. Se propone incluirla y se decide en #21. Si se excluye, #55 se hace por HTTP y cambian sus dependencias.

**Finalización (v1.0)** = Fase 1.5 (nueva) + Fases 2 a 5. El **Backlog** reúne funcionalidades *Could* sin hito.

Funcionalidades *Must* del §3 que quedan **fuera del MVP** y entran en v1.0: F-ACC-01 (parte OIDC externa), F-ACC-03/04/05/08, F-NB-03/04, F-SRC-01 (formatos restantes), F-SRC-05/08/09, F-CHAT-05, F-STU-01/02/08/09/10, F-POD-01/02/05, F-LRN-01/02/03, F-NOT-01/02, F-API-02.

La Fase 1.5 existe porque el §20 no planifica user-service, notas, compartición ni borrado, y las fases 2 a 4 dependen de parte de ello.

## 3. Fases y dependencias

```mermaid
flowchart LR
  F0["Fase 0 · Cierre de fundaciones"]
  M1["Fase 1A · Eventos e ingesta"]
  M2["Fase 1B · Knowledge y retrieval"]
  M3["Fase 1C · Chat RAG con citas"]
  M4["Fase 1D · Observabilidad, web mínima y cierre del MVP"]
  V1["Fase 1.5 · Configuración de IA y núcleo completo"]
  V2["Fase 2 · Aprendizaje, studio y notificaciones"]
  V3["Fase 3 · Multimedia y podcast"]
  V4["Fase 4 · Agentes e integración MCP"]
  V5["Fase 5 · Endurecimiento y release v1.0"]
  BL["Backlog · Funcionalidades opcionales (Could)"]
  F0 --> M1
  M1 --> M2
  M2 --> M3
  M3 --> M4
  M4 --> V1
  V1 --> V2
  V2 --> V3
  V2 --> V4
  V2 -.-> BL
  V3 --> V5
  V4 --> V5
```

Las flechas indican que algún paso de una fase depende de la anterior (sin aristas redundantes). Las fases se solapan: manda la dependencia por paso.

| Fase | Hito | Epic | Pasos | S | M |
|---|---|---|---:|---:|---:|
| Fase 0 · Cierre de fundaciones | MVP | #7 | 9 | 5 | 4 |
| Fase 1A · Eventos e ingesta | MVP | #8 | 10 | 4 | 6 |
| Fase 1B · Knowledge y retrieval | MVP | #9 | 7 | 3 | 4 |
| Fase 1C · Chat RAG con citas | MVP | #10 | 6 | 2 | 4 |
| Fase 1D · Observabilidad, web mínima y cierre del MVP | MVP | #11 | 7 | 2 | 5 |
| Fase 1.5 · Configuración de IA y núcleo completo | v1.0 | #12 | 14 | 2 | 12 |
| Fase 2 · Aprendizaje, studio y notificaciones | v1.0 | #13 | 20 | 2 | 18 |
| Fase 3 · Multimedia y podcast | v1.0 | #14 | 8 | 1 | 7 |
| Fase 4 · Agentes e integración MCP | v1.0 | #15 | 5 | 0 | 5 |
| Fase 5 · Endurecimiento y release v1.0 | v1.0 | #16 | 16 | 0 | 16 |
| Backlog · Funcionalidades opcionales (Could) | — | #17 | 6 | 5 | 1 |

**Ruta crítica hasta MVP** (peso S=1, M=3; total 24): #21 `ADR` → #27 `CONTRACTS` → #38 `KSKEL` → #40 `HYBRID` → #41 `GRPC` → #45 `RAGSSE` → #47 `CITE` → #54 `WEBCHAT` → #55 `E2E` → #56 `MVPREL`

**Ruta crítica hasta v1.0** (peso S=1, M=3; total 44): #21 `ADR` → #27 `CONTRACTS` → #38 `KSKEL` → #40 `HYBRID` → #41 `GRPC` → #57 `SEC2` → #60 `ASSIGN` → #61 `STARTERAI` → #74 `STSKEL` → #79 `FLASH` → #83 `LSKEL` → #84 `FSRS` → #86 `STREAMS` → #90 `WEBLEARN` → #118 `I18N` → #119 `RELEASE`

Un retraso en un paso de la ruta crítica retrasa el hito: priorizarlos.

## 4. Pasos por fase

**Ola** = nivel mínimo del paso en el grafo de dependencias. Los pasos de una misma ola no dependen entre sí.

### Fase 0 · Cierre de fundaciones (#7)

`docker compose down -v && docker compose up --build -d` deja todo `healthy`, `.factory/bin/checks.sh` verifica de verdad, los usuarios se persisten y las decisiones abiertas están cerradas.

| Ola | Issue | Clave | Paso | Depende de | Riesgo | Tam. |
|---:|---|---|---|---|---|---|
| 1 | #18 | `B1` | Compose y config-server apuntan a carpetas que ya no existen | — | high | S |
| 1 | #19 | `B2` | El gate checks.sh no detecta el stack en un repositorio multi-módulo | — | high | S |
| 1 | #21 | `ADR` | Reconciliar el documento de arquitectura con el código (decisiones abiertas) | — | low | S |
| 2 | #20 | `B3` | Reparar la configuración de la fábrica y del repositorio | #19 | high | S |
| 2 | #22 | `TEST` | Base de pruebas automáticas: Testcontainers, seguridad y cobertura | #19 | medium | M |
| 2 | #23 | `AUTH` | Usuarios persistentes y registro en auth-server | #18 | high | M |
| 2 | #25 | `APICONV` | Convenciones de API: Problem Details, paginación y OpenAPI agregado | #18 | low | M |
| 3 | #24 | `SECRETS` | Sacar secretos en claro de la configuración y cerrar actuator | #18, #23 | high | S |
| 3 | #26 | `BOM` | POM padre/BOM y starter de seguridad compartido | #21, #22 | medium | M |

### Fase 1A · Eventos e ingesta (#8)

Una fuente subida pasa sola por `EXTRACTING` e `INDEXING` hasta `READY`, o termina en `FAILED` con causa legible.

| Ola | Issue | Clave | Paso | Depende de | Riesgo | Tam. |
|---:|---|---|---|---|---|---|
| 2 | #27 | `CONTRACTS` | Contratos v1: eventos CloudEvents y retrieval.proto | #21 | low | S |
| 2 | #28 | `KAFKA` | Apache Kafka en KRaft dentro de Compose | #18 | high | S |
| 3 | #29 | `OUTBOX` | source-service publica SourceRegistered con outbox transaccional | #28, #27, #22 | high | M |
| 3 | #30 | `UPLOADVAL` | Validar tipo real, tamaño y hash de las subidas | #22 | medium | S |
| 3 | #32 | `INGSKEL` | ingestion-service: worker idempotente con reintentos y DLT | #28, #27 | high | M |
| 4 | #31 | `SRCTYPES` | Fuentes de texto pegado y URL, detalle y reintento | #29 | medium | M |
| 4 | #33 | `EXTRACT` | Extracción de PDF, DOCX, TXT y Markdown con normalización | #32 | medium | M |
| 4 | #35 | `URLFETCH` | Descarga segura de URL (anti-SSRF) y extracción legible | #32 | high | M |
| 4 | #36 | `STATE` | source-service refleja el estado de ingesta e indexado | #29, #27 | medium | S |
| 5 | #34 | `CHUNK` | Chunking estructural, metadatos de cita y claim check | #33 | medium | M |

### Fase 1B · Knowledge y retrieval (#9)

Dada una consulta, devuelve por gRPC los fragmentos relevantes con página y puntuaciones.

| Ola | Issue | Clave | Paso | Depende de | Riesgo | Tam. |
|---:|---|---|---|---|---|---|
| 2 | #37 | `AIINFRA` | Modelos locales con Ollama y Spring AI en el build | #18, #21 | high | S |
| 3 | #38 | `KSKEL` | knowledge-service y esquema pgvector | #18, #27 | high | M |
| 4 | #40 | `HYBRID` | Retrieval híbrido con fusión RRF | #38, #37 | medium | M |
| 4 | #43 | `CHUNKAPI` | Abrir una cita: detalle de fragmento y URL del original | #38, #25 | medium | S |
| 5 | #41 | `GRPC` | API de retrieval por gRPC con identidad verificada | #40, #27 | high | M |
| 5 | #42 | `RERANK` | Reranking con cross-encoder y umbral de evidencia | #40 | medium | S |
| 6 | #39 | `INDEXER` | Indexar DocumentParsed: embeddings y publicación de SourceIndexed | #38, #37, #28, #34 | medium | M |

### Fase 1C · Chat RAG con citas (#10)

El usuario pregunta y recibe en streaming una respuesta citada a la página, o un «no lo sé».

| Ola | Issue | Clave | Paso | Depende de | Riesgo | Tam. |
|---:|---|---|---|---|---|---|
| 3 | #44 | `CHATSKEL` | chat-service: conversaciones y ruta en el gateway | #18, #25, #22 | high | M |
| 4 | #46 | `PROMPTS` | Prompts versionados y guardrails básicos | #44 | high | S |
| 6 | #45 | `RAGSSE` | Respuesta RAG en streaming SSE | #44, #41, #37 | medium | M |
| 7 | #47 | `CITE` | Citas verificables y respuesta «no lo sé» | #45, #46, #43 | medium | M |
| 7 | #48 | `MEMORY` | Memoria conversacional, historial y selección de fuentes | #45 | medium | M |
| 8 | #49 | `QUERY` | Reescritura, compresión y expansión de consultas | #48 | low | S |

### Fase 1D · Observabilidad, web mínima y cierre del MVP (#11)

Cualquiera clona, ejecuta Compose, sube un PDF en el navegador y chatea con citas; el CI lo comprueba.

| Ola | Issue | Clave | Paso | Depende de | Riesgo | Tam. |
|---:|---|---|---|---|---|---|
| 2 | #50 | `OBSSTACK` | Pila de observabilidad: OTel Collector, Prometheus, Grafana, Tempo y Loki | #18 | high | S |
| 3 | #52 | `WEBBASE` | web-app: esqueleto React, login por BFF y cuadernos | #21, #25, #23 | high | M |
| 5 | #53 | `WEBSRC` | web-app: añadir fuentes y ver su estado | #52, #31, #36 | medium | M |
| 7 | #51 | `OBSINSTR` | Instrumentar servicios: trazas de extremo a extremo, logs JSON y métricas de IA | #50, #39, #45 | medium | M |
| 8 | #54 | `WEBCHAT` | web-app: chat con streaming, citas y visor PDF | #53, #47, #48 | medium | M |
| 9 | #55 | `E2E` | Smoke test de extremo a extremo en CI | #36, #35, #31, #30, #47, #42, #48, #54 | high | M |
| 10 | #56 | `MVPREL` | Cierre del MVP: guía de arranque, requisitos y versión 0.1.0 | #55, #51, #24, #49, #20 | low | S |

### Fase 1.5 · Configuración de IA y núcleo completo (#12)

Cada usuario elige proveedor y modelo, comparte cuadernos, toma notas y borra datos de forma consistente.

| Ola | Issue | Clave | Paso | Depende de | Riesgo | Tam. |
|---:|---|---|---|---|---|---|
| 3 | #58 | `USERSKEL` | user-service: perfil y preferencias | #23, #28 | high | M |
| 3 | #63 | `FEDERATION` | Inicio de sesión con proveedores OIDC externos | #23 | high | M |
| 3 | #64 | `NBCRUD` | CRUD completo de cuadernos | #25, #22 | medium | S |
| 4 | #59 | `PROVIDERS` | Proveedores de IA por usuario con claves cifradas | #58 | high | M |
| 5 | #68 | `DEDUP` | Deduplicación por hash y caducidad de subidas | #30, #36 | medium | S |
| 6 | #57 | `SEC2` | Audiencias, scopes y llamadas máquina a máquina | #23, #44, #41 | high | M |
| 7 | #60 | `ASSIGN` | Asignación de modelos por tarea y endpoint interno de ejecución | #59, #57 | high | M |
| 7 | #65 | `COLLAB` | Compartir cuadernos con roles y réplica de permisos | #64, #28, #57 | high | M |
| 7 | #67 | `DELSAGA` | Papelera, borrado de fuentes y saga de borrado en cascada | #64, #36, #39, #44 | high | M |
| 8 | #61 | `STARTERAI` | starter-ai: resolución dinámica de ChatClient por usuario | #60, #45, #39 | medium | M |
| 8 | #66 | `NOTES` | Notas en Markdown y guardar respuestas del chat | #64, #47 | medium | M |
| 9 | #62 | `QUOTAS` | Consumo, coste estimado y cuotas de tokens | #61 | medium | M |
| 9 | #69 | `REINDEX` | Reindexado en sombra y búsqueda global | #61 | high | M |
| 9 | #70 | `WEBSET` | web-app: ajustes de IA, notas y compartición | #54, #60, #66, #65 | medium | M |

### Fase 2 · Aprendizaje, studio y notificaciones (#13)

Generar flashcards de un tema y repasarlas con FSRS, con avisos en tiempo real.

| Ola | Issue | Clave | Paso | Depende de | Riesgo | Tam. |
|---:|---|---|---|---|---|---|
| 5 | #71 | `NTSKEL` | notification-service: enrutador de eventos y bandeja | #28, #36 | high | M |
| 6 | #72 | `SSE` | Notificaciones y progreso en tiempo real por SSE | #71, #52 | medium | M |
| 6 | #73 | `EMAIL` | Email, ntfy y preferencias de notificación | #71, #58 | medium | M |
| 9 | #74 | `STSKEL` | studio-service: trabajos asíncronos de artefactos | #28, #41, #61 | high | M |
| 10 | #75 | `GUIDE` | Guía automática de la fuente | #74, #39 | medium | M |
| 10 | #76 | `SUMMARY` | Resumen y guía de estudio con map-reduce | #74 | medium | M |
| 10 | #78 | `TRANSF` | Transformaciones personalizadas del usuario | #74 | high | S |
| 10 | #79 | `FLASH` | Generación de flashcards con citas y deduplicación | #74 | medium | M |
| 10 | #80 | `QUIZ` | Generación de quizzes y corrección con rúbrica | #74 | medium | M |
| 11 | #77 | `ARTMORE` | Briefing, FAQ, línea temporal, mapa mental y glosario | #76 | low | M |
| 11 | #81 | `EXPORT` | Exportar artefactos a Markdown, PDF, CSV y Anki | #76, #79 | low | M |
| 11 | #82 | `MODES` | Modos pedagógicos, preguntas sugeridas y niveles de contexto | #47, #48, #75 | medium | M |
| 11 | #83 | `LSKEL` | learning-service: mazos y tarjetas editables | #79, #28 | high | M |
| 12 | #84 | `FSRS` | Repetición espaciada FSRS y cola de repaso | #83 | medium | M |
| 12 | #85 | `QUIZSES` | Sesiones de quiz con corrección automática e IA | #83, #80, #57 | medium | M |
| 12 | #89 | `WEBSTUDIO` | web-app: studio y mapas mentales | #75, #76, #77, #78, #72, #54 | medium | M |
| 13 | #86 | `STREAMS` | Panel de progreso con Kafka Streams | #84, #85 | medium | M |
| 13 | #87 | `PLAN` | Plan de estudio y recordatorios | #84, #71 | medium | M |
| 13 | #88 | `GAPS` | Análisis de lagunas de conocimiento | #85, #41 | medium | S |
| 14 | #90 | `WEBLEARN` | web-app: repaso, quizzes y progreso | #84, #85, #86, #54 | medium | M |

### Fase 3 · Multimedia y podcast (#14)

Convertir un cuaderno en un podcast de tres voces e ingerir audio, vídeo, YouTube e imágenes.

| Ola | Issue | Clave | Paso | Depende de | Riesgo | Tam. |
|---:|---|---|---|---|---|---|
| 5 | #94 | `OCR` | OCR e imágenes con modelo multimodal | #33, #30 | medium | M |
| 6 | #91 | `FORMATS` | Más formatos: PPTX, XLSX, ODT, EPUB, HTML y Docling opcional | #34, #30 | medium | M |
| 6 | #92 | `STT` | Transcripción de audio y vídeo con marcas de tiempo | #34, #37, #30 | high | M |
| 7 | #93 | `YOUTUBE` | Ingesta de vídeos de YouTube | #92, #35 | high | S |
| 10 | #95 | `PODSKEL` | podcast-service: saga reanudable y perfiles | #74, #41 | high | M |
| 11 | #96 | `PODSCRIPT` | Outline y guion multi-locutor editable | #95 | medium | M |
| 12 | #97 | `PODTTS` | Síntesis de voz, mezcla y transcripción | #96, #92 | medium | M |
| 13 | #98 | `PODWEB` | Reproductor sincronizado y feed RSS privado | #97, #52 | high | M |

### Fase 4 · Agentes e integración MCP (#15)

Consultar cuadernos vía MCP y lanzar un agente de investigación con herramientas.

| Ola | Issue | Clave | Paso | Depende de | Riesgo | Tam. |
|---:|---|---|---|---|---|---|
| 7 | #99 | `PAT` | Tokens de acceso personal | #57 | high | M |
| 8 | #100 | `MCPREAD` | mcp-server: herramientas y recursos de lectura | #99, #41, #47 | high | M |
| 8 | #102 | `RESEARCH` | Agente de investigación profunda | #47, #48, #72 | medium | M |
| 9 | #103 | `MCPCLIENT` | Cliente MCP externo y búsqueda web con SearXNG | #102, #35 | high | M |
| 13 | #101 | `MCPWRITE` | mcp-server: tools de escritura, prompts, auditoría y límites | #100, #66, #84, #79 | high | M |

### Fase 5 · Endurecimiento y release v1.0 (#16)

Release v1.0 con informe público de evaluación y demo.

| Ola | Issue | Clave | Paso | Depende de | Riesgo | Tam. |
|---:|---|---|---|---|---|---|
| 5 | #110 | `CONTRACTGOV` | Gobierno de contratos: Apicurio, contratos, AsyncAPI y oasdiff | #27, #36, #25 | medium | M |
| 6 | #104 | `EVAL1` | Golden dataset y evaluación del retrieval | #40, #42 | low | M |
| 6 | #117 | `DOCSITE` | Sitio de documentación, ADR, C4, runbooks y comunidad | #110, #25 | low | M |
| 7 | #106 | `GATEWAY` | Rate limiting, circuit breakers y cabeceras de seguridad en el gateway | #45 | high | M |
| 8 | #105 | `EVAL2` | Evaluación de generación, feedback y puerta nocturna | #104, #47 | high | M |
| 8 | #107 | `RESIL` | Resiliencia, degradación elegante y pruebas de caos | #41, #42, #106 | medium | M |
| 8 | #108 | `APPSEC` | Seguridad de aplicación y LLM: ASVS, OWASP y escaneos en CI | #35, #46, #106 | high | M |
| 8 | #111 | `OBSFULL` | Dashboards, SLO, alertas, DLT y auditoría | #51, #71 | medium | M |
| 8 | #112 | `BACKUP` | Reconciliación, copias de seguridad y restauración | #67 | high | M |
| 10 | #114 | `CICD` | Pipeline de release: imágenes multi-arch, firma, SBOM y Renovate | #55 | high | M |
| 11 | #115 | `PERF` | Rendimiento: AOT cache y pruebas Gatling | #114 | medium | M |
| 11 | #116 | `HELM` | Helm chart para Kubernetes con KEDA | #114 | high | M |
| 13 | #113 | `DEPLOYMODES` | Modos de despliegue Compose, consumo de memoria y ClamAV | #97, #50, #21 | high | M |
| 14 | #109 | `GDPR` | Exportación y borrado total de datos (saga RGPD) | #58, #67, #83, #71, #74, #95, #101 | high | M |
| 15 | #118 | `I18N` | Internacionalización ES/EN, PWA y accesibilidad | #89, #90 | low | M |
| 16 | #119 | `RELEASE` | Release v1.0 y demo pública | #105, #108, #109, #116, #117, #115, #112, #113, #107, #111, #118, #103, #98, #65, #68, #73, #81, #63, #91, #88, #82, #94, #87, #62, #69, #70, #93 | high | M |

### Backlog · Funcionalidades opcionales (Could) (#17)

Se abordan según demanda.

| Ola | Issue | Clave | Paso | Depende de | Riesgo | Tam. |
|---:|---|---|---|---|---|---|
| 4 | #120 | `TEMPLATES` | Plantillas de cuaderno | #64 | low | S |
| 6 | #123 | `WEBHOOKS` | Webhooks salientes firmados | #71, #35 | high | S |
| 7 | #121 | `WATCH` | Carpeta vigilada y WebDAV | #32, #57 | high | M |
| 7 | #122 | `WEBPUSH` | Web Push con VAPID | #72 | medium | S |
| 13 | #124 | `EXAM` | Simulacro de examen cronometrado | #85 | low | S |
| 13 | #125 | `ANKI` | Importar y exportar mazos Anki | #84, #81 | medium | S |

## 5. Trabajo en paralelo

### Olas de MVP

- **Ola 1:** #18 `B1`, #19 `B2`, #21 `ADR`
- **Ola 2:** #20 `B3`, #22 `TEST`, #23 `AUTH`, #25 `APICONV`, #27 `CONTRACTS`, #28 `KAFKA`, #37 `AIINFRA`, #50 `OBSSTACK`
- **Ola 3:** #24 `SECRETS`, #26 `BOM`, #29 `OUTBOX`, #30 `UPLOADVAL`, #32 `INGSKEL`, #38 `KSKEL`, #44 `CHATSKEL`, #52 `WEBBASE`
- **Ola 4:** #31 `SRCTYPES`, #33 `EXTRACT`, #35 `URLFETCH`, #36 `STATE`, #40 `HYBRID`, #43 `CHUNKAPI`, #46 `PROMPTS`
- **Ola 5:** #34 `CHUNK`, #41 `GRPC`, #42 `RERANK`, #53 `WEBSRC`
- **Ola 6:** #39 `INDEXER`, #45 `RAGSSE`
- **Ola 7:** #47 `CITE`, #48 `MEMORY`, #51 `OBSINSTR`
- **Ola 8:** #49 `QUERY`, #54 `WEBCHAT`
- **Ola 9:** #55 `E2E`
- **Ola 10:** #56 `MVPREL`

### Olas de v1.0

- **Ola 3:** #58 `USERSKEL`, #63 `FEDERATION`, #64 `NBCRUD`
- **Ola 4:** #59 `PROVIDERS`
- **Ola 5:** #68 `DEDUP`, #71 `NTSKEL`, #94 `OCR`, #110 `CONTRACTGOV`
- **Ola 6:** #57 `SEC2`, #72 `SSE`, #73 `EMAIL`, #91 `FORMATS`, #92 `STT`, #104 `EVAL1`, #117 `DOCSITE`
- **Ola 7:** #60 `ASSIGN`, #65 `COLLAB`, #67 `DELSAGA`, #93 `YOUTUBE`, #99 `PAT`, #106 `GATEWAY`
- **Ola 8:** #61 `STARTERAI`, #66 `NOTES`, #100 `MCPREAD`, #102 `RESEARCH`, #105 `EVAL2`, #107 `RESIL`, #108 `APPSEC`, #111 `OBSFULL`, #112 `BACKUP`
- **Ola 9:** #62 `QUOTAS`, #69 `REINDEX`, #70 `WEBSET`, #74 `STSKEL`, #103 `MCPCLIENT`
- **Ola 10:** #75 `GUIDE`, #76 `SUMMARY`, #78 `TRANSF`, #79 `FLASH`, #80 `QUIZ`, #95 `PODSKEL`, #114 `CICD`
- **Ola 11:** #77 `ARTMORE`, #81 `EXPORT`, #82 `MODES`, #83 `LSKEL`, #96 `PODSCRIPT`, #115 `PERF`, #116 `HELM`
- **Ola 12:** #84 `FSRS`, #85 `QUIZSES`, #89 `WEBSTUDIO`, #97 `PODTTS`
- **Ola 13:** #86 `STREAMS`, #87 `PLAN`, #88 `GAPS`, #98 `PODWEB`, #101 `MCPWRITE`, #113 `DEPLOYMODES`
- **Ola 14:** #90 `WEBLEARN`, #109 `GDPR`
- **Ola 15:** #118 `I18N`
- **Ola 16:** #119 `RELEASE`

Las olas muestran lo que *permiten* las dependencias técnicas. Las tareas de v1.0 de olas bajas no deben adelantarse al cierre del MVP.

### Carriles recomendados para el MVP

| Momento | A · plataforma | B · ingesta | C · conocimiento | D · producto |
|---|---|---|---|---|
| Arranque | #18 `B1`, #19 `B2` → #20 `B3` | #21 `ADR` → #27 `CONTRACTS` | — | — |
| Cimientos | #23 `AUTH` → #24 `SECRETS` | #28 `KAFKA` → #29 `OUTBOX` | #37 `AIINFRA`, #38 `KSKEL` | #22 `TEST`, #25 `APICONV` → #44 `CHATSKEL` |
| Núcleo | #50 `OBSSTACK`, #26 `BOM` | #32 `INGSKEL` → #33 `EXTRACT` → #34 `CHUNK`; #36 `STATE`; #35 `URLFETCH` | #40 `HYBRID` → #41 `GRPC`, #42 `RERANK` | #46 `PROMPTS`, #52 `WEBBASE` |
| Integración | #51 `OBSINSTR` | #31 `SRCTYPES`, #30 `UPLOADVAL` | #39 `INDEXER`, #43 `CHUNKAPI` | #45 `RAGSSE` → #47 `CITE`, #48 `MEMORY` → #49 `QUERY` |
| Cierre | #55 `E2E` → #56 `MVPREL` | — | — | #53 `WEBSRC` → #54 `WEBCHAT` |

### Carriles para v1.0

- **Identidad e IA:** #57 `SEC2`; #58 `USERSKEL` → #59 `PROVIDERS` → #60 `ASSIGN` → #61 `STARTERAI` → #62 `QUOTAS`. #61 `STARTERAI` desbloquea studio y podcast.
- **Cuadernos:** #64 `NBCRUD` → #65 `COLLAB`, #66 `NOTES`, #67 `DELSAGA`.
- **Notificaciones:** #71 `NTSKEL` → #72 `SSE`, #73 `EMAIL`. Puede empezar justo tras el MVP.
- **Studio y aprendizaje:** #74 `STSKEL` → artefactos en paralelo; #79 `FLASH` → #83 `LSKEL` → #84 `FSRS`.
- **Ingesta multimedia:** #91 `FORMATS`, #92 `STT` y #94 `OCR` solo dependen del MVP.
- **Calidad:** #104 `EVAL1`, #106 `GATEWAY`, #114 `CICD` y #110 `CONTRACTGOV` pueden empezar al cerrar el MVP, sin esperar a la Fase 5.

### Puntos de colisión al paralelizar

- Cada servicio nuevo toca `compose.yaml`, `.github/workflows/ci.yaml`, el script de bases de datos y las rutas del gateway: fusionar esas PR de una en una y rebasar.
- No paralelizar dos migraciones Flyway del mismo servicio.
- Los cambios en `contracts/` van en su propia PR antes que productores y consumidores.

## 6. Cómo trabajar una issue

1. Elegir una issue abierta sin dependencias abiertas, priorizando la ruta crítica.
2. Triage (`intake`): pasar de `needs-triage` a `ready`.
3. `/new-feature`: rama `feat/<issue#>-<slug>` y worktree.
4. Spec `.docs/NNN-Nombre.md` (número correlativo desde 006, asignado al empezar) y aprobación.
5. Construir, probar con evidencia, abrir PR con `Closes #<issue>`, revisión y aprobación humana.
6. Al fusionar, quitar `blocked` de las issues que queden sin dependencias abiertas.

Las issues de pasos llevan `factory`, `needs-triage`, `type:*`, `risk:*` y `size:*`. `blocked` marca dependencias abiertas y `needs-human` decisiones humanas. `risk:high` exige revisión de seguridad y humana. Las issues `[Fase]` solo agrupan sub-issues y no entran en la fábrica.

## 7. Riesgos del plan

- El código usa Boot 4.2; la línea de Spring AI compatible es la 2.1 ([anuncio](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/)), pero el documento de arquitectura aún dice Boot 4.1 y Spring AI 2.0. Se decide en #21 y se valida en #37.
- Memoria: el MVP suma unas 9 JVM más Postgres, Redis, Kafka, almacén S3 y modelos locales.
- El E2E en CI con modelos reales puede ser inviable en runners estándar; #55 contempla un stub.
- Tamaños y riesgos son estimaciones sin triage. Nombres de starters, clases e imágenes se verifican en cada spec.
- El alcance de v1.0 está menos detallado que el del MVP: revisar sus issues al cerrar el MVP.
