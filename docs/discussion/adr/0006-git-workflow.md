---
id: ADR-0006
title: Flujo de git con main, worktrees por sesión, tags de checkpoint y Conventional Commits
status: accepted
superseded_by: null
date: 2026-12-02
deciders: [propietario del proyecto]
related: [ADR-0007]
---

# ADR-0006 — Flujo de git

## Contexto

- Varias sesiones orquestadoras y sus sub-agentes trabajan a la vez sobre el mismo repositorio.
- Hacen falta puntos de control claros para la revisión humana y de IA.
- De momento solo hay repositorio local. (enmienda 2026-12-03, ADR-0012: desde esa fecha existe un
  remoto en GitHub.)

## Decisión

1. **Rama principal:** `main`. Solo recibe merges de ramas de sesión revisadas.
2. **Ramas de sesión:** `spec/<NNN-slug>` (fases de una spec) o `phase/<slug>`
   (investigación, aceptación de requisitos, fases intermedias). Cada una en su
   **worktree**: `<repo>-worktrees/<rama con / sustituido por ->`.
3. **Ramas de sub-agente:** `task/<NNN-slug|slug>/<nn-slug>`, en su propio worktree,
   creadas desde la rama de sesión y fusionadas de vuelta en ella.
4. **Tags de checkpoint** anotados: `cp/<NNN-slug|slug>/<checkpoint>`, con checkpoints
   `research-done`, `requirements-accepted`, `spec-approved`, `plan-approved`,
   `build-done`, `review-passed`, `merged`. Versiones: `vMAJOR.MINOR.PATCH`.
5. **Conventional Commits** en inglés: `type(scope): subject`, con referencia a spec y
   tarea en el pie (`Refs: spec-003 T02`).
6. Todo lo anterior se hace mediante `scripts/branch.sh` y `scripts/tag.sh`.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| Ramas en un único directorio | Simple | Las sesiones paralelas se cambian los archivos entre sí |
| Worktrees por sesión y tarea (elegida) | Aislamiento real del directorio de trabajo | Más disco; hay que limpiar worktrees fusionados |

## Consecuencias

- **Positivas:** `git diff cp/X/plan-approved cp/X/build-done` muestra exactamente lo
  construido en una fase; historial legible y trazable a specs.
- **Negativas / costes asumidos:** disciplina de limpieza (`scripts/branch.sh remove`).
- **Qué cambia para los agentes:** nunca crear ramas, worktrees ni tags a mano.

## Fuera de alcance

- Repositorio remoto, pull requests y CI: los trata ADR-0012 (enmienda 2026-12-03, ADR-0012); los
  pull requests, ADR-0014 (enmienda 2026-12-03, ADR-0014).
- Firma de commits: la decide ADR-0014 (enmienda 2026-12-03, ADR-0014).

## Enmiendas

| Fecha | Cambio | Motivo | Origen |
|-------|--------|--------|--------|
| 2026-12-03 | Contexto: se indica que ya existe un remoto. Fuera de alcance: remoto, pull requests y CI remiten a ADR-0012 | Referencia al ADR que trata lo que este dejó fuera; la decisión no cambia | Petición del propietario (pregunta M20 de la sesión de M0); registrada según ADR-0011. ADR-0012 está `proposed`: si se rechaza, esta enmienda se revierte |
| 2026-12-03 | Fuera de alcance: pull requests y firma de commits remiten a ADR-0014 | Referencia al ADR aceptado que decide lo que este dejó fuera; la decisión no cambia | ADR-0014; registrada según ADR-0011 |
