---
id: ADR-0015
title: Lo que saben los personajes son revelaciones y conocimiento común entregados por sesión, y ningún dato tiene visibilidad
status: accepted         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-05
deciders: [propietario del proyecto]
related: [ADR-0002, ADR-0009, ADR-0010, ADR-0011, US-004, US-011, US-012, US-018, US-027, US-028, US-030, US-031, US-032]
---

# ADR-0015 — Revelaciones, conocimiento común y entrega por sesión

## Contexto

- ADR-0009 §1 creó `Visibility` (`GameMasterOnly` | `Party` | `Characters`) y su §2 dio visibilidad a cada
  vínculo. `modules.md` la aplicaba a partes secretas, notas, vínculos, acontecimientos y asuntos
  pendientes, y la perspectiva de un personaje (F19) mostraba "lo que sabe la party más lo que sabe el PJ".
- El propietario aprobó el 2026-12-05 una visión de producto sobre el conocimiento narrativo (preguntas
  K02, K03, K07, K08 y K09 de su análisis) y la precisó después. Sus principios no caben en un atributo
  editable:
  - **Conocimiento individual:** unirse a un grupo no enseña sus secretos, dejarlo no los hace olvidar y
    reunirse no los comparte. El nivel `Party` transmite conocimiento por pertenencia.
  - **Continuidad histórica:** lo revelado a un personaje no se reescribe al cambiar el mundo. Con un
    atributo, cambiar el texto o la visibilidad cambia también lo que el personaje "supo".
- El propietario distingue tres cosas:
  - **La ficha del PJ** (su trasfondo) es información del DM, como cualquier ficha. No es conocimiento
    registrado, y partes de ella se pueden revelar a otros personajes.
  - **El conocimiento común** es saber de fondo que se recibe en bloques, desde una organización, una
    ubicación o una clase u oficio. El DM lo edita libremente; cambiar el mundo no lo toca ni genera avisos.
  - **Las revelaciones** son datos concretos comunicados a un personaje, aunque sea antes de la sesión 1.
    Van a su diario cronológico y no se reescriben.
- Las dos pestañas del PJ (conocimiento común y diario) **se actualizan al empezar cada sesión**, o a mano
  con un botón; nunca automáticamente entre sesiones. Cada una tiene dos versiones: la que ve el DM, que
  incluye lo pendiente, y la que ve el jugador, solo con lo confirmado como conocido.
- Las relaciones son solo del DM (si un PJ conoce una relación, el DM la registra como información) y la
  parte secreta de una ficha es una salvaguarda de lectura, no una marca de quién la conoce.
- Estado del código: `Visibility` existe en `core/entity-graph`, `Link` la guarda y la migración 2 creó las
  columnas `visibility` y `visibility_characters` de `link`. Solo se usa el valor por defecto, no hay
  interfaz y no hay datos reales.

## Decisión

1. **Sin visibilidad.** Ninguna entidad, campo ni vínculo tiene visibilidad: todo el contenido de la campaña
   es del DM. Se retiran `Visibility` de `core/entity-graph` y el atributo de `Link`; una migración nueva
   elimina las dos columnas de `link` (ADR-0010: las migraciones existentes no se editan).
2. **Dos tipos de conocimiento.** Lo que sabe un personaje se registra como **revelaciones** o como
   **conocimiento común**. La ficha de un personaje no es conocimiento de nadie hasta que se revela.
3. **Revelaciones.** Cada revelación crea un registro por destinatario con: destinatario (un personaje,
   `EntityRef`), fuente (una información, o la parte secreta de una entidad), **copia del texto
   revelado**, momento del registro, id de la revelación y la sesión en que ocurrió, si la hay.
   - La copia **nunca se edita**. Rectificar es hacer otra revelación.
   - Cambiar o borrar la fuente no cambia los registros ni genera avisos: conservan su copia y la
     referencia a la fuente aunque ya no exista. Borrar un personaje borra sus registros.
   - El DM puede **retirar** un registro mientras el destinatario no lo haya visto. En M1 ningún jugador ve
     nada, así que siempre puede; M2 define qué es "visto".
4. **Conocimiento común.** Un **bloque** es un texto de conocimiento común que pertenece a una
   organización, una ubicación o una clase u oficio. El DM lo **asigna** a personajes concretos y edita su
   texto libremente, sin historial. Hacerse miembro de una organización solo hace que la app ofrezca
   asignar su bloque; el DM confirma. Dejar la organización no quita la asignación. (enmienda 2026-12-06,
   ADR-0016: cada PJ guarda una copia del bloque que el DM actualiza a mano; sin oferta al hacerse miembro.)
   (enmienda 2026-12-10, ADR-0017: un concepto del mundo también puede tener un bloque.)
5. **Pendiente, entrega y conocido.** Lo nuevo (revelaciones, asignaciones, cambios de texto de un
   bloque) queda **pendiente** hasta su **entrega**, al empezar cada sesión (M1b) o cuando el DM pulsa
   "Actualizar"; entonces pasa a **conocido**. Cada pestaña del personaje (diario y conocimiento común)
   tiene una **versión del DM**, con lo conocido y, aparte, lo pendiente, y una **versión del jugador**
   (M2), solo con lo conocido:
   - Una revelación queda pendiente hasta la siguiente entrega. La hecha antes de la sesión 1 se entrega
     al empezar la sesión 1. El diario la sitúa en la sesión en que ocurrió, aunque se registre más tarde.
   - El conocimiento común conocido es una copia del texto de cada bloque asignado. Cada entrega la
     sustituye por el texto actual; las asignaciones nuevas o quitadas y los cambios de texto quedan
     pendientes hasta entonces. (enmienda 2026-12-06, ADR-0016: el conocimiento común no tiene pendiente
     ni entrega; este punto sigue vigente para las revelaciones y el diario.)
6. **Destinatarios concretos.** Revelaciones y asignaciones apuntan a personajes concretos. "Los PJs
   activos" (y en M1b "los participantes") son atajos que se convierten en personajes concretos en ese
   momento: nada apunta a un grupo. La pertenencia a organizaciones, las relaciones, las actitudes y la
   participación nunca crean conocimiento por sí solas.
7. **Lo derivado no se guarda.** En una información o una parte secreta, "Conocido por …" (revelaciones
   entregadas), "Pendiente para …" (aún sin entregar) y "Solo el DM" (ninguna entregada) se calculan a
   partir de los registros; lo mismo los personajes a los que está asignado un bloque. Que no haya registro no significa que el personaje no lo sepa: la app nunca
   afirma desconocimiento.
8. **Dueño: `features/knowledge`.** Un módulo nuevo es dueño de las revelaciones, los bloques y sus
   asignaciones, las entregas, el diario del PJ y los recuerdos recientes. Nada de esto son **vínculos**:
   no tiene `LinkKind`, no aparece como relación en la navegación contextual ni en el grafo y referencia
   entidades solo por `EntityRef`. Es la segunda excepción a la regla de ADR-0009 §2 ("los vínculos entre
   funcionalidades viven en `links`"), junto a la jerarquía de ubicaciones. `knowledge` obtiene textos y
   nombres mediante puertos propios que conecta `apps/api` (ADR-0002) y usa `TransactionRunner` cuando una
   acción escribe en varias funcionalidades (p. ej. crear la información de una revelación parcial y
   revelarla).
9. **Revelación parcial.** Es una información nueva, relacionada con la original y revelada a quien
   corresponda; la original no cambia. El vínculo entre las dos vive en `links`; su tipo lo fija la spec.
10. **Recuerdos recientes.** Son una vista del diario ordenada por cuándo le llegó algo al personaje, no por
    cuándo ocurrió: lo entregado al empezar la sesión y los recuerdos que el DM destaca. Destacar un
    recuerdo no cambia su registro.
11. **Por fases y sin rehacer.** El conocimiento común llega en M1a, con "Actualizar" como única entrega
    hasta que haya sesiones (enmienda 2026-12-06, ADR-0016: sin entrega; copias actualizadas a mano, también
    en M1b). Revelaciones, diario y recuerdos recientes llegan en M1b. Los registros admiten
    añadir después, con migraciones aditivas, el acontecimiento de origen y los estados de M2. El
    conocimiento de PNJs (futuro) tiene otras reglas (el DM lo edita libremente) y no se decide aquí.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **Revelaciones y conocimiento común en `features/knowledge`, entregados por sesión, sin visibilidad (elegida)** | Cumple conocimiento individual y continuidad histórica sin atar al DM en el saber de fondo; "quién lo sabe" se deriva; vínculos y grafo sin visibilidad | Copias de texto a propósito; dos reglas distintas; segunda excepción a la regla de vínculos; un módulo más |
| Mantener `Visibility` en M1a y migrar en M1b | Nada que cambiar ahora | Dos modelos; "la party" no se traduce a personajes concretos sin inventar datos |
| `Visibility` sin nivel `Party`, con historial de cambios | Cambio pequeño | Si cambia el texto, el PJ "sabría" el nuevo: no cumple la continuidad histórica |
| Conocimiento común con las reglas del diario (copia fija y aviso de fuente cambiada) | Una sola regla | El propietario lo descartó: el saber de fondo se edita libremente (K03) y cambiar el mundo no genera avisos |
| Mostrar los cambios al momento, sin entrega | Sin estado pendiente | El propietario quiere que las pestañas cambien al empezar la sesión; el DM no distinguiría lo dicho de lo preparado |
| Registros y asignaciones como tipos de vínculo en `features/links` | Sin excepción a ADR-0009; borrado en cascada y exportación ya resueltos | `links` cargaría copias de texto, entregas y reglas de solo añadir; la fuente puede ser parte de una ficha; la navegación tendría que excluirlos |

## Consecuencias

- **Positivas:** ni un grupo, ni una relación, ni un cambio del mundo filtran conocimiento; el DM prepara
  entre sesiones sin que el PJ "sepa" lo preparado; el conocimiento se consulta por personaje y por fuente;
  vínculos y grafo quedan solo del DM; en M2 cada jugador ve la versión del jugador de su PJ.
- **Negativas / costes asumidos:** el texto se duplica por diseño; hay un estado pendiente que el DM debe
  entender; en M1a, sin sesiones, entregar exige pulsar "Actualizar"; `apps/api` cablea puertos nuevos;
  exportación e importación (US-022, US-023) incluyen bloques, asignaciones y registros; el borrado de
  personajes, organizaciones, ubicaciones y clases u oficios (US-021) avisa a `knowledge`.
- **Enmienda prevista:** al aceptarse, ADR-0009 §1 (`Visibility`) y §2 (visibilidad de los vínculos) se
  marcan como sustituidos por este ADR (ADR-0011).
- **Qué cambia para los agentes:**
  - Ningún dato lleva visibilidad; no se reintroduce `Visibility` ni un campo equivalente.
  - El conocimiento solo se escribe y se lee a través de `features/knowledge`; un grupo nunca es destinatario.
  - La copia de una revelación nunca se edita: corregir es retirar o revelar otra vez.
  - La versión del jugador solo muestra lo conocido; la del DM separa lo pendiente. Ninguna muestra el
    estado en vivo de las fichas.
  - `CLAUDE.md`: la regla de vínculos gana la excepción de `features/knowledge`.

## Supuestos introducidos por el agente

- La fuente de una revelación puede ser una información o la parte secreta completa de una entidad.
- Dueño en un módulo nuevo `features/knowledge`, cuyos datos no son vínculos (alternativa de `links`
  descartada por mí por las razones de la tabla).
- Un registro por destinatario, con un id de revelación común a todos los de la misma acción.
- Cada organización, ubicación o clase u oficio tiene como mucho un bloque de conocimiento común.
- "Clase u oficio" es una entidad ligera (nombre y bloque, sin reglas de juego); en qué módulo vive se
  decide en la spec de conocimiento común.
- La entrega de conocimiento común no guarda las versiones anteriores del bloque.
- Quitar una asignación queda pendiente hasta la siguiente entrega, como cualquier cambio.
- "Actualizar" entrega todo lo pendiente del personaje; la spec decide si también existe para todos los
  PJs a la vez.
- "Pendiente para …" en la información o la parte secreta mientras una revelación no se ha entregado.
- Borrar un personaje borra sus registros y asignaciones; borrar la fuente de una revelación, no. Borrar
  una organización, ubicación o clase u oficio borra su bloque y sus asignaciones, con aviso (US-021).
- La retirada de `Visibility` y la migración que elimina las columnas se hacen en la spec 005, que ya
  tiene permiso para cambiar `core/entity-graph`.

## Fuera de alcance

- Mensajes de lo aprendido por un acontecimiento, participantes y entrega a quién (todos los PJs o solo
  los participantes) (specs de M1b).
- Qué ve cada jugador, "visto", retirada en M2, eliminación por el jugador y separación efectiva de accesos
  (M2, con su propio ADR).
- Conocimiento de PNJs, buscador del diario y relevancia contextual (sin fase).
- Interfaz, tipo de vínculo de la revelación parcial y formato de exportación (specs).

## Enmiendas

| Fecha | Cambio | Motivo | Origen |
|-------|--------|--------|--------|
| 2026-12-06 | Decisión, puntos 4, 5 (en lo que toca al conocimiento común) y 11: el conocimiento común es una copia por PJ que el DM actualiza a mano, sin pendiente, entrega ni oferta al hacerse miembro | ADR-0016 (aceptado) sustituye esa parte de la decisión; revelaciones, diario y el resto siguen vigentes | ADR-0016; registrada según ADR-0011, punto 2 |
| 2026-12-10 | Decisión, punto 4: un concepto del mundo también puede tener un bloque de conocimiento común | ADR-0017 (aceptado) añade esa fuente con las reglas de ADR-0016; el resto sigue vigente | ADR-0017; registrada según ADR-0011, punto 2 |
