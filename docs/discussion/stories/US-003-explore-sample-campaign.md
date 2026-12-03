---
id: US-003
title: explorar la campaña de ejemplo
status: ready            # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
product_features: [F13]
milestone: M1a
spec: null
features: []
created: 2026-12-02
---

# US-003 — Explorar la campaña de ejemplo

## Historia

**Como** DM
**quiero** abrir una campaña de ejemplo ya rellena
**para** entender cómo se conectan PNJs, lugares, organizaciones, notas y secretos antes de usar la app con mi campaña

## Contexto

Es más fácil aprender viendo un mundo pequeño y conectado que leyendo ayuda. La campaña de ejemplo
se basa en el recorrido de Elira (`introduction.md` §6) y crecerá con cada incremento.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado que no tengo la campaña de ejemplo, cuando la pido, entonces se crea como una campaña más, con un nombre que indica que es de ejemplo.
2. Dado la campaña de ejemplo de M1a, entonces contiene al menos: Puerto Gris dentro de una región; Elira con rol, motivaciones, parte secreta y actitud hacia un PJ; una organización con miembros; dos PJs; una nota con menciones `@`; una nota con la plantilla "Rumor/creencia"; y una relación libre.
3. Dado la campaña de ejemplo, cuando busco "Elira", entonces la encuentro y desde su ficha navego a Puerto Gris y a su organización.
4. Dado la campaña de ejemplo, cuando la modifico o la elimino, entonces mis demás campañas no cambian.
5. Dado que ya tengo una campaña de ejemplo, cuando pido otra, entonces se crea una copia nueva sin tocar la existente.

## Alcance

- Contenido de ejemplo de M1a, en español, original y sin material con copyright (ADR-0003).
- Se crea bajo demanda; no aparece automáticamente.
- Incluye un elemento que ilustra cada paso de los primeros pasos (US-002), al que se puede llegar directamente.

## Fuera de alcance

- Contenido de sesiones, diario, escenas, mapas o grafo: se añadirá en M1b-M1d.
- Traducción del ejemplo a otros idiomas.

## Notas y preguntas abiertas

- El contenido de ejemplo es material de producto: se redacta y revisa como parte de la spec, no lo inventa un sub-agente.
