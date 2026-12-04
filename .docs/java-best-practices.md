# Java best practices

Prácticas, estilo y formato tomados de `user-service`, `chat-service`, `notebook-service`, `source-service`, `ingestion-service` y `api-gateway`, como referencia para futuros microservicios.

Plataforma: Java 27, Spring Boot 4.2, Maven. Cada microservicio es un proyecto Maven independiente.

## 1. Estructura y nombres

- Paquete raíz `dev.marcos.<servicio>` (`dev.marcos.userservice`), que solo contiene la clase `Application`.
- Un subpaquete por feature (`dev.marcos.sourceservice.outbox`), con sus clases sueltas, sin subpaquetes por capa.
- Los tests siguen el paquete de la clase que prueban; así acceden a los métodos sin hacerlos públicos.
- `Xxx` (entidad), `XxxRepository`, `XxxService`, `XxxController`, `XxxDTOs`, `XxxServiceApplication`.
- Cada enum y cada excepción en su propio fichero, no anidados.

## 2. Capas

```
Controller → Service → Repository
```

- El controlador solo trata HTTP: valida, delega y convierte a DTO.
- El servicio trabaja con entidades y `Optional`; no conoce HTTP.
- La entidad nunca se devuelve al cliente.

## 3. Estilo Java

- `var` para variables locales.
- Inyección por constructor: `@RequiredArgsConstructor` y campos `private final`.
- Referencias a método cuando bastan: `.map(UserResponse::toResponse)`.
- `Optional` como valor de retorno, transformado con `map`.

## 4. DTOs

- Records anidados en `XxxDTOs`: `XxxRequest` y `XxxResponse`.
- Se importan por su tipo anidado (`import dev.marcos.userservice.user.UserDTOs.UserResponse;`) para no escribir el prefijo.
- Conversión con métodos estáticos: `XxxResponse.toResponse(entidad)` y `XxxRequest.toXxx(request)`.
- Validación con Bean Validation en el request (`@NotBlank`, `@Email`) y `@Valid` en el controlador.
- La identidad (`sub`, `username`, `email`) se toma del token, nunca del cuerpo: `UserRequest.toUser(request, jwt)`.
- La respuesta no expone datos sensibles como `password`.
- `@Builder` en records con muchos campos.
- Los eventos de Kafka, como records anidados en `EventDTOs` (ver `ingestion-service`).
- Reglas que cruzan varios campos con métodos `@AssertTrue` en el request (ver `SourceDTOs`).
- `@JsonInclude(NON_NULL)` cuando un campo solo va en algunas respuestas (contenido en el detalle, URL de subida al crear).
- Actualización parcial (`PATCH`) con un record propio, `XxxUpdateRequest`, y `toChanges(request)`: los campos `null` no cambian. En el servicio, un `setIfPresent(valor, entidad::setX)` por campo (ver `NotebookService`).

## 5. Entidades y persistencia

- Lombok: `@Builder`, `@Getter`, `@Setter`, `@AllArgsConstructor`, `@NoArgsConstructor`.
- Id `UUID` con `@GeneratedValue(strategy = GenerationType.UUID)`.
- Fechas `Instant` con `@CreationTimestamp` y `@UpdateTimestamp`.
- Nombre de tabla explícito y en plural: `@Table(name = "users")`.
- Repositorio que extiende `JpaRepository<Xxx, UUID>`.
- Colecciones simples (etiquetas) con `@ElementCollection(fetch = FetchType.EAGER)` y `@BatchSize`, para no hacer una consulta por fila al listar.
- Índice en la columna del propietario: `@Table(indexes = @Index(columnList = "owner_id"))`.

## 6. API REST

- Rutas versionadas y en plural: `/api/v1/users`.
- Los controladores devuelven `ResponseEntity`.
- Los errores se responden con `ProblemDetail` desde un `XxxControllerAdvice` que extiende `ResponseEntityExceptionHandler`.

| Operación | Ruta | Respuesta |
|---|---|---|
| Listar | `GET /api/v1/users` | 200, paginado |
| Obtener | `GET /api/v1/users/{id}` | 200 o 404 (`ResponseEntity.of`) |
| Obtener el propio | `GET /api/v1/users/me` | 200 o 404 |
| Crear | `POST /api/v1/users` | 201; 400 si no valida; 409 si ya existe |
| Reemplazar | `PUT /api/v1/users/{id}` | 200 o 404; 400 si no valida |
| Borrar | `DELETE /api/v1/users/{id}` | 204 siempre |
| Modificar en parte | `PATCH /api/v1/notebooks/{id}` | 200 o 404; 400 si no valida |

- Paginación: recibir `Pageable`, devolver `Page<XxxResponse>` usando `page.map(...)`.
- Orden por defecto con `@PageableDefault`. Ordenar por un campo inexistente (`PropertyReferenceException`) responde 400 desde el advice.
- JSON de página estable, en la clase `Application`:

```java
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
```

## 7. Configuración

- `application.yaml`.
- Datasource con variables de entorno y valores locales por defecto: `${DB_URL:...}`, `${DB_USERNAME:...}`, `${DB_PASSWORD:...}`. Los valores por defecto son solo para desarrollo.
- Una base de datos y un usuario por servicio (`user_db` / `user_service`).
- Actuator expone solo `health`. Si un servicio sin seguridad expone operaciones (`deadletters` en `ingestion-service`), actuator escucha en un puerto propio solo en `127.0.0.1`.
- Un worker sin API pública no lleva resource server.
- En local, `compose.yaml` levanta un único PostgreSQL; cada base se declara en `postgres/init.sql` con `REVOKE CONNECT ... FROM PUBLIC`.
- Los secretos que protegen datos guardados no tienen valor por defecto (`${SESSION_ENCRYPTION_KEY}`).
- Observabilidad con `spring-boot-starter-opentelemetry`: métricas y trazas por OTLP a `${OTLP_ENDPOINT:http://localhost:4318}` (contenedor `observability`), muestreo `${TRACING_SAMPLING:1.0}`; bajarlo fuera de local.

## 8. Seguridad

- Keycloak es el proveedor de identidad; ningún servicio guarda contraseñas ni emite tokens.
- Cada responsabilidad en su propio bean o clase de configuración (`SecurityConfig`, `AuthorizationConfig`, `EmailVerificationConfig`).

**Resource server** (`user-service`, `chat-service`, `notebook-service`, `source-service`):

- `oauth2ResourceServer().jwt()`, stateless y sin CSRF; solo `health` y `/error` son públicos.
- `issuer-uri` y `audiences` (el nombre del servicio) en `application.yaml`; el *audience mapper* en `keycloak/realm.json`.
- Roles del realm (`realm_access.roles`) convertidos a `ROLE_*`; los scopes llegan como `SCOPE_*`.
- La propiedad de un recurso se comprueba contra el claim `sub`: `@PreAuthorize("hasRole('admin') or @profileAccess.isOwner(#id, authentication.name)")`. Dar nombre explícito al componente (`@Component("profileAccess")`).
- Validaciones extra del token como beans `OAuth2TokenValidator<Jwt>` (`email_verified`).
- El 403 de `@PreAuthorize` se traduce a `ProblemDetail` en el advice.
- Recursos privados sin acceso de `admin`: filtrar por propietario en la consulta (`findByIdAndOwnerId`). Un recurso ajeno responde 404 (204 al borrar, sin borrarlo), para no revelar que existe.
- Scopes por método HTTP en `SecurityConfig`: `GET` exige `SCOPE_xxx:read` y el resto `SCOPE_xxx:write`.

**Gateway (BFF):**

- `oauth2Login`, `TokenRelay`, CSRF con `CsrfConfigurer::spa` y logout también en Keycloak.
- `/api/**` sin sesión responde 401 y no se guarda en la caché de peticiones. También responde 401, e invalida la sesión, cuando el token ya no se puede refrescar.
- Un servicio que no responde da 502 (`UnavailableServiceAdvice`), como entre servicios.
- El realm no rota los refresh tokens (`revokeRefreshToken: false`): las peticiones concurrentes refrescan a la vez.
- Sesión y tokens en Redis (`HttpSessionOAuth2AuthorizedClientRepository`), cifrados por un `RedisSerializer` propio.

## 9. Spring AI

Tomado de `chat-service` (Spring AI 2.1).

- El `ChatClient` se declara en `ChatConfig` y recibe `List<Advisor>`: para añadir un advisor basta con declararlo como bean.
- Memoria conversacional con la API Session: `SessionMemoryAdvisor` sobre JDBC (`spring-ai-starter-model-session-jdbc` y `spring-ai-session-advisor`). No usar `ChatMemory` ni `MessageChatMemoryAdvisor`, deprecados para eliminación.
- Limitar la ventana de historial: `.eventFilter(EventFilter.lastN(20))`.
- El id de sesión se pasa en cada petición e incluye al propietario (`sub + ":" + conversationId`):

```java
return chatClient.prompt()
        .advisors(advisor -> advisor.param(SessionMemoryAdvisor.SESSION_ID_CONTEXT_KEY, sessionId))
        .user(message)
        .call()
        .content();
```

- Las tablas de sesión las crea `spring.ai.session.repository.jdbc.initialize-schema: always`. Un servicio sin entidades propias no necesita JPA.
- URL y modelo con variables de entorno y valores locales por defecto: `${OLLAMA_BASE_URL:...}`, `${OLLAMA_CHAT_MODEL:...}`.
- Tiempos límite hacia el modelo (`spring.http.clients`) y sin reintentos (`spring.ai.retry.max-attempts: 0`; por defecto son 10 con esperas de minutos). Un fallo del modelo responde 502 desde el advice (`ChatControllerAdvice`).
- En los tests se simula el `ChatModel`; no se levanta Ollama. El test del servicio usa `DefaultSessionService` con `InMemorySessionRepository`, y el de integración usa `@MockitoBean ChatModel` con Postgres en Testcontainers.

## 10. Llamadas entre servicios

Tomado de `source-service` (`NotebookClient`).

- `RestClient` creado a partir del `RestClient.Builder` autoconfigurado (`spring-boot-starter-restclient`). No usar OpenFeign.
- URL del otro servicio con variable de entorno: `${NOTEBOOK_SERVICE_URL:...}`.
- Tiempos límite siempre: `spring.http.clients.connect-timeout` y `read-timeout`.
- Se reenvía el token del usuario (`jwt.getTokenValue()`); el servicio llamado aplica sus propias reglas de propiedad.
- Un 404 se traduce a `false` u `Optional` vacío. El resto de fallos (`RestClientException`) responde 502 desde el advice, sin detalles internos.

## 11. Almacenamiento de ficheros

Tomado de `source-service` (`SourceStorage`).

- MinIO a través del AWS SDK (`software.amazon.awssdk:s3`, versión con su `bom`). No usar `io.minio`.
- `S3Client` y `S3Presigner` con `endpointOverride`, región `us-east-1` y *path style* (ver `StorageConfig`).
- Los ficheros no pasan por la API: el cliente sube con una URL prefirmada `PUT` de 15 minutos.
- Se sube a `uploads/` y al confirmar se copia a la clave final, para que la URL aún válida no reemplace un fichero confirmado.
- Al confirmar se comprueba el tamaño de la copia; si no coincide, se borra y responde 409.
- Al borrar, primero los objetos y después la fila, para poder reintentar.
- La excepción del SDK (`SdkException`) se envuelve en `StorageException` (502 desde el advice).

### Eventos (outbox manual)

Tomado de `source-service`. Sin Spring Modulith.

- Quien guarda en base de datos y publica escribe el cambio y un `OutboxEvent` en la misma transacción (`SourceRegistrar`, `NotebookService.deleteNotebook`); `OutboxRelay` lo envía y lo borra.
- El consumidor es idempotente: cambia el estado con un único `update` condicionado al estado anterior.
- La clave del mensaje es el id del agregado. No se usan cabeceras CloudEvents (§9.5 del documento de arquitectura no se aplica): cuando un topic lleva varios tipos, el tipo va en el campo `type` del JSON.
- Los errores que un reintento no arregla lanzan una excepción propia no reintentable; el resto se reintenta con espera exponencial en topics de reintento (`@RetryableTopic`), nunca bloqueando la partición (ver `IngestionListener`).
- Lo que no se puede procesar va a `<topic>.dlt` sin modificar el mensaje.

### Descargar direcciones del usuario

Tomado de `ingestion-service` (`UrlFetcher`).

- Cliente HTTP con `InetAddressFilter.externalAddresses()` de Spring Boot: filtra al resolver, también en cada redirección.
- `User-Agent` propio: algunas webs (Wikipedia) responden 403 al de la librería HTTP.
- Sin proxy del sistema, redirecciones seguidas a mano con límite, tamaño y tiempo máximos.
- El código ajeno (JavaScript) corre en un contenedor aparte y el navegador no conecta solo: cada petición se descarga con el mismo cliente filtrado (`PageRenderer`).

## 12. Pruebas

| Fichero | Qué levanta | Qué simula | Qué cubre |
|---|---|---|---|
| `XxxServiceTest` | Nada de Spring (`MockitoExtension`) | Repositorio | Lógica del servicio |
| `XxxApiTest` | `@WebMvcTest(XxxController.class)` | Servicio (`@MockitoBean`) | Rutas, estados HTTP, validación, JSON |
| `XxxApiIntegrationTest` | `@SpringBootTest`, `@AutoConfigureMockMvc`, Testcontainers | Nada | Flujo CRUD principal contra Postgres |

- Un test de integración para el flujo principal; los casos de error van en los tests rápidos. El aislamiento entre usuarios que depende de una consulta se prueba también en el de integración.
- Postgres o Redis de test en `TestcontainersConfiguration` con `@ServiceConnection`. Requiere Docker.
- Contenedores sin `@ServiceConnection` (MinIO) como `GenericContainer` con un `DynamicPropertyRegistrar` (ver `StorageContainerConfiguration`).
- Otro microservicio es la excepción a «no simular nada» en el de integración: `@MockitoBean` del cliente. El cliente se prueba aparte con `MockRestServiceServer` (`NotebookClientTest`).
- En `XxxApiTest`: `@Import` de las clases de seguridad, `@MockitoBean JwtDecoder` y `JwtRequests`, que envía un token en cada petición. Otros roles con `.with(jwt().authorities(...))`. Si el servicio exige scopes, `JwtRequests` los incluye en el claim `scope`.
- En el gateway se simula `ClientRegistrationRepository`; no se levanta Keycloak.
- `TestXxxServiceApplication` arranca la aplicación en local con ese contenedor.
- No conservar el `contextLoads` generado si el test de integración ya levanta el contexto.
- Kafka de test como `KafkaContainer` con `@ServiceConnection`; los resultados se leen con un consumidor del `ConsumerFactory`.
- Un worker tiene `XxxIntegrationTest` (evento de entrada y de salida) en lugar de `XxxApiIntegrationTest`.

## 13. Formato

- Indentación de 4 espacios y llave de apertura en la misma línea.
- Imports sin comodines, salvo que el IDE indique otra cosa.
- Cadenas de llamadas y parámetros de records en varias líneas cuando mejora la lectura (para el interior de las funciones, ver «Cuerpo de las funciones»).
- Línea en blanco después de la llave de apertura de la clase.
- JSON en tests con text blocks (`"""`).
- Código y nombres en inglés.
- Sin comentarios en el código, salvo en casos muy puntuales: el código se explica con sus nombres.

### Cuerpo de las funciones

Tomado de `IngestionService`, `SourceRegistrar` y `DeadLetterReplay`.

- Una línea en blanco separa los bloques lógicos: preparación, comprobaciones, trabajo y resultado.
- Las variables iniciales van juntas, con una línea en blanco antes del `try` o del bucle que las usa.
- Línea en blanco antes y después de un `if` que corta el flujo (`return` o `throw`) en medio de la función. El `return` final puede ir pegado al último `if`.
- Un objeto que se construye en varias líneas (`var result = new DocumentParsed(`) va separado por una línea en blanco antes y después.
- Los pasos seguidos de una misma tarea van juntos, sin líneas en blanco entre ellos.
- Una llamada o una condición se deja en una sola línea aunque sea larga. Se parten las cadenas (`stream`, builders) y los constructores con muchos argumentos.
- Las funciones de dos o tres sentencias no necesitan líneas en blanco.

```java
public DocumentParsed ingest(SourceRegistered event) {
    var sourceId = event.sourceId();
    String hash = null;

    try {
        var file = storage.readSource(sourceId);
        hash = sha256(file);
        var done = journal.succeededJob(sourceId, hash);

        if (done.isPresent()) {
            return stored(event, done.get());
        }

        publisher.publishProgress(sourceId, new IngestionStarted(sourceId, event.notebookId(), IngestionJournal.PIPELINE_VERSION));
        progress(sourceId, IngestionStage.DOWNLOADED);
        var chunks = chunk(file);

        var result = new DocumentParsed(
                sourceId,
                event.notebookId(),
                ...
        )

        journal.succeeded(hash, result);
        return result;
    } catch (RuntimeException e) {
        journal.failed(sourceId, hash, e);
        throw e;
    }
}
```

```java
private List<Chunk> chunk(byte[] file) {
    List<Chunk> chunks;

    try {
        chunks = split(file);
    } catch (RuntimeException e) {
        throw new PermanentIngestionException("The PDF cannot be read", e);
    }

    if (chunks.isEmpty()) {
        throw new PermanentIngestionException("The file has no extractable text");
    }
    return chunks;
}
```

### Anotaciones de entidad

Las de Lombok y JPA se agrupan; las de campo van encima del campo.

```java
@Entity @Builder
@Getter @Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name="users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String username;

    @CreationTimestamp
    private Instant createdAt;
}
```

### Records

Un componente por línea, con las validaciones en la misma línea que el componente.

```java
public record ChatRequest(
        @NotNull UUID conversationId,
        @NotBlank String message
) {
```

### Builder

Una llamada por línea.

```java
return UserResponse.builder()
        .id(user.getId())
        .username(user.getUsername())
        .email(user.getEmail())
        .build();
```

### Controlador

Si la expresión es corta, va en una línea. Si es larga, se parte tras el paréntesis de apertura.

```java
@GetMapping("/{id}")
public ResponseEntity<UserResponse> getUser(@PathVariable UUID id) {
    return ResponseEntity.of(service.getUser(id).map(UserResponse::toResponse));
}

@PutMapping("/{id}")
public ResponseEntity<UserResponse> updateUser(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @RequestBody UserRequest request) {
    return ResponseEntity.of(
            service.updateUser(id, UserRequest.toUser(request, jwt)).map(UserResponse::toResponse)
    );
}
```

### Servicio

```java
public Optional<User> updateUser(UUID id, User changes) {
    return repository.findById(id).map(user -> {
        user.setUsername(changes.getUsername());
        user.setEmail(changes.getEmail());
        return repository.save(user);
    });
}
```

### Tests

- Nombre del método en camelCase que describe el comportamiento: `createsUser`, `rejectsInvalidUser`, `doesNotSaveWhenUpdatingMissingUser`.
- Imports estáticos para aserciones, Mockito y MockMvc.
- Bloques separados por una línea en blanco: preparar, ejecutar, comprobar.

```java
@Test
void getsUserById() {
    var user = new User();
    when(repository.findById(id)).thenReturn(Optional.of(user));

    assertSame(user, service.getUser(id).orElseThrow());
}
```

```java
mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"username":"","password":"x","email":"no-es-email"}
                        """))
        .andExpect(status().isBadRequest());
```

## 14. Pendiente en `user-service` (no copiar)

- No se controlan `username` ni `email` duplicados.
- `ddl-auto: update` es temporal: pasar a Flyway con `validate` antes de tener datos que conservar.

## 15. Pendiente en `chat-service` (no copiar)

- `initialize-schema: always` es temporal: pasar a migraciones antes de tener datos que conservar.

## 16. Pendiente en `notebook-service`

Funcionalidades (ver el documento de arquitectura, §3.2 y §7.7):

| Funcionalidad | Prioridad | Depende de |
|---|---|---|
| Notas en Markdown (F-NB-03) | Must | Nada; los enlaces a citas esperan a `knowledge-service` |
| Guardar una respuesta del chat como nota (F-NB-04) | Must | Notas y chat con citas |
| Filtrar el listado por etiqueta | Sin prioridad propia | Nada |
| Compartir con `OWNER`, `EDITOR` y `VIEWER` (F-NB-02) | Should | Nada |
| Archivado y papelera de 30 días (F-NB-05) | Should | La papelera; `NotebookDeleted` ya se publica |
| Plantillas de cuaderno (F-NB-06) | Could | Nada |
| Resto de eventos de dominio (solo existe `NotebookDeleted`) y endpoint interno de permisos | Sin prioridad propia | Servicios que los consuman |

Deuda técnica (no copiar):

- `ddl-auto: update` es temporal: pasar a Flyway con `validate` antes de tener datos que conservar.
- `DELETE` borra definitivamente hasta que exista la papelera.

## 17. Pendiente en `source-service`

- Solo tipos `FILE`, `TEXT` y `URL`; faltan YouTube, audio, vídeo e imagen.
- El relay del outbox solo admite una instancia: bloquear filas (`SKIP LOCKED`) antes de escalar.
- No se guarda el motivo de un `IngestionFailed` ni hay reintento de una fuente `FAILED`.
- Una fuente creada mientras se borra su cuaderno queda huérfana: falta un job de reconciliación.
- La URL prefirmada no restringe tamaño ni `Content-Type`; el tipo real lo comprueba `ingestion-service`, no la confirmación de la subida.
- No consume `IngestionStarted` ni `IngestionProgress`, así que no hay estado `EXTRACTING`; `READY` espera a `knowledge-service`.
- No publica `SourceReindexRequested` ni `SourceDeletionRequested`.
- No se puede pedir otra URL de subida cuando caduca.
- Una subida posterior al borrado deja un objeto huérfano: falta una regla de caducidad sobre `uploads/`.
- Sin deduplicación por `sha256`.
- `ddl-auto: update` es temporal: pasar a Flyway con `validate` antes de tener datos que conservar.

## 18. Pendiente en `ingestion-service`

Funcionalidades (ver el documento de arquitectura, §7.9):

| Funcionalidad | Fase | Depende de |
|---|---|---|
| Troceado por estructura (títulos y secciones), solape de 64 tokens y chunks padre-hijo | Siguiente; obliga a reindexar si se hace tarde | Nada |
| `sectionPath` en los metadatos de cada chunk | Siguiente | Troceado por estructura |
| Limpieza de guiones de fin de línea | MVP | Nada |
| Compresión `zstd` del JSONL | MVP | Nada |
| PPTX, XLSX y EPUB | MVP | `source-service` ya admite el fichero |
| OCR de imágenes y PDF escaneados | Posterior | Límite de concurrencia (`@ConcurrencyLimit`) |
| YouTube, audio y vídeo con transcripción | Posterior | Tipos nuevos en `source-service` |
| Consumir `SourceReindexRequested` | Posterior | Que `source-service` lo publique |

Sin comprobar:

- El flujo completo con `source-service` y `ingestion-service` arrancados contra `compose.yaml`, incluido el contenedor `browser` y webs públicas reales.

Deuda técnica (no copiar):

- El navegador solo hace peticiones `GET`: las webs que cargan su contenido con `POST` pueden quedar vacías.
- El contenedor `browser` no activa el sandbox de Chromium y conserva salida a la red: endurecerlo antes de un despliegue real.
- El consumidor supone que `leairning.source.events.v1` solo lleva `SourceRegistered`: filtrar por un campo `type` antes de añadir otro evento.
- `ddl-auto: update` es temporal: pasar a Flyway con `validate` antes de tener datos que conservar.
