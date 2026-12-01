#!/bin/bash
# Bloquea cualquier herramienta cuya entrada mencione .env (salvo .env.example).
# shortcut: regex sobre el texto, no ve globs como `cat .e*`; subir a sandbox si hace falta.
input=$(cat)
if printf '%s' "$input" | jq -r '.tool_input | tostring' | sed 's/\.env\.example//g' \
  | grep -Eq '(^|[^A-Za-z0-9_])\.env([^A-Za-z0-9_]|$)'; then
  echo "Bloqueado: .env contiene secretos. Usa .env.example." >&2
  exit 2
fi
