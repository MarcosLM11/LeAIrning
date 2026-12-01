# ADR-022: Almacén compatible con S3 (RustFS en desarrollo)

- **Estado:** Aceptada · **Fecha:** 2026-12 · **Decisores:** mantenedor (issue #21)

## Contexto
El documento usaba MinIO como almacén de objetos. El código usa RustFS (`rustfs/rustfs:latest`) con el SDK de AWS v2, porque las imágenes de MinIO ya no se pueden descargar (005 §1.1).

## Decisión
El almacén de objetos es cualquier almacén compatible con S3, accedido con el SDK de AWS v2. En desarrollo se usa RustFS.

## Alternativas descartadas
- MinIO — sus imágenes ya no se pueden descargar.

## Consecuencias
- Cabecera, §5.2, §6.1, §6.3, §6.6, §7, §9, §11, §12.4, §12.5, §14, §16, §17 y §23 del documento; ADR-011 dice «almacén S3».
- #114: almacén S3 en lugar de MinIO.
