# ADR-020: Paquete por concepto y capas planas

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)

## Contexto
El documento describía una arquitectura hexagonal (`domain/`, `application/`, `adapter/`) verificada con ArchUnit (§6.1, §6.5, NFR-10, §5.1, §16). El código sigue `Practicas-Java.md`: un subpaquete por concepto y las capas controlador, servicio y repositorio, sin ArchUnit.

## Decisión
Cada servicio se organiza por conceptos de negocio con capas planas (controlador → servicio → repositorio), como dice `Practicas-Java.md`. Sin ArchUnit; las capas se revisan en la PR.

## Alternativas descartadas
- Hexagonal con ArchUnit en todos los servicios — reescribe todo el código.
- Hexagonal solo en los servicios con IA (knowledge, chat, studio) — mezcla dos estilos.

## Consecuencias
- §5.1, §6.1, §6.5, NFR-10, §16, §17.4 y la nota de ADR-001 (§19.2).
- #22: quitar ArchUnit si lo menciona.
- El vocabulario «puerto»/«adaptador» de §7 a §12 queda como concepto, no como paquete.
