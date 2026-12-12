---
id: ADR-0009
title: Grafo de entidades compartido mediante core/entity-graph, un almacén único de vínculos y el contrato EntityDescriber
status: accepted         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-03
deciders: [propietario del proyecto]
related: [ADR-0002, ADR-0010, US-009, US-012, US-017, US-019, US-020, US-021, US-022]
---

# ADR-0009 — Grafo de entidades y vínculos

## Contexto

- El valor del producto está en las **conexiones**: un PNJ frecuenta un lugar, una nota menciona a
  Elira, la búsqueda y la navegación lo encuentran todo, la exportación lo saca todo
  (`modules.md` §2-§4).
- ADR-0002 exige que **una funcionalidad nunca importe a otra** y fija una **lista cerrada** de
  módulos de `core` (`campaign`, `rules`, `ai-ports`, `feature-registry`); crear otro requiere un ADR.
- Desde M1a, todas las funcionalidades con entidades necesitan el mismo concepto de referencia a
  entidad, la misma visibilidad y los mismos tipos de vínculo: la regla de admisión de `core`
  ("dos o más funcionalidades lo usan") se cumple desde el primer día.
- Decidido por el propietario en la sesión técnica (preguntas T01, T02, T05, T07-T11).

## Decisión

1. **Nuevo módulo `core/entity-graph`**, que se añade a la lista cerrada de ADR-0002. Contiene
   **solo tipos y puertos**, sin persistencia ni lógica de negocio:
   - `EntityRef` (tipo de entidad + id) y `EntityType` (lista cerrada: PJ, PNJ, ubicación,
     organización, nota, imagen; crece con cada incremento).
   - `Visibility`: `GameMasterOnly` (por defecto) | `Party` | `Characters(refs de PJ)`. (enmienda
     2026-12-05, ADR-0015: se retira; ningún dato tiene visibilidad.)
   - `LinkKind`: relaciones del mundo (`FREQUENTS`, `MEMBER_OF`, `OPERATES_IN`,
     `ATTITUDE_TOWARDS`), `FREE_RELATION`, `PARTICIPATION` (M1b) y `MENTION`, con los tipos de
     origen y destino admitidos por cada una.
   - Contrato **`EntityDescriber`** (ver punto 4) y puerto **`TransactionRunner`** (punto 5).
2. **Un único almacén de vínculos** en `features/links`, para los cuatro tipos. Cada vínculo tiene
   id, tipo, origen, destino, atributos según el tipo (p. ej. valor y nota de una actitud; etiqueta
   y etiqueta inversa de una relación libre) y visibilidad (enmienda 2026-12-05, ADR-0015: los vínculos
   no tienen visibilidad). Las demás funcionalidades crean, leen
   y borran vínculos mediante **puertos propios** que el composition root conecta con los casos de
   uso de `links`. **Excepción:** la jerarquía de ubicaciones ("dentro de") vive en `locations`.
   (enmienda 2026-12-05, ADR-0015: segunda excepción, el conocimiento de los personajes vive en
   `features/knowledge` y no son vínculos.)
3. **Menciones:** los textos se guardan en Markdown con un token que lleva el id,
   `@[Nombre](entity:<uuid>)`.
   - Al mostrarse, el token se sustituye por el nombre **actual** de la entidad. (enmienda 2026-12-10, ADR-0018:
     salvo en una mención de texto propio, que muestra, exporta y deja al borrar la entidad el texto con que se
     escribió.)
   - Al guardar un texto, su funcionalidad pide a `links` sincronizar las menciones de ese texto.
   - Al borrar una entidad, los tokens que la apuntan se reescriben como texto plano con el último
     nombre (US-021).
   - Al exportar, los tokens se convierten en enlaces Markdown relativos (US-022).
4. **Contrato `EntityDescriber`**, que implementa **cada** funcionalidad dueña de entidades:
   - resumen: nombre, distintivo, tipo, retrato;
   - documento de búsqueda: campos de texto, indicando cuáles son secretos;
   - exportación e importación de sus entidades.
   
   El composition root registra una implementación por `EntityType` (Strategy + *registry*).
   `search`, `portability` y la navegación contextual **solo conocen el contrato**: una
   funcionalidad nueva se integra registrando su implementación, sin tocarlos. (enmienda 2026-12-11, ADR-0019:
   la implementación forma parte de una definición por tipo que reúne todo lo que la aplicación necesita del
   tipo; un registro con una línea por tipo la conecta, y nadie más ramifica por tipo.)
5. **Transacciones entre funcionalidades:** el puerto `TransactionRunner` lo implementa el adaptador
   de persistencia. El caso de uso que orquesta una acción que toca varias funcionalidades (crear un
   PNJ desde una ubicación, convertir una nota en entidad) envuelve sus llamadas en una transacción.
6. **Identificadores:** UUID v7 generados en el dominio. Una campaña importada conserva los ids de
   sus entidades y recibe un id de campaña nuevo.
7. **API REST:** recursos anidados en la campaña (`/api/campaigns/{campaignId}/npcs/{npcId}`);
   errores con Problem Details (RFC 9457, `application/problem+json`); OpenAPI **generado desde el
   código** y versionado en el repositorio; el cliente TypeScript del frontend se genera desde él.
8. **Módulos de `core` sin consumidores** (`rules`, `ai-ports`, `feature-registry`) no se crean
   hasta que una funcionalidad los necesite; siguen autorizados por ADR-0002.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **`core/entity-graph` solo con tipos y puertos + almacén único en `features/links` (elegida)** | Un solo sitio para navegación, grafo y exportación; las funcionalidades siguen sin conocerse; `core` sigue sin lógica | Un módulo más en `core`; `links` conoce los tipos de vínculo de todas las funcionalidades |
| Tipos compartidos dentro de `core/campaign` | Sin módulo nuevo | Mezcla dos responsabilidades en un módulo con API congelada |
| Sin tipos en `core`; cada funcionalidad traduce los suyos | `core` no crece | Duplicación y traducción en cada integración |
| Cada funcionalidad guarda los vínculos que edita | Datos cerca de quien los edita | Navegación y grafo deben reunir datos de muchas funcionalidades |
| Menciones guardadas aparte con su posición en el texto | Texto limpio | Frágil: cualquier edición desplaza las posiciones |
| Un puerto de lectura por funcionalidad en `search` y `portability` | Explícito | Cada funcionalidad nueva obliga a tocar ambos |
| Enteros autoincrementales + id público | Ids cortos | Dos identidades por entidad |

## Consecuencias

- **Positivas:** integrar una funcionalidad nueva consiste en registrar su `EntityDescriber` y sus
  tipos de vínculo; la visibilidad está en el modelo desde el primer día (enmienda 2026-12-05,
  ADR-0015: retirada); la exportación sin
  pérdidas es posible porque los ids y las menciones son estables.
- **Negativas / costes asumidos:** el composition root crece con el cableado de puertos; añadir un
  tipo de entidad o de vínculo es un cambio de `core` (tarea propia, aprobada por el propietario);
  renderizar un texto exige resolver los nombres de sus menciones.
- **Qué cambia para los agentes:**
  - `core/entity-graph` es `core`: no se toca desde tareas de `features/*`.
  - Ninguna funcionalidad guarda vínculos entre entidades de funcionalidades distintas fuera de
    `links` (enmienda 2026-12-05, ADR-0015: salvo el conocimiento de los personajes en `knowledge`); las menciones se escriben siempre con el token `@[Nombre](entity:<uuid>)`.
  - Toda funcionalidad con entidades implementa `EntityDescriber` y lo registra en `apps/api`. (enmienda
    2026-12-11, ADR-0019: como parte de su definición de tipo, registrada con una línea.)
  - Toda operación que escribe en varias funcionalidades usa `TransactionRunner`.

## Fuera de alcance

- Base de datos, librería de acceso y motor de búsqueda (ADR-0010).
- Historial narrativo (F26, spec de M1b) y jerarquía de mapas (spec de M1c).
- Librerías de frontend, inyección de dependencias y carpeta de datos (spec de M0).
- Sugerencias automáticas de vínculos o detección de menciones sin `@`.

## Enmiendas

| Fecha | Cambio | Motivo | Origen |
|-------|--------|--------|--------|
| 2026-12-05 | Decisión, puntos 1 y 2, y consecuencias: se retiran `Visibility` y la visibilidad de los vínculos; el conocimiento de los personajes es la segunda excepción al almacén único de vínculos | ADR-0015 (aceptado) sustituye esa parte de la decisión; el resto sigue vigente | ADR-0015; registrada según ADR-0011, punto 2 |
| 2026-12-10 | Decisión, punto 3: una mención puede tener texto propio, que se muestra en lugar del nombre actual, se exporta y queda como texto plano al borrar la entidad | ADR-0018 (aceptado) cambia esa parte de la decisión; el token con el id, la sincronización de menciones y el resto siguen vigentes | ADR-0018; registrada según ADR-0011, punto 2 |
| 2026-12-11 | Decisión, punto 4, y consecuencias: el `EntityDescriber` de cada tipo forma parte de una definición por tipo registrada con una línea; fuera de las definiciones y del registro no se ramifica por tipo | ADR-0019 (aceptado) amplía el punto 4 (Strategy + registro) a todo lo que se necesita de un tipo; el resto sigue vigente | ADR-0019; registrada según ADR-0011, punto 2 |
