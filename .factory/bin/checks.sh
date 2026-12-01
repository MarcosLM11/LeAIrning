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
  g=./gradlew; [[ -x $g ]] || g=gradle
  "$g" --no-daemon check
elif [[ -f package.json ]]; then
  npm ci && npm test
elif [[ -f pyproject.toml ]]; then
  pytest
elif [[ -f go.mod ]]; then
  go vet ./... && go test ./...
else
  echo "checks: stack no detectado; define FACTORY_CHECK_CMD" >&2; exit 1
fi
