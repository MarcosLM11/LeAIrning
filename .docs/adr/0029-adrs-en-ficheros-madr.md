# ADR-029: ADRs en ficheros MADR dentro de .docs/adr/

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)

## Contexto
§15.1 y §15.4 situaban la documentación en `docs/` y los ADRs en `docs/adr/NNNN-titulo.md`. Toda la documentación vive en `.docs/` (`AGENTS.md`) y los ADRs solo existían como índice en §19.

## Decisión
La documentación vive en `.docs/`. Desde ADR-017, cada ADR es un fichero MADR en `.docs/adr/NNNN-titulo.md`, indexado en §19.1. Las ADR 001 a 016 se quedan en §19. El sitio `docs/` de §15.4 queda como objetivo futuro.

## Alternativas descartadas
- ADRs solo como entradas de §19 — mezcla decisiones y documento de referencia.
- Mover toda la documentación a `docs/` como decía §15 — contradice `AGENTS.md`.

## Consecuencias
- §15.1, §18 y §19.1 del documento; `AGENTS.md` enlaza `.docs/adr/`.
