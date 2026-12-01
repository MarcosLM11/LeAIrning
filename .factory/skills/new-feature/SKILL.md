---
name: new-feature
description: Aísla el trabajo en una rama y un git worktree nuevo para una issue. Usar al empezar cualquier tarea.
---
1. `git fetch && git worktree add .worktrees/<issue#>-<slug> -b feat/<issue#>-<slug> origin/main` (o `main` si no hay remoto).
2. `cd` al worktree. Todo el trabajo ocurre ahí, nunca en `main`.
3. Tras el merge: `git worktree remove .worktrees/<issue#>-<slug>` y borrar la rama.
