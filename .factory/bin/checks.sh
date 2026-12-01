#!/usr/bin/env bash
# Gate determinista. Único fichero de la fábrica que conoce el stack.
# Override: FACTORY_CHECK_CMD="make test" factory/bin/checks.sh
set -euo pipefail
cd "$(dirname "$0")/../.."

# 1. Secretos (shortcut: regex mínimo, cambiar por gitleaks cuando haya presupuesto de tiempo)
if grep -rIEn --exclude-dir={.git,target,build,node_modules,.gradle,.worktrees} \
     'AKIA[0-9A-Z]{16}|-----BEGIN [A-Z ]*PRIVATE KEY-----' .; then
  echo "checks: posible secreto en el repo" >&2; exit 1
fi

# 2. Build + tests según stack detectado
if [[ -n "${FACTORY_CHECK_CMD:-}" ]]; then
  eval "$FACTORY_CHECK_CMD"
elif [[ -f pom.xml ]]; then
  mvn_bin=./mvnw; [[ -x $mvn_bin ]] || mvn_bin=mvn
  "$mvn_bin" -B -ntp verify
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
