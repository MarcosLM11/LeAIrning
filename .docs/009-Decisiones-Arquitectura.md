# 009 · Reconciliar el documento de arquitectura con el código (ADRs)

Issue: #21 (fase #7). Riesgo low, tipo docs. **Aprobación humana obligatoria, sin automerge.**

**Estado: APROBADA por el usuario (2026-12-01).** Literal: «sí, descarta el starter y apruebo la spec 008» (hoy 009). La #18 y la #19 ya están fusionadas en `main` y la rama parte de ellas.

Objetivo: que `.docs/LeAIrning-Documento-de-Arquitectura.md` (en adelante, «el documento»), `AGENTS.md` y `.docs/Practicas-Java.md` no se contradigan entre sí ni con el código, con **un ADR por decisión** (un fichero MADR en `.docs/adr/`, decisión 13) y las issues afectadas actualizadas. Solo se toca documentación: los refactors que salgan de aquí tienen su propia issue.

Criterio general: la solución con menos piezas. Regla de `AGENTS.md`: «respetar el documento de arquitectura, aunque haya que revertir». Por eso cada decisión dice si la recomendación **cambia el documento** (y el código se queda) o **cambia el código** (y se abre issue). En esta spec casi todas las recomendaciones cambian el documento; el motivo va en cada fila.

Cada paso termina con una **Comprobación**. No pases al siguiente si falla.

---

## Decisiones (las toma el usuario)

**Respuesta del usuario (2026-12-01), literal:** «1A 2A 3A 4A 5prefiero seguir sin BOM padre ni BOM general 6A 7A 8A 9A 10A 11A 12A 13B 14ya he respondido en la feature».

Interpretación aplicada en esta spec:
- **5:** firme, sin POM padre ni BOM general (no es «ya se añadirá»). **El starter de seguridad compartido (`leairning-starter-security`) también se descarta, sin issue nueva**: `SecurityConfig` se repite en cada resource server. #26 se cierra entera como «not planned», como prevé la propia issue.
- **13 = B:** un fichero MADR por ADR en `.docs/adr/`.
- **14 = B:** «la feature» es la #18, donde el usuario aprobó la opción A de la spec 008 (`008-Rutas-Compose.md`): volver a `config-repo/` y `docker/`, sin punto. La #21 se fusiona **después** de la #18.

La tabla de abajo conserva las opciones originales. La opción **A** era la recomendada.

| # | Tema | Qué dice el documento | Qué hace el código | Opciones | Recomendación y motivo |
|---|---|---|---|---|---|
| 1 | Versiones del stack (ADR-003) | §5.1 y cabecera: Boot 4.1.x, Cloud 2025.1.x, Spring AI 2.0.x, Framework 7.0.x. ADR-003 fija Boot 4.1 por Spring AI 2.0. | Los seis `pom.xml`: Boot `4.2.0`, Spring Cloud `2026.0.0`, Java `27`. El BOM de Boot 4.2.0 trae Framework `7.1.0` y Security `7.2.0`. Aún no hay Spring AI. | **A)** El documento pasa a Boot 4.2.x, Cloud 2026.0.x, Framework 7.1.x, Security 7.2 y **Spring AI 2.1.x**. ADR-017 sustituye a ADR-003. **B)** Volver el código a Boot 4.1 + Cloud 2025.1 para usar Spring AI 2.0. | **A, cambia el documento.** Spring AI 2.1.x está construido sobre Boot 4.2.x: README del proyecto y `upgrading/spring-ai-2-1.adoc`, consultados con context7. El motivo de ADR-003 ya no existe. B obliga a bajar seis módulos. |
| 2 | Nombre del gateway | `gateway-service` (§6.3, §7.1, §7.3, §18). | Módulo, servicio Compose y `config-repo/api-gateway.yaml` (tras #18) se llaman `api-gateway`. | **A)** El documento pasa a `api-gateway`. **B)** Renombrar el módulo, Compose, config-repo y CI. | **A, cambia el documento.** Es solo un nombre. B toca Compose, config y CI (infra/CI: «no tocar sin humano») y no aporta nada. |
| 3 | Paquete raíz | `com.leairning.<servicio>` (§6.5 y la regla ArchUnit). | `dev.marcos.<servicio>`, también en `Practicas-Java.md` §1. | **A)** El documento pasa a `dev.marcos.<servicio>`. Los `ce_type` de CloudEvents (`com.leairning.knowledge.SourceIndexed.v1`) **no cambian**: son identificadores de eventos, no paquetes Java. **B)** Renombrar paquetes a `com.leairning`. | **A, cambia el documento.** `Practicas-Java.md` lo escribió el usuario y «esa versión manda». B renombra todos los ficheros Java sin ningún beneficio. |
| 4 | Estructura interna | §6.5: hexagonal (`domain/`, `application/`, `adapter/`) verificada con ArchUnit. También §6.1, NFR-10, §5.1 (testing) y la nota de ADR-001. | Paquete por concepto, plano, con las capas controlador, servicio y repositorio (`Practicas-Java.md` §1 y §3). No usa ArchUnit. | **A)** El documento adopta la estructura de `Practicas-Java.md` y quita ArchUnit. **B)** Hexagonal solo en los servicios con IA (knowledge, chat, studio). **C)** Hexagonal en todos: refactor y nueva issue. | **A, cambia el documento.** Es la versión con menos piezas, ya está aplicada y la escribió el usuario. B mezcla dos estilos. C reescribe todo el código. |
| 5 | Monorepo y librerías compartidas | §7.2 y §18: POM padre, `leairning-bom`, `libs/starter-*`, `contracts/`, módulos en `services/`. | Seis módulos Maven independientes en la raíz, sin POM padre ni BOM propio. `SecurityConfig` está repetido en tres servicios. | **A)** El documento describe los módulos independientes. El POM padre, el BOM y los starters se añadirán cuando una issue lo justifique: #26 se replantea. **B)** Adoptar ya el POM padre y el BOM (#26 sigue igual). **C)** Solo un BOM, sin POM padre. | **Elegida: ni POM padre ni BOM general** (A, pero firme). El documento describe los módulos independientes, cada uno con sus versiones (BOM de Spring Cloud y, cuando llegue, de Spring AI, importados en cada `pom.xml` como hoy). Se quitan `leairning-bom` y el POM padre de §7.2 y §18. #26 se cierra como «not planned». El starter de seguridad compartido también se descarta. |
| 6 | Almacén de objetos | MinIO (cabecera, §5.2, §12.4, unas 29 menciones). | RustFS (`rustfs/rustfs:latest`) con el SDK de AWS v2. Motivo, en 005 §1.1: las imágenes de MinIO ya no se pueden descargar. | **A)** El documento dice «almacén S3 (RustFS en desarrollo)» y usa «almacén S3» en el texto genérico. **B)** Volver a MinIO. | **A, cambia el documento.** B no es viable: no hay imagen. El código ya es agnóstico porque usa el SDK de AWS. |
| 7 | Versión de PostgreSQL | PostgreSQL 17, imagen `pgvector/pgvector:pg17`. | `postgres:18-alpine`. | **A)** El documento pasa a PostgreSQL 18. La imagen `pgvector/pgvector:pg18` llegará con knowledge-service (#38). **B)** Bajar a 17. | **A, cambia el documento.** La versión ya está en uso, y `pgvector/pgvector:pg18` existe para amd64 y arm64 (comprobado por quien llama con `docker manifest inspect`). |
| 8 | Base de datos por servicio (ADR-013) | §5.2, §12.1 y ADR-013: un schema y un usuario por servicio. §7.1 dice `*_db`: el documento se contradice. | Una **base de datos** y un usuario por servicio (`notebook_db`, `source_db`) en un clúster compartido (`docker/postgres/init-databases.sql` tras #18). | **A)** El documento y ADR-013 pasan a «una base de datos por servicio en un clúster compartido». **B)** Migrar a schemas en una sola base de datos: migración de datos, «no tocar sin humano». | **A, cambia el documento.** Coincide con §7.1 y con el código, y aísla más que un schema. |
| 9 | Perfiles de Compose | §17.1: perfiles `core`, `ai-local`, `observability`, `platform`, `extras`, `dev`, más perfiles de Spring `compose-lite` y `compose-platform`. NFR-01 usa `--profile lite`. | Un solo `compose.yaml` sin perfiles. Las diferencias entre IDE y Docker van en variables de entorno (`AGENTS.md`: «Sin perfiles»). | **A)** Ficheros Compose adicionales que se suman con `-f`: `compose.ai.yaml` (Ollama, Speaches, TEI) y `compose.observability.yaml`, cada uno cuando llegue su issue. Sin perfiles de Spring. **B)** Volver a los perfiles de Compose (requiere cambiar `AGENTS.md`). | **A, cambia el documento.** Lo propone la issue y respeta la regla del usuario. config-server y discovery ya forman parte del núcleo, así que el perfil `platform` sobra. Afecta a #113. |
| 10 | Imágenes | §17.3 y §17.4: Jib, sin Dockerfile. | Un `Dockerfile` multietapa por módulo (`maven:3-eclipse-temurin-27`). Compose y CI lo usan. | **A)** El documento pasa a Dockerfiles. La imagen multiarquitectura se hará con `docker buildx` en #114. **B)** Migrar a Jib: nueva issue y toca CI. | **A, cambia el documento.** Ya funciona y no añade un plugin a seis POMs. Afecta a #114. |
| 11 | Puerto de gestión | §7.1: Actuator en el puerto `+1000` (p. ej. 9081). | Actuator en el mismo puerto HTTP. Los healthchecks de Compose usan `:<puerto>/actuator/health`. | **A)** El documento dice «mismo puerto, exposición mínima de endpoints». **B)** Implementar `management.server.port` en todos los servicios y en sus healthchecks. | **A, cambia el documento.** Una pieza menos, y `+1000` choca con puertos reales: 8082 + 1000 = 9082, cerca de 9000 (auth) y del 9100 del almacén. |
| 12 | Web mínima en el MVP | §7.1 incluye `web-app`, pero §20 no la planifica. La entrega de la fase 1 («Subir un PDF y chatear con citas a la página exacta») implica una interfaz. | No hay web. | **A)** Incluirla: §20 añade «web-app mínima (cuadernos, fuentes, chat)» a la fase 1. #52, #53 y #54 entran en el MVP y E2E (#55) usa la web. **B)** Excluirla: E2E por HTTP, #52 a #54 pasan después del MVP y la entrega de la fase 1 se cumple «por API». | **A, cambia el documento (§20).** El roadmap ya la propone y sin ella no se puede enseñar la entrega de la fase 1. B tiene menos piezas, pero deja el portfolio sin demo visible. **Es la decisión con más impacto en las issues.** |
| 13 | Dónde va la documentación y los ADRs | §15.1 y §15.4: `docs/`, el documento en `docs/architecture/reference.md`, ADRs en `docs/adr/NNNN-titulo.md` (MADR). | Todo en `.docs/` (`AGENTS.md`). No hay ficheros ADR: el índice está en §19. | **A)** Los ADRs son entradas en §19 (fila en §19.1 y un resumen corto). §15.1 apunta a `.docs/`. El sitio `docs/` de §15.4 queda como futuro. **B)** Un fichero MADR por ADR en `.docs/adr/`. **C)** Mover todo a `docs/` como dice §15. | **Elegida: B.** Cada ADR nuevo es `.docs/adr/NNNN-titulo.md` en formato MADR. §19.1 sigue siendo el índice y enlaza los ficheros. §15.1 apunta a `.docs/` y `.docs/adr/`, y el sitio `docs/` de §15.4 queda como futuro. Las ADR 001 a 016 se quedan en §19 (no se migran). |
| 14 | Carpetas de configuración | §18: `config-repo/` e `infra/postgres/init/`, con `compose.yaml` en `infra/compose/`. | `.config-repo/` y `.docker/postgres/`, con `compose.yaml` en la raíz. La #18, en otra rama, arregla las rutas de Compose para que apunten a estas carpetas. | **A)** §18 describe `.config-repo/`, `.docker/` y `compose.yaml` en la raíz. **B)** Volver a `config-repo/` y `docker/` sin punto (la #18 cambiaría de enfoque). | **Elegida: B** (respondida en #18, opción A de la spec 008). §18 conserva `config-repo/` y describe `docker/postgres/` y `compose.yaml` en la raíz. **Depende de #18**: la #21 se fusiona después y se rebasa sobre ella. |

---

## Criterios de aceptación

1. Hay **un fichero MADR por decisión** en `.docs/adr/` (`0017` a `0030`, 14 en total). Cada uno lleva el estado, la decisión y las alternativas descartadas, y tiene su fila en §19.1 con enlace. ADR-003 aparece como «Sustituida por ADR-017» y ADR-013 como «Sustituida por ADR-024».
   ```bash
   ls .docs/adr/00{17..30}-*.md | wc -l                                             # 14
   for f in .docs/adr/00{17..30}-*.md; do grep -q '^## Decisión' "$f" && grep -q '^## Alternativas descartadas' "$f" || echo "INCOMPLETO $f"; done   # sin salida
   grep -cE '^\| \[ADR-0(1[7-9]|2[0-9]|30)\]\(adr/' .docs/LeAIrning-Documento-de-Arquitectura.md   # 14
   grep -nE '^\| ADR-003 .*Sustituida por ADR-017|^\| ADR-013 .*Sustituida por ADR-024' .docs/LeAIrning-Documento-de-Arquitectura.md   # 2 líneas
   ```
2. Las versiones del documento coinciden con los `pom.xml`:
   ```bash
   grep -h -A3 '<parent>' */pom.xml | grep -o '4\.2\.0' | sort -u          # 4.2.0
   grep -ho '<spring-cloud.version>[^<]*' */pom.xml | sort -u                    # 2026.0.0
   grep -nE 'Spring Boot\*\* \| 4\.2\.x|Spring Cloud\*\* \| 2026\.0\.x|Spring AI\*\* \| 2\.1\.x' .docs/LeAIrning-Documento-de-Arquitectura.md   # 3 líneas
   ```
3. El script de contradicciones del Paso 1 imprime `OK`. Es el «test» de esta issue: antes falla y después pasa.
4. La decisión de la web está en §20 y en ADR-028, y todas las issues de la tabla del Paso 9 tienen un comentario que enlaza la PR. #26 está cerrada como «not planned».
5. `AGENTS.md` y `Practicas-Java.md` no contradicen al documento (Paso 8).
6. `.factory/bin/checks.sh` en verde y CI en verde (no hay cambios de código; se ejecuta igualmente).

## Ficheros a tocar

- `.docs/LeAIrning-Documento-de-Arquitectura.md`: casi todo el cambio.
- `.docs/adr/0017-*.md` a `.docs/adr/0030-*.md`: 14 ficheros nuevos (Paso 9).
- `AGENTS.md`: una línea en la lista de documentación para `.docs/adr/` (Paso 8.2).
- `.docs/Practicas-Java.md`: no cambia con estas respuestas (Paso 8.2).
- Issues de GitHub: comentarios, y cerrar #26 como «not planned» (Paso 9). No se tocan ni código, ni Compose, ni CI.

## Fuera de alcance

- Cualquier refactor de código, Compose, CI o POM (cada decisión B o C abre su propia issue).
- Crear `compose.ai.yaml` o `compose.observability.yaml`, la imagen `pgvector`, `buildx`, el POM padre o el BOM.
- El sitio de documentación de §15.4 y el resto del vocabulario hexagonal en las secciones de servicios (§7.8 a §12: «puerto `ObjectStorage`», «adaptador»). Solo se reescriben §6.1, §6.5 y las reglas ArchUnit. Ver «Puntos a revisar».
- Publicar `.docs/roadmap.md`: ya está en `main` (no lo toca esta issue).
- Arreglar las rutas de Compose y renombrar `.config-repo/` y `.docker/` (es la #18).
- Migrar ADR-001 a ADR-016 de §19 a ficheros en `.docs/adr/`.

## Definición de hecho (adaptada a documentación)

- **Test que falla antes y pasa después:** el script del Paso 1 (antes `FALLA` con las líneas encontradas, después `OK`). La evidencia `/before-and-after` son las dos salidas pegadas en la PR.
- **E2E con `dani` y `ana` y `docker compose down -v && up`: no aplica.** No cambia ningún fichero que se ejecute. Se marca «N/A: solo documentación» en el checklist de la PR.
- `.factory/bin/checks.sh` y CI en verde, sin hallazgos bloqueantes del revisor, con **aprobación humana y sin automerge**.

---

## Paso 0 · Respuesta del usuario

La respuesta ya está anotada bajo «Decisiones» y los pasos están ajustados a ella. Antes de implementar:
1. La #18 está fusionada en `main` y esta rama se ha rebasado sobre ella (`config-repo/` y `docker/` existen sin punto).

Ninguna decisión B abre issue de código: 13B solo crea documentación, y 14B lo hace la #18.

**Comprobación:** la spec está aprobada (hecho) y `ls -d config-repo docker/postgres` existe en la rama.

---

## Paso 1 · Script de contradicciones (evidencia «antes»)

Busca en el documento los términos que dejan de valer, **excepto en §19**, porque las ADR guardan la historia. Quita del patrón los términos de las decisiones que no sean A.

```bash
cd /Users/marcos/Documents/java/LeAIrning/.worktrees/21-adr-reconcile
D=.docs/LeAIrning-Documento-de-Arquitectura.md
PAT='Boot 4\.1|4\.1\.x|2025\.1|Spring AI 2\.0|AI\*\* \| 2\.0|Framework\*\* \| 7\.0|PostgreSQL 17|pg17|gateway-service|com\.leairning\.<|packages = "com\.leairning|ArchUnit|hexagonal \(Ports|MinIO|[^o]minio|Jib|\+1000|--profile|profiles:|compose-lite|compose-platform|[^.]docs/adr|docs/architecture/reference|\.config-repo|\.docker/|infra/postgres|infra/compose|leairning-bom|schemas/usuarios|schemas aislados'
awk '/^## 19\./{s=1} /^## 20\./{s=0} !s{print FNR": "$0}' "$D" | grep -E "$PAT" && echo FALLA || echo OK
```

Nota: `[^o]minio` evita los falsos positivos de «dominio»/«Dominio» (con `minio` a secas el script nunca llegaría a `OK`). `com\.leairning\.<` y `packages = "com\.leairning` solo detectan paquetes Java. Los `ce_type` (`com.leairning.knowledge...`) se mantienen. `[^.]docs/adr` no confunde la ruta nueva `.docs/adr/` con la antigua `docs/adr/`.

**Comprobación:** hoy imprime decenas de líneas y `FALLA`. Guarda la salida para la PR (`/before-and-after`).

---

## Paso 2 · Versiones (decisión 1)

**2.1** Cabecera (línea 8), que se queda así:

```
`Java 27` · `Spring Boot 4.2` · `Spring Cloud 2026.0` · `Spring AI 2.1` · `Apache Kafka 4 (KRaft)` · `PostgreSQL 18 + pgvector` · `Almacén S3 (RustFS)` · `OpenTelemetry` · `Docker / Helm`
```

**2.2** §5.1: sustituye estas filas.

```
| Framework base | **Spring Boot** | 4.2.x | Base de Spring AI 2.1. Incluye autoconfiguración de gRPC, mitigación SSRF en clientes HTTP y mejoras OpenTelemetry. Ver ADR-017. |
| Core | **Spring Framework** | 7.1.x | Versionado de API nativo, clientes HTTP declarativos (`@HttpExchange`), resiliencia en el core (`@Retryable`, `@ConcurrencyLimit`), null-safety con JSpecify, Jackson 3. |
| Cloud | **Spring Cloud** | 2026.0.x | Gateway, Config, Netflix Eureka, Circuit Breaker (Resilience4j), LoadBalancer. Tren compatible con Boot 4.2. |
| IA | **Spring AI** | 2.1.x | ChatClient, Advisors, RAG modular, VectorStore pgvector, Tool Calling, MCP, Structured Output con validación, Evaluators, observabilidad. |
| Seguridad | **Spring Security** 7.2 + **Spring Authorization Server** | 7.2 / integrado | OAuth 2.1 / OIDC, resource servers JWT, BFF en el gateway. |
| RPC interno | **Spring gRPC** | integrado en Boot 4.2 | Retrieval de baja latencia entre chat-service y knowledge-service. |
```

**2.3** Más menciones de versión. Sustituye `Spring Boot 4.1` por `Spring Boot 4.2` en §7.9 (SSRF) y §11.4. Sustituye `Spring AI 2.0` por `Spring AI 2.1` en §7.12, en la cita del principio de §8 y en §8.10. En §8.10, `(límites de *tool calls* de Spring AI 2.0.1)` pasa a `(límites de *tool calls* de Spring AI)`.

**Comprobación:**
```bash
awk '/^## 19\./{s=1} /^## 20\./{s=0} !s' .docs/LeAIrning-Documento-de-Arquitectura.md | grep -nE 'Boot 4\.1|2025\.1|Spring AI 2\.0|7\.0\.x'   # vacío fuera de §19
```

---

## Paso 3 · Nombres: gateway y paquete (decisiones 2 y 3)

**3.1** Sustituye `gateway-service` por `api-gateway` en el diagrama de §6.3, la fila 1 de §7.1, el título de §7.3 y el árbol de §18. El extracto de Compose desaparece en el Paso 6.

**3.2** Los paquetes `com.leairning.<servicio>` y `com.leairning.notebook` de §6.5 se resuelven en el Paso 4.

**Comprobación:** `grep -nE 'gateway-service|com\.leairning\.<' .docs/LeAIrning-Documento-de-Arquitectura.md` sale vacío.

---

## Paso 4 · Estructura interna (decisión 4)

**4.1** Sustituye todo el contenido de §6.5, incluido el bloque de ArchUnit, por:

````markdown
### 6.5 Arquitectura interna de un servicio

Todos los servicios siguen `.docs/Practicas-Java.md` (ADR-020):

```
dev.marcos.<servicio>
├── <Servicio>Application.java
├── SecurityConfig.java          # configuración transversal
└── <concepto>/                  # un subpaquete por concepto de negocio (notebook/, source/)
    ├── Entidad, Repositorio, Servicio, Controlador
    └── <Concepto>DTOs.java      # records agrupados
```

Capas: controlador → servicio → repositorio. El controlador solo hace HTTP, el servicio contiene la lógica y las transacciones y es el único que usa repositorios y clientes externos, y las entidades no salen hacia el cliente. Solo es `public` lo que otro paquete necesita.
````

**4.2** La fila «Arquitectura hexagonal (Ports & Adapters)» de §6.1 pasa a ser:

```
| **Paquete por concepto, capas planas** | Interior de cada servicio | Controlador → servicio → repositorio (`Practicas-Java.md`); los proveedores de IA quedan detrás de las abstracciones de Spring AI. |
```

**4.3** En NFR-10, `reglas ArchUnit en CI` pasa a `revisión de capas en PR`, y `SonarQube / JaCoCo / ArchUnit` pasa a `SonarQube / JaCoCo`. En la fila Testing de §5.1, quita `ArchUnit, `. Revisa las demás menciones de ArchUnit (§16) y quítalas.

**4.4** En §19.2 (ADR-001), `(regla ArchUnit)` pasa a `(revisión en PR)`. La **Nota** pasa a: «Cada servicio está organizado por conceptos de negocio (ver §6.5), por lo que una futura consolidación (p. ej. una edición "LeAIrning Lite" de 3 procesos) sería viable agrupando módulos.» Esta es la única edición de §19 aparte de las ADR.

**Comprobación:** `grep -nE 'ArchUnit|hexagonal \(Ports|domain/ ' .docs/LeAIrning-Documento-de-Arquitectura.md` sale vacío.

---

## Paso 5 · Datos y almacén (decisiones 6, 7 y 8)

**5.1** §5.2, filas de base de datos y almacén:

```
| Base de datos | **PostgreSQL 18** + extensión **pgvector** (+ `pg_trgm`, `unaccent`) | Una base de datos y un usuario por servicio en un clúster compartido (ADR-024); vectores HNSW; full-text `tsvector`. |
| Object storage | **Almacén compatible con S3** (RustFS en desarrollo) | Ficheros originales, texto extraído (*claim check*), audio de podcasts, exportaciones. Acceso con el SDK de AWS v2 (ADR-022). |
```

**5.2** §12.1. En la cabecera de la tabla, `Base de datos / schema` pasa a `Base de datos`. Los valores pasan a `auth_db`, `user_db`, `notebook_db`, `source_db`, `ingestion_db`, `knowledge_db`, `chat_db`, `studio_db`, `podcast_db`, `learning_db` y `notification_db`, como en §7.1. La frase final empieza así: «Cada servicio: base de datos y usuario propios en el clúster compartido, migraciones **Flyway**...».

**5.3** MinIO. El título de §12.4 pasa a `### 12.4 Object storage (almacén S3)`. En el resto del cuerpo (fuera de §19 y §23), sustituye `MinIO` por `el almacén S3` o `almacén S3` según la gramática. En el diagrama de §6.3, `minio[("MinIO S3")]` pasa a `s3[("Almacén S3")]` y `--> minio` pasa a `--> s3`: el script del Paso 1 también busca `minio`. En §17.2, «MinIO Operator» pasa a «un operador S3». En §17.5, `mc mirror` de MinIO pasa a «copia del bucket con un cliente S3». En §23, sustituye la referencia de MinIO por `- RustFS — https://rustfs.com/` (URL **no verificada**: confírmala antes).

**5.4** §19.1: ADR-011 pasa a decir «Claim check en el almacén S3». Se hace en el Paso 9.

**Comprobación:**
```bash
D=.docs/LeAIrning-Documento-de-Arquitectura.md
grep -nE 'MinIO|PostgreSQL 17|pg17|schemas/usuarios' "$D"     # vacío; tras el Paso 9 solo quedan las filas ADR-011 (antes de 9.2), ADR-022 y ADR-023 de §19.1
grep -nE 'almacén S3 S3|el el almacén' "$D"                   # vacío (restos de la sustitución)
```

---

## Paso 6 · Despliegue (decisiones 9, 10 y 11)

**6.1** NFR-01: `docker compose --profile lite up` pasa a `docker compose up`.

**6.2** §17.1. El título pasa a `### 17.1 Ficheros de Docker Compose`. Sustituye la tabla de perfiles y la nota de perfiles de Spring por:

```markdown
| Fichero | Componentes | Para quién |
|---|---|---|
| `compose.yaml` (siempre) | Servicios Java (incluidos config-server y discovery-server), PostgreSQL, Redis, almacén S3 y, cuando lleguen, Kafka | Todos |
| `compose.ai.yaml` | Ollama, Speaches (STT/TTS), TEI (reranker) | Homelab 100 % offline |
| `compose.observability.yaml` | OTel Collector, Prometheus, Grafana, Tempo, Loki | Quien quiera operar en serio |

Se combinan con `-f` (`docker compose -f compose.yaml -f compose.ai.yaml up -d`). Sin perfiles de Compose ni de Spring: las diferencias entre IDE y Docker van en variables de entorno con `localhost` por defecto (ADR-025). Cada fichero extra se crea con la issue que lo necesita (#113).
```

Mantén la tabla de requisitos de hardware. Sustituye el bloque «Extracto de `compose.yaml`» (desde el título hasta la nota de Renovate, incluida) por una línea: `El fichero real es \`compose.yaml\` en la raíz del repositorio.` En **Arranque**, `docker compose --profile ai-local --profile observability up -d` pasa a `docker compose -f compose.yaml -f compose.ai.yaml -f compose.observability.yaml up -d`. En §15.4, `compose-profiles.md` pasa a `compose-files.md`.

**6.3** §17.3, primera viñeta:

```
- Construcción con un **Dockerfile multietapa** por servicio (`maven:3-eclipse-temurin-27` para compilar) y una base JRE 27 mínima, multiarquitectura `amd64`/`arm64` con `docker buildx` (ADR-026, #114).
```

En el diagrama de §17.4, `Jib multi-arch → GHCR` pasa a `docker buildx multi-arch → GHCR`.

**6.4** §7.1, la frase bajo la tabla pasa a ser:

```
Todos los servicios exponen Actuator en su mismo puerto HTTP (`/actuator/health`; `/actuator/prometheus` cuando llegue la observabilidad), con la exposición de endpoints reducida al mínimo (ADR-027).
```

**6.5** §19.2 (ADR-001): `perfiles de Compose` pasa a `ficheros Compose opcionales`.

**Comprobación:** `grep -nE 'Jib|\+1000|--profile|profiles:|compose-lite|compose-platform|SPRING_PROFILES_ACTIVE' .docs/LeAIrning-Documento-de-Arquitectura.md` sale vacío.

---

## Paso 7 · Repositorio y documentación (decisiones 5, 13 y 14)

**7.1** §7.2. Borra la fila de `leairning-bom`. Añade bajo el título: «**Sin POM padre ni BOM propio** (ADR-021): cada módulo es un proyecto Maven independiente que declara sus versiones e importa los BOM oficiales que necesita (Spring Cloud y Spring AI). Ninguna de estas librerías existe todavía y cada una llegaría con su propia issue.» Borra también la fila de `leairning-starter-security` (descartado por el usuario).

**7.2** §15.1. La fila «Este documento» pasa a la ubicación `.docs/LeAIrning-Documento-de-Arquitectura.md`. La fila de ADRs pasa a `.docs/adr/NNNN-titulo.md` (formato MADR; índice en §19.1; ADR-029). Añade bajo la tabla: «El sitio `docs/` de §15.4 es un objetivo futuro; hoy la documentación vive en `.docs/`.» En el árbol de §15.4, la línea `├── adr/` se queda (es el sitio futuro).

**7.3** §18. Sustituye la frase inicial y el árbol por:

````markdown
Un repositorio con **módulos Maven independientes**, sin POM padre (ADR-021). Cada servicio compila con `mvn -f <modulo>/pom.xml verify` y es desplegable por separado.

```
leairning/
├── api-gateway/  auth-server/  config-server/  discovery-server/
├── notebook-service/  source-service/      # y el resto de servicios, uno por carpeta
├── config-repo/                            # configuración para Spring Cloud Config (perfil native)
├── docker/postgres/                        # init-databases.sql: una BD y un usuario por servicio
├── .docs/                                  # este documento, specs NNN-*.md, prácticas
│   └── adr/                                # ADRs en formato MADR (desde ADR-017)
├── .factory/                               # software factory (agnóstica al stack)
├── .github/                                # workflows, plantillas de issues y PR
├── compose.yaml                            # + compose.ai.yaml / compose.observability.yaml cuando lleguen
├── AGENTS.md  README.md  LICENSE
```

Carpetas que se añadirán con su issue: `web-app/`, `contracts/`, `evals/`, `e2e/`, `perf/`, `infra/helm/` (ADR-030).
````

**Comprobación:** `grep -nE '[^.]docs/adr/NNNN|docs/architecture/reference|infra/postgres|infra/compose|leairning-bom|\.config-repo|\.docker/|services/$|^├── pom.xml' .docs/LeAIrning-Documento-de-Arquitectura.md` sale vacío. Las carpetas del árbol existen (después de #18): `ls -d config-repo docker/postgres .docs/adr .factory .github compose.yaml`.

---

## Paso 8 · Web del MVP (decisión 12) y coherencia con AGENTS.md / Practicas-Java.md

**8.1 Con 12A:** en el gantt de §20, añade en «Fase 1 · MVP RAG», después de `chat RAG`:

```
    web-app mínima (cuadernos, fuentes, chat)        :f1w, after f1, 42d
```

**Con 12B:** en la tabla de §20, la entrega de la fase 1 pasa a «Subir un PDF y chatear con citas a la página exacta (por API)». En §7.1, la fila `web-app` añade «(después del MVP)».

**8.2** Coherencia. En `AGENTS.md`, después de la línea de `.docs/NNN-*.md`, añade:

```
- `.docs/adr/NNNN-*.md`: decisiones de arquitectura (MADR), indexadas en §19 del documento de arquitectura.
```

`Practicas-Java.md` no cambia. Comprueba que siguen diciendo lo mismo que el documento:

```bash
grep -n 'Boot 4.2, Spring Cloud 2026.0' .docs/Practicas-Java.md      # 1 línea
grep -n 'dev.marcos' .docs/Practicas-Java.md                          # §1
grep -nE 'Sin perfiles|independientes, sin POM padre' AGENTS.md       # 2 líneas
grep -n '.docs/adr/' AGENTS.md                                        # 1 línea
```

**Comprobación:** el script del Paso 1 imprime `OK`. Este paso cierra el test.

---

## Paso 9 · ADRs en `.docs/adr/`, índice en §19 y actualización de issues

**9.1** Crea un fichero por decisión con esta plantilla MADR (corta):

```markdown
# ADR-0NN: <título>

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)
- **Sustituye a:** ADR-0XX (solo si aplica)

## Contexto
<qué dice el documento, qué hace el código; 2-3 frases, de la tabla de decisiones de 009>

## Decisión
<la opción elegida>

## Alternativas descartadas
- <opción> — <motivo>

## Consecuencias
- <secciones del documento que cambian, issues afectadas>
```

| Fichero | Decisión | Decisión elegida | Alternativas descartadas |
|---|---|---|---|
| `0017-versiones-spring.md` | 1 | Boot 4.2.x + Spring Cloud 2026.0.x + Spring AI 2.1.x. Sustituye ADR-003. | Bajar a Boot 4.1 + Spring AI 2.0 |
| `0018-nombre-api-gateway.md` | 2 | `api-gateway` | `gateway-service` |
| `0019-paquete-raiz.md` | 3 | `dev.marcos.<servicio>`; los `ce_type` siguen siendo `com.leairning.*` | `com.leairning.<servicio>` |
| `0020-capas-planas.md` | 4 | Paquete por concepto y capas planas (`Practicas-Java.md`) | Hexagonal con ArchUnit en todos o solo en los servicios con IA |
| `0021-modulos-independientes.md` | 5 | Módulos Maven independientes, **sin POM padre ni BOM general**; cada módulo importa los BOM oficiales | POM padre + `leairning-bom` y `leairning-starter-security` (#26, cerrada «not planned»); solo un BOM |
| `0022-almacen-s3.md` | 6 | Almacén compatible con S3 (RustFS en desarrollo) vía SDK de AWS v2 | MinIO (imágenes ya no descargables) |
| `0023-postgresql-18.md` | 7 | PostgreSQL 18 (`pgvector/pgvector:pg18` con knowledge-service) | PostgreSQL 17 |
| `0024-base-de-datos-por-servicio.md` | 8 | Una base de datos y un usuario por servicio en un clúster compartido. Sustituye ADR-013. | Schema por servicio en una sola BD; una instancia por servicio |
| `0025-ficheros-compose.md` | 9 | `compose.ai.yaml` y `compose.observability.yaml` con `-f`, sin perfiles de Compose ni de Spring | Perfiles de Compose + perfiles de Spring `compose-lite`/`compose-platform` |
| `0026-dockerfiles.md` | 10 | Dockerfile multietapa por servicio; multiarquitectura con `docker buildx` | Jib |
| `0027-actuator-mismo-puerto.md` | 11 | Actuator en el mismo puerto, exposición mínima | Puerto de gestión `+1000` |
| `0028-web-en-el-mvp.md` | 12 | Web mínima en el MVP (cuadernos, fuentes, chat) | MVP solo por API, web después |
| `0029-adrs-en-ficheros-madr.md` | 13 | Documentación en `.docs/`; un fichero MADR por ADR en `.docs/adr/`; las ADR 001 a 016 siguen en §19 | ADRs como entradas de §19; mover todo a `docs/` |
| `0030-carpetas-config-repo-docker.md` | 14 | `config-repo/` y `docker/` sin punto, `compose.yaml` en la raíz (decidido en #18, spec 008) | `.config-repo/` y `.docker/`; `infra/postgres/init/` e `infra/compose/` de §18 |

**9.2** §19.1. La fila de ADR-003 pasa a ser:

```
| ADR-003 | **Spring Boot 4.1.x** fijado por compatibilidad con Spring AI 2.0 | Sustituida por ADR-017 | Boot 4.2 (pendiente de soporte de Spring AI) |
```

La fila de ADR-013 pasa a ser:

```
| ADR-013 | **Database-per-service** en un clúster PostgreSQL compartido (schemas aislados) | Sustituida por ADR-024 | Una instancia por servicio, BD compartida |
```

ADR-011: `en MinIO` pasa a `en el almacén S3`. Añade debajo de la tabla una fila por fichero, con enlace, con las columnas de la tabla del 9.1. Ejemplo:

```
| [ADR-017](adr/0017-versiones-spring.md) | **Spring Boot 4.2.x + Spring Cloud 2026.0.x + Spring AI 2.1.x** (sustituye ADR-003) | Aceptada | Bajar a Boot 4.1 + Spring AI 2.0 |
```

Añade bajo el título de §19.1: «Desde ADR-017, cada ADR es un fichero MADR en `.docs/adr/` (ADR-029). Las ADR 001 a 016 se mantienen en esta sección.»

**9.3** Issues. Escribe un comentario en cada una con el enlace a la PR y la decisión que la afecta (`gh issue comment <n> --body ...`). No cambies sus títulos sin preguntar.

| Issue | Decisión | Qué cambia |
|---|---|---|
| #52, #53, #54 | 12 | Entran en el MVP y siguen el orden del roadmap (ADR-028). |
| #55 (E2E) | 12 | E2E incluye la web (WEBCHAT). |
| #26 (POM padre, BOM, starter de seguridad) | 5 | Comentario con ADR-021, y `gh issue close 26 --reason "not planned"`, como prevé la issue si se rechaza. El starter de seguridad también se descarta, sin issue nueva. |
| #37 (Ollama + Spring AI) | 1, 5 | Importar el BOM de Spring AI **2.1.x** en el `pom.xml` del módulo, con Boot 4.2. No hay BOM propio. |
| #38 (knowledge + pgvector) | 1, 5, 7, 8 | Imagen `pgvector/pgvector:pg18`, `knowledge_db` propia, Spring AI 2.1.x y su BOM en el módulo. |
| #22 (base de pruebas) | 4 | Quitar ArchUnit si lo menciona. |
| #113 (modos de despliegue) | 9 | Ficheros `compose.*.yaml` en lugar de perfiles. |
| #114 (release multiarquitectura) | 5, 6, 10 | `docker buildx` en lugar de Jib; almacén S3 en lugar de MinIO; sin BOM propio. |
| #18 (rutas de Compose) | 14 | Fusionada antes que #21; ADR-030 recoge su decisión. |
| #21 | todas | Se cierra con la PR. |

**Comprobación:**
```bash
ls .docs/adr/00{17..30}-*.md | wc -l                                                   # 14
grep -cE '^\| \[ADR-0(1[7-9]|2[0-9]|30)\]\(adr/' .docs/LeAIrning-Documento-de-Arquitectura.md   # 14
for f in .docs/adr/00{17..30}-*.md; do grep -q '^## Alternativas descartadas' "$f" || echo "FALTA $f"; done   # sin salida
gh issue view 26 --json state,stateReason -q '.state+" "+.stateReason'                 # CLOSED NOT_PLANNED
for n in 18 22 26 37 38 52 53 54 55 113 114; do gh issue view $n --comments | grep -q 'pull/' && echo "#$n ok" || echo "#$n FALTA"; done
```

---

## Paso 10 · Gate y PR

```bash
.factory/bin/checks.sh
```

La PR usa la plantilla y pega la salida del Paso 1 antes y después. En el checklist, el E2E queda como «N/A: solo documentación». La PR pide aprobación humana y **no** activa automerge.

**Comprobación:** `checks.sh` y CI en verde, y la PR enlaza `Closes #21`.

---

## Checklist final

- [x] Spec aprobada por el usuario (2026-12-01), starter de seguridad descartado.
- [x] #18 fusionada y rama rebasada antes de implementar.
- [ ] El script del Paso 1: `FALLA` antes y `OK` después, con las dos salidas en la PR.
- [ ] Versiones del documento = versiones de los `pom.xml` (Boot 4.2.x, Cloud 2026.0.x) + Spring AI 2.1.x.
- [ ] 14 ficheros MADR en `.docs/adr/` (0017 a 0030) indexados en §19.1; ADR-003 y ADR-013 sustituidas.
- [ ] Decisión de la web en §20 y en ADR-028.
- [ ] Issues de la tabla del Paso 9 comentadas y #26 cerrada como «not planned».
- [ ] `AGENTS.md` con la línea de `.docs/adr/` y `Practicas-Java.md` coherente (Paso 8.2).
- [ ] `.factory/bin/checks.sh` y CI en verde, sin hallazgos bloqueantes.
- [ ] E2E y `docker compose down -v && up` marcados como N/A (solo documentación).
- [ ] Aprobación humana, sin automerge.

## Puntos a revisar (no verificados)

- **Compatibilidad Spring Cloud 2026.0 con Boot 4.2:** no se ha contrastado con la matriz oficial (context7 no tiene `spring-cloud-release`). La única prueba es que los seis módulos compilan con esa combinación. No se cita nombre clave del tren.
- **Spring AI 2.1.0 GA:** la relación con Boot 4.2 está verificada en el README y en la guía de actualización con context7. La fecha de la GA (20-11-2026) viene del blog de spring.io, citado por quien llama; no la he abierto.
- **`pgvector/pgvector:pg18` multiarquitectura:** comprobado por quien llama, no en esta spec.
- **URL de RustFS en §23:** responde HTTP 200 (comprobado con `curl -I` el 2026-12-01); el contenido no se ha revisado.
- **Cambios de implementación no listados en los pasos** (mismas decisiones, para que el documento no se contradiga): nota de §6.3 «schema + usuario» → «base de datos y usuario» (decisión 8); `pgvector/pgvector:pg17` → `pg18` en el ejemplo de Testcontainers de §16 (decisión 7, lo exige la comprobación del Paso 5); fila «Orquestación» de §5.2 «Docker Compose (perfiles)» → «ficheros combinables con `-f`» (decisión 9); `pg_dump` «por schema» → «por base de datos» en §17.5 (decisión 8); en §16, la capa de arquitectura pierde ArchUnit y «reglas hexagonales»; el nodo `MINIOM` de §14 pasa a `S3M`.
- **Restos no tocados:** «arquitectura hexagonal» en la tabla de objetivos de §1 y «adapter/out/ai» en §21 (vocabulario fuera de alcance); «Monorepo, BOM, starters» en la fase 0 del gantt de §20 (historia del roadmap).
- **Seguridad, fuera de alcance:** `api-gateway/src/main/resources/application.yaml` expone `management.endpoints.web.exposure.include: health,env`. `env` puede mostrar configuración sensible. ADR-027 dice «exposición mínima»: conviene abrir una issue para quitar `env`.
- **Vocabulario hexagonal restante** en §7 a §12 («puerto `ObjectStorage`», «puerto `VectorIndex`», «adaptador»): no se reescribe (fuera de alcance). Con ADR-020 son conceptos, no paquetes.
- **MapStruct** (§5.1) no aparece en `Practicas-Java.md`. No es una decisión de la issue; queda como posible contradicción menor.
- **Dos formatos de ADR:** ADR-001 a ADR-016 en §19 y ADR-017 en adelante en `.docs/adr/`. Migrar las antiguas queda fuera de alcance (posible issue si molesta).
- **Dependencia con #18:** las comprobaciones de los Pasos 0 y 7 suponen `config-repo/` y `docker/` sin punto. Si la #18 no se fusiona antes, fallan.
- **Versiones repetidas sin BOM general:** cada módulo seguirá declarando `spring-cloud.version` y, más adelante, `spring-ai.version`. Es el coste aceptado en ADR-021.
- **Tamaño:** muchas sustituciones manuales (unas 29 de MinIO). Es S justo y M más realista, como avisó intake.
