# ADR-023: PostgreSQL 18

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)

## Contexto
El documento fijaba PostgreSQL 17 con la imagen `pgvector/pgvector:pg17`. El código usa `postgres:18-alpine`.

## Decisión
PostgreSQL 18. La imagen `pgvector/pgvector:pg18` llegará con knowledge-service (#38).

## Alternativas descartadas
- Bajar a PostgreSQL 17 — la versión 18 ya está en uso.

## Consecuencias
- Cabecera, §5.2 y §16 del documento.
- #38 usa `pgvector/pgvector:pg18`.
