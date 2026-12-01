# 002 · Login OIDC: auth-server + BFF en el gateway

Objetivo: abrir el navegador en el gateway, loguearse contra `auth-server` y que el gateway reenvíe el token a un endpoint protegido.

Requisito: la rama de `001-Infra` está fusionada en `main`. El gateway ya es WebFlux.

Orden de arranque: **Postgres/Redis (Docker) → auth-server → config-server → discovery-server → api-gateway**.
El gateway lee `issuer-uri` del auth-server al arrancar, así que el auth-server debe estar levantado antes.

Cada paso termina con una **Comprobación**. No pases al siguiente si falla.

Puertos: auth-server `9000` (doc de arquitectura §7.1; hoy está en 8083), gateway `8080`.

---

## Paso 1 · Postgres y Redis con Docker Compose

**1.1** Crea `compose.yaml` en la raíz del repo. Por ahora solo las dos dependencias de este documento.

```yaml
name: leairning

services:
  postgres:
    image: postgres:18-alpine
    environment:
      POSTGRES_DB: auth_db
      POSTGRES_USER: auth
      POSTGRES_PASSWORD: auth
    ports: ["5432:5432"]
    volumes:
      - pgdata:/var/lib/postgresql
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U auth -d auth_db"]
      interval: 5s
      retries: 10

  redis:
    image: redis:8
    ports: ["6379:6379"]
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 5s
      retries: 10

volumes:
  pgdata:
```

> Credenciales solo para desarrollo local. En el `compose.yaml` definitivo irán por variables de entorno.

**Comprobación**

```bash
docker compose up -d
docker compose ps        # postgres y redis en "healthy"
```

---

## Paso 2 · auth-server

**2.1** Puerto, base de datos, emisor, cliente `leairning-bff` y un usuario de prueba.

`auth-server/src/main/resources/application.yaml`

```yaml
server:
  port: 9000

spring:
  application:
    name: auth-server
  datasource:
    url: jdbc:postgresql://localhost:5432/auth_db
    username: auth
    password: auth
  jpa:
    hibernate:
      ddl-auto: none
  security:
    # Usuario de prueba (solo desarrollo). Los usuarios reales vendrán de la BD.
    user:
      name: dani
      password: "{noop}dani"
    oauth2:
      authorizationserver:
        issuer: http://localhost:9000
        client:
          leairning-bff:
            require-proof-key: true
            registration:
              client-id: leairning-bff
              client-secret: "{noop}dev-secret"
              client-authentication-methods:
                - client_secret_basic
              authorization-grant-types:
                - authorization_code
                - refresh_token
              redirect-uris:
                - http://localhost:8080/login/oauth2/code/leairning-bff
              scopes:
                - openid
                - profile
```

> `{noop}` indica contraseña en claro y solo vale para desarrollo. Antes de desplegar se sustituye por un hash y por variables de entorno.

> No añadimos Flyway todavía. Se añadirá con la primera tabla real (usuarios). Con `ddl-auto: none` el servicio solo necesita que Postgres responda.

**Comprobación**

```bash
mvn -f auth-server/pom.xml spring-boot:run
curl -s http://localhost:9000/.well-known/openid-configuration
```

Debe devolver JSON con `"issuer":"http://localhost:9000"` y los endpoints `authorization_endpoint`, `token_endpoint`, `jwks_uri` y `userinfo_endpoint`.

---

## Paso 3 · BFF en el gateway

**3.1** Dependencias en `api-gateway/pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security-oauth2-client</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-session-data-redis</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis-reactive</artifactId>
</dependency>
```

**3.2** Registro del cliente OAuth2 y ruta de prueba con `TokenRelay`.

`config-repo/api-gateway.yaml` (sustituye el contenido actual, mantiene el discovery locator):

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          leairning-bff:
            provider: leairning
            client-id: leairning-bff
            client-secret: dev-secret
            authorization-grant-type: authorization_code
            client-authentication-method: client_secret_basic
            redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"
            scope: openid,profile
        provider:
          leairning:
            issuer-uri: http://localhost:9000
  cloud:
    gateway:
      server:
        webflux:
          discovery:
            locator:
              enabled: true
              lower-case-service-id: true
          routes:
            # Ruta de prueba: reenvía el access token al /userinfo del auth-server.
            - id: userinfo-test
              uri: http://localhost:9000
              predicates:
                - Path=/userinfo
              filters:
                - TokenRelay=
```

> En el cliente el secreto va **sin** `{noop}`; el prefijo solo lo entiende el servidor.

> La ruta `userinfo-test` es temporal: sirve para probar `TokenRelay` mientras no hay servicios de negocio. Bórrala cuando exista el primero.

**3.3** Cadena de seguridad: todo requiere login salvo el health.

`api-gateway/src/main/java/dev/marcos/apigateway/SecurityConfig.java`

```java
package dev.marcos.apigateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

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
                .build();
    }

}
```

> CSRF queda activo (por defecto), que es lo correcto para un BFF con cookie de sesión.

> `/actuator/env` queda ahora protegido por el login. Sigue siendo solo para desarrollo.

**Comprobación**

Con el auth-server arrancado, reinicia el gateway y:

```bash
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/actuator/health   # 200
curl -s -o /dev/null -w "%{http_code} %{redirect_url}\n" http://localhost:8080/userinfo
# 302 http://localhost:8080/oauth2/authorization/leairning-bff
```

---

## Paso 4 · Prueba de extremo a extremo (navegador)

1. Abre http://localhost:8080/userinfo
2. Te redirige a `http://localhost:9000/login`. Entra con `dani` / `dani`.
3. Vuelves al gateway y ves un JSON con `"sub":"dani"`. Eso prueba que el gateway guardó el token en sesión (Redis) y lo reenvió al auth-server.
4. Comprueba que el navegador solo tiene la cookie de sesión del gateway, sin tokens:

```bash
docker compose exec redis redis-cli keys '*'     # claves spring:session:...
```

**Checklist final**

- [ ] `docker compose ps` con postgres y redis `healthy`
- [ ] `/.well-known/openid-configuration` responde con `issuer` `http://localhost:9000`
- [ ] `/userinfo` sin sesión redirige al login
- [ ] Tras el login, `/userinfo` devuelve `"sub":"dani"`
- [ ] Hay una clave `spring:session:*` en Redis

---

## Notas de la verificación

- Probado de extremo a extremo (login con `dani`, `{"sub":"dani"}`, sesión en Redis). Los tres starters de Boot 4 resuelven y compilan.
- Postgres 18 exige montar el volumen en `/var/lib/postgresql`, no en `/var/lib/postgresql/data`; si no, el contenedor termina con error.
- Probando con `curl`, el auth-server solo redirige a `/login` si la petición lleva `Accept: text/html`; sin esa cabecera responde `401`. Un navegador la envía siempre.

## Puntos a revisar

- - El `issuer` del auth-server debe coincidir exactamente con el `issuer-uri` del gateway (`http://localhost:9000`, sin barra final).
- Las dos aplicaciones comparten host `localhost` y por tanto cookies. Los nombres no chocan (`JSESSIONID` del auth-server y `SESSION` del gateway).

## Pendiente para el 003

- Dockerfiles / `build-image` y servicios Java dentro de `compose.yaml`, con perfiles `core` y `platform`.
- Flyway y tabla de usuarios reales con Argon2id en `auth-server`.
- POM padre / BOM y CI con smoke test.
