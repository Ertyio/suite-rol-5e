---
id: ADR-0016
title: El conocimiento común de un PJ es una copia por fuente que el DM actualiza a mano, sin pendiente ni entrega
status: accepted         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-06
deciders: [propietario del proyecto]
related: [ADR-0009, ADR-0011, ADR-0015, US-027, spec-008]
---

# ADR-0016 — Conocimiento común: copia por PJ actualizada a mano

## Contexto

- ADR-0015 §4, §5 y §11 tratan el conocimiento común como las revelaciones:
  - el DM **asigna** un bloque a PJs, y las asignaciones, sus retiradas y los cambios de texto quedan
    **pendientes**;
  - una **entrega** ("Actualizar" en M1a, el inicio de cada sesión en M1b) convierte lo pendiente en
    **conocido**;
  - hacerse miembro de una organización **ofrece** asignar su bloque.
- Al preparar la spec 008 (doc 31, 2026-12-06), el propietario precisó otro modelo:
  - lo que sabe cada PJ y lo que tiene el DM son **dos versiones separadas**;
  - la versión del PJ solo cambia cuando el DM pulsa un botón: **nunca automáticamente**, tampoco al empezar
    una sesión;
  - que un PJ conozca una versión distinta del bloque actual es lo esperado;
  - no hay oferta al añadir un miembro, porque la ficha del PJ ya tiene el botón;
  - la vista de lo que sabe el PJ es secundaria y no compite con las demás pestañas.
- También decidió que **las clases y oficios los tienen PJs y PNJs**, en el campo "Roles", y que el conocimiento
  común **solo se aplica a los PJs**. ADR-0015 dejaba la clase u oficio sin más relación que su bloque.
- Por ADR-0011, una decisión cambiada necesita un ADR nuevo.

## Decisión

1. **Bloque y copia.** Una organización, una ubicación o una clase u oficio puede tener un **bloque** de
   conocimiento común, que el DM edita libremente y sin historial (como en ADR-0015 §4). Cada PJ puede guardar
   **una copia** del bloque de cada fuente: su texto y el momento en que se copió. (enmienda 2026-12-10, ADR-0017:
   un concepto del mundo también puede tener un bloque; se copia desde el diálogo de su bloque.)
2. **Actualizar es copiar.** Asignar y actualizar son el mismo gesto: el DM pulsa un botón y la copia del PJ pasa
   a ser el texto actual del bloque. No existen **pendiente** ni **entrega** para el conocimiento común, ni en
   M1a ni al empezar la sesión en M1b. Los botones son:
   - en la ficha del PJ, uno por cada organización y ubicación vinculada, que solo afecta a esa fuente;
   - en la ficha del PJ, uno junto a sus roles, para todas sus clases u oficios;
   - en el bloque de la fuente, uno que abre un diálogo para elegir los PJs, con los atajos "Todos" y "Los
     activos". Los atajos se convierten en PJs concretos en ese momento (ADR-0015 §6).
3. **Versiones separadas.** Cambiar, vaciar o quitar un bloque, o borrar su fuente, no toca ninguna copia, ni
   genera avisos. Cada copia se marca como **desactualizada** cuando difiere del bloque actual. Ese estado se
   calcula y no se guarda. Una copia solo desaparece cuando el DM la **quita** desde la ficha del PJ, o cuando se
   borra el PJ.
4. **Sin oferta por pertenencia.** Hacerse miembro de una organización o frecuentar una ubicación no ofrece ni
   asigna nada. Dejar de serlo no quita la copia. La pertenencia, las relaciones y las actitudes siguen sin crear
   conocimiento (ADR-0015 §6).
5. **Solo PJs.** El conocimiento común solo tienen copias los PJs. Los PNJs pueden tener clases u oficios, pero
   eso no les da conocimiento común (el conocimiento de PNJs sigue fuera, ADR-0015 §11).
6. **Clases y oficios con vínculo.** Un PJ o un PNJ **tiene** una clase u oficio mediante un vínculo de
   `features/links`, que se edita en el campo "Roles". Las copias, en cambio, siguen sin ser vínculos: son de
   `features/knowledge`, referencian por `EntityRef` y no aparecen como relación (ADR-0015 §8).
7. **Lo que no cambia de ADR-0015:** sin visibilidad (§1), las revelaciones con su pendiente, su entrega por
   sesión, el diario y los recuerdos (§3, §5 para revelaciones, §9, §10), los destinatarios concretos (§6), lo
   derivado no se guarda (§7) y el dueño `features/knowledge` (§8).

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **Copia por PJ actualizada a mano (elegida)** | El DM decide cuándo cambia lo que sabe cada PJ y para quién; sin estado pendiente que entender; vista secundaria | Sin entrega automática al empezar la sesión: el DM puede olvidar actualizar; las copias divergen a propósito |
| Pendiente y entrega por sesión (ADR-0015) | Una sola regla con las revelaciones; la sesión actualiza sola | El propietario no quiere actualizaciones automáticas; el pendiente obliga a una vista de primer nivel |
| Sin copia: el PJ ve siempre el bloque actual | Lo más simple | Un cambio del mundo reescribe lo que el PJ sabía; rompe la continuidad histórica |
| Oferta de asignar al añadir un miembro | Rapidez en el momento | Un diálogo más; el botón de la ficha del PJ ya da la misma rapidez (doc 31 Q06) |

## Consecuencias

- **Positivas:**
  - lo que sabe un PJ no cambia sin un gesto del DM;
  - el DM puede actualizar a un PJ y no a otro;
  - desaparece el estado pendiente del conocimiento común;
  - el modelo de datos es más simple (copias, sin asignaciones ni entregas).
- **Negativas / costes asumidos:**
  - la sesión de M1b no actualiza el conocimiento común; si el DM lo quiere al día, lo pulsa él;
  - el conocimiento común y las revelaciones tienen reglas de entrega distintas;
  - nace un tipo de vínculo nuevo para las clases u oficios.
- **Enmienda prevista (ADR-0011):** al aceptarse, ADR-0015 §4, §5 (en lo que toca al conocimiento común) y §11
  ("con 'Actualizar' como única entrega") se marcan como sustituidos por este ADR.
- **Qué cambia para los agentes:**
  - el conocimiento común no tiene estado pendiente ni entrega: no se añade un "pendiente" ni se actualiza al
    empezar una sesión;
  - una copia solo cambia por un botón del DM y solo desaparece al quitarla o al borrar el PJ;
  - ningún PNJ tiene copias.

## Supuestos introducidos por el agente

- La copia guarda el texto y el momento de la copia, pero no las versiones anteriores.
- El tipo del vínculo "tiene la clase u oficio" lo fija la spec 008.
- "Desactualizada" compara el texto de la copia con el bloque actual. Si la fuente ya no tiene bloque o ya no
  existe, la copia no se marca (doc 31, supuesto 11).

## Fuera de alcance

- Interfaz concreta, rutas y nombres de código: spec 008.
- Exportación e importación de bloques y copias: spec `portability`.
- Versión del jugador (M2), conocimiento de PNJs y otras fuentes (región, cultura, época). (enmienda 2026-12-10,
  ADR-0017: una cultura o una época puede ser un concepto del mundo, que sí es fuente.)
- Cambios en las revelaciones, el diario y los recuerdos recientes.

## Enmiendas

| Fecha | Cambio | Motivo | Origen |
|-------|--------|--------|--------|
| 2026-12-10 | Decisión, punto 1, y fuera de alcance: un concepto del mundo también puede tener un bloque, con las mismas reglas; su bloque se copia desde su propio diálogo, sin botón en la ficha del PJ | ADR-0017 (aceptado) añade esa fuente; el resto sigue vigente | ADR-0017; registrada según ADR-0011, punto 2 |
