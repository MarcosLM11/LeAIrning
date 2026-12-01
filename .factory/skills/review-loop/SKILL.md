---
name: review-loop
description: Bucle de corrección con el revisor IA de la PR (Greptile). Usar tras abrir la PR.
---
Máx. 3 rondas:
1. Espera el comentario del revisor: `gh pr view --comments` / `gh api repos/{owner}/{repo}/pulls/<n>/comments`.
2. Clasifica con `docs/review-rules.md`. Corrige solo los **bloqueantes**.
3. `../..`, push, el revisor re-revisa.
4. Sin bloqueantes → pide revisión humana. Tras 3 rondas con bloqueantes → etiqueta `needs-human` y para.
