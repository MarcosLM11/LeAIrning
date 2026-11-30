# 001 · Infraestructura inicial

Objetivo: `config-server`, `discovery-server` y `api-gateway` arrancan, se registran entre sí y el gateway enruta por Eureka.

Orden de arranque siempre: **config-server → discovery-server → api-gateway**.

Cada paso termina con una **Comprobación**. No pases al siguiente si falla.

Estado de partida: los cuatro módulos son esqueletos Spring Boot 4.2.0 / Spring Cloud 2026.0.0 / Java 27, con solo `spring.application.name`.

---

## Paso 1 · config-server

**1.1** Anota la clase main.

`config-server/src/main/java/dev/marcos/configserver/ConfigServerApplication.java`

```java
package dev.marcos.configserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

@SpringBootApplication
@EnableConfigServer
public class ConfigServerApplication {

    static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }

}
```

**1.2** Configura puerto y backend `native` (carpeta local; el backend Git llegará más adelante).

`config-server/src/main/resources/application.yaml`

```yaml
server:
  port: 8081

spring:
  application:
    name: config-server
  
  cloud:
    config:
      server:
        native:
          search-locations: file:./config-repo
```

**1.3** Crea la carpeta de configuración centralizada en la raíz del repo, con un fichero de prueba.

`config-repo/application.yaml` (valores comunes a todos los servicios)

```yaml
leairning:
  env: local
```

> `search-locations: file:./config-repo` es relativo al directorio desde el que lanzas el proceso. Ejecuta el config-server **desde la raíz del repo**, o cambia la ruta por una absoluta.

**Comprobación**

```bash
mvn -f config-server/pom.xml spring-boot:run   # desde la raíz del repo
curl http://localhost:8081/application/default
```

Debe devolver JSON con `propertySources` que incluye `leairning.env: local`.

---

## Paso 2 · discovery-server

**2.1** Anota la clase main.

`discovery-server/src/main/java/dev/marcos/discoveryserver/DiscoveryServerApplication.java`

```java
package dev.marcos.discoveryserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class DiscoveryServerApplication {

    static void main(String[] args) {
        SpringApplication.run(DiscoveryServerApplication.class, args);
    }

}
```

**2.2** Configuración. Eureka en modo standalone no debe registrarse en sí mismo.

`discovery-server/src/main/resources/application.yaml`

```yaml
server:
  port: 8082

spring:
  application:
    name: discovery-server

eureka:
  client:
    register-with-eureka: false
    fetch-registry: false
```

**Comprobación**

```bash
mvn -f discovery-server/pom.xml spring-boot:run
```

Abre http://localhost:8082: se ve el panel de Eureka sin instancias.

---

## Paso 3 · api-gateway pasa a WebFlux

El doc de arquitectura (§7.3) pide la variante WebFlux por las conexiones SSE. El módulo usa ahora la variante MVC.

**3.1** En `api-gateway/pom.xml` cambia el artefacto:

```xml
<!-- antes -->
<artifactId>spring-cloud-starter-gateway-server-webmvc</artifactId>

<!-- después -->
<artifactId>spring-cloud-starter-gateway-server-webflux</artifactId>
```

> Si el POM tiene también un `*-test` del starter webmvc, cámbialo por el equivalente webflux o elimínalo.

**3.2** Puerto y nombre (ya existen, déjalo así):

`api-gateway/src/main/resources/application.yaml`

```yaml
server:
  port: 8080

spring:
  application:
    name: api-gateway
```

**Comprobación**

```bash
mvn -f api-gateway/pom.xml spring-boot:run
```

Arranca en el puerto 8080 con Netty (el log dice `Netty started on port 8080`). Los warnings de Eureka/Config todavía no existen porque no hay cliente.

---

## Paso 4 · Los servicios leen su configuración del config-server

Repite en `api-gateway` (y luego en `auth-server` y los demás servicios).

**4.1** Añade el starter al `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-config</artifactId>
</dependency>
```

**4.2** Importa la configuración remota como **opcional**. Así el servicio arranca igual sin config-server, que es lo que exige el perfil `core` (doc §17.1).

`api-gateway/src/main/resources/application.yaml`

```yaml
spring:
  application:
    name: api-gateway
  
  config:
    import: "optional:configserver:http://localhost:8081"
```

**4.3** Para ver que funciona, añade un endpoint temporal de prueba o activa el log. Lo más simple: arranca con `--debug` o comprueba el actuator.

Añade al `application.yaml` del gateway:

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,env
```

**Comprobación** (config-server arrancado)

```bash
curl -s http://localhost:8080/actuator/env | grep -o '"leairning.env"[^}]*'
```

Debe aparecer `"leairning.env"` con valor `local`. Si apagas el config-server y reinicias el gateway, tiene que arrancar igualmente.

> El `env` del actuator expone configuración. Es válido solo en desarrollo; quítalo antes de cualquier despliegue.

---

## Paso 5 · api-gateway se registra en Eureka

**5.1** Añade el cliente Eureka al `pom.xml` del gateway:

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
```

**5.2** Configura el cliente. Mueve esta parte a `config-repo/application.yaml` para que sea común a todos los servicios:

`config-repo/application.yaml`

```yaml
leairning:
  env: local

eureka:
  client:
    service-url:
      defaultZone: http://localhost:8082/eureka/
```

**Comprobación** (config-server y discovery-server arrancados)

Arranca el gateway y abre http://localhost:8082: aparece `API-GATEWAY` con estado `UP`.

---

## Paso 6 · El gateway enruta por nombre de servicio

Aún no hay otros servicios, así que lo probamos con el propio `discovery-server` registrado como cliente falso. Más simple: añade solo la configuración y la probaremos cuando exista el primer servicio de negocio.

**6.1** Activa el *discovery locator* en `config-repo/api-gateway.yaml`:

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

Con esto, una petición a `http://localhost:8080/<nombre-servicio>/**` se reenvía a `lb://<NOMBRE-SERVICIO>` y el prefijo se elimina.

> El prefijo `spring.cloud.gateway.server.webflux` es el actual. El antiguo `spring.cloud.gateway.*` está deprecado desde la 4.3.0.

> El locator es cómodo para empezar. Para las rutas definitivas (`/api/v1/...`) definiremos rutas explícitas más adelante.

**Comprobación**

Reinicia el gateway. En el log aparece que las rutas se cargan. Se confirma de verdad en el paso siguiente.

---

## Paso 7 · Arranque conjunto y prueba de extremo a extremo

**7.1** Arranca en este orden, cada uno en su terminal, desde la raíz del repo:

```bash
mvn -f config-server/pom.xml    spring-boot:run
mvn -f discovery-server/pom.xml spring-boot:run
mvn -f api-gateway/pom.xml      spring-boot:run
```

**7.2** Checklist final:

- [ ] http://localhost:8081/application/default devuelve `leairning.env: local`
- [ ] http://localhost:8082 muestra `API-GATEWAY` en `UP`
- [ ] http://localhost:8080/actuator/health devuelve `{"status":"UP"}`
- [ ] El gateway arranca también con el config-server apagado

---

## Pendiente para el siguiente documento (002)

- `auth-server`: datasource Postgres, Flyway, cliente `leairning-bff`.
- Redis + Spring Session + `oauth2Login` en el gateway (BFF).
- `compose.yaml` con perfiles `core` y `platform`, healthchecks y Dockerfiles.
- POM padre / BOM y CI.
