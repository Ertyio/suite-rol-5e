---
id: ADR-0014
title: Commits firmados con SSH e integración en main solo mediante pull requests con merge commit, impuestos por un ruleset
status: accepted         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-03
deciders: [propietario del proyecto]
related: [ADR-0006, ADR-0012, ADR-0013, spec-001]
---

# ADR-0014 — Firma de commits y pull requests

## Contexto

- ADR-0006 integra las ramas de sesión en `main` con un merge fast-forward local y deja la firma de
  commits fuera de alcance. ADR-0012 (punto 4) mantiene ese merge local "sin pull requests
  obligatorios" y deja que comprobar el CI sea disciplina, no una barrera.
- El repositorio es público (ADR-0013) y forma parte del portfolio del propietario, que quiere
  trabajar como en un equipo profesional: revisión en pull requests y autoría verificable.
- El propietario ya firma con SSH en Windows (clave registrada en GitHub como *Signing key*); en WSL
  no hay firma configurada. Los agentes hacen commits sin poder escribir una passphrase.
- GitHub no permite aprobar un pull request propio, y los que abre la sesión orquestadora salen a
  nombre del propietario.
- Decidido por el propietario en la sesión de M0 (preguntas G01-G09).

## Decisión

1. **Firma:** todos los commits y tags anotados se firman con **SSH** (`gpg.format = ssh`,
   `commit.gpgsign` y `tag.gpgsign`). En WSL se usa una **clave propia de esa máquina**, con
   passphrase, cargada en un ssh-agent mediante `keychain`; su parte pública está registrada en
   GitHub como *Signing key*. Si la clave no está cargada, el commit falla: nunca se desactiva la firma.
2. **Pull requests:** una rama de sesión (`spec/*`, `phase/*`) llega a `main` **solo** mediante un
   pull request. La sesión orquestadora lo abre como **borrador** al subir la rama (con `gh`, GitHub
   CLI), lo describe con la plantilla del repositorio y lo marca listo para revisar al terminar. Las
   ramas `task/*` siguen integrándose en local en su rama de sesión, sin pull request.
3. **Revisión y merge:** el propietario revisa en el pull request y **fusiona él**; fusionar es su
   aprobación (0 aprobaciones obligatorias). Ningún agente fusiona ni aprueba pull requests. La
   revisión del agente `reviewer` se enlaza en la descripción.
4. **Método de merge:** solo **merge commit**, que conserva los commits de cada tarea y deja los tags
   `cp/*` en la historia de `main`. El tag `cp/<scope>/merged` se crea sobre el commit de merge.
5. **Ruleset de `main`**, sin *bypass*: impedir borrado y *push* forzado; exigir pull request
   (0 aprobaciones, solo merge commit); exigir commits firmados; exigir el check del CI cuando exista
   (sin obligar a que la rama esté al día con `main`). La rama se borra en GitHub al fusionar.
6. **Commits sin firmar anteriores:** los que ya están en `main` se quedan como están; las ramas de
   sesión abiertas se vuelven a firmar con un rebase antes de su pull request (se suben con
   `--force-with-lease`) y sus tags `cp/*` se recrean sobre los commits firmados antes de subirse.

Este ADR sustituye el punto 4 de ADR-0012 (merge local fast-forward sin pull requests) y decide la
firma de commits, que ADR-0006 dejó fuera de alcance.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **Pull requests + merge commit + firma SSH + ruleset sin bypass (elegida)** | Flujo profesional; GitHub impone CI, firma y revisión; tags `cp/*` en la historia | Más pasos por sesión; el ruleset también te limita a ti |
| Merge local fast-forward (ADR-0006/0012) | Simple, ya funcionaba | Nada lo impone; no se aprende el flujo habitual en empresas |
| Squash merge | Historia de `main` muy limpia | Los tags `cp/*` quedan fuera de la historia de `main` |
| Rebase merge | Historia lineal | Incompatible con exigir commits firmados por el autor |
| Cuenta de GitHub aparte para los agentes | Aprobaciones formales | Otra cuenta y otro token que custodiar |
| Copiar la clave de Windows a WSL / clave sin passphrase | Menos pasos | Misma clave privada en dos sitios / cualquiera con acceso a WSL firma por ti |

## Consecuencias

- **Positivas:** cada integración en `main` tiene un pull request con descripción, CI y revisión; la
  autoría de cada commit es verificable (*Verified*); las reglas se cumplen aunque alguien se equivoque.
- **Negativas / costes asumidos:** hay que cargar la clave en el agente tras cada arranque de WSL;
  reescribir las ramas de sesión abiertas una vez; `gh` es una herramienta más que mantener
  autenticada.
- **Qué cambia para los agentes:**
  - No desactivar nunca la firma (`--no-gpg-sign`, `commit.gpgsign=false`); si falla, avisar.
  - La sesión orquestadora abre y actualiza pull requests; nunca los fusiona ni los aprueba.
  - *Push* forzado solo en ramas de sesión propias, con `--force-with-lease`, y avisando; nunca en `main`.
  - Después de que el propietario fusione: actualizar `main` local y quitar la rama con `scripts/branch.sh remove`.

## Supuestos introducidos por el agente

Confirmados por el propietario el 2026-12-03.

- Que el `ssh-keygen` de Windows no sirve desde WSL para firmar (no probado).
- Que GitHub no admite *rebase merge* con firma obligatoria ni la aprobación de pull requests propios
  (según el conocimiento del agente, no verificado hoy).
- Nombre de la clave (`~/.ssh/id_ed25519_signing`) y el subcomando `scripts/branch.sh pr` (spec 001).
- El primer pull request (el README, `phase/public-readme`) se abre con `gh` directamente, porque
  `scripts/branch.sh pr` llega con la spec 001.

## Fuera de alcance

- Revisores externos, `CODEOWNERS` y aprobaciones obligatorias.
- Firma de los commits que GitHub crea por su cuenta (merge commits: los firma GitHub).
- Contribuciones desde forks (proceso propio cuando haga falta).
- Publicación de versiones (`v*`) y sus notas.
