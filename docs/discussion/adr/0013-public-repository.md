---
id: ADR-0013
title: El repositorio se publica ya en GitHub, con escaneo de secretos en local, en el CI y en GitHub
status: proposed         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-03
deciders: [propietario del proyecto]
related: [ADR-0006, ADR-0008, ADR-0012, spec-001]
---

# ADR-0013 — Repositorio público

## Contexto

- ADR-0012 dejó el remoto **privado** "hasta que el propietario decida publicarlo (decisión aparte)".
  Esa decisión cambia una parte de ADR-0012, así que necesita un ADR propio (ADR-0011).
- El proyecto es de código abierto (AGPL-3.0, ADR-0008) y formará parte del portfolio del
  propietario: se iba a publicar de todos modos.
- Publicar ahora permite pedir la **licencia gratuita de ArcMutate para código abierto** (mutation
  testing que entiende Kotlin, spec 001) y quita el límite de minutos de CI de los repositorios
  privados.
- Revisión del historial (2026-12-03): ningún secreto. Los documentos personales (`docs/didactic/`,
  `docs/initial-drafts/`, `docs/handoffs/`) nunca se han versionado. Los commits llevan el email del
  autor.
- Al ser público, un secreto subido por error queda expuesto aunque se borre después: la regla de
  "nunca subir secretos" (ADR-0012) pasa a ser crítica y debe comprobarse automáticamente.
- Decidido por el propietario en la sesión de M0 (spec 001, pregunta abierta 3).

## Decisión

1. **El repositorio `origin` se hace público** en cuanto este ADR se acepte y se cumplan las
   condiciones previas (punto 2). Sustituye al punto 1 de ADR-0012 en lo que se refiere a la
   visibilidad; el resto de ADR-0012 sigue vigente.
2. **Condiciones previas** (las cumple el propietario en GitHub, con ayuda del agente):
   - decidir qué email figura como autor de los commits (ver Supuestos);
   - activar en GitHub el **escaneo de secretos** y la **protección de push** (rechaza un push que
     contenga un secreto reconocible).
3. **Escaneo de secretos en tres capas:**
   - **Local:** el hook `pre-commit` (spec 001) ejecuta **gitleaks** sobre lo preparado.
   - **CI:** cada ejecución escanea los commits nuevos con gitleaks.
   - **GitHub:** escaneo de secretos y protección de push (punto 2).
4. **El CI no expone secretos a código ajeno:** los workflows no usan `pull_request_target`; los
   pull requests desde forks se ejecutan sin secretos, y los pasos que los necesitan (p. ej. la
   licencia de ArcMutate) se omiten en ellos.
5. Los documentos personales siguen fuera del repositorio (`.gitignore`), igual que hasta ahora.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **Publicar ya, con escaneo de secretos en tres capas (elegida)** | Licencia de ArcMutate; CI sin límite de minutos; el historial del portfolio empieza desde el principio | Cualquier error se ve en público; exige disciplina con los secretos desde hoy |
| Publicar al terminar el MVP | Se publica algo usable | Sin ArcMutate durante todo el MVP; límite de minutos de CI |
| Publicar solo una copia sin historial | Oculta el proceso | Se pierde el valor del historial (metodología, ADRs) en el portfolio |

## Consecuencias

- **Positivas:** mutation testing fiable en Kotlin; CI sin límite de minutos para repositorios
  públicos (según las condiciones actuales de GitHub); la protección de ramas pasa a estar disponible
  si algún día se quiere; el proceso (specs, ADRs, revisiones) forma parte del portfolio.
- **Negativas / costes asumidos:** todo lo que se sube es público y permanente; hace falta un
  `README.md` presentable; puede llegar actividad externa (issues, forks) que hay que gestionar o
  desactivar.
- **Qué cambia para los agentes:**
  - Antes de cada commit, el hook ejecuta gitleaks; un fallo **nunca** se salta con `--no-verify`:
    se quita el secreto y se avisa al propietario.
  - Nunca se escriben en el repositorio claves, tokens, licencias, datos personales ni rutas de la
    máquina del propietario.
  - Los workflows de CI no usan `pull_request_target` ni exponen secretos a forks.

## Supuestos introducidos por el agente

- **Email de los commits:** hoy los 18 commits llevan el email personal del autor. Opciones: dejarlo
  (el portfolio lo hace público igualmente), o usar a partir de ahora el email `noreply` de GitHub y,
  si se quiere ocultar también el pasado, reescribir el historial **antes** de publicar (cambia todos
  los hashes y obliga a un *push* forzado; ahora es barato, después no). Decide el propietario.
- gitleaks (licencia MIT) como herramienta de escaneo local y en el CI.
- Que los repositorios públicos no tienen límite de minutos en los runners estándar de GitHub
  Actions y que el escaneo de secretos y la protección de push son gratuitos en ellos: condiciones
  actuales de GitHub según el agente, sin comprobar hoy.
- Que hace falta un `README.md` presentable (se añade a la spec 001).

## Fuera de alcance

- Contenido del `README.md` (spec 001).
- Política de contribuciones externas más allá de ADR-0008 (`CONTRIBUTING.md`, plantillas de issues,
  código de conducta).
- Publicación de versiones e instaladores.
- Activar o desactivar issues, discusiones o wiki de GitHub.
