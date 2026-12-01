# ADR-021: Módulos Maven independientes, sin POM padre ni BOM general

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)

## Contexto
El documento describía un POM padre, `leairning-bom`, librerías `libs/starter-*` y módulos en `services/` (§7.2, §18). El código tiene seis módulos Maven independientes en la raíz, sin POM padre ni BOM propio, y `SecurityConfig` repetido en cada resource server.

## Decisión
Módulos Maven independientes, **sin POM padre ni BOM general**. Cada módulo declara sus versiones e importa los BOM oficiales que necesita (Spring Cloud y, cuando llegue, Spring AI). El starter de seguridad compartido también se descarta: `SecurityConfig` se repite en cada resource server.

## Alternativas descartadas
- POM padre + `leairning-bom` y `leairning-starter-security` — #26, cerrada como «not planned».
- Solo un BOM, sin POM padre — el usuario prefiere no tener BOM general.

## Consecuencias
- §7.2 y §18 del documento.
- Coste aceptado: cada módulo repite `spring-cloud.version` y, más adelante, `spring-ai.version`.
- #26 se cierra como «not planned»; #37, #38 y #114 no usan BOM propio.
