# 008 · Rutas de Compose y config-server

Objetivo: que `compose.yaml` y `config-server` vuelvan a encontrar el repositorio de configuración y el script de Postgres, y que los documentos 001–005 citen rutas reales. Issue #18 (bug, riesgo high, size:S).

Causa: el commit `06a0b47` renombró `config-repo/` a `.config-repo/` y `docker/` a `.docker/` sin tocar sus referencias. Cuando el origen de un montaje bind no existe, Docker crea un directorio vacío: Postgres no crea `notebook_db` ni `source_db` y config-server sirve un repositorio vacío. El mismo commit reescribió en `.docs/001–005` rutas como `config-repo/api-gateway.yaml` por `../.config-repo` o `../.docker`, perdiendo el nombre del fichero (parece un refactor automático del IDE). El CI solo compila módulos y no lo detecta.

Referencias rotas hoy:
- `compose.yaml:13` → `./docker/postgres/init-databases.sql`
- `compose.yaml:48` → `./config-repo`
- `config-server/src/main/resources/application.yaml:15` → `file:./config-repo`

## Decisión para el usuario: qué nombre se queda

| | A · Volver a `config-repo/` y `docker/` (recomendada) | B · Mantener `.config-repo/` y `.docker/` |
|---|---|---|
| Cambio | 2 `git mv`; `compose.yaml` y `application.yaml` no cambian | 3 líneas en `compose.yaml` y `application.yaml` |
| Documentos 001–005 | Restaurar el texto anterior a `06a0b47` (recuperable del diff) | Reescribir cada ruta con el nombre con punto y el fichero |
| Arquitectura §18 | Coincide en `config-repo/` (#21 solo ajusta `infra/postgres/init/` frente a `docker/postgres/`) | #21 tendría que cambiar también `config-repo/` |
| AGENTS.md («si el usuario refactoriza a mano, esa versión manda») | Se aparta del renombrado | Lo respeta al pie de la letra |
| Visibilidad | Carpetas visibles en `ls` y en el IDE | Ocultas; el punto suele reservarse a herramientas (`.github`, `.factory`) |

**Decisión del usuario: A** (2026-12-01). Se aplica la opción A; los pasos **(B)** quedan solo como referencia.

Recomendación: **A**. El renombrado llegó dentro de un commit de configuración de la fábrica y vino acompañado de rutas rotas en los documentos, lo que indica un refactor accidental del IDE, no una decisión. A deja el código igual que en el último estado que funcionaba y alinea con §18. Si el usuario confirma que los puntos son intencionados, se aplica B: los pasos marcados **(B)** sustituyen a los **(A)**.

Otras decisiones:
- **Sin piezas nuevas:** no se añaden scripts, perfiles ni variables. La prueba «antes/después» es un comando de una línea sobre `docker compose config`.
- **El arreglo de §18** (`infra/postgres/init/`) es de la #21; aquí no se toca el documento de arquitectura.
- **AGENTS.md y README.md** no citan estas rutas (comprobado con `grep`): no se tocan.
- **Directorios vacíos creados por Docker:** hoy no hay `config-repo/` ni `docker/` vacíos en la copia principal ni en el worktree (comprobado). Si aparecen antes de implementar, borrarlos (`rmdir`) antes del `git mv`.

> **Aviso: `docker compose down -v` es destructivo.** Borra los volúmenes del proyecto `leairning` (`leairning_pgdata`, `leairning_s3data`), que comparten la copia principal y todos los worktrees: se pierden usuarios, cuadernos y fuentes de desarrollo. Ejecutarlo solo con el visto bueno explícito del usuario. Alternativa sin pérdida (Paso 3): parar la pila principal con `docker compose down` (sin `-v`) y probar con un nombre de proyecto propio.

Cada paso termina con una **Comprobación**. No pases al siguiente si falla.

## Criterios de aceptación

1. Ningún montaje bind de Compose apunta a una ruta inexistente. Falla hoy (lista `config-repo` y `docker/postgres/init-databases.sql`) y pasa tras el arreglo:
   ```bash
   POSTGRES_PASSWORD=x S3_SECRET_KEY=x docker compose config --format json \
     | python3 -c 'import json,os,sys; m=[v["source"] for s in json.load(sys.stdin)["services"].values() for v in s.get("volumes",[]) if v["type"]=="bind" and not os.path.exists(v["source"])]; print(m); sys.exit(bool(m))'
   ```
2. La ruta local de config-server existe y contiene `api-gateway.yaml` (A: `test -f config-repo/api-gateway.yaml`; B: `test -f .config-repo/api-gateway.yaml`).
3. Ningún documento cita rutas truncadas: `! grep -nE '\.\./\.(config-repo|docker)' .docs/00[1-5]-*.md` sale con 0.
4. Arranque desde cero: los 9 servicios `healthy` en `docker compose ps`.
5. `curl -s http://localhost:8888/api-gateway/default` devuelve un `propertySources` cuyo `name` termina en `api-gateway.yaml`, con propiedades.
6. Postgres tiene `notebook_db` y `source_db`.
7. Flujo de extremo a extremo de 005 Paso 6 con `dani` y `ana`, incluidos 409, 400 y 404.
8. `.factory/bin/checks.sh` y CI en verde (ver «Puntos a revisar»: hoy el gate no funciona; #19).

## Ficheros a tocar

- A: `.config-repo/` → `config-repo/` y `.docker/` → `docker/` (renombrado, sin cambiar contenido).
- B: `compose.yaml` (líneas 13 y 48) y `config-server/src/main/resources/application.yaml` (línea 15).
- Ambas: `.docs/001-Infra.md`, `.docs/002-Auth-BFF.md`, `.docs/003-Docker-CI.md`, `.docs/004-Notebook-Service.md`, `.docs/005-Source-Service.md`.

## Fuera de alcance

- Smoke test de Compose en CI (va en E2E).
- Documento de arquitectura §18 (#21).
- Gate `.factory/bin/checks.sh` (#19; además `.factory/bin/*` no se toca sin humano).
- Cambiar contenido de `api-gateway.yaml`, `application.yaml` o `init-databases.sql`.

---

## Paso 1 · Reproducir (antes)

```bash
POSTGRES_PASSWORD=x S3_SECRET_KEY=x docker compose config --format json \
  | python3 -c 'import json,os,sys; m=[v["source"] for s in json.load(sys.stdin)["services"].values() for v in s.get("volumes",[]) if v["type"]=="bind" and not os.path.exists(v["source"])]; print(m); sys.exit(bool(m))'
grep -nE '\.\./\.(config-repo|docker)' .docs/00[1-5]-*.md
```

Guardar la salida como evidencia «antes» en `.factory/jobs/<id>/`.

**Comprobación:** el primer comando imprime las dos rutas (`.../config-repo` y `.../docker/postgres/init-databases.sql`) y sale con 1; el `grep` lista 11 líneas en 001–005.

## Paso 2 · Arreglar las rutas

**2.1 (A)** Renombrar:

```bash
git mv .config-repo config-repo
git mv .docker docker
```

`compose.yaml` y `config-server/src/main/resources/application.yaml` quedan como están.

**2.1 (B)** En lugar de 2.1 (A):

`compose.yaml`
```yaml
      - ./.docker/postgres/init-databases.sql:/docker-entrypoint-initdb.d/init-databases.sql:ro
...
      - ./.config-repo:/config-repo:ro
```

`config-server/src/main/resources/application.yaml`
```yaml
          search-locations: file:./.config-repo
```

La ruta dentro del contenedor (`/config-repo`, `SPRING_CLOUD_CONFIG_SERVER_NATIVE_SEARCH_LOCATIONS`) no cambia.

**2.2** Documentos. Cada línea truncada vuelve a su texto anterior a `06a0b47` (sacado de `git show 06a0b47 -M -- .docs`). En B, sustituir `config-repo/` por `.config-repo/` y `docker/` por `.docker/` en la columna derecha.

| Fichero:línea | Ahora | Queda (A) |
|---|---|---|
| 001:58 | `../.config-repo` | `config-repo/application.yaml` |
| 001:230 | `` `../.config-repo` `` | `` `config-repo/application.yaml` `` |
| 001:232 | `../.config-repo` | `config-repo/application.yaml` |
| 001:254 | `` `../.config-repo` `` | `` `config-repo/api-gateway.yaml` `` |
| 002:143 | `../.config-repo` | `config-repo/api-gateway.yaml` |
| 003:6 | `` `../.config-repo` `` | `` `config-repo/` `` |
| 003:70 | `` `../.config-repo` `` | `` `config-repo/` `` |
| 003:137 | `../.config-repo` | `config-repo/application.yaml` |
| 003:144 | `../.config-repo` | `config-repo/api-gateway.yaml` |
| 004:134 | `../.docker` | `docker/postgres/init-databases.sql` |
| 005:55 | `../.docker` | `docker/postgres/init-databases.sql` |

Forma rápida en A (restaura exactamente esas líneas, porque `06a0b47` solo tocó esas líneas en estos ficheros):

```bash
for f in 001-Infra 002-Auth-BFF 003-Docker-CI 004-Notebook-Service 005-Source-Service; do
  git show 06a0b47^:.docs/$f.md > .docs/$f.md
done
git diff 06a0b47 -- .docs/00[1-5]-*.md   # debe mostrar solo las líneas de la tabla, en sentido inverso
```

En B, además, actualizar las rutas sin punto que ya eran correctas antes del renombrado: 001:53 y 001:65 (`file:./config-repo`), 003:135, 003:211 y 004:149.

**Comprobación:** criterios 1, 2 y 3 en verde; `git diff --stat` solo muestra los ficheros de «Ficheros a tocar».

## Paso 3 · Arranque desde cero

Leer antes el aviso de `docker compose down -v`. Opción sin pérdida de datos (requiere parar la pila principal porque comparten puertos):

```bash
docker compose down                                   # pila principal, SIN -v: conserva volúmenes
docker compose -p leairning-18 up --build -d          # proyecto aparte: volúmenes nuevos y vacíos
docker compose -p leairning-18 ps                     # 9 servicios healthy
```

Si el usuario aprueba borrar los datos, vale el flujo habitual: `docker compose down -v && docker compose up --build -d` (sin `-p` en los comandos siguientes).

Las contraseñas salen del fichero de entorno local del usuario (plantilla: `.env.example`).

```bash
curl -s http://localhost:8888/api-gateway/default \
  | python3 -c 'import json,sys; d=json.load(sys.stdin); print([p["name"] for p in d["propertySources"]])'
docker compose -p leairning-18 exec postgres psql -U auth -d auth_db -Atc \
  "select datname from pg_database where datname in ('notebook_db','source_db')"
```

**Comprobación:** criterios 4, 5 y 6: los 9 servicios `healthy`; la lista de `propertySources` incluye uno terminado en `api-gateway.yaml` (y otro en `application.yaml`); `psql` imprime `notebook_db` y `source_db`.

## Paso 4 · Extremo a extremo

Repetir `.docs/005-Source-Service.md` Paso 6: login con `dani/dani`, crear cuaderno, registrar fuente, `PUT` a la URL prefirmada, `upload-complete`; errores 409 y 400; `ana/ana` recibe 404 sobre los recursos de `dani`.

Al terminar, con la opción sin pérdida: `docker compose -p leairning-18 down -v` (borra solo los volúmenes `leairning-18_*`) y `docker compose up -d` para recuperar la pila principal.

**Comprobación:** criterio 7; todos los códigos esperados de 005 Paso 6.

---

## Checklist final

- [x] Decisión A/B confirmada por el usuario antes de implementar (A)
- [x] Paso 1: evidencia «antes» guardada (2 rutas inexistentes, 11 líneas truncadas)
- [x] Criterio 1: ningún bind mount roto
- [x] Criterio 2: `api-gateway.yaml` en la ruta local de config-server
- [x] Criterio 3: sin rutas `../.config-repo` ni `../.docker` en `.docs`
- [x] 9 servicios `healthy` desde volúmenes vacíos (`-p leairning-18`)
- [x] `/api-gateway/default` sirve `api-gateway.yaml`
- [x] `notebook_db` y `source_db` creadas
- [x] Flujo con `dani` y `ana`, incluidos 409, 400 y 404 (con `curl`, no en navegador)
- [x] `down -v` solo con aprobación, o usado `-p leairning-18` (usado `-p leairning-18`; la pila principal no estaba en marcha)
- [x] `.factory/bin/checks.sh` en verde con el override `FACTORY_CHECK_CMD` (`mvn -B -ntp -f <modulo>/pom.xml verify` por módulo), porque sin #19 no detecta el stack
- [ ] CI en verde (no probado: sin PR)

## Puntos a revisar (no verificados)

- **Gate roto:** hoy `.factory/bin/checks.sh` no funciona (no hay `pom.xml` raíz; #19 en otra rama). Sin #19 fusionada, el criterio 8 se marca como no probado en la PR; los módulos se verifican con `mvn -f <modulo>/pom.xml verify`.
- **`-p leairning-18`:** comprobado al levantar: volúmenes `leairning-18_pgdata` y `leairning-18_s3data`, sin tocar los de `leairning`.
- **Primer acceso tras el arranque:** el gateway devolvió 503 en `/api/v1/notebooks/{id}/sources` (`No servers available for service: source-service`) durante unos segundos tras quedar `healthy`, hasta refrescar su caché de Eureka. Preexistente, ajeno a este cambio; al repetir, todo correcto.
- **Flujo E2E:** hecho con `curl` (login con `Accept` HTML y cabecera `X-XSRF-TOKEN`), no en el navegador. Sin comprobar la consola del almacén ni la caducidad de la URL prefirmada.
- **Restaurar con `git show 06a0b47^`:** aplicado; `git diff` muestra exactamente las 11 líneas de la tabla.
- **Ejecución local de config-server desde el IDE:** `file:./config-repo` es relativo al directorio de trabajo (raíz del repo, según 001:65). No probado desde el IDE.
- **Postgres solo ejecuta `init-databases.sql` con el volumen vacío:** en la pila principal, cuyo volumen ya existe, el arreglo no crea las bases que falten; habría que crearlas a mano o recrear el volumen.
- **CI:** no detecta este fallo porque no levanta Compose; el criterio 1 podría ir al CI más adelante (fuera de alcance).
