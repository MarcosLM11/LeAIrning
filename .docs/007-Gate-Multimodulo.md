# 007 · Gate `checks.sh` en el repositorio multimódulo

Objetivo: `.factory/bin/checks.sh` escanea secretos y ejecuta `mvn verify` en cada módulo Maven del repositorio. Devuelve 0 solo si todo pasa. El CI ejecuta el mismo script, así que solo hay una lista de módulos: los directorios con `pom.xml`.

Referencia: issue #19 (riesgo high, size:S). Hoy el script busca `pom.xml` en la raíz, no lo encuentra (los módulos son independientes, sin POM padre) e imprime `checks: stack no detectado; define FACTORY_CHECK_CMD` con salida 1. Por eso no se puede cumplir la definición de hecho y `.factory/bin/gate` falla siempre.

> `.factory/bin/*` e infra/CI están en «No tocar sin humano» (AGENTS.md). Esta spec necesita aprobación humana explícita antes de implementar y en la PR.

Decisiones (versión simplificada):
- **Bucle sobre `*/pom.xml`** cuando no hay `pom.xml` en la raíz. La rama `pom.xml` de la raíz se queda delante: cuando llegue el POM padre (#26) se usará esa y dejará de usarse el bucle. Sin lista de módulos escrita a mano.
- **Maven y JDK fuera del `PATH`** por variables de entorno, sin rutas de la máquina en el script:
  - `MVN`: binario de Maven. Por defecto `mvn`. Si no existe, el script falla con un mensaje claro que nombra `MVN`.
  - `JAVA_HOME`: lo lee Maven, como siempre. El script no lo toca.
  - En local (ver «Entorno» en AGENTS.md):
    ```bash
    export JAVA_HOME=~/Library/Java/JavaVirtualMachines/liberica-27.0.1.1
    export MVN=$(echo ~/.m2/wrapper/dists/apache-maven-3.10.2-bin/*/apache-maven-3.10.2/bin/mvn)
    ```
  - En CI, `actions/setup-java` fija `JAVA_HOME` y el runner trae `mvn` en el `PATH` (lo usa ya el CI actual).
- **Secretos con `git grep --untracked`** en lugar de `grep -r`. Se mantiene el regex actual. `git grep` respeta `.gitignore`, así que no lee el fichero de entorno local con los secretos reales (está ignorado) ni `target/`. Tampoco entra en `.worktrees/`, pero no porque esté en `.gitignore` (no lo está): cada worktree tiene su propio `.git`, git lo trata como repositorio anidado y no desciende en él (comprobado: `git grep --untracked` en el checkout principal no encuentra texto que solo existe en un worktree). Con `grep -r`, una coincidencia en ese fichero imprimía su valor en el log del gate. Con `-l`, `git grep` imprime solo el nombre del fichero, no la línea: el valor del secreto no llega al log del gate ni al del CI (público), y los códigos de salida no cambian. Se distinguen los códigos de salida: 0 = coincidencia (falla), 1 = limpio, otro = error de `git` (falla).
- **CI: un solo job que ejecuta `checks.sh`** en lugar de la matriz por módulo. Se pierde paralelismo (6 módulos en serie) a cambio de una sola fuente de verdad. Además, el CI pasa a escanear secretos.
- Se mantiene `FACTORY_CHECK_CMD` como override, sin cambios.

## Criterios de aceptación

| # | Criterio | Cómo se verifica |
|---|----------|------------------|
| CA1 | En limpio termina con 0 y compila los 6 módulos | `.factory/bin/checks.sh; echo $?` imprime `0` y el log muestra 6 `BUILD SUCCESS` (sin `-q`) |
| CA2 | Un fallo de compilación o de test en cualquier módulo da código distinto de 0 | Paso 3: fichero Java roto temporal en un módulo, `echo $?` distinto de `0` |
| CA3 | Una clave `AKIA…` falsa en un fichero sin seguimiento hace fallar el gate antes de compilar | Paso 3: fichero creado con `printf`, salida `checks: posible secreto en el repo` con el nombre del fichero, código `1`, y la salida no contiene `AKIA` seguido de 16 caracteres |
| CA4 | Sin Maven, mensaje claro y código distinto de 0 | `MVN=/no/existe .factory/bin/checks.sh` imprime `checks: Maven no encontrado ...` y sale con `1` |
| CA5 | El escaneo de secretos no lee ni imprime los valores del fichero de entorno local | Paso 3: un fichero ignorado por `.gitignore` (`*.log`) con una clave falsa no hace fallar el gate. El script no nombra ese fichero ni usa `grep -r` |
| CA6 | El CI ejecuta `checks.sh` y no tiene lista de módulos propia | `grep -c 'matrix' .github/workflows/ci.yaml` da `0`; el job de la PR en verde |
| CA7 | `FACTORY_CHECK_CMD` sigue funcionando | `FACTORY_CHECK_CMD=true .factory/bin/checks.sh; echo $?` imprime `0` sin compilar |

## Ficheros a tocar

- `.factory/bin/checks.sh`: escaneo de secretos con `git grep` y bucle multimódulo.
- `.github/workflows/ci.yaml`: un job que ejecuta el script.
- `AGENTS.md` («Entorno»): una línea con `JAVA_HOME` y `MVN`.

## Fuera de alcance

- Sustituir el regex por gitleaks (la issue lo excluye).
- POM padre en la raíz (#26). Con él cambia qué se compila: se usará la rama `pom.xml` existente.
- Rutas de la fábrica, CODEOWNERS y protección de `main` (#20).
- Ejecutar los módulos en paralelo o con caché propia.
- Autodetectar el JDK o el Maven de la máquina.

Cada paso termina con una **Comprobación**. No pases al siguiente si falla.

---

## Paso 1 · `checks.sh`

Sustituye el bloque de secretos y añade la rama multimódulo. El resto del script no cambia.

```bash
#!/usr/bin/env bash
# Gate determinista. Único fichero de la fábrica que conoce el stack.
# Override: FACTORY_CHECK_CMD="make test" factory/bin/checks.sh
# Maven fuera del PATH: MVN=/ruta/a/mvn; el JDK lo toma Maven de JAVA_HOME.
set -euo pipefail
cd "$(dirname "$0")/../.."

# 1. Secretos (shortcut: regex mínimo, cambiar por gitleaks cuando haya presupuesto de tiempo)
# git grep respeta .gitignore: no lee el fichero de entorno local ni target/. 0 = hallazgo, 1 = limpio.
# -l: solo nombres de fichero, para no imprimir el secreto en el log (el CI es público).
rc=0
git grep -lInE --untracked -e 'AKIA[0-9A-Z]{16}|-----BEGIN [A-Z ]*PRIVATE KEY-----' || rc=$?
if (( rc != 1 )); then
  echo "checks: posible secreto en el repo" >&2; exit 1
fi

# 2. Build + tests según stack detectado
MVN="${MVN:-mvn}"
need_mvn() { command -v "$MVN" >/dev/null || { echo "checks: Maven no encontrado; define MVN o añádelo al PATH" >&2; exit 1; }; }

if [[ -n "${FACTORY_CHECK_CMD:-}" ]]; then
  eval "$FACTORY_CHECK_CMD"
elif [[ -f pom.xml ]]; then
  mvn_bin=./mvnw; [[ -x $mvn_bin ]] || { need_mvn; mvn_bin=$MVN; }
  "$mvn_bin" -B -ntp verify
elif compgen -G '*/pom.xml' >/dev/null; then
  need_mvn
  for pom in */pom.xml; do
    echo "checks: ${pom%/pom.xml}"
    "$MVN" -B -ntp -f "$pom" verify
  done
elif [[ -f build.gradle || -f build.gradle.kts ]]; then
  # ... (sin cambios)
```

Notas:
- Si `git grep` sale con 2 o más (por ejemplo, fuera de un repositorio git), el gate falla: no se da por limpio lo que no se ha escaneado. El mensaje es el mismo; el error de `git` sale en stderr.
- `set -e` corta en el primer módulo que falla.

**Comprobación**

```bash
cd .worktrees/19-checks-gate
export JAVA_HOME=~/Library/Java/JavaVirtualMachines/liberica-27.0.1.1
export MVN=$(echo ~/.m2/wrapper/dists/apache-maven-3.10.2-bin/*/apache-maven-3.10.2/bin/mvn)
.factory/bin/checks.sh; echo "rc=$?"                       # rc=0, 6 BUILD SUCCESS (CA1)
MVN=/no/existe .factory/bin/checks.sh; echo "rc=$?"        # Maven no encontrado, rc=1 (CA4)
FACTORY_CHECK_CMD=true .factory/bin/checks.sh; echo "rc=$?" # rc=0 (CA7)
```

## Paso 2 · CI

`.github/workflows/ci.yaml`: un job sin matriz.

```yaml
name: CI

on:
  pull_request:
  push:
    branches: [main]

jobs:
  verify:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with:
          distribution: liberica
          java-version: "27"
          cache: maven
      - run: .factory/bin/checks.sh
```

El nombre del job (`verify`) se mantiene. Si la protección de `main` exige los checks antiguos por módulo (`verify (config-server)`, ...), hay que cambiarlo a `verify` (lo hace un humano; #20).

**Comprobación**

```bash
grep -c matrix .github/workflows/ci.yaml   # 0 (CA6)
```

Y en la PR: el job `verify` en verde, con el escaneo y los 6 módulos en el log.

## Paso 3 · Evidencia: fallos provocados

Ficheros temporales en el worktree. Se borran al final; `git status` debe quedar solo con los cambios de los pasos 1 y 2. La clave falsa se crea con `printf` para que no aparezca literal en el repo.

```bash
# CA3: secreto falso sin seguimiento, falla antes de compilar
printf 'k=AKIA%s\n' ABCDEFGHIJKLMNOP > zz-secreto.txt
out=$(.factory/bin/checks.sh 2>&1); echo "rc=$?"   # rc=1
echo "$out"                                         # zz-secreto.txt y checks: posible secreto en el repo
grep -cE 'AKIA[0-9A-Z]{16}' <<<"$out"               # 0: el valor no sale en el log
# CA5: el mismo contenido en un fichero ignorado (*.log) no se lee
mv zz-secreto.txt zz-secreto.log
FACTORY_CHECK_CMD=true .factory/bin/checks.sh; echo "rc=$?"   # rc=0
rm zz-secreto.log

# CA2: compilación rota en un módulo
printf 'class Roto {' > source-service/src/main/java/Roto.java
.factory/bin/checks.sh; echo "rc=$?"     # BUILD FAILURE en source-service, rc!=0
rm source-service/src/main/java/Roto.java

git status --short                        # solo checks.sh, ci.yaml, AGENTS.md y esta spec
```

Antes del cambio, el mismo `.factory/bin/checks.sh` imprime `checks: stack no detectado; define FACTORY_CHECK_CMD` (rc=1): es el «antes» de `/evidence-driven-testing`.

**Comprobación:** las salidas coinciden con los comentarios y `git status` no muestra ficheros temporales.

## Paso 4 · AGENTS.md

En «Entorno», tras la línea del JDK y Maven:

```markdown
- Gate en local: `JAVA_HOME=<JDK 27> MVN=<ruta a mvn> .factory/bin/checks.sh`.
```

**Comprobación:** `grep -n 'MVN=' AGENTS.md` muestra la línea.

---

## Checklist final

- [ ] CA1: `checks.sh` en limpio, rc=0 y 6 módulos compilados.
- [ ] CA2: compilación rota, rc distinto de 0.
- [ ] CA3: clave `AKIA…` falsa sin seguimiento, rc=1 antes de compilar, sin su valor en la salida.
- [ ] CA4: sin Maven, mensaje claro y rc=1.
- [ ] CA5: un fichero ignorado no se escanea; el script no usa `grep -r` ni nombra el fichero de entorno local.
- [ ] CA6: CI sin matriz, job `verify` en verde.
- [ ] CA7: `FACTORY_CHECK_CMD` sigue funcionando.
- [ ] Ficheros temporales borrados.
- [ ] Aprobación humana (`.factory/bin/*` y CI).
- [ ] Arranque con `docker compose` y flujo con `dani` y `ana`: no aplica, el cambio no toca servicios. Se marca como no probado en la PR.

## Puntos a revisar (no verificados)

- Que la protección de rama de `main` no exija los nombres de check de la matriz antigua. Si los exige, las PR se quedan esperando hasta que un humano la cambie (#20).
- Que el runner `ubuntu-latest` siga trayendo `mvn` en el `PATH`. Lo usa el CI actual, pero no se ha comprobado con el script.
- Duración del CI con los 6 módulos en serie.
- CA2 con un test que falla (no solo con compilación rota): hoy los módulos no tienen tests. `verify` ejecuta Surefire, así que debería fallar igual.
