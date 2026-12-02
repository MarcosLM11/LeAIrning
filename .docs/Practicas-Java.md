# Prácticas de Java del proyecto

Resumen de las convenciones que se siguen hoy en `notebook-service` y `source-service` (los dos servicios de negocio ya implementados). Si el código y este documento difieren, manda el código: se actualiza el documento.

Plataforma: Java 27, Spring Boot 4.2, Spring Cloud 2026.0. Cada microservicio es un proyecto Maven independiente.

---

## 1. Estructura

- **Paquete raíz** `dev.marcos.<servicio>` con la clase `Application`, la configuración transversal (`SecurityConfig`) y **un subpaquete por concepto de negocio** (`notebook/`, `source/`).
- **Dentro del subpaquete**, todo junto y plano: entidad, repositorio, servicio, controlador, DTOs y excepciones. Sin subcarpetas `controller/`, `service/`, `repository/`.
- **Nombres:** `Xxx` (entidad), `XxxRepository`, `XxxService`, `XxxController`, `XxxDTOs`, `XxxProperties`, `XxxNotFoundException`.
- Un tipo público por fichero, salvo el contenedor de DTOs (ver §4). Los enums que usa la entidad van en su propio fichero (`Status.java`).

## 2. Visibilidad mínima

Todo es de **paquete** (sin `public`) salvo lo que otro paquete necesita:

```java
@Entity
class Notebook { ... }

@Service
class NotebookService { ... }

@RestController
class NotebookController { ... }

interface NotebookRepository extends JpaRepository<Notebook, UUID> { ... }
```

Excepciones: la clase `Application`, y el contenedor de DTOs y sus records (`public`, porque Spring/Jackson los instancian y el controlador los expone).

## 3. Capas

```
Controlador  →  Servicio  →  Repositorio
```

- El **controlador** solo hace HTTP: lee el usuario del token, valida la entrada con `@Valid`, delega en el servicio y convierte el resultado en DTO. Nunca usa el repositorio.
- El **servicio** contiene la lógica y las transacciones, y es el único que usa el repositorio y los clientes de otros sistemas (`StorageService`, `RestClient`).
- Las **entidades no salen del servicio hacia el cliente**: el controlador las convierte en DTO.

## 4. DTOs

- **Records**, agrupados en un único `XxxDTOs.java` como clase `final` con constructor privado:

```java
public final class SourceDTOs {

    private SourceDTOs() {
    }

    public record SourceRequest(
            @NotBlank @Size(max = 255) String name,
            @NotBlank @Size(max = 100) String contentType,
            @Positive long sizeBytes
    ) {}

    @Builder
    public record SourceResponse(UUID id, ..., String uploadUrl) {
        static SourceResponse toResponse(Source s) { ... }
    }
}
```

- La **validación** va en el `Request` con Bean Validation (`@NotBlank`, `@Size`, `@Positive`) y se activa con `@Valid` en el controlador.
- La **conversión entidad → respuesta** es un método estático `toResponse` dentro del `Response`; el controlador lo importa de forma estática.
- Los records con muchos campos usan `@Builder` de Lombok.

## 5. Lombok

| Dónde | Anotaciones |
|---|---|
| Servicio, controlador | `@RequiredArgsConstructor` con campos `private final`: inyección por constructor, nunca `@Autowired` en campos |
| Entidad | `@Getter`, `@NoArgsConstructor`, `@AllArgsConstructor` |
| Record con muchos campos | `@Builder` |

- **Sin `@Data` ni `@Setter`** en entidades. Los cambios de estado pasan por métodos con nombre de negocio (`source.markRegistered(size)`).
- Con `@AllArgsConstructor` en una entidad con `@GeneratedValue`, el id se pasa como `null` al crear: `new Notebook(null, ownerId, title, Instant.now())`.
- Un constructor manual solo cuando hay que construir objetos en él (`StorageService`).

## 6. Persistencia

- **Spring Data JPA** con **Flyway** para el esquema: `src/main/resources/db/migration/V1__descripcion.sql`, y `spring.jpa.hibernate.ddl-auto: validate`.
- **Una base de datos y un usuario por servicio** (`notebook_db`/`notebook`, `source_db`/`source`).
- **Ids `UUID`.** Con `@GeneratedValue(strategy = GenerationType.UUID)` cuando el id no importa fuera; asignado en el servicio (`UUID.randomUUID()`) cuando forma parte de otra cosa, como la clave del objeto en S3.
- **Fechas `Instant`** (columna `timestamptz`).
- **Enums** con `@Enumerated(EnumType.STRING)`.
- **Columnas** en `snake_case` con `@Column(name = "owner_id", nullable = false)`; la entidad en `camelCase`.
- **Consultas** con métodos derivados del repositorio (`findByIdAndOwnerId`, `findByNotebookIdAndOwnerIdOrderByCreatedAtDesc`). Sin SQL a mano mientras no haga falta.

## 7. Transacciones

En el servicio, no en el controlador:

- `@Transactional(readOnly = true)` en las lecturas.
- `@Transactional` en las escrituras. Las entidades gestionadas se modifican y se guardan al hacer commit (`completeUpload` no llama a `save`).

## 8. Seguridad y propiedad de los datos

- Cada servicio es un **resource server JWT**. `SecurityConfig` solo deja público `/actuator/health/**`.
- **El propietario siempre sale del token** (`jwt.getSubject()`), nunca del cuerpo de la petición.
- **Todas las consultas filtran por `ownerId`.**
- Si un recurso existe pero es de otro usuario, se responde **404**, igual que si no existiera, para no revelar su existencia.
- Las llamadas entre servicios en nombre del usuario **reenvían su JWT** (`h.setBearerAuth(jwt.getTokenValue())`).
- Las rutas `/internal/**` no se enrutan en el gateway.

## 9. Errores

- Un error de negocio con estado HTTP se lanza como `ResponseStatusException(HttpStatus.XXX, "mensaje")`.
- Si se repite en varios sitios (404 de cuaderno), una excepción propia con `@ResponseStatus(HttpStatus.NOT_FOUND)`.
- Códigos usados: `400` entrada no válida o demasiado grande, `404` no existe o no es del usuario, `409` estado incompatible (subida no encontrada).
- Validar en la frontera (tamaño, formato) y tratar `Optional` con `orElseThrow`.

## 10. Java moderno

- **`var`** para variables locales cuando el tipo es evidente.
- **Records** para DTOs y propiedades de configuración.
- **Parámetros de lambda sin usar como `_`**: `(_, _) -> { ... }`.
- **`"...".formatted(...)`** para construir cadenas (`"notebooks/%s/sources/%s".formatted(...)`).
- **`Optional`** solo como valor de retorno (`Optional<Long> sizeOf(...)`), no como campo ni parámetro.
- **Imports estáticos** para constantes de enum y métodos de conversión (`import static ...Status.PENDING_UPLOAD;`).
- **`static void main`** (sin `public`) en la clase `Application`.

## 11. Configuración

- **Sin perfiles de Spring** (la única excepción es `native` en `config-server`). Las diferencias entre IDE y Docker se resuelven con variables de entorno con `localhost` por defecto: `${EUREKA_URL:http://localhost:8761/eureka/}`.
- **Propiedades propias:** un `record` con `@ConfigurationProperties("leairning.xxx")` y `@ConfigurationPropertiesScan` en la clase `Application`.
- **Clientes de otros servicios:** un `@Bean` en una clase `@Configuration` dedicada (`NotebookClientConfig`) que crea el `RestClient` una sola vez con `RestClient.builder()`. No se inyecta `RestClient.Builder`: con `spring-boot-starter-webmvc` en Boot 4 no hay ese bean.
- **Puertos** los del documento de arquitectura (§7.1).

## 12. API

- Rutas **versionadas** `/api/v1/...`, en plural y con recursos anidados cuando hay pertenencia: `/api/v1/notebooks/{notebookId}/sources`.
- `POST` que crea → `@ResponseStatus(HttpStatus.CREATED)`.
- Acciones que no son CRUD como subrecurso verbo: `POST /api/v1/sources/{id}/upload-complete`.
- Las URLs prefirmadas se calculan en el servicio y los binarios no pasan por la API.

## 13. Comentarios y atajos

- Comentarios solo cuando explican **por qué**, nunca qué.
- Un atajo con límite conocido se marca con `shortcut:` y qué hacer para superarlo (por ejemplo, el tamaño del objeto solo se comprueba al confirmar la subida).
- Las contraseñas en claro de desarrollo (`dani/dani`, `dev-secret`) se marcan como tales y nunca se usan fuera de desarrollo.

## 14. Formato

- Indentación de 4 espacios y llave de apertura en la misma línea.
- Línea en blanco después de la llave de apertura de la clase y antes de la de cierre.
- Imports sin comodines (`*`) y sin imports sin usar. Después de refactorizar a mano en el IDE, esa versión es la que manda.
- Los parámetros de un método se parten en varias líneas cuando no caben en una.

## 15. Pruebas

- Se borra el `contextLoads` que genera el inicializador: arranca el contexto completo y, sin Postgres, rompe `mvn verify` en el CI.
- Cuando haya lógica que probar, se escriben pruebas con Testcontainers para la base de datos.
- Por ahora la verificación es manual de extremo a extremo con Docker Compose (login con `dani` y `ana`, casos de error y aislamiento entre usuarios).
