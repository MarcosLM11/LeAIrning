# ADR-019: Paquete raíz dev.marcos.<servicio>

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)

## Contexto
El documento usaba `com.leairning.<servicio>` (§6.5 y la regla ArchUnit). El código y `Practicas-Java.md` §1, que escribió el usuario, usan `dev.marcos.<servicio>`.

## Decisión
El paquete raíz es `dev.marcos.<servicio>`. Los `ce_type` de CloudEvents (`com.leairning.knowledge.SourceIndexed.v1`) siguen siendo `com.leairning.*`: son identificadores de eventos, no paquetes Java.

## Alternativas descartadas
- Renombrar los paquetes a `com.leairning.<servicio>` — cambia todos los ficheros Java sin beneficio.

## Consecuencias
- §6.5 del documento.
