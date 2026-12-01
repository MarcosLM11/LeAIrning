# ADR-026: Dockerfile multietapa por servicio

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)

## Contexto
El documento decía Jib, sin Dockerfile (§17.3, §17.4). El código tiene un `Dockerfile` multietapa por módulo (`maven:3-eclipse-temurin-27`) que usan Compose y CI.

## Decisión
Un Dockerfile multietapa por servicio. La imagen multiarquitectura se construirá con `docker buildx` (#114).

## Alternativas descartadas
- Jib — nueva issue, toca CI y añade un plugin a seis POMs.

## Consecuencias
- §17.3 y §17.4 del documento.
- #114: `docker buildx` en lugar de Jib.
