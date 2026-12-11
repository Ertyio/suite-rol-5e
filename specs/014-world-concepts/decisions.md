# Spec 014 — Owner's decisions and DM walkthrough

> Companion of `spec.md`, for the owner's review, the orchestrator's traceability (plan §8), the reviewer and the
> test-writer of the walkthrough's `@ui` scenarios. Implementers do not need it: the FRs and the `.feature` files
> carry everything they build. English, with the owner's answers and the UI texts quoted in Spanish (ADR-0007).

## Owner's decisions → requirements

Doc 49 (the owner's M1a closure document, 2026-12-10) is the reference on its topics: "el documento 49 es el más
actual en cuanto a las cuestiones de diseño en él planteadas". Doc 51 was answered in its §9 and in chat on
2026-12-10; ADR-0017 was accepted the same day. Stories US-035 and US-037 (merged in PR #22) carry them.

| Source and answer (quoted) | FR(s) |
|----------------------------|-------|
| Doc 49 §2: "Conceptos del mundo — Nueva entidad propia, acotada semánticamente, con **tipos libres múltiples**" | FR-001, FR-003 |
| Doc 49 §2: "crear **dos secciones independientes** en la barra lateral, «Conceptos del mundo» y «Objetos», siguiendo el patrón de las secciones existentes" | FR-002 |
| Doc 49 §3.1: "Nombre obligatorio; distintivo cuando se requiera para distinguir homónimos del mismo tipo de entidad, según el comportamiento común actual" | FR-001 |
| Doc 49 §3.1: "Tipos libres múltiples, con sugerencias basadas en los ya usados en la campaña" | FR-003 |
| Doc 49 §3.1: "Descripción Markdown opcional; parte secreta opcional" | FR-004 |
| Doc 49 §3.1: "Bloque de **conocimiento común** opcional, con el comportamiento actual de copia manual a PJs y aviso de desactualización: **sin concesión automática por relación, rol o pertenencia**"; ADR-0017 §1-§4 (accepted) | FR-009-FR-012 |
| Doc 49 §3.1: "Relaciones libres con otras entidades, referencias `@`, bloque «Mencionada en», búsqueda y navegación habituales" and "sin introducir campos especiales por cada tipo elegido" | FR-005-FR-008 |
| Doc 49 §3.1: "No introducir «Conjuros», «Criaturas», «Religión», «Nación», «Era», «Cultura» o «Idioma» como entidades especializadas en M1a" | §3 Out of scope |
| Doc 49 §5.1: "Una Información debe poder señalar como tema **todas las fichas de entidad narrativa**" (objects come with spec 015) | FR-013, FR-014 |
| Doc 49 §5.2: "Incluir nuevos tipos en selección y navegación de menciones `@`, «Mencionada en», historial/retorno de fichas y cálculo de impacto de borrado" | FR-006, FR-007, FR-008 |
| Doc 49 §3.3: "**Añadir descripción Markdown opcional**, independiente del bloque de conocimiento común" | FR-015 |
| Doc 49 §3.3: "`Es especialización de` entre entidades de Clase u oficio, con inversa `Tiene como especialización`"; "**Permitir más de un padre**"; "**Impedir autorrelaciones y ciclos** directos o indirectos"; "**No heredar automáticamente** conocimiento común, roles, descripciones ni propiedades" | FR-016-FR-020 |
| Doc 49 §9.5, escenario 3 (multiespecialización sin ciclos) | FR-016-FR-019; walkthrough 3 |
| Doc 49 §9.5, escenario 5 (conocimiento común sin propagación) | FR-010, FR-011; walkthrough 2 |
| Doc 49 §6 and §9.4: "El contrato oficial importa/exporta Conceptos […] especializaciones y referencias"; "Una campaña antigua sin los nuevos campos sigue siendo válida" | FR-021-FR-025 |
| Doc 51 Q6 / C1: "Seguir recomendación" / "Me parece bien un ADR nuevo" (ADR-0017, accepted with its assumptions: no button per concept on the PC's sheet; deleting a concept behaves like deleting any other source) | FR-010, FR-011, FR-008 |
| Doc 51 Q8: "Seguir recomendación" (20 000 characters, in the concepts spec); doc 50 L02: "deberíamos aumentar el límite para ese campo" | FR-012 |
| Doc 51 Q7: "Sí, seguir recomendación" (spec order: 014 `world-concepts` holds concepts, "Trata de", class description and specialization, format v2, block limit) | §2 Scope |
| Review finding 1 (2026-12-11): "Ajustar la spec (Recomendado)" (the relation dialog does not offer "es especialización de" for a cycle-closing pair; the reason is shown in the class-sheet selectors) | FR-017 |
| Review finding 5 (2026-12-11): "La recomendada, pero apúntalo para la revisión al final de M1a" (keep the first spelling used among variants of a type) | FR-003 |
| CodeRabbit review of PR #23 (2026-12-11): "Sigo la recomendación" (fix the items new in this spec as T06; note the text length after mention rewriting for the end-of-M1a review) | T06 (no FR change) |

No two answers clash. Doc 49 §5.1 lists objects among the targets of "Trata de"; objects do not exist until spec 015,
which adds them there (§3).

## DM walkthrough

The campaign is "La Costa Rota" (Puerto Gris, Elira the smith, the PCs Kael and Mira, both active).

1. **"La Lengua de las Mareas"** (US-035-1, -2, -3, -5, -6). The game master opens "Conceptos del mundo" in the side
   bar: "Todavía no hay conceptos. Crea el primero." They press "Nuevo concepto", write "Lengua de las Mareas" and press "Crear": the sheet
   opens. In "Tipos" they type nothing and see the suggestions "idioma", "cultura", "pueblo"…; they pick "idioma",
   then type "tradición" and pick it. In "Descripción" they write "La hablan los pescadores de @" and pick "Puerto
   Gris". In "Conocimiento común" they write "Los marineros de la costa la usan para cantar las mareas." They press
   "Actualizar conocimiento común" under the block, press "Los activos" (Kael and Mira get checked) and "Actualizar":
   the block reads "Asignado a 2 PJs". They open Kael's sheet: at the end of "Ficha", "Conocimiento común (1)" has a
   tab "Lengua de las Mareas" with the badge "Concepto". Back on Puerto Gris's sheet, "Mencionada en" lists "Lengua
   de las Mareas · descripción". In "Información" they create "La lengua ya no se habla en la costa", press
   "Vincular a…", type "lengua" and pick "Lengua de las Mareas · Concepto": the concept's sheet now lists the item
   under "Información".
2. **"Una relación libre no enseña nada"** (US-035-3, -4; doc 49 escenario 5). In "Relaciones" the game master creates
   "Mira — habla → Lengua de las Mareas" with no category. Mira's "Conocimiento común" still has only her copy from
   case 1, and nothing new appears. Then they edit the concept's block to "Los marineros de la costa la usan para
   cantar las mareas y contar los muertos." Mira's tab "Lengua de las Mareas" keeps the old text and shows
   "Desactualizado"; under the block, the drop-down of "Asignado a 2 PJs" shows Kael and Mira "Desactualizado".
3. **"El Forjador de ecos"** (US-037-1 … -4; doc 49 escenario 3). In "Clases y oficios" the classes "Herrero",
   "Grabador" and "Forjador de ecos" exist; Elira has "Herrero" in her roles and Kael has "Forjador de ecos".
   "Herrero" has a common-knowledge block. On "Forjador de ecos" the game master writes in "Descripción" "Herreros
   que templan el metal con canciones". Under "Es especialización de" they press "Añadir…", pick "Herrero", press
   "Añadir…" again and pick "Grabador": both are listed. They open "Herrero": "Especializaciones" lists "Forjador de
   ecos". Under "Es especialización de" they press "Añadir…" and type "forj": "Forjador de ecos" appears greyed out
   with "Crearía un ciclo: Forjador de ecos ya es especialización de Herrero" and cannot be picked. In "Relaciones",
   filtering by "Herrero", the row "Herrero — tiene como especialización → Forjador de ecos" shows the typed chip.
   Kael's sheet shows only "Forjador de ecos" in his roles, and "Actualizar conocimiento común" next to the roles is
   disabled: Forjador de ecos has no block, and nothing comes from Herrero.
