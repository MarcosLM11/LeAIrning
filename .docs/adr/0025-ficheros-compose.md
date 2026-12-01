# ADR-025: Ficheros Compose combinables, sin perfiles

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)

## Contexto
El documento definía perfiles de Compose (`core`, `ai-local`, `observability`, `platform`, `extras`, `dev`) y perfiles de Spring `compose-lite`/`compose-platform` (§17.1, NFR-01). El código tiene un solo `compose.yaml` sin perfiles, y `AGENTS.md` prohíbe los perfiles: las diferencias entre IDE y Docker van en variables de entorno.

## Decisión
Un `compose.yaml` base, más `compose.ai.yaml` (Ollama, Speaches, TEI) y `compose.observability.yaml` que se suman con `-f`, cada uno cuando llegue su issue. Sin perfiles de Compose ni de Spring.

## Alternativas descartadas
- Perfiles de Compose + perfiles de Spring `compose-lite`/`compose-platform` — contradice la regla del usuario en `AGENTS.md`.

## Consecuencias
- NFR-01, §5.2, §15.4, §17.1 y ADR-001 (§19.2) del documento.
- #113: ficheros `compose.*.yaml` en lugar de perfiles.
