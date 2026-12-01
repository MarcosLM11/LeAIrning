# ADR-024: Una base de datos por servicio en un clúster compartido

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)
- **Sustituye a:** ADR-013

## Contexto
ADR-013 y §5.2/§12.1 decían «un schema y un usuario por servicio», mientras §7.1 hablaba de `*_db`: el documento se contradecía. El código crea una base de datos y un usuario por servicio (`notebook_db`, `source_db`) en un clúster compartido (`docker/postgres/init-databases.sql`).

## Decisión
Una base de datos y un usuario por servicio en un clúster PostgreSQL compartido. Sustituye a ADR-013.

## Alternativas descartadas
- Schema por servicio en una sola base de datos — exige una migración de datos y aísla menos.
- Una instancia de PostgreSQL por servicio — demasiados recursos para un homelab.

## Consecuencias
- §5.2, §6.3 y §12.1 del documento.
- #38: `knowledge_db` propia.
