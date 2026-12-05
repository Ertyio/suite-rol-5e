---
id: US-001
title: gestionar mis campañas
status: done             # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F01]
milestone: M1a
spec: "004"
features: []
created: 2026-12-02
---

# US-001 — Gestionar mis campañas

## Historia

**Como** DM
**quiero** crear, abrir, renombrar y eliminar campañas
**para** mantener separadas las historias que dirijo y entrar directamente en la que toca preparar

## Contexto

Un DM suele llevar una campaña principal y alguna corta o de prueba. Hoy las separa en carpetas,
cuadernos o wikis distintas. Todo lo que registre en la app pertenece a una campaña.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado que no tengo campañas, cuando creo una con el nombre "La Costa Rota", entonces aparece en mi lista de campañas y puedo abrirla.
2. Dado que tengo varias campañas, cuando abro la lista, entonces las veo ordenadas por la fecha de último uso, la más reciente primero.
3. Dado que abro una campaña, cuando creo cualquier elemento (PNJ, ubicación, información…), entonces pertenece solo a esa campaña y no aparece en las demás.
4. Dado una campaña, cuando cambio su nombre, entonces el nuevo nombre se ve en la lista y dentro de la campaña.
5. Dado una campaña con contenido, cuando pido eliminarla, entonces la app me indica cuántos elementos contiene y solo la elimina si confirmo escribiendo su nombre.
6. Dado que intento crear una campaña sin nombre, entonces la app no la crea y me indica que el nombre es obligatorio.
7. Dado que ya existe la campaña "La Costa Rota", cuando creo otra o renombro una con ese nombre, entonces la app no lo permite y me indica que ya existe una campaña con ese nombre.

## Alcance

- Nombre obligatorio y único; descripción breve opcional.
- Lista de campañas, apertura, renombrado y eliminación con confirmación.
- Separación total del contenido entre campañas.

## Fuera de alcance

- Compartir mundo o entidades entre campañas (ver `roadmap.md` §5).
- Archivar campañas (mejora futura, `roadmap.md` §5).
- Papelera de recuperación (mejora futura, `roadmap.md` §5).
- Duplicar una campaña (se puede hacer exportando e importando, US-022 y US-023).
- Varios DMs o cuentas de usuario.

## Notas y preguntas abiertas

- Ninguna.
