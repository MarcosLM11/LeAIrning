# ADR-027: Actuator en el mismo puerto HTTP

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)

## Contexto
El documento ponía Actuator en un puerto de gestión `+1000` (p. ej. 9081). El código expone Actuator en el mismo puerto HTTP y los healthchecks de Compose usan `:<puerto>/actuator/health`.

## Decisión
Actuator en el mismo puerto HTTP de cada servicio, con la exposición de endpoints reducida al mínimo.

## Alternativas descartadas
- Puerto de gestión `+1000` — una pieza más, y choca con puertos reales (8082 + 1000 = 9082, junto a 9000 y 9100).

## Consecuencias
- §7.1 del documento.
