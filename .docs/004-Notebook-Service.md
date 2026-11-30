# 004 · notebook-service como resource server

Objetivo: primer servicio de negocio detrás del gateway. El navegador hace login, el gateway reenvía el token (`TokenRelay`) a `notebook-service` y este solo devuelve los cuadernos del usuario autenticado.

Decisiones:
- **Puertos del documento de arquitectura (§7.1):** `config-server` 8888, `discovery-server` 8761, `notebook-service` 8082. Los dos primeros vuelven a sus puertos originales (en 001 pusimos 8081/8082).
- **Enrutado por Eureka:** el gateway usa `lb://notebook-service`.
- **Una base de datos por servicio:** `notebook_db` con su propio usuario `notebook`.
- **Flyway** para el esquema de `notebook-service` (tabla propia del dominio).
- **Dos usuarios de prueba en memoria** (`dani` y `ana`) para probar el aislamiento entre usuarios. Los usuarios en base de datos llegan con el registro de usuarios.
- **Alcance mínimo:** crear y listar cuadernos y leer uno por id, con capas controlador → servicio → repositorio. Colaboradores, notas y papelera quedan fuera.

Cada paso termina con una **Comprobación**. No pases al siguiente si falla.

---

## Paso 1 · Puertos del documento de arquitectura

**1.1** `config-server`: puerto `8888`.

`config-server/src/main/resources/application.yaml`

```yaml
server:
  port: 8888
```

(el resto no cambia) y `EXPOSE 8888` en `config-server/Dockerfile`.

**1.2** `discovery-server`: puerto `8761`.

`discovery-server/src/main/resources/application.yaml`

```yaml
server:
  port: 8761
```

(el resto no cambia) y `EXPOSE 8761` en `discovery-server/Dockerfile`.

**1.3** `api-gateway/src/main/resources/application.yaml`: valores por defecto.

```yaml
spring:
  config:
    import: "optional:configserver:${CONFIG_URL:http://localhost:8888}"

eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8761/eureka/}
```

**1.4** `compose.yaml`: en `config-server` cambia `ports`, el healthcheck y el valor de `CONFIG_URL` del gateway; en `discovery-server` igual:

```yaml
  config-server:
    ports: ["8888:8888"]
    healthcheck:
      test: ["CMD", "curl", "-fsS", "http://localhost:8888/actuator/health"]

  discovery-server:
    ports: ["8761:8761"]
    healthcheck:
      test: ["CMD", "curl", "-fsS", "http://localhost:8761/actuator/health"]

  api-gateway:
    environment:
      CONFIG_URL: http://config-server:8888
      EUREKA_URL: http://discovery-server:8761/eureka/
```

> Los documentos 001-003 siguen nombrando 8081/8082 porque describen lo que se hizo entonces.

**Comprobación**

```bash
docker compose up --build -d
docker compose ps       # los 6 servicios healthy
```

---

## Paso 2 · Dos usuarios de prueba en auth-server

`spring.security.user` solo admite un usuario. Se sustituye por un `UserDetailsService` en memoria con dos.

**2.1** Quita este bloque de `auth-server/src/main/resources/application.yaml`:

```yaml
    # Usuario de prueba (solo desarrollo). Los usuarios reales vendrán de la BD.
    user:
      name: dani
      password: "{noop}dani"
```

**2.2** `auth-server/src/main/java/dev/marcos/authserver/UsersConfig.java`

```java
package dev.marcos.authserver;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
class UsersConfig {

    // Solo desarrollo: usuarios reales en BD cuando exista el registro.
    @Bean
    UserDetailsService users() {
        return new InMemoryUserDetailsManager(
                User.withUsername("dani").password("{noop}dani").roles("USER").build(),
                User.withUsername("ana").password("{noop}ana").roles("USER").build());
    }

}
```

**Comprobación**

```bash
docker compose up --build -d auth-server
```

Login en http://localhost:8080/userinfo con `dani/dani` y con `ana/ana` (en una ventana privada). Debe devolver `{"sub":"dani"}` y `{"sub":"ana"}`. La ruta `/userinfo` desaparece en el paso 5.

---

## Paso 3 · Base de datos `notebook_db`

**3.1** `docker/postgres/init-databases.sql`: crea el usuario y la base de datos del servicio. Postgres ejecuta los scripts de `/docker-entrypoint-initdb.d` solo cuando el volumen está vacío.

```sql
CREATE ROLE notebook LOGIN PASSWORD 'notebook';
CREATE DATABASE notebook_db OWNER notebook;
```

> Un script `.sql` no puede leer variables de entorno, así que la contraseña va en claro. Es solo para desarrollo, igual que `dev-secret` y `dani/dani`; se resolverá junto con los demás secretos.

**3.2** En `compose.yaml`, servicio `postgres`, monta el script:

```yaml
  postgres:
    volumes:
      - pgdata:/var/lib/postgresql
      - ./docker/postgres/init-databases.sql:/docker-entrypoint-initdb.d/init-databases.sql:ro
```

**Comprobación**

El volumen existente ya está inicializado, así que hay que recrearlo (solo contiene datos de desarrollo):

```bash
docker compose down -v
docker compose up -d postgres
docker compose exec postgres psql -U auth -d postgres -c '\l' | grep notebook_db
```

---

## Paso 4 · notebook-service

**4.1** `notebook-service/pom.xml`: añade el BOM de Spring Cloud y estas dependencias (el módulo generado solo tiene el parent de Boot).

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
    </dependencies>
</dependencyManagement>
```

**4.2** Borra `notebook-service/src/test/java/dev/marcos/notebookservice/NotebookServiceApplicationTests.java`. Es el test generado por el inicializador: arranca el contexto completo y, sin Postgres, falla. Con el CI ejecutando `mvn verify` rompería el build. Cuando haya tests reales se añadirán con Testcontainers.

**4.3** `notebook-service/src/main/resources/application.yaml`

```yaml
server:
  port: 8082

spring:
  application:
    name: notebook-service
  
  datasource:
    url: jdbc:postgresql://localhost:5432/notebook_db
    username: notebook
    password: notebook
  
  jpa:
    hibernate:
      ddl-auto: validate
  
  security:
    oauth2:
      resourceserver:
        jwt:
          # emisor que lleva el token (lo ve el navegador)
          issuer-uri: http://localhost:9000
          # claves: se piden por la red interna, sin discovery
          jwk-set-uri: ${AUTH_INTERNAL_URL:http://localhost:9000}/oauth2/jwks

eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8761/eureka/}
  instance:
    prefer-ip-address: true
```

> Con `issuer-uri` y `jwk-set-uri` a la vez, Spring Boot valida que el claim `iss` coincida con `issuer-uri` pero descarga las claves de `jwk-set-uri`, sin hacer discovery.

**4.4** Migración de Flyway.

`notebook-service/src/main/resources/db/migration/V1__create_notebooks.sql`

```sql
create table notebooks (
    id         uuid primary key,
    owner_id   varchar(255)  not null,
    title      varchar(200)  not null,
    created_at timestamptz   not null
);

create index notebooks_owner_idx on notebooks (owner_id);
```

**4.5** Dominio y API en `notebook-service/src/main/java/dev/marcos/notebookservice/notebook/`:

`Notebook.java`

```java
package dev.marcos.notebookservice.notebook;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notebooks")
@Getter
@NoArgsConstructor
@AllArgsConstructor
class Notebook {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private String ownerId;

    @Column(nullable = false)
    private String title;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

}
```

`NotebookRepository.java`

```java
package dev.marcos.notebookservice.notebook;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface NotebookRepository extends JpaRepository<Notebook, UUID> {

    List<Notebook> findByOwnerIdOrderByCreatedAtDesc(String ownerId);

    Optional<Notebook> findByIdAndOwnerId(UUID id, String ownerId);

}
```

`NotebookNotFoundException.java`

```java
package dev.marcos.notebookservice.notebook;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.UUID;

// 404 también si existe pero es de otro usuario: no se revela su existencia
@ResponseStatus(HttpStatus.NOT_FOUND)
class NotebookNotFoundException extends RuntimeException {

    NotebookNotFoundException(UUID id) {
        super("Notebook " + id + " not found");
    }

}
```

`NotebookService.java`: la lógica y el acceso al repositorio viven aquí. El controlador no conoce el repositorio.

```java
package dev.marcos.notebookservice.notebook;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
class NotebookService {

    private final NotebookRepository repository;

    NotebookService(NotebookRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    List<Notebook> findAll(String ownerId) {
        return repository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
    }

    @Transactional(readOnly = true)
    Notebook get(String ownerId, UUID id) {
        return repository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new NotebookNotFoundException(id));
    }

    @Transactional
    Notebook create(String ownerId, String title) {
        return repository.save(new Notebook(null, ownerId, title, Instant.now()));
    }

}
```

`dto/NotebookDTOs.java` (un solo fichero con los dos records anidados; Java exige que la clase pública coincida con el nombre del fichero):

```java
package dev.marcos.notebookservice.notebook.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class NotebookDTOs {

    private NotebookDTOs() {
    }

    public record NotebookRequest(@NotBlank @Size(max = 200) String title) {
    }

    public record NotebookResponse(UUID id, String title, Instant createdAt) {
    }

}
```

`NotebookController.java`: solo HTTP: extrae el usuario del token, delega en el servicio y convierte la entidad en DTO. La conversión vive aquí porque la entidad es de paquete y los DTO están fuera.

```java
package dev.marcos.notebookservice.notebook;

import dev.marcos.notebookservice.notebook.dto.NotebookDTOs.NotebookRequest;
import dev.marcos.notebookservice.notebook.dto.NotebookDTOs.NotebookResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notebooks")
class NotebookController {

    private final NotebookService service;

    NotebookController(NotebookService service) {
        this.service = service;
    }

    @GetMapping
    List<NotebookResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.findAll(jwt.getSubject()).stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    NotebookResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return toResponse(service.get(jwt.getSubject(), id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    NotebookResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NotebookRequest request) {
        return toResponse(service.create(jwt.getSubject(), request.title()));
    }

    private NotebookResponse toResponse(Notebook n) {
        return new NotebookResponse(n.getId(), n.getTitle(), n.getCreatedAt());
    }

}
```

`notebook-service/src/main/java/dev/marcos/notebookservice/SecurityConfig.java`

```java
package dev.marcos.notebookservice;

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

> `/actuator/health` queda público porque lo usa el healthcheck de Compose. El resto exige un JWT válido.

**4.6** `notebook-service/Dockerfile` y `notebook-service/.dockerignore`: iguales que los de los otros módulos (ver 003), con `EXPOSE 8082`.

**Comprobación** (Postgres del paso 3 y auth-server en marcha)

```bash
docker compose up -d postgres redis auth-server discovery-server
mvn -f notebook-service/pom.xml spring-boot:run
curl -s -o /dev/null -w "%{http_code}\n" localhost:8082/api/v1/notebooks   # 401
curl -s localhost:8082/actuator/health                                     # {"status":"UP"...}
```

En el log aparece que Flyway aplica `V1`, y en http://localhost:8761 aparece `NOTEBOOK-SERVICE`.

---

## Paso 5 · Gateway: ruta y CSRF para el SPA

**5.1** En `api-gateway/src/main/resources/application.yaml`, sustituye la ruta de prueba `userinfo-test` por la del servicio:

```yaml
spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            - id: notebook-service
              uri: lb://notebook-service
              predicates:
                - Path=/api/v1/notebooks/**
              filters:
                - TokenRelay=
```

> `AUTH_INTERNAL_URL` se sigue usando en `token-uri`, `jwk-set-uri` y `user-info-uri`.

**5.2** El navegador necesita leer el token CSRF para hacer `POST`. Con el repositorio por defecto el token vive solo en la sesión y no llega al cliente. Se guarda en una cookie `XSRF-TOKEN` legible por JavaScript (patrón habitual de un SPA con BFF), y un `WebFilter` fuerza que se genere en cada petición.

`api-gateway/src/main/java/dev/marcos/apigateway/SecurityConfig.java`

```java
package dev.marcos.apigateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.csrf.CookieServerCsrfTokenRepository;
import org.springframework.security.web.server.csrf.CsrfToken;
import org.springframework.security.web.server.csrf.ServerCsrfTokenRequestAttributeHandler;
import org.springframework.web.server.WebFilter;
import reactor.core.publisher.Mono;

@Configuration
@EnableWebFluxSecurity
class SecurityConfig {

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .authorizeExchange(auth -> auth
                        .pathMatchers("/actuator/health/**").permitAll()
                        .anyExchange().authenticated())
                .oauth2Login(Customizer.withDefaults())
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieServerCsrfTokenRepository.withHttpOnlyFalse())
                        // el SPA envía el valor de la cookie tal cual, sin el enmascarado BREACH
                        .csrfTokenRequestHandler(new ServerCsrfTokenRequestAttributeHandler()))
                .build();
    }

    // El token CSRF es un Mono perezoso: sin suscribirse, la cookie no se escribe.
    @Bean
    WebFilter csrfCookieWebFilter() {
        return (exchange, chain) -> {
            Mono<CsrfToken> token = exchange.getAttributeOrDefault(CsrfToken.class.getName(), Mono.empty());
            return token.then(chain.filter(exchange));
        };
    }

}
```

---

## Paso 6 · Compose y CI

**6.1** `compose.yaml`: nuevo servicio `notebook-service`.

```yaml
  notebook-service:
    build: ./notebook-service
    restart: unless-stopped
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/notebook_db
      EUREKA_URL: http://discovery-server:8761/eureka/
      AUTH_INTERNAL_URL: http://auth-server:9000
    depends_on:
      postgres: { condition: service_healthy }
      discovery-server: { condition: service_healthy }
      auth-server: { condition: service_healthy }
    ports: ["8082:8082"]
    healthcheck:
      test: ["CMD", "curl", "-fsS", "http://localhost:8082/actuator/health"]
      interval: 5s
      retries: 20
```

Y en `api-gateway`, añade `notebook-service` a su `depends_on`:

```yaml
      notebook-service: { condition: service_healthy }
```

**6.2** `.github/workflows/ci.yaml`: añade el módulo a la matriz.

```yaml
        module: [config-server, discovery-server, auth-server, api-gateway, notebook-service]
```

---

## Paso 7 · Prueba de extremo a extremo (navegador)

```bash
docker compose down -v
docker compose up --build -d
docker compose ps      # los 7 servicios healthy
```

1. Ventana normal: abre http://localhost:8080/api/v1/notebooks, entra con `dani/dani`. Resultado: `[]`.
2. En la consola del navegador (en esa misma pestaña), crea un cuaderno:

```js
fetch('/api/v1/notebooks', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'X-XSRF-TOKEN': document.cookie.match(/XSRF-TOKEN=([^;]+)/)[1]
  },
  body: JSON.stringify({ title: 'Mi primer cuaderno' })
}).then(r => r.json()).then(console.log)
```

3. Recarga http://localhost:8080/api/v1/notebooks: aparece el cuaderno de `dani`.
4. Ventana privada: abre la misma URL y entra con `ana/ana`. Resultado: `[]`.
5. En la ventana de `ana`, abre `/api/v1/notebooks/<id-del-cuaderno-de-dani>`: **404**.
6. Sin sesión (`curl -i localhost:8080/api/v1/notebooks`): redirige al login. Directo al servicio (`curl -i localhost:8082/api/v1/notebooks`): **401**.

**Checklist**

- [ ] `docker compose ps`: 7 servicios `healthy`
- [ ] `dani` crea un cuaderno y lo ve
- [ ] `ana` no ve el cuaderno de `dani` en el listado y recibe 404 al pedirlo por id
- [ ] `localhost:8082` sin token devuelve 401
- [ ] `NOTEBOOK-SERVICE` en `UP` en Eureka (http://localhost:8761)
- [ ] Los cuadernos persisten tras `docker compose down && docker compose up -d` (sin `-v`)

---

## Puntos a revisar (no verificados)

- El nombre del starter `spring-boot-starter-security-oauth2-resource-server` está deducido del patrón de los otros starters de Boot 4 (`...-oauth2-client`, `...-oauth2-authorization-server`).
- Que `CookieServerCsrfTokenRepository.withHttpOnlyFalse()` con el `WebFilter` escriba la cookie `XSRF-TOKEN` en WebFlux, y que el `POST` con `X-XSRF-TOKEN` sea aceptado.
- Que `lb://notebook-service` resuelva con el nombre registrado en Eureka en mayúsculas (`NOTEBOOK-SERVICE`).
- Que `TokenRelay` reenvíe un access token JWT válido para el resource server (el emisor por defecto del auth-server emite JWT).
- Que Flyway con `spring-boot-starter-flyway` y `flyway-database-postgresql` funcione con Postgres 18.

## Pendiente para el siguiente documento

- Usuarios en base de datos y registro (F-ACC-01), con Flyway en `auth-server`.
- Secretos cifrados con `{cipher}` en config-server.
- `leairning-starter-security` compartido cuando haya un segundo resource server.
- POM padre / BOM.
- Colaboradores, notas y papelera en `notebook-service`.
