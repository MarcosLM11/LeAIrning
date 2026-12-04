# Java best practices

Prácticas, estilo y formato tomados de `user-service`, `chat-service`, `notebook-service` y `api-gateway`, como referencia para futuros microservicios.

Plataforma: Java 27, Spring Boot 4.2, Maven. Cada microservicio es un proyecto Maven independiente.

## 1. Estructura y nombres

- Paquete raíz `dev.marcos.<servicio>` (`dev.marcos.userservice`), plano, salvo la seguridad cuando son varias clases: subpaquete `security`, como en `user-service`.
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
- Se importan por su tipo anidado (`import dev.marcos.userservice.UserDTOs.UserResponse;`) para no escribir el prefijo.
- Conversión con métodos estáticos: `XxxResponse.toResponse(entidad)` y `XxxRequest.toXxx(request)`.
- Validación con Bean Validation en el request (`@NotBlank`, `@Email`) y `@Valid` en el controlador.
- La identidad (`sub`, `username`, `email`) se toma del token, nunca del cuerpo: `UserRequest.toUser(request, jwt)`.
- La respuesta no expone datos sensibles como `password`.
- `@Builder` en records con muchos campos.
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
- Actuator expone solo `health`.
- En local, `compose.yaml` levanta un único PostgreSQL; cada base se declara en `postgres/init.sql` con `REVOKE CONNECT ... FROM PUBLIC`.
- Los secretos que protegen datos guardados no tienen valor por defecto (`${SESSION_ENCRYPTION_KEY}`).

## 8. Seguridad

- Keycloak es el proveedor de identidad; ningún servicio guarda contraseñas ni emite tokens.
- Cada responsabilidad en su propio bean o clase de configuración (`SecurityConfig`, `AuthorizationConfig`, `EmailVerificationConfig`).

**Resource server** (`user-service`, `chat-service`, `notebook-service`):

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
- `/api/**` sin sesión responde 401 y no se guarda en la caché de peticiones.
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
- En los tests se simula el `ChatModel`; no se levanta Ollama. El test del servicio usa `DefaultSessionService` con `InMemorySessionRepository`, y el de integración usa `@MockitoBean ChatModel` con Postgres en Testcontainers.

## 10. Pruebas

| Fichero | Qué levanta | Qué simula | Qué cubre |
|---|---|---|---|
| `XxxServiceTest` | Nada de Spring (`MockitoExtension`) | Repositorio | Lógica del servicio |
| `XxxApiTest` | `@WebMvcTest(XxxController.class)` | Servicio (`@MockitoBean`) | Rutas, estados HTTP, validación, JSON |
| `XxxApiIntegrationTest` | `@SpringBootTest`, `@AutoConfigureMockMvc`, Testcontainers | Nada | Flujo CRUD principal contra Postgres |

- Un test de integración para el flujo principal; los casos de error van en los tests rápidos. El aislamiento entre usuarios que depende de una consulta se prueba también en el de integración.
- Postgres o Redis de test en `TestcontainersConfiguration` con `@ServiceConnection`. Requiere Docker.
- En `XxxApiTest`: `@Import` de las clases de seguridad, `@MockitoBean JwtDecoder` y `JwtRequests`, que envía un token en cada petición. Otros roles con `.with(jwt().authorities(...))`. Si el servicio exige scopes, `JwtRequests` los incluye en el claim `scope`.
- En el gateway se simula `ClientRegistrationRepository`; no se levanta Keycloak.
- `TestXxxServiceApplication` arranca la aplicación en local con ese contenedor.
- No conservar el `contextLoads` generado si el test de integración ya levanta el contexto.

## 11. Formato

- Indentación de 4 espacios y llave de apertura en la misma línea.
- Imports sin comodines, salvo que el IDE indique otra cosa.
- Cadenas de llamadas y parámetros de records en varias líneas cuando mejora la lectura.
- Línea en blanco después de la llave de apertura de la clase.
- JSON en tests con text blocks (`"""`).
- Código y nombres en inglés.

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

## 12. Pendiente en `user-service` (no copiar)

- No se controlan `username` ni `email` duplicados.
- `ddl-auto: update` es temporal: pasar a Flyway con `validate` antes de tener datos que conservar.

## 13. Pendiente en `chat-service` (no copiar)

- `message` no tiene límite de tamaño.
- Los errores del modelo llegan al cliente como un 500 genérico.
- `initialize-schema: always` es temporal: pasar a migraciones antes de tener datos que conservar.

## 14. Pendiente en `notebook-service`

Funcionalidades (ver el documento de arquitectura, §3.2 y §7.7):

| Funcionalidad | Prioridad | Depende de |
|---|---|---|
| Notas en Markdown (F-NB-03) | Must | Nada; los enlaces a citas esperan a `knowledge-service` |
| Guardar una respuesta del chat como nota (F-NB-04) | Must | Notas y chat con citas |
| Filtrar el listado por etiqueta | Sin prioridad propia | Nada |
| Compartir con `OWNER`, `EDITOR` y `VIEWER` (F-NB-02) | Should | Nada |
| Archivado y papelera de 30 días (F-NB-05) | Should | La saga de borrado espera a Kafka |
| Plantillas de cuaderno (F-NB-06) | Could | Nada |
| Eventos de dominio y endpoint interno de permisos | Sin prioridad propia | Kafka y servicios que los consuman |

Deuda técnica (no copiar):

- `ddl-auto: update` es temporal: pasar a Flyway con `validate` antes de tener datos que conservar.
- `DELETE` borra definitivamente hasta que exista la papelera.
