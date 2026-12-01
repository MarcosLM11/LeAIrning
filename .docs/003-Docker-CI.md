# 003 · Docker Compose completo y CI

Objetivo: `docker compose up --build` levanta toda la infraestructura (Postgres, Redis, config-server, discovery-server, auth-server, api-gateway) y el login funciona en el navegador. Además, un workflow de GitHub Actions compila los cuatro módulos en cada PR.

Decisiones:
- **Sin perfiles:** ni de Compose ni de Spring `compose`. Las diferencias entre IDE y Docker se resuelven con **variables de entorno** que tienen como valor por defecto `localhost`. La única excepción es `native` en `config-server`, que Spring Cloud Config exige para leer de `config-repo/`.
- **Un `Dockerfile` por microservicio**, dentro de su carpeta, sin POM padre (los módulos son independientes).
- **Sin Flyway ni usuarios reales todavía:** `dani/dani` se mantiene hasta implementar el registro de usuarios.
- **CI:** solo `mvn verify`. Los módulos aún no tienen tests, así que de momento comprueba que compilan.

Cada paso termina con una **Comprobación**. No pases al siguiente si falla.

---

## Paso 1 · Un Dockerfile por microservicio

El contexto de build es la carpeta del módulo, así que el Dockerfile no necesita saber el nombre del módulo.

**1.1** `config-server/Dockerfile`:

```dockerfile
FROM maven:3-eclipse-temurin-27 AS build
WORKDIR /src
COPY pom.xml .
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -q -B package -DskipTests

FROM eclipse-temurin:27-jre
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && useradd --system --uid 1001 leairning
WORKDIR /app
COPY --from=build /src/target/*.jar app.jar
USER leairning
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
```

> `target/*.jar` coincide con un único fichero: el jar ejecutable. El `.jar.original` de Spring Boot no encaja con el patrón.

**1.2** Copia el mismo fichero en los otros tres módulos y cambia solo `EXPOSE`:

| Módulo | `EXPOSE` |
|---|---|
| `config-server` | `8081` |
| `discovery-server` | `8082` |
| `auth-server` | `9000` |
| `api-gateway` | `8080` |

**1.3** `.dockerignore` en cada módulo (`config-server/.dockerignore`, etc.):

```
target
```

**Comprobación**

```bash
docker build -t leairning/config-server config-server
docker run --rm --entrypoint id leairning/config-server -u    # 1001
```

---

## Paso 2 · URLs configurables por variable de entorno

Dentro de la red de Compose los servicios se llaman por nombre (`config-server`, `discovery-server`, `auth-server`), no por `localhost`. Cada URL que cambia se escribe como `${VARIABLE:valor-local}` en el YAML del servicio que la usa. Sin variable (IDE) vale `localhost`; en Compose se define la variable.

> Estas URLs van en el YAML **local** del gateway, no en `config-repo/`: el config-server resuelve los `${...}` en el servidor y no con las variables del cliente.

**2.1** Gateway: Eureka, endpoints OAuth2 y ruta de prueba. Se elimina `issuer-uri` y se declaran los endpoints a mano, para separar lo que abre el navegador (`localhost`) de lo que llama el contenedor del gateway (`auth-server`). Con `issuer-uri` haría *discovery* contra una URL que en el contenedor no existe. Efecto secundario bueno: el gateway deja de necesitar el auth-server levantado al arrancar.

`api-gateway/src/main/resources/application.yaml`

```yaml
server:
  port: 8080

spring:
  application:
    name: api-gateway
  config:
    import: "optional:configserver:${CONFIG_URL:http://localhost:8081}"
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
            # la abre el navegador: siempre localhost
            authorization-uri: http://localhost:9000/oauth2/authorize
            # las llama el gateway: auth-server dentro de Compose
            token-uri: ${AUTH_INTERNAL_URL:http://localhost:9000}/oauth2/token
            jwk-set-uri: ${AUTH_INTERNAL_URL:http://localhost:9000}/oauth2/jwks
            user-info-uri: ${AUTH_INTERNAL_URL:http://localhost:9000}/userinfo
            user-name-attribute: sub
  cloud:
    gateway:
      server:
        webflux:
          routes:
            # Ruta de prueba: reenvía el access token al /userinfo del auth-server.
            - id: userinfo-test
              uri: ${AUTH_INTERNAL_URL:http://localhost:9000}
              predicates:
                - Path=/userinfo
              filters:
                - TokenRelay=

eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8082/eureka/}
  instance:
    prefer-ip-address: true

management:
  endpoints:
    web:
      exposure:
        include: health,env
```

> `issuer` del auth-server sigue siendo `http://localhost:9000`: es el valor que lleva el token y lo que ve el navegador.

**2.2** Deja en `config-repo` solo lo que no depende del entorno.

`config-repo/application.yaml`

```yaml
leairning:
  env: local
```

`config-repo/api-gateway.yaml`

```yaml
spring:
  cloud:
    gateway:
      server:
        webflux:
          discovery:
            locator:
              enabled: true
              lower-case-service-id: true
```

**Comprobación** (fuera de Docker, como en el 002)

```bash
docker compose up -d postgres redis
# arranca auth-server, config-server, discovery-server y api-gateway como en 002
```

El login con `dani` / `dani` sigue funcionando y `/userinfo` devuelve `{"sub":"dani"}`. `API-GATEWAY` sigue apareciendo `UP` en Eureka.

---

## Paso 3 · compose.yaml completo

**3.1** `.env.example` (se copia a `.env`, que está en el `.gitignore`):

```
POSTGRES_PASSWORD=auth
```

**3.2** `compose.yaml`:

```yaml
name: leairning

services:
  postgres:
    image: postgres:18-alpine
    environment:
      POSTGRES_DB: auth_db
      POSTGRES_USER: auth
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:?Falta POSTGRES_PASSWORD en .env}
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

  config-server:
    build: ./config-server
    restart: unless-stopped
    environment:
      SPRING_CLOUD_CONFIG_SERVER_NATIVE_SEARCH_LOCATIONS: file:/config-repo
    volumes:
      - ./config-repo:/config-repo:ro
    ports: ["8081:8081"]
    healthcheck:
      test: ["CMD", "curl", "-fsS", "http://localhost:8081/actuator/health"]
      interval: 5s
      retries: 20

  discovery-server:
    build: ./discovery-server
    restart: unless-stopped
    ports: ["8082:8082"]
    healthcheck:
      test: ["CMD", "curl", "-fsS", "http://localhost:8082/actuator/health"]
      interval: 5s
      retries: 20

  auth-server:
    build: ./auth-server
    restart: unless-stopped
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/auth_db
      SPRING_DATASOURCE_PASSWORD: ${POSTGRES_PASSWORD:?Falta POSTGRES_PASSWORD en .env}
    depends_on:
      postgres: { condition: service_healthy }
    ports: ["9000:9000"]
    healthcheck:
      test: ["CMD", "curl", "-fsS", "http://localhost:9000/.well-known/openid-configuration"]
      interval: 5s
      retries: 20

  api-gateway:
    build: ./api-gateway
    restart: unless-stopped
    environment:
      CONFIG_URL: http://config-server:8081
      SPRING_DATA_REDIS_HOST: redis
      EUREKA_URL: http://discovery-server:8082/eureka/
      AUTH_INTERNAL_URL: http://auth-server:9000
    depends_on:
      redis: { condition: service_healthy }
      config-server: { condition: service_healthy }
      discovery-server: { condition: service_healthy }
      auth-server: { condition: service_healthy }
    ports: ["8080:8080"]
    healthcheck:
      test: ["CMD", "curl", "-fsS", "http://localhost:8080/actuator/health"]
      interval: 5s
      retries: 20

volumes:
  pgdata:
```

> `SPRING_DATASOURCE_PASSWORD` pisa el `password: auth` del YAML solo dentro de Compose. Ejecutando desde el IDE, sigue valiendo `auth`.

> `${POSTGRES_PASSWORD:?...}` hace que Compose falle con un mensaje claro si falta `.env`.

> El secreto del cliente (`dev-secret`) y el usuario `dani` siguen en el YAML. Es la deuda de seguridad pendiente: se resolverá con secretos cifrados (`{cipher}`) en config-server y con usuarios reales.

**Comprobación**

```bash
cp .env.example .env
docker compose up --build -d
docker compose ps            # todos en "healthy"
```

Si algún servicio queda `unhealthy`:

```bash
docker compose logs <servicio> | tail -50
```

---

## Paso 4 · Prueba en el navegador

Con ningún servicio Java corriendo fuera de Docker (los puertos 8080-8082 y 9000 deben estar libres):

1. Abre http://localhost:8080/userinfo
2. Te redirige a `http://localhost:9000/login`. Entra con `dani` / `dani`.
3. Vuelves al gateway y ves `{"sub":"dani"}`.
4. Eureka muestra `API-GATEWAY` en `UP`: http://localhost:8082
5. Las claves de sesión están en Redis:

```bash
docker compose exec redis redis-cli keys '*'
```

**Checklist**

- [ ] `docker compose ps`: los 6 servicios `healthy`
- [ ] Login en el navegador devuelve `{"sub":"dani"}`
- [ ] `API-GATEWAY` en `UP` en Eureka, con IP en vez de nombre de host
- [ ] `docker compose down && docker compose up -d` conserva la base de datos (volumen `pgdata`)

---

## Paso 5 · CI con GitHub Actions

**5.1** `.github/workflows/ci.yaml`:

```yaml
name: CI

on:
  pull_request:
  push:
    branches: [main]

jobs:
  verify:
    runs-on: ubuntu-latest
    strategy:
      fail-fast: false
      matrix:
        module: [config-server, discovery-server, auth-server, api-gateway]
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v7
        with:
          distribution: liberica
          java-version: "27"
          cache: maven
      - run: mvn -B -f ${{ matrix.module }}/pom.xml verify
```

> Sin tests, `verify` solo compila y empaqueta cada módulo. Cuando aparezcan los primeros tests, se ejecutan aquí sin cambiar nada.

> Liberica es la distribución con la que se ha desarrollado el proyecto. Si `setup-java` no encuentra JDK 27, es lo primero que hay que revisar.

**Comprobación**

Al abrir la PR, aparecen cuatro jobs `verify (<módulo>)` en verde.

---

## Puntos a revisar (no verificados)

- Que el gateway funcione con endpoints explícitos en lugar de `issuer-uri`, y que el ID token valide sin comprobar el emisor.
- Que `prefer-ip-address` baste para que Eureka registre una dirección alcanzable dentro de la red de Compose.
- Que `CONFIG_URL` y las demás variables de entorno pisen los valores del YAML local.
- Versiones de las acciones (`checkout@v4`, `setup-java@v4`) y disponibilidad de JDK 27 en `liberica` de `setup-java`.

## Pendiente para el siguiente documento

- Flyway y usuarios reales en `auth-server` (con el registro de usuarios).
- Secretos cifrados con `{cipher}` en config-server.
- POM padre / BOM.
