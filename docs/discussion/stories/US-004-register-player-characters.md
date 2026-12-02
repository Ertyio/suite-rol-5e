---
id: US-004
title: registrar los personajes jugadores de la party
status: draft            # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
product_features: [F02]
milestone: M1a
spec: null
features: []
created: 2026-12-02
---

# US-004 — Registrar los personajes jugadores de la party

## Historia

**Como** DM
**quiero** registrar los PJs con su jugador, una descripción breve, un retrato y sus vínculos narrativos
**para** tener a mano quién es cada personaje y conectar con ellos PNJs y secretos

## Contexto

El DM necesita recordar a los PJs como personajes de la historia (trasfondo, lazos, deudas), no sus
estadísticas, que ya están en sus hojas. Sus PJs son el punto de referencia de actitudes y conocimiento.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una campaña, cuando creo un PJ solo con el nombre "Kael", entonces se guarda y aparece en la party.
2. Dado el PJ Kael, cuando añado el nombre de su jugador, una descripción breve y vínculos en texto libre ("busca a su hermana desaparecida"), entonces se muestran en su ficha.
3. Dado que un PNJ tiene una actitud hacia Kael (US-007), cuando abro la ficha de Kael, entonces veo esa actitud en solo lectura, con un enlace al PNJ.
4. Dado la party, cuando la consulto, entonces veo todos los PJs con nombre, jugador y retrato si lo tienen.
5. Dado un PJ, cuando lo marco como "ya no forma parte de la party", entonces deja de aparecer en la party pero conserva su ficha y sus vínculos.

## Alcance

- Ficha de PJ: nombre (obligatorio), jugador, descripción breve, retrato (US-016), vínculos en texto libre.
- Vista de la party.
- Marcar un PJ como fuera de la party sin borrarlo.

## Fuera de alcance

- Clase, nivel, estadísticas u hoja de personaje (`roadmap.md` §4).
- Cuentas de jugador o acceso de jugadores (M2).
- Editar desde el PJ la actitud de un PNJ: se edita en el PNJ (US-007).

## Notas y preguntas abiertas

- "Vínculos en texto libre" del PJ son texto; si el DM quiere un vínculo real usa `@` (US-017) o una relación libre (US-018).
