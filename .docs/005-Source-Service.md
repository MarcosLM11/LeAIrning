# 005 · source-service y subida prefirmada a S3

Objetivo: un usuario registra un fichero en un cuaderno suyo, recibe una URL prefirmada, sube el fichero **directo al almacén S3** desde el navegador (el binario no pasa por la API) y confirma la subida.

Referencia: §7.8 del documento de arquitectura. Parte de la estructura básica de `source-service` ya creada.

Decisiones (versión simplificada):
- **Puerto `8083`** (doc §7.1) y base de datos `source_db` con usuario `source`.
- **Alcance mínimo:** fuentes de tipo fichero, estados `PENDING_UPLOAD` → `REGISTERED` y tres endpoints: registrar, confirmar subida y listar. Fuera: tipos de contenido permitidos, URL/YouTube/texto, `EXPIRED`, detalle por id, antivirus, `sha256`, magic bytes, `retry`, `DELETE`, Kafka.
- **Dueño del cuaderno:** el servicio llama a `GET /api/v1/notebooks/{id}` de `notebook-service` con el JWT del usuario; un 404 significa que no existe o no es suyo. La URL va por configuración (`leairning.notebook-url`), sin balanceador ni clase cliente.
- **SDK de AWS para S3** (`software.amazon.awssdk:s3`): vale para cualquier almacén compatible. `S3Client` interno (`http://s3:9000`) y `S3Presigner` **solo para firmar** con la URL pública (`http://localhost:9100`): la firma incluye el host y el navegador no resuelve `s3`.
- **Pocas piezas:** `Source` (con su enum de estado dentro), `SourceRepository`, `SourceService`, `SourceController`, `SourceDTOs`, `StorageService` y `StorageProperties`. Sin excepciones propias (`ResponseStatusException`) y sin records intermedios. El `RestClient` hacia `notebook-service` es un bean (`NotebookClientConfig`).
- **Mismo estilo que `notebook-service`:** `@RequiredArgsConstructor`, DTOs en un único `SourceDTOs.java`, capas controlador → servicio → repositorio.

Cada paso termina con una **Comprobación**. No pases al siguiente si falla.

---

## Paso 1 · Almacén S3 y `source_db`

**1.1** Almacén S3 en `compose.yaml`. Se usa **RustFS** (servidor compatible con S3): las imágenes de MinIO ya no se pueden descargar (`quay.io/minio/minio` responde 401 y `minio/minio` no existe en Docker Hub). El puerto `9000` ya lo usa `auth-server`, por eso se publica en `9100` (API) y `9101` (consola).

```yaml
  s3:
    image: rustfs/rustfs:latest
    environment:
      RUSTFS_ACCESS_KEY: leairning
      RUSTFS_SECRET_KEY: ${S3_SECRET_KEY:?Falta S3_SECRET_KEY en .env}
      # el navegador sube directo con la URL prefirmada desde el origen del gateway
      RUSTFS_CORS_ALLOWED_ORIGINS: http://localhost:8080
    ports: ["9100:9000", "9101:9001"]
    volumes:
      - s3data:/data
    healthcheck:
      test: ["CMD", "curl", "-fsS", "http://localhost:9000/health"]
      interval: 5s
      retries: 20
```

Y en `volumes:` al final del fichero:

```yaml
volumes:
  pgdata:
  s3data:
```

**1.2** `.env.example` (y tu `.env`):

```
POSTGRES_PASSWORD=auth
S3_SECRET_KEY=leairning-secret
```

**1.3** `docker/postgres/init-databases.sql`: añade el usuario y la base de datos.

```sql
CREATE ROLE notebook LOGIN PASSWORD 'notebook';
CREATE DATABASE notebook_db OWNER notebook;

CREATE ROLE source LOGIN PASSWORD 'source';
CREATE DATABASE source_db OWNER source;
```

> Contraseñas en claro, solo para desarrollo (igual que en 004).

**Comprobación**

El script de init solo corre con el volumen vacío; los datos actuales son de desarrollo:

```bash
docker compose down -v
docker compose up -d postgres s3
docker compose ps                                                        # healthy
docker compose exec postgres psql -U auth -d postgres -c '\l' | grep source_db
```

Consola del almacén en http://localhost:9101 (`leairning` / `leairning-secret`).

---

## Paso 2 · Módulo source-service

**2.1** `source-service/pom.xml`: añade el BOM de Spring Cloud y las dependencias (el módulo generado solo tiene el parent de Boot).

```xml
<properties>
    <java.version>27</java.version>
    <spring-cloud.version>2026.0.0</spring-cloud.version>
</properties>
```

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security-oauth2-resource-server</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-flyway</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-database-postgresql</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
<dependency>
    <groupId>software.amazon.awssdk</groupId>
    <artifactId>s3</artifactId>
</dependency>
```

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>${spring-cloud.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
        <dependency>
            <groupId>software.amazon.awssdk</groupId>
            <artifactId>bom</artifactId>
            <version>2.59.13</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

**2.2** Borra `source-service/src/test/java/dev/marcos/sourceservice/SourceServiceApplicationTests.java` (mismo motivo que en 004: necesita Postgres y rompería `mvn verify`).

**2.3** `source-service/src/main/resources/application.yaml`

```yaml
server:
  port: 8083

spring:
  application:
    name: source-service
  datasource:
    url: jdbc:postgresql://localhost:5432/source_db
    username: source
    password: source
  jpa:
    hibernate:
      ddl-auto: validate
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:9000
          jwk-set-uri: ${AUTH_INTERNAL_URL:http://localhost:9000}/oauth2/jwks

eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8761/eureka/}
  instance:
    prefer-ip-address: true

leairning:
  notebook-url: http://localhost:8082
  storage:
    # red interna: comprobar objetos y crear el bucket
    endpoint: http://localhost:9100
    # la ve el navegador: es el host que se firma en la URL prefirmada
    public-endpoint: http://localhost:9100
    access-key: leairning
    secret-key: leairning-secret
    bucket: leairning-sources
    max-size: 50MB
    url-ttl: 15m
```

**2.4** Migración.

`source-service/src/main/resources/db/migration/V1__create_sources.sql`

```sql
create table sources (
    id           uuid primary key,
    notebook_id  uuid          not null,
    owner_id     varchar(255)  not null,
    name         varchar(255)  not null,
    content_type varchar(100)  not null,
    size_bytes   bigint        not null,
    object_key   varchar(500)  not null,
    status       varchar(30)   not null,
    created_at   timestamptz   not null
);

create index sources_notebook_owner_idx on sources (notebook_id, owner_id);
```

**2.5** `Dockerfile` y `.dockerignore`: iguales que los del resto de módulos (ver 003), con `EXPOSE 8083`.

**Comprobación**

```bash
mvn -f source-service/pom.xml -q -B verify    # compila; los starters resuelven
```

---

## Paso 3 · Código

Todo en `source-service/src/main/java/dev/marcos/sourceservice/`. En total, siete clases más la configuración.

**3.1** `SourceServiceApplication.java`: activa el escaneo de `@ConfigurationProperties`.

```java
package dev.marcos.sourceservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SourceServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SourceServiceApplication.class, args);
    }

}
```

**3.2** `SecurityConfig.java` (igual que en `notebook-service`):

```java
package dev.marcos.sourceservice;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }

}
```

**3.3** En el paquete `source/`:

`StorageProperties.java`

```java
package dev.marcos.sourceservice.source;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import java.time.Duration;

@ConfigurationProperties("leairning.storage")
record StorageProperties(
        String endpoint,
        String publicEndpoint,
        String accessKey,
        String secretKey,
        String bucket,
        DataSize maxSize,
        Duration urlTtl
) {}
```

`NotebookClientConfig.java`: el `RestClient` hacia `notebook-service`, creado una sola vez.

```java
package dev.marcos.sourceservice.source;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class NotebookClientConfig {

    @Bean
    RestClient notebookClient(@Value("${leairning.notebook-url}") String notebookUrl) {
        return RestClient.builder().baseUrl(notebookUrl).build();
    }

}
```

`StorageService.java`: único sitio que habla con el almacén S3.

```java
package dev.marcos.sourceservice.source;

import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import java.net.URI;
import java.util.Optional;

@Service
class StorageService {

    private final S3Client client;
    private final S3Presigner presigner;
    private final StorageProperties props;

    StorageService(StorageProperties props) {
        this.props = props;
        var credentials = StaticCredentialsProvider.create(AwsBasicCredentials.create(props.accessKey(), props.secretKey()));
        var pathStyle = S3Configuration.builder().pathStyleAccessEnabled(true).build();

        this.client = S3Client.builder()
                .endpointOverride(URI.create(props.endpoint()))
                .region(Region.US_EAST_1)
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                .build();

        // Firmar es un cálculo local: el host público solo entra en la firma, no hay llamada de red.
        this.presigner = S3Presigner.builder()
                .endpointOverride(URI.create(props.publicEndpoint()))
                .region(Region.US_EAST_1)
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                .build();

        try {
            client.headBucket(r -> r.bucket(props.bucket()));
        } catch (NoSuchBucketException e) {
            client.createBucket(r -> r.bucket(props.bucket()));
        }
    }

    String presignUpload(String objectKey) {
        return presigner.presignPutObject(r -> r
                        .signatureDuration(props.urlTtl())
                        .putObjectRequest(p -> p.bucket(props.bucket()).key(objectKey)))
                .url()
                .toString();
    }

    Optional<Long> sizeOf(String objectKey) {
        try {
            return Optional.of(client.headObject(r -> r.bucket(props.bucket()).key(objectKey)).contentLength());
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        }
    }

}
```

`Status.java`

```java
package dev.marcos.sourceservice.source;

public enum Status {
    PENDING_UPLOAD,
    REGISTERED
}
```

`Source.java`: entidad y estado juntos.

```java
package dev.marcos.sourceservice.source;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sources")
@Getter
@NoArgsConstructor
@AllArgsConstructor
class Source {

    @Id
    private UUID id;

    @Column(name = "notebook_id", nullable = false)
    private UUID notebookId;

    @Column(name = "owner_id", nullable = false)
    private String ownerId;

    @Column(nullable = false)
    private String name;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "object_key", nullable = false)
    private String objectKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    void markRegistered(long actualSizeBytes) {
        this.sizeBytes = actualSizeBytes;
        this.status = Status.REGISTERED;
    }

}
```

`SourceRepository.java`

```java
package dev.marcos.sourceservice.source;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface SourceRepository extends JpaRepository<Source, UUID> {

    List<Source> findByNotebookIdAndOwnerIdOrderByCreatedAtDesc(UUID notebookId, String ownerId);
    Optional<Source> findByIdAndOwnerId(UUID id, String ownerId);

}
```

`SourceDTOs.java`: dos records. `uploadUrl` solo viene informado al registrar.

```java
package dev.marcos.sourceservice.source;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import java.time.Instant;
import java.util.UUID;

public final class SourceDTOs {

    private SourceDTOs() {
    }

    public record SourceRequest(
            @NotBlank @Size(max = 255) String name,
            @NotBlank @Size(max = 100) String contentType,
            @Positive long sizeBytes
    ) {}

    @Builder
    public record SourceResponse(
            UUID id,
            UUID notebookId,
            String name,
            String contentType,
            long sizeBytes,
            String status,
            Instant createdAt,
            String uploadUrl
    ) {

        static SourceResponse toResponse(Source s) {
            return toResponse(s, null);
        }

        static SourceResponse toResponse(Source s, String uploadUrl) {
            return SourceResponse.builder()
                    .id(s.getId())
                    .notebookId(s.getNotebookId())
                    .name(s.getName())
                    .contentType(s.getContentType())
                    .sizeBytes(s.getSizeBytes())
                    .status(s.getStatus().name())
                    .createdAt(s.getCreatedAt())
                    .uploadUrl(uploadUrl)
                    .build();
        }
    }
}
```

`SourceService.java`

```java
package dev.marcos.sourceservice.source;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static dev.marcos.sourceservice.source.Status.PENDING_UPLOAD;

@Service
@RequiredArgsConstructor
class SourceService {

    private final SourceRepository repository;
    private final StorageService storage;
    private final StorageProperties props;
    private final RestClient notebookClient;

    @Transactional
    Source register(Jwt jwt, UUID notebookId, String name, String contentType, long sizeBytes) {
        checkSize(sizeBytes);
        checkNotebook(jwt, notebookId);
        var id = UUID.randomUUID();
        var objectKey = "notebooks/%s/sources/%s".formatted(notebookId, id);
        return repository.save(
                new Source(id, notebookId, jwt.getSubject(), name, contentType, sizeBytes, objectKey, PENDING_UPLOAD, Instant.now())
        );
    }

    String uploadUrl(Source source) {
        return storage.presignUpload(source.getObjectKey());
    }

    @Transactional
    Source completeUpload(String ownerId, UUID id) {
        var source = repository.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Source not found"));
        long size = storage.sizeOf(source.getObjectKey()).orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Upload not found"));
        checkSize(size);
        source.markRegistered(size);
        return source;
    }

    @Transactional(readOnly = true)
    List<Source> findByNotebook(String ownerId, UUID notebookId) {
        return repository.findByNotebookIdAndOwnerIdOrderByCreatedAtDesc(notebookId, ownerId);
    }

    private void checkSize(long sizeBytes) {
        if (sizeBytes > props.maxSize().toBytes()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File too large");
        }
    }

    private void checkNotebook(Jwt jwt, UUID notebookId) {
        notebookClient.get()
                .uri("/api/v1/notebooks/{id}", notebookId)
                .headers(h -> h.setBearerAuth(jwt.getTokenValue()))
                .retrieve()
                .onStatus(status -> status.value() == 404, (_, _) -> {
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Notebook not found");
                })
                .toBodilessEntity();
    }

}
```

`SourceController.java`

```java
package dev.marcos.sourceservice.source;

import dev.marcos.sourceservice.source.SourceDTOs.SourceRequest;
import dev.marcos.sourceservice.source.SourceDTOs.SourceResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;
import static dev.marcos.sourceservice.source.SourceDTOs.SourceResponse.toResponse;

@RestController
@RequiredArgsConstructor
class SourceController {

    private final SourceService service;

    @PostMapping("/api/v1/notebooks/{notebookId}/sources")
    @ResponseStatus(HttpStatus.CREATED)
    SourceResponse register(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID notebookId,
            @Valid @RequestBody SourceRequest request
    ) {
        var source = service.register(jwt, notebookId, request.name(), request.contentType(), request.sizeBytes());
        return toResponse(source, service.uploadUrl(source));
    }

    @PostMapping("/api/v1/sources/{id}/upload-complete")
    SourceResponse uploadComplete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        var source = service.completeUpload(jwt.getSubject(), id);
        return toResponse(source);
    }

    @GetMapping("/api/v1/notebooks/{notebookId}/sources")
    List<SourceResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID notebookId) {
        return service.findByNotebook(jwt.getSubject(), notebookId).stream()
                .map(SourceResponse::toResponse)
                .toList();
    }

}
```

> `SourceResponse.toResponse` y `Source` son de paquete (no `public`).

**Comprobación** (Postgres, S3, auth-server, discovery-server y notebook-service en marcha)

```bash
docker compose up -d postgres s3 auth-server discovery-server notebook-service
mvn -f source-service/pom.xml spring-boot:run
curl -s -o /dev/null -w "%{http_code}\n" localhost:8083/api/v1/notebooks/00000000-0000-0000-0000-000000000000/sources   # 401
curl -s localhost:8083/actuator/health
```

En el log, Flyway aplica `V1`; en la consola del almacén existe el bucket `leairning-sources`; en Eureka aparece `SOURCE-SERVICE`.

---

## Paso 4 · Gateway

Las rutas de fuentes **deben ir antes** que la de cuadernos: `/api/v1/notebooks/*/sources` también encaja con `/api/v1/notebooks/**` y, si va después, el gateway lo enviaría a `notebook-service`.

`api-gateway/src/main/resources/application.yaml`

```yaml
spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            - id: source-service
              uri: lb://source-service
              predicates:
                - Path=/api/v1/notebooks/*/sources/**,/api/v1/sources/**
              filters:
                - TokenRelay=
            - id: notebook-service
              uri: lb://notebook-service
              predicates:
                - Path=/api/v1/notebooks/**
              filters:
                - TokenRelay=
```

---

## Paso 5 · Compose y CI

**5.1** `compose.yaml`: servicio `source-service`.

```yaml
  source-service:
    build: ./source-service
    restart: unless-stopped
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/source_db
      LEAIRNING_NOTEBOOK_URL: http://notebook-service:8082
      LEAIRNING_STORAGE_ENDPOINT: http://s3:9000
      LEAIRNING_STORAGE_SECRET_KEY: ${S3_SECRET_KEY:?Falta S3_SECRET_KEY en .env}
      EUREKA_URL: http://discovery-server:8761/eureka/
      AUTH_INTERNAL_URL: http://auth-server:9000
    depends_on:
      postgres: { condition: service_healthy }
      s3: { condition: service_healthy }
      discovery-server: { condition: service_healthy }
      auth-server: { condition: service_healthy }
      notebook-service: { condition: service_healthy }
    ports: ["8083:8083"]
    healthcheck:
      test: ["CMD", "curl", "-fsS", "http://localhost:8083/actuator/health"]
      interval: 5s
      retries: 20
```

> `leairning.storage.public-endpoint` no se redefine: sigue siendo `http://localhost:9100`, el host que ve el navegador.

En `api-gateway`, añade a su `depends_on`:

```yaml
      source-service: { condition: service_healthy }
```

**5.2** `.github/workflows/ci.yaml`: añade el módulo a la matriz.

```yaml
        module: [config-server, discovery-server, auth-server, api-gateway, notebook-service, source-service]
```

---

## Paso 6 · Prueba de extremo a extremo (navegador)

```bash
docker compose down -v
docker compose up --build -d
docker compose ps      # los 9 servicios healthy
```

1. Abre http://localhost:8080/api/v1/notebooks y entra con `dani/dani`.
2. En la consola del navegador, de esa pestaña:

```js
const xsrf = () => document.cookie.match(/XSRF-TOKEN=([^;]+)/)[1];
const api = (method, url, body) => fetch(url, {
  method,
  headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': xsrf() },
  body: body && JSON.stringify(body)
}).then(async r => ({ status: r.status, body: await r.json().catch(() => null) }));

// cuaderno
const nb = (await api('POST', '/api/v1/notebooks', { title: 'Con fuentes' })).body;

// registrar la fuente: devuelve la URL prefirmada
const file = new File(['hola mundo'], 'nota.txt', { type: 'text/plain' });
const reg = (await api('POST', `/api/v1/notebooks/${nb.id}/sources`,
  { name: file.name, contentType: file.type, sizeBytes: file.size })).body;
console.log(reg);                                  // 201 con uploadUrl a localhost:9100

// subida directa al almacén S3 (no pasa por el gateway)
const up = await fetch(reg.uploadUrl, { method: 'PUT', headers: { 'Content-Type': file.type }, body: file });
console.log(up.status);                            // 200

// confirmar
console.log(await api('POST', `/api/v1/sources/${reg.id}/upload-complete`));   // status REGISTERED
console.log(await api('GET', `/api/v1/notebooks/${nb.id}/sources`));           // 1 fuente
```

3. Casos de error (misma sesión):

```js
// sin subir el fichero → 409
const reg2 = (await api('POST', `/api/v1/notebooks/${nb.id}/sources`,
  { name: 'b.txt', contentType: 'text/plain', sizeBytes: 5 })).body;
console.log((await api('POST', `/api/v1/sources/${reg2.id}/upload-complete`)).status);   // 409

// demasiado grande → 400
console.log((await api('POST', `/api/v1/notebooks/${nb.id}/sources`,
  { name: 'c.pdf', contentType: 'application/pdf', sizeBytes: 999999999 })).status);     // 400
```

4. Ventana privada con `ana/ana`, con las mismas funciones `xsrf` y `api` definidas y el `id` del cuaderno de `dani`:

```js
console.log((await api('POST', `/api/v1/notebooks/<id-del-cuaderno-de-dani>/sources`,
  { name: 'x.txt', contentType: 'text/plain', sizeBytes: 5 })).status);   // 404
console.log((await api('POST', `/api/v1/sources/<id-de-la-fuente-de-dani>/upload-complete`)).status);   // 404
```

**Checklist**

- [ ] `docker compose ps`: 9 servicios `healthy`
- [ ] El `PUT` a la URL prefirmada devuelve 200 y el objeto aparece en la consola del almacén (`notebooks/<id>/sources/<id>`)
- [ ] `upload-complete` deja la fuente en `REGISTERED` con el tamaño real
- [ ] Sin subir el fichero: 409; demasiado grande: 400
- [ ] `ana` recibe 404 al registrar una fuente en el cuaderno de `dani` y al confirmar la subida de la suya
- [ ] La URL prefirmada caduca: con `url-ttl: 15m` no se prueba a mano; opcional bajar el valor a `10s` y comprobar que el `PUT` falla con 403
- [ ] Los datos persisten tras `docker compose down` y `up` (sin `-v`)

---

## Puntos a revisar (no verificados)

- **RustFS en lugar de MinIO:** es un proyecto más joven; conviene fijar un tag concreto de imagen en vez de `latest`. Cambiar de almacén solo afecta a la imagen y a la configuración.
- **Checksums en la URL prefirmada:** el `PUT` directo con la URL firmada por el SDK de AWS funciona con RustFS (probado); con otro almacén puede hacer falta pedir al SDK que solo calcule checksums cuando sean obligatorios.
- **CORS del almacén:** sin `RUSTFS_CORS_ALLOWED_ORIGINS` el preflight no devuelve `Access-Control-Allow-Origin`. Comprobado con `curl`, no desde un navegador real.
- **Firma sin red:** que `S3Presigner` con región fija no haga ninguna llamada al construir la URL.
- **Llamada directa a `notebook-service`** por `leairning.notebook-url` (`http://notebook-service:8082` en Compose): sin Eureka ni balanceo, con un `RestClient` definido como bean.
- **Reenvío del JWT del usuario:** que `notebook-service` acepte el mismo token (mismo emisor y `jwk-set-uri`), lo que debería ocurrir.
- **`@ConfigurationProperties` en `record` de paquete:** los `record` de paquete con `@ConfigurationPropertiesScan` requieren que el binding pueda instanciarlos (constructor del `record`).

## Pendiente para el siguiente documento

- Estados `EXPIRED` y `FAILED`, `GET /sources/{id}`, `DELETE` y `retry` de fuentes.
- Tipos de contenido permitidos y limpieza de objetos que superan el tamaño máximo.
- `client_credentials` cuando haya llamadas entre servicios sin usuario.
- Otros tipos de fuente (URL, YouTube, texto) y validación de tipo por magic bytes (Tika).
- `client_credentials` y endpoint interno de permisos cuando haya colaboradores.
- Eventos `SourceRegistered` en Kafka y `ingestion-service`.
- Usuarios en BD, secretos `{cipher}`, `leairning-starter-security` compartido y POM padre/BOM.
