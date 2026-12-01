Índice corto. Detalle en `.docs/` y `.factory/skills/`.

## Proyecto

LeAIrning: microservicios con Java 27 + Spring Boot, desarrollados con una software factory. La fábrica (`.factory/`) es **agnóstica al stack**: solo `.factory/bin/checks.sh` conoce el stack.

Comandos clave: `.factory/bin/checks.sh` (gate completo: secretos + build + tests).

La documentación está en `.docs`:
- `.docs/LeAIrning-Documento-de-Arquitectura.md`: descripción del proyecto. Sus puertos y decisiones mandan.
- `.docs/Practicas-Java.md`: prácticas de Java del proyecto. Léelo antes de escribir o modificar código Java y síguelo.
- `.docs/NNN-*.md`: un documento por bloque de trabajo (001 infraestructura, 002 login, ...).
- `.docs/adr/NNNN-*.md`: decisiones de arquitectura (MADR), indexadas en §19 del documento de arquitectura.

Usa context7 para obtener la documentación más actualizada de todo.

## Flujo obligatorio

Antes de empezar: el usuario pregunta el siguiente paso y se propone un alcance pequeño según el roadmap (§20).

1. **Aislar:** `/new-feature` crea rama + git worktree en `.worktrees/`. Nunca trabajar en `main`. Una rama por documento.
2. **Spec:** `.docs/NNN-Nombre.md`, con criterios de aceptación verificables, pasos pequeños con código, una **Comprobación** por paso, checklist final y "Puntos a revisar (no verificados)". Se itera hasta que el usuario lo apruebe. No se implementa antes.
3. **Construir** siguiendo el documento de arquitectura y la spec. Si algo no se puede hacer como dice la spec, se avisa y se actualiza para que coincida con el código.
4. **Probar con evidencia:** `/evidence-driven-testing` (test que falla antes y pasa después). Además, `docker compose down -v && docker compose up --build -d`, todos `healthy`, y el flujo de extremo a extremo con `dani` y `ana`, incluidos los errores.
5. **PR:** `/before-and-after` adjunta la evidencia. Plantilla en `.github/pull_request_template.md`. Lleva resumen y checklist; lo no probado se marca. Si el usuario pide dejarlo sin commit, no se hace commit ni PR.
6. **Revisión:** esperar el CI y corregirlo. `/review-loop` atiende al revisor IA de la PR hasta que no queden hallazgos bloqueantes (máx. 3 rondas). Al fusionarse, volver a `main`, hacer `pull` y borrar el worktree y la rama.

## Definición de hecho

- `.factory/bin/checks.sh` en verde.
- CI en verde.
- Evidencia adjunta en la PR.
- Sin hallazgos bloqueantes abiertos del revisor IA.
- Aprobación humana (obligatoria siempre en esta fase).

## No tocar sin humano

Autenticación, secretos, infra/CI, migraciones de datos, `.github/CODEOWNERS`, `.factory/bin/*`.

## Respuestas

Una línea de resultado; el detalle va a ficheros (`.factory/jobs/<id>/`).

## Entorno

- Sin `java` ni `mvn` en el `PATH`: JDK 27 en `~/Library/Java/JavaVirtualMachines/liberica-27.0.1.1`, Maven en `~/.m2/wrapper/dists/apache-maven-3.10.2-bin/*/apache-maven-3.10.2/bin/mvn`.
- Gate en local: `JAVA_HOME=<JDK 27> MVN=<ruta a mvn> .factory/bin/checks.sh`.
- Módulos Maven independientes, sin POM padre: `mvn -f <modulo>/pom.xml verify`.
- Puertos: gateway 8080, notebook-service 8082, source-service 8083, config-server 8888, discovery-server 8761, auth-server 9000, almacén S3 9100/9101.
- Las pruebas HTTP contra el login deben enviar `Accept: text/html,application/xhtml+xml,*/*;q=0.8`; con `application/json` primero, el login no vuelve a la petición original.

## Correcciones frecuentes del usuario

- **Simplicidad:** la solución con menos piezas. Antes de añadir una clase, un perfil o un fichero, preguntarse si hace falta ahora.
- **Sin perfiles** de Compose ni de Spring (salvo `native` en config-server): las diferencias entre IDE y Docker van en variables de entorno con `localhost` por defecto.
- **Respetar el documento de arquitectura**, aunque haya que revertir algo ya hecho.
- **Dependencias estándar y reales** (SDK de AWS para S3, scripts `.sql`). Verificar nombres de starters, clases e imágenes de Docker antes de escribirlos en un documento (context7, Maven Central, compilar y ejecutar).
- **Tests generados:** borrar el `contextLoads` del inicializador; sin Postgres rompe el CI.
- **Git:**
  - Nunca `Co-Authored-By: Claude` ni "Generated with Claude Code" en commits ni PRs.
  - Los cambios sin commit del usuario son suyos: no descartarlos ni mezclarlos. Usar `git add` con rutas concretas, no `git add -A`.- **Si el usuario refactoriza un fichero a mano, esa versión manda**: sincronizar el documento con ella.
- **Credenciales en claro** (`dev-secret`, `dani/dani`): solo en desarrollo y marcadas como deuda. Los secretos reales, en `.env`.
