# ADR-017: Versiones de Spring: Boot 4.2, Cloud 2026.0 y Spring AI 2.1

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)
- **Sustituye a:** ADR-003

## Contexto
El documento fijaba Spring Boot 4.1.x, Spring Cloud 2025.1.x, Spring AI 2.0.x y Framework 7.0.x (ADR-003), porque Spring AI 2.0 solo era compatible con Boot 4.1. Los seis `pom.xml` usan Boot `4.2.0` (Framework `7.1.0`, Security `7.2.0`) y Spring Cloud `2026.0.0`. Spring AI 2.1.x está construido sobre Boot 4.2.x, así que el motivo de ADR-003 ya no existe.

## Decisión
Spring Boot 4.2.x + Spring Cloud 2026.0.x + Spring AI 2.1.x (Framework 7.1.x, Security 7.2). Sustituye a ADR-003.

## Alternativas descartadas
- Bajar el código a Boot 4.1 + Spring Cloud 2025.1 para usar Spring AI 2.0 — obliga a bajar seis módulos sin ningún beneficio.

## Consecuencias
- Cabecera, §5.1, §7.9, §7.12, §8, §8.10 y §11.4 del documento.
- #37 y #38 importan el BOM de Spring AI 2.1.x en su `pom.xml`.
