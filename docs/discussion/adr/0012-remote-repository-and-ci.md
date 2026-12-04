---
id: ADR-0012
title: Repositorio remoto privado en GitHub, CI con GitHub Actions y merge local fast-forward con el CI en verde
status: accepted         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-03
deciders: [propietario del proyecto]
related: [ADR-0001, ADR-0006, ADR-0008, spec-001]
---

# ADR-0012 — Repositorio remoto y CI

## Contexto

- ADR-0006 dejó fuera de alcance "repositorio remoto, pull requests y CI", para un ADR propio.
- Desde el 2026-12-03 existe el remoto `origin` en GitHub (`Ertyio/suite-rol-5e`), privado.
- La spec 001 (M0) crea `scripts/setup.sh` y `scripts/test.sh`: por primera vez hay algo que un CI
  puede ejecutar. CLAUDE.md exige verificar el trabajo con los scripts, no con informes.
- El propietario revisa cada rama de sesión en su worktree y pide el merge fast-forward (ADR-0006).
- En un repositorio privado del plan gratuito de GitHub no hay protección de ramas, y los minutos de
  GitHub Actions son limitados.
- Decidido por el propietario en la sesión de M0 (pregunta M20).

## Decisión

1. **Remoto:** `origin` en GitHub, **privado** hasta que el propietario decida publicarlo (decisión
   aparte). (enmienda 2026-12-03, ADR-0013: el propietario decidió publicarlo; la visibilidad la rige
   ADR-0013.) Nunca se suben secretos, tampoco en commits antiguos: al publicar, todo el historial
   será visible.
2. **Qué se sube:** `main`, las ramas de sesión (`spec/*`, `phase/*`) y los tags (`cp/*`, `v*`).
   Las ramas de sub-agente (`task/*`) se quedan locales.
3. **CI con GitHub Actions:**
   - en cada *push* de una rama subida: `scripts/setup.sh`, `scripts/test.sh` (nivel rápido) y
     `scripts/test.sh e2e`; (enmienda 2026-12-04: si toda la rama, comparada con su base común con
     `main`, solo cambia documentación —`docs/**`, `specs/**`, los `.md` de la raíz y
     `.github/pull_request_template.md`—, el job `build` ejecuta solo `scripts/check-docs.sh` y
     `scripts/check-spdx.sh`; en `main`, o ante cualquier duda, se ejecuta todo.)
   - cada noche y a mano: `scripts/test.sh mutation` (informe, no bloquea);
   - el CI solo llama a los scripts del repositorio, nunca a Gradle o npm directamente, para que lo
     que pasa en local pase igual en el CI.
4. **Merge:** sigue siendo **local y fast-forward** (ADR-0006), y solo cuando el propietario ha
   revisado la rama **y** el CI está en verde en su último commit. Después se suben `main` y los tags.
   Los pull requests no son obligatorios. (enmienda 2026-12-03, ADR-0014: sustituido; la integración
   en `main` se hace mediante pull requests que fusiona el propietario.)
5. **Secretos del CI** (p. ej. una clave de licencia de una herramienta): solo como *secrets* de
   GitHub Actions, nunca en el repositorio.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **CI en cada push y merge local con el CI en verde (elegida)** | Mantiene la revisión en el worktree; el CI verifica cada rama antes del merge | Que el CI esté en verde lo comprueba una persona, no lo impone GitHub |
| Pull request por rama de sesión, CI obligatorio y merge desde GitHub | Registro de la revisión; GitHub impone el CI | Cambia la forma de revisar; la imposición exige plan de pago en repos privados; requiere `gh` o la web |
| CI solo en `main` | Menos minutos de CI | Los fallos se descubren después del merge |
| Sin CI (solo `scripts/test.sh` en local) | Sin coste | El entorno local oculta dependencias de la máquina |
| Otro proveedor (GitLab CI, CI propio) | Independencia de GitHub | El remoto ya está en GitHub; otra cuenta y otro servicio |

## Consecuencias

- **Positivas:** copia de seguridad fuera del portátil; cada rama de sesión se verifica en una
  máquina limpia; el historial queda listo para publicarse cuando se decida.
- **Negativas / costes asumidos:** minutos de CI limitados en el plan gratuito (vigilar el consumo
  de e2e y mutation); comprobar el CI antes de fusionar es disciplina, no una barrera técnica.
- **Qué cambia para los agentes:**
  - Solo la sesión orquestadora sube ramas y tags; los sub-agentes nunca hacen *push*.
  - `main` solo se sube después de un merge pedido por el propietario.
  - Ningún fichero con secretos entra en el repositorio; los del CI van en *secrets* de GitHub.

## Supuestos introducidos por el agente

Confirmados por el propietario el 2026-12-03.

- Que las ramas `task/*` no se suban y que solo la sesión orquestadora haga *push*.
- El reparto de niveles entre el CI de cada *push* (rápido + e2e) y el nocturno (mutation).
- El propietario comprueba el estado del CI en la web de GitHub; la CLI `gh` no está instalada y no
  se exige.
- Que el repositorio es privado se dedujo de que la API pública de GitHub devuelve 404.

## Fuera de alcance

- Publicar el repositorio (hacerlo público) y su momento.
- Protección de ramas, revisiones obligatorias y pull requests.
- Publicación de versiones, instaladores y artefactos de distribución.
- Actualización automática de dependencias (Dependabot, Renovate).
- Firma de commits (ADR-0006).

## Enmiendas

| Fecha | Cambio | Motivo | Origen |
|-------|--------|--------|--------|
| 2026-12-03 | Decisión, punto 1: la visibilidad del remoto remite a ADR-0013 | ADR-0013 (aceptado) cambia esa parte de la decisión; el resto sigue vigente | ADR-0013; registrada según ADR-0011, punto 2 |
| 2026-12-03 | Decisión, punto 4: el merge local sin pull requests remite a ADR-0014 | ADR-0014 (aceptado) sustituye ese punto; el resto sigue vigente | ADR-0014; registrada según ADR-0011, punto 2 |
| 2026-12-04 | Decisión, punto 3: camino rápido para ramas que solo cambian documentación | Ahorra ~6 minutos por PR de documentación sin dejar código sin verificar (se compara toda la rama con `main`) | Propietario, pregunta P04 (opción B) de `docs/initial-drafts/20-ci-docs-fast-path-questions.md`; spec 002 |
