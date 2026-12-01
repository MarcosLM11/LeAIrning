# ADR-030: Carpetas config-repo/ y docker/ en la raíz

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)

## Contexto
§18 situaba la configuración en `config-repo/` e `infra/postgres/init/`, con `compose.yaml` en `infra/compose/`. El código tenía `.config-repo/` y `.docker/postgres/`; la #18 (spec 008) volvió a `config-repo/` y `docker/` sin punto.

## Decisión
`config-repo/` y `docker/postgres/` sin punto, y `compose.yaml` en la raíz (decidido en #18, spec 008).

## Alternativas descartadas
- `.config-repo/` y `.docker/` con punto — rompían las rutas de Compose.
- `infra/postgres/init/` e `infra/compose/` de §18 — más carpetas sin necesidad.

## Consecuencias
- §18 del documento.
- #18, fusionada antes que #21.
