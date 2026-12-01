# ADR-018: Nombre del gateway: api-gateway

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)

## Contexto
El documento llamaba al gateway `gateway-service` (§6.3, §7.1, §7.3, §18). El módulo, el servicio de Compose y `config-repo/api-gateway.yaml` se llaman `api-gateway`.

## Decisión
El gateway se llama `api-gateway` en el documento y en el código.

## Alternativas descartadas
- Renombrar el módulo, Compose, config-repo y CI a `gateway-service` — toca infra y CI y no aporta nada.

## Consecuencias
- §6.3, §7.1, §7.3 y §18 del documento.
