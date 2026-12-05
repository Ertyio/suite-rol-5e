---
id: US-004
title: registrar los personajes jugadores de la campaña
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F02]
milestone: M1a
spec: "005"
features: []
created: 2026-12-02
---

# US-004 — Registrar los personajes jugadores de la campaña

## Historia

**Como** DM
**quiero** registrar los PJs con su jugador, una descripción breve, un retrato y sus vínculos narrativos
**para** tener a mano quién es cada personaje y conectar con ellos PNJs y secretos

## Contexto

El DM necesita recordar a los PJs como personajes de la historia (trasfondo, lazos, deudas), no sus
estadísticas, que ya están en sus hojas. Sus PJs son el punto de referencia de actitudes y conocimiento.
A lo largo de una campaña algunos PJs se retiran o se apartan, pero conservan su valor narrativo por lo
que vivieron y por sus relaciones.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una campaña, cuando creo un PJ solo con el nombre "Kael", entonces se guarda y aparece entre los PJs activos.
2. Dado el PJ Kael, cuando añado el nombre de su jugador, una descripción breve y vínculos en texto libre ("busca a su hermana desaparecida"), entonces se muestran en su ficha.
3. Dado que un PNJ tiene una actitud hacia Kael (US-007), cuando abro la ficha de Kael, entonces veo esa actitud en solo lectura, con un enlace al PNJ.
4. Dado varios PJs, cuando consulto la sección de PJs, entonces veo primero los activos, con nombre, jugador y retrato si lo tienen, y después los inactivos en un grupo plegado.
5. Dado un PJ, cuando lo marco como inactivo, entonces pasa al grupo de inactivos y conserva su ficha y sus vínculos.
6. Dado un PJ inactivo, cuando lo marco como activo, entonces vuelve a la lista de activos.
7. Dado Kael con actitudes de varios PNJs y miembro de dos organizaciones, cuando abro su ficha, entonces veo esas relaciones agrupadas en pestañas por tipo ("PNJs", "Organizaciones"), cada una plegable, sin que llenen la ficha.
8. Dado la actitud de Elira hacia Kael, cuando la destaco, entonces aparece en la pestaña "Destacadas", que es la que muestra la ficha de Kael al abrirla; al quitar el destacado, deja de aparecer.

## Alcance

- Ficha de PJ: nombre (obligatorio), jugador, descripción breve, retrato (US-016), vínculos en texto libre.
- Sección de PJs: activos primero, inactivos en un grupo plegado.
- Marcar un PJ como activo o inactivo sin borrarlo. Estar activo no es pertenecer a una party.
- Relaciones del PJ en pestañas por tipo, plegables, y una pestaña "Destacadas", la que se abre por
  defecto, con las relaciones que el DM elige libremente para verlas de un vistazo durante la sesión.

## Fuera de alcance

- Clase con reglas, nivel, estadísticas u hoja de personaje (`roadmap.md` §4); la clase u oficio sin reglas solo aporta conocimiento común (US-027).
- Cuentas de jugador o acceso de jugadores (M2).
- Editar desde el PJ la actitud de un PNJ: se edita en el PNJ (US-007).
- Party dinámica o grupos de PJs; participantes de cada sesión (M1b).
- Lo que sabe el PJ: conocimiento común (US-027) y diario (US-031).

## Notas y preguntas abiertas

- "Vínculos en texto libre" del PJ son texto; si el DM quiere un vínculo real usa `@` (US-017) o una relación libre (US-018).
- Activo / inactivo sustituye a "en la party / fuera de la party" (decisión del propietario, 2026-12-05; pregunta Q04 de la spec 005).
- Criterios 7 y 8: decisión del propietario (2026-12-05) al revisar la spec 005, para que la ficha del PJ no se sature.

## Supuestos introducidos por el agente

- Un PJ inactivo se puede volver a marcar como activo (criterio 6).
