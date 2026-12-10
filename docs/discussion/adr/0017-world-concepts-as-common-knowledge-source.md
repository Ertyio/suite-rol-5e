---
id: ADR-0017
title: Un concepto del mundo puede ser fuente de conocimiento común, con las reglas de ADR-0016
status: accepted         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-10
deciders: [propietario del proyecto]
related: [ADR-0011, ADR-0015, ADR-0016, US-035]
---

# ADR-0017 — Conceptos del mundo como fuente de conocimiento común

## Contexto

- ADR-0015 §4 y ADR-0016 §1 enumeran las fuentes de conocimiento común: "una organización, una ubicación o una
  clase u oficio puede tener un bloque".
- El propietario decidió el 2026-12-10 cerrar M1a con una entidad nueva, el **concepto del mundo**: idiomas,
  culturas, pueblos, doctrinas, materiales, tradiciones, historia… Puede tener un bloque de conocimiento común "con el
  comportamiento actual de copia manual a PJs y aviso de desactualización: sin concesión automática por relación, rol
  o pertenencia" (doc 49 §3.1 del propietario).
- El roadmap (§4) tenía como idea sin hito "más fuentes de conocimiento común (región, cultura, época)". La región ya
  es una ubicación; la cultura y la época pasan a ser conceptos.
- Por ADR-0011, añadir una fuente cambia una parte de la decisión. El propietario eligió un ADR nuevo solo para los
  conceptos (doc 51, Q6 A y C1: "Me parece bien un ADR nuevo").

## Decisión

1. **Cuatro fuentes.** Una organización, una ubicación, una clase u oficio o un **concepto del mundo** puede tener
   un bloque de conocimiento común. Los objetos no lo tienen.
2. **Mismas reglas de ADR-0016:**
   - una copia por PJ y por fuente;
   - actualizar es copiar;
   - las versiones van separadas y una copia distinta del bloque se marca "desactualizada";
   - solo los PJs tienen copias;
   - no se ofrece ni se asigna nada por pertenencia o por relación.
3. **Dónde se copia.** El bloque de un concepto se copia desde su propio diálogo, que elige PJs con los atajos
   "Todos" y "Los activos". La ficha del PJ no tiene botón por concepto, porque no existe un vínculo tipado de PJ a
   concepto. Una relación libre entre un PJ y un concepto no ofrece ni asigna nada (ADR-0015 §6).
4. **Borrar un concepto** borra su bloque y no toca las copias (ADR-0016 §3).
5. Añadir cualquier otra fuente sigue necesitando un ADR (ADR-0011).

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **ADR nuevo solo para los conceptos (elegida)** | La lista de fuentes sigue cerrada y cada ampliación deja rastro | Un ADR más por cada fuente futura |
| ADR que permite ampliar las fuentes en una spec aprobada | Sin ADR la próxima vez | La regla deja de estar en un ADR; la elección del propietario fue la otra |
| Conceptos sin bloque (su saber, en informaciones que se revelan en M1b) | Sin cambio de ADR | La cultura o el idioma de un PJ es saber de fondo, no una revelación; no existiría en M1a |

## Consecuencias

- **Positivas:**
  - la cultura, el idioma, el pueblo o una doctrina pueden dar saber de fondo a un PJ;
  - el mecanismo es el mismo que ya conoce el DM;
  - se cubre en parte la idea del roadmap §4.
- **Negativas / costes asumidos:**
  - hay un tipo de fuente más en la sección "Lo que sabe" del PJ;
  - desde la ficha del PJ no hay atajo para los conceptos.
- **Qué cambia para los agentes:**
  - al aceptarse, ADR-0015 §4 y ADR-0016 §1 reciben una enmienda que remite a este ADR (aprobada por el propietario
    y en su propio commit);
  - `features/knowledge` admite el concepto como fuente;
  - lo implementa la spec de conceptos del mundo.

## Supuestos introducidos por el agente

El propietario los aceptó con el ADR el 2026-12-10.

- Sin botón en la ficha del PJ para los conceptos (doc 51, H11, propuesta del agente).
- Borrar un concepto se comporta como borrar cualquier otra fuente (ADR-0016 §3), por coherencia.

## Fuera de alcance

- El límite de longitud del bloque (lo fija la spec de conceptos; el propietario eligió 20 000 caracteres, doc 51 Q8).
- Las revelaciones y el conocimiento de los PNJs.
- Un vínculo tipado "conoce" o "habla" de PJ a concepto: el doc 49 no lo crea; se usa una relación libre.
