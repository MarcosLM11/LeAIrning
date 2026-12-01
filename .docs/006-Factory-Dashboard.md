# 006 · Dashboard de la factory

Objetivo: un tablero local, con el estilo de las aplicaciones de IA modernas (claro, translúcido, bordes redondos y una "dynamic island" de estado), que muestre cada fase del proceso, una tarjeta por tarea y, al pulsarla, la descripción del issue, el motivo del bloqueo y el diff. Desde una tarea bloqueada se puede escribir una indicación y lanzar el agente.

Sustituye al HTML estático que genera hoy `.factory/bin/dashboard`.

Decisiones:
- **Servidor local con la librería estándar de Python 3.9** (`http.server`). Sin dependencias, sin npm y sin compilación. Escribir indicaciones exige un servidor.
- **Dos ficheros:** `.factory/bin/dashboard` (servidor) y `.factory/bin/dashboard.html` (interfaz con CSS y JavaScript dentro). `.factory/dashboard.html` deja de generarse.
- **`.factory/bin/job` sigue siendo el único escritor de `job.json`.** El dashboard lo invoca.
- **Las indicaciones lanzan el agente** con `claude -p` en el worktree de la tarea.
- **Datos de GitHub con `gh`** (ya autenticado). El HTML del issue lo renderiza GitHub (`body_html`), así que no hace falta una librería de Markdown.
- **Agnóstico al stack:** el dashboard no sabe nada de Java ni de Maven.
- **Diseño:** solo tema claro, con tokens CSS en `:root` (paso 5.2). Sin fuentes, iconos ni recursos externos: el CSP no cambia.

Fuera de alcance: crear jobs desde el tablero, aprobar o fusionar desde el tablero (`human-approve`), responder en GitHub, arrastrar tarjetas, acceso desde otra máquina y arreglar el resto de la configuración de la factory (issues B2 y B3 del roadmap).

## Criterios de aceptación

1. `.factory/bin/dashboard --open` sirve el tablero en `http://127.0.0.1:8787`.
2. Hay una columna por fase: Backlog, Intake, Spec, Build, Gate, Review, Approve, Merge y Merged. Las columnas vacías se ven.
3. Cada job es una tarjeta con número y título del issue, riesgo, ronda, último gate, PR y coste. Backlog muestra los issues abiertos con etiqueta `factory` sin job, con buscador y marca `blocked`.
4. Una tarea en `needs_human` aparece en la columna donde se quedó, destacada. `needs_clarification` aparece destacada en Intake. `rejected` aparece atenuada en Intake.
5. Al pulsar una tarjeta se abre un panel con la descripción del issue.
6. En una tarea bloqueada el panel muestra el motivo, el final del log del gate, los ficheros de review, el log del agente y el historial.
7. El panel muestra el diff de la tarea frente a `main`, por fichero y coloreado, con cambios sin commit y ficheros nuevos. Si ya no hay rama, usa `gh pr diff`.
8. Al enviar una indicación se guarda en el job, la tarea sale del bloqueo y arranca el agente de la fase. Su salida se ve en el panel y se puede detener.
9. Al terminar el agente, su coste y duración se suman al job.
10. No se puede lanzar un segundo agente sobre un job con uno en marcha.
11. El servidor solo escucha en `127.0.0.1` y rechaza peticiones con `Host` u `Origin` ajenos.
12. El estado se refresca cada 5 s sin borrar lo que se está escribiendo.
13. Solo tema claro, con los tokens del paso 5.2: superficies translúcidas, radios grandes, chips en píldora y sombras suaves. No hay reglas `prefers-color-scheme`. Todo se puede usar con teclado y el texto (incluidos rojo y ámbar de bloqueo) cumple contraste AA (4,5:1).
14. Arriba y centrada hay una "dynamic island" con los contadores (activas, bloqueadas, fusionadas, coste). Es un `button` con `aria-expanded`; al pulsarla o con Enter/Espacio se expande con animación y lista los agentes en marcha y las tareas bloqueadas, y cada una abre su panel. Escape la pliega y devuelve el foco. Con `prefers-reduced-motion: reduce` no hay animación.

---

## Paso 1 · Un solo directorio de jobs

Hoy `job` guarda el estado junto al script. Un agente que trabaja en un worktree escribe en el worktree y el tablero no lo ve.

**1.1** En `.factory/bin/job`:

```bash
ROOT="$(dirname "$(git -C "$(dirname "$0")" rev-parse --path-format=absolute --git-common-dir)")"
JOBS="$ROOT/.factory/jobs"
```

**1.2** Nuevo subcomando `dir <id>`, que imprime la carpeta del job. `.factory/bin/gate` lo usa para escribir el log. `checks.sh` se sigue ejecutando sobre el worktree desde el que se llama a `gate`.

**1.3** `.gitignore`: añadir `.factory/jobs/*/`.

**Comprobación:** `job new 999 low` desde un worktree crea la carpeta en el checkout principal. `git status` no la muestra.

## Paso 2 · Salir de un bloqueo

Hoy desde `needs_human` solo se puede ir a `merge`.

**2.1** Nuevo subcomando `resume <id> <indicación>`:

```bash
  resume)
    need "$1"; [[ -n ${2:-} ]] || die "resume exige una indicación"
    st=$(q "$1" .stage); back=intake
    [[ $st =~ ^(needs_human|needs_clarification)$ ]] || die "el job no está bloqueado"
    if [[ $st == needs_human ]]; then
      back=$(q "$1" '[.history[]|select(.to=="needs_human" and .from!="needs_human")]|last|.from')
    fi
    case $back in
      needs_clarification) back=intake ;;
      gate|review|approve) back=build; save "$1" '.round+=1' ;;
      merge) die "en merge usa human-approve" ;;
    esac
    save "$1" --arg t "$2" --arg at "$(now)" '.notes += [{at:$at,round:.round,text:$t}] | .needs_human=null'
    go "$1" "$back" ;;
```

Una intervención humana concede una ronda más aunque se haya llegado a `FACTORY_MAX_ROUNDS`. Si vuelve a fallar, el job regresa a `needs_human`.

**Comprobación:** test que lleva un job a `needs_human` desde `review`, ejecuta `resume` y espera `build`, ronda + 1 y la nota guardada. `resume` sobre un job no bloqueado falla.

## Paso 3 · Servidor de lectura

**3.1** `.factory/bin/dashboard` en Python (`ThreadingHTTPServer`, enlazado a `127.0.0.1`). Opciones: `--port` (8787) y `--open`. Desaparece `--watch`.

| Ruta | Devuelve |
|---|---|
| `GET /` | `dashboard.html` |
| `GET /api/state` | jobs y backlog |
| `GET /api/issues/<n>` | título, etiquetas, URL y `body_html` |
| `GET /api/jobs/<id>` | job, logs, reviews y estado del agente |
| `GET /api/jobs/<id>/diff` | JSON con `source`, `text` (el diff) y `truncated` |

**3.2** GitHub, con caché de 60 s:

```bash
gh issue list --label factory --state open --limit 500 --json number,title,labels,url
gh api repos/{owner}/{repo}/issues/<n> -H "Accept: application/vnd.github.full+json"
```

Si `gh` falla, el tablero muestra los jobs y un aviso.

**3.3** Diff. La rama de la tarea es `feat/<issue#>-*` (convención de la skill `new-feature`) y su worktree sale de `git worktree list --porcelain`:

```bash
git -C <worktree> diff $(git -C <worktree> merge-base main HEAD)
git -C <worktree> ls-files --others --exclude-standard   # cada uno: git diff --no-index /dev/null <f>
```

Sin worktree: `git diff main...<rama>`. Sin rama: `gh pr diff <n>`. Límite de 1 MiB, con aviso si se corta. Los ficheros ignorados por git (entre ellos los de secretos) no aparecen.

**3.4** Entradas: el id debe cumplir `^\d{4}-\d{2}-\d{2}-\d{4,}$`. Los ficheros de review solo se leen si resuelven dentro de la carpeta del job. Los comandos se ejecutan con lista de argumentos, sin shell.

**Comprobación:** tests con un repo temporal y un `gh` falso en el `PATH`: estado, diff con fichero nuevo, id inválido (404) y ruta de review fuera del job (rechazada).

Un issue del backlog (sin job) también abre el panel, solo con la pestaña Descripción.

## Paso 4 · Indicaciones y agente

**4.1** `POST /api/jobs/<id>/resume` con `{"text": "..."}` y `POST /api/jobs/<id>/stop`. Exigen `Host` y `Origin` del propio dashboard y `Content-Type: application/json`.

**4.2** Orden: comprobar que no hay agente en marcha, comprobar que existe el worktree (no hace falta en `intake`), `job resume`, lanzar el agente.

| Fase tras `resume` | Agente | Directorio |
|---|---|---|
| `intake` | `intake` | raíz |
| `spec` | `spec-writer` | worktree |
| `build` | `builder` | worktree |

**4.3** Lanzamiento. El prompt entra por la entrada estándar e incluye el id del job, el issue, el motivo del bloqueo y la indicación:

```bash
claude -p --agent builder --permission-mode acceptEdits \
  --max-budget-usd "${FACTORY_BUDGET_USD:-5}" \
  --output-format stream-json --verbose \
  --allowedTools "Bash(.factory/bin/gate *)" "Bash(.factory/bin/job *)" \
    "Bash(git status *)" "Bash(git diff *)" "Bash(git log *)" "Bash(git add *)" "Bash(git commit *)" \
  --disallowedTools "Bash(.factory/bin/job human-approve *)" "Bash(.factory/bin/job resume *)" \
    "Bash(git push *)" "Edit(.factory/bin/**)" "Edit(.github/**)"
```

`intake` usa `--permission-mode manual` y solo `Bash(.factory/bin/job *)` y `Bash(gh issue view *)`, con las mismas denegaciones de `job`.

**4.4** La salida va a `logs/agent-<fecha>.jsonl` y el PID a `logs/agent.pid`. Al terminar, el evento `result` aporta `total_cost_usd` y `duration_ms` para `job cost`. El agente se lanza en su propio grupo de procesos y `stop` termina el grupo.

Detalles del código:
- Respuestas: 202 al lanzar; 409 si ya hay agente, si el job no está bloqueado, si falta el worktree o si se quedó en `merge`; 400 si la indicación está vacía; 415 sin `application/json`; 403 con `Host` u `Origin` ajenos (o sin `Origin` en un POST). En todos los 409 el job no se toca.
- `stop` solo detiene agentes lanzados por el mismo proceso del dashboard (así un `agent.pid` antiguo nunca mata un proceso ajeno). Un `agent.pid` con proceso vivo cuenta como agente en marcha para el 409.
- Si el agente se detiene antes del evento `result`, no se suma coste ni duración.

**Comprobación:** tests con un `claude` falso: recibe la indicación, un segundo envío responde 409, `stop` lo termina, el coste se suma y un `Origin` ajeno responde 403.

## Paso 5 · Interfaz

**5.1** `dashboard.html` tiene tres piezas:

- **Dynamic island:** `<button id="island" aria-expanded="false" aria-controls="island-list">` dentro de un contenedor `#island-shell`, fijo arriba y centrado (`position: fixed; top: 12px; left: 50%; translate: -50% 0`). La lista `#island-list` es hermana del botón, no hija, porque un `button` no puede contener otros botones; el contenedor es el que anima su forma. Plegada es una píldora con los contadores: activas, bloqueadas (en rojo si hay alguna), fusionadas y coste. Al pulsarla pasa a `aria-expanded="true"` y el contenedor anima `width`, `height` y `border-radius` (240 ms, `cubic-bezier(.2,.8,.2,1)`; el botón también tiene una transición de 240 ms) hasta una tarjeta con dos listas: agentes en marcha y tareas bloqueadas. Cada fila es un `button` que abre el panel de esa tarea y pliega la isla. Escape o un clic fuera la pliegan y devuelven el foco a la isla.
- **Tablero:** una columna por fase con desplazamiento horizontal, bajo la isla.
- **Panel de tarea:** flotante a la derecha, separado de los bordes (`inset: 16px 16px 16px auto`, ancho `min(560px, 100vw - 32px)`), redondeado y translúcido. Pestañas Descripción, Bloqueo, Diff, Agente e Historial (`role="tablist"`, flechas para cambiar). Se abre en Descripción. La indicación se escribe en la pestaña Bloqueo (Ctrl/⌘ + Enter envía). Escape lo cierra y devuelve el foco a la tarjeta.

**5.2** Sistema de diseño. Solo tema claro. Todo sale de estos tokens:

```css
:root {
  color-scheme: light;
  --bg: #f6f7fb;
  --bg-accent: radial-gradient(1200px 600px at 50% -200px, #e9e6ff 0%, transparent 60%),
               radial-gradient(800px 400px at 100% 0, #e3f2ff 0%, transparent 60%);
  --surface: rgb(255 255 255 / .72);
  --surface-solid: #ffffff;
  --border: rgb(15 23 42 / .08);
  --text: #0f172a;           /* 16.7:1 sobre --bg */
  --text-muted: #525a6b;     /* 6.5:1 */
  --accent: #5b4bdb;         /* 6.0:1 sobre blanco; texto blanco sobre --accent-grad >= 4.5:1 */
  --accent-grad: linear-gradient(135deg, #6d5dfc, #7c3aed 55%, #2563eb);
  --danger: #b42318;   --danger-bg: #fef1f0;   /* 6.0:1 sobre su fondo */
  --warn: #8a4b00;     --warn-bg: #fff6e6;     /* 6.3:1 */
  --ok: #067647;       --ok-bg: #ecfdf3;       /* 5.4:1 */
  --radius-sm: 10px; --radius: 16px; --radius-lg: 24px; --radius-pill: 999px;
  --shadow-sm: 0 1px 2px rgb(15 23 42 / .06);
  --shadow: 0 8px 24px rgb(15 23 42 / .08);
  --shadow-lg: 0 24px 60px rgb(15 23 42 / .14);
  --blur: saturate(180%) blur(20px);
  --space-1: 4px; --space-2: 8px; --space-3: 12px; --space-4: 16px; --space-6: 24px; --space-8: 32px;
  --font: ui-sans-serif, system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
  --mono: ui-monospace, SFMono-Regular, Menlo, monospace;
}
```

- **Fondo:** `background: var(--bg-accent), var(--bg)`: degradado de acento sutil, sin imágenes.
- **Superficies** (columnas, tarjetas, panel e isla): `background: var(--surface); backdrop-filter: var(--blur); border: 1px solid var(--border)`. Tarjetas con `--radius` y `--shadow-sm` (`--shadow` al pasar el ratón o con foco); panel con `--radius-lg` y `--shadow-lg`.
- **Isla:** plegada, `--radius-pill`, fondo `--text` y texto blanco; expandida, `--radius-lg`. El punto de "agente en marcha" usa `--accent-grad` y pulsa suavemente.
- **Chips** (riesgo, ronda, gate, PR, coste, etiquetas): `--radius-pill`, `--space-1` × `--space-3`, 12px. Bloqueo en `--danger`/`--danger-bg`, aclaración en `--warn`/`--warn-bg`, gate verde en `--ok`/`--ok-bg`. El estado se indica también con texto, no solo con color.
- **Tarjeta bloqueada:** borde izquierdo de 3px en `--danger` y chip "Bloqueada". `rejected` con `opacity: .55`.
- **Botón principal** (enviar indicación): `--accent-grad`, texto blanco, `--radius-pill`. Detener: borde `--danger`.
- **Foco visible:** `outline: 2px solid var(--accent); outline-offset: 2px` en todo elemento interactivo.
- **Tipografía:** `--font` a 14px, títulos 600; diff y logs en `--mono` a 12px, con fondo `--surface-solid`.
- **Movimiento:** transiciones de 150–240 ms. Con `@media (prefers-reduced-motion: reduce)` se anulan transiciones y animaciones (`transition: none; animation: none`).
- Si el navegador no soporta `backdrop-filter`, las superficies usan `--surface-solid` (`@supports not (backdrop-filter: blur(1px))`).

**5.3** Seguridad: el texto se inserta con `textContent`. La única excepción es `body_html` de GitHub. La respuesta lleva esta cabecera:

```
Content-Security-Policy: default-src 'none'; script-src 'nonce-<aleatorio>'; style-src 'unsafe-inline'; connect-src 'self'; img-src https: data:
```

**5.4** Borrar la generación de `.factory/dashboard.html`. El fichero ya generado en el checkout principal (sin seguimiento en git) se puede borrar a mano. Un `dashboard --watch` antiguo que siga en marcha es el script anterior; el nuevo rechaza `--watch`.

**Comprobación:** con jobs de ejemplo en cada fase (en un repo temporal, con al menos uno bloqueado y un agente falso en marcha), Playwright a 1440×900:

- Capturas del tablero, la isla plegada, la isla expandida, el panel (Descripción), un bloqueo y un diff.
- Teclado: Tab hasta la isla, Enter la expande (`aria-expanded="true"`), Enter sobre una tarea bloqueada abre su panel, Escape cierra el panel y el foco vuelve a la tarjeta; Escape con la isla abierta la pliega y el foco vuelve a la isla.
- Con `emulateMedia({ reducedMotion: 'reduce' })`, `getComputedStyle(island).transitionDuration` es `0s`.
- `grep -c 'prefers-color-scheme' .factory/bin/dashboard.html` da 0 y no hay URL `http` en `<link>`, `@import` ni `url(`.
- Sin errores en la consola ni violaciones de CSP.

## Seguridad

- El dashboard ejecuta un agente que edita código con tu usuario. Los permisos **no son un sandbox**: puede editar código y tests, y `gate` los ejecuta.
- La descripción del issue llega al agente. Un issue escrito por un tercero puede intentar darle instrucciones. Revisa el issue antes de lanzar el agente.
- Cualquier proceso local puede llamar al puerto. Solo se protege frente a páginas web ajenas.
- El hook del proyecto que bloquea los ficheros de secretos está en `.claude/settings.json` y debe seguir activo en el agente lanzado.

## Checklist final

- [x] Pasos 1 a 5 con su comprobación (tests en `.factory/tests/`, Playwright en `evidence/playwright.txt`)
- [x] `python3 -m unittest discover -s .factory/tests` en verde (falla antes, pasa después: `evidence/before.txt`, `evidence/after.txt`)
- [x] `FACTORY_CHECK_CMD="python3 -m unittest discover -s .factory/tests" .factory/bin/checks.sh` en verde (`evidence/gate.txt`). Sin el override no se ha probado (punto 1)
- [x] Prueba real: job de prueba bloqueado en un repo temporal, indicación desde el dashboard, `claude -p --agent builder` arranca, crea el fichero pedido y suma coste (0,24 USD, 7 s) con `FACTORY_BUDGET_USD=1` (`evidence/real-run.txt`)
- [ ] Capturas antes y después en la PR (hechas en `evidence/*.png`; sin PR todavía)
- [ ] Aprobación humana (toca `.factory/bin/*`)

No aplica `docker compose` ni el flujo con `dani` y `ana`: no cambia ningún servicio.

## Puntos a revisar (no verificados)

1. Según el roadmap (B2), `checks.sh` no detecta el stack porque no hay POM en la raíz. No se ha reproducido. Se puede probar con `FACTORY_CHECK_CMD`.
2. Los agentes citan `factory/bin/...` y rutas `..` sin completar (B3). Un agente lanzado puede perderse. El prompt del dashboard dará las rutas correctas.
3. Probado `claude -p --agent builder` con estos permisos en un repo temporal (2.1.330): arranca, usa `Write` con `acceptEdits` y el hook `PreToolUse` del proyecto se aplica (un hook equivalente que bloquea `canario.txt` bloqueó la lectura). En un directorio no confiado, Claude avisa de que ignora `permissions.allow` de `.claude/settings.json`; el hook sí se ejecutó. No se ha probado el hook original con el fichero de secretos real, ni el agente `intake` con `--permission-mode manual`.
4. El agente `builder` no puede ejecutar Maven fuera de `gate`.
5. El CI no ejecutará los tests del dashboard (tocar CI queda fuera).
