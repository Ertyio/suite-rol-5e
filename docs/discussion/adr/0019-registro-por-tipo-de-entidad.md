---
id: ADR-0019
title: Cada tipo de entidad se integra con una definición propia que se registra en una línea, y nadie más ramifica por tipo
status: accepted         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-11
deciders: [propietario del proyecto]
related: [ADR-0002, ADR-0009, ADR-0011, ADR-0015, spec-015]
---

# ADR-0019 — Registro por tipo de entidad

## Contexto

- ADR-0009 (punto 4) ya quería que una funcionalidad nueva se integrara "registrando su `EntityDescriber`, sin
  tocar" `search` ni `portability`. Para el resumen, la búsqueda y la exportación se cumple; para el resto no.
- La auditoría de proceso (doc 15 §6) y el inventario del 2026-12-11 (`docs/initial-drafts/54-…`) miden lo que
  cuesta hoy un tipo nuevo. Al añadir `WORLD_CONCEPT` (spec 014) se tocaron unos 17 ficheros de código del propio
  tipo y unos 43 fuera de él: `apps/api` 4, `adapters/rest` 10, `knowledge`, `links` y `portability` 3 cada uno,
  `core` 2 y el web 14.
- Las ramas por tipo están repartidas:
  - `apps/api`: 4 listas a mano (recuentos, describers, dueños de la exportación, repositorios a reconstruir),
    7 bloques de cableado casi iguales y 2 `when` sobre `EntityType` (leer y reescribir textos con menciones).
  - `adapters/rest`: el `when` de búsqueda y el DTO de contenidos de campaña con un campo por tipo.
  - `portability`: `PackageFolder` y `FormatSample`; `knowledge`: `BLOCK_SOURCE_TYPES`; `links`: matrices de tipos
    que repiten las de `LinkKind`.
  - Web: unos 60 puntos en unos 25 ficheros (`switch` de rutas, colores, insignias, etiquetas, diálogos de
    creación), sin registro común; el tipo se escribe de cinco formas distintas.
- Algunos olvidos no los ve el compilador: el web abre la ficha de una ubicación para un tipo que no conoce, y la
  exportación del conocimiento devuelve vacío por su `else`. Los describers ausentes solo los detectan dos tests.
- El propietario decidió (P7, `process-audit.md` §5) hacer una spec propia antes de `objects`, con un ADR nuevo y
  no una enmienda de ADR-0009, y que la spec cubra backend y web (opción a, 2026-12-11).

## Decisión

1. **Una definición por tipo.** Cada funcionalidad dueña de un tipo de entidad aporta **una definición de tipo**:
   un objeto que reúne todo lo que el resto de la aplicación necesita saber de ese tipo. Incluye su
   `EntityDescriber` (resumen, documento de búsqueda, exportación) y además:
   - los textos que admiten menciones: leerlos y reescribirlos;
   - el recuento de sus entidades;
   - lo que se reconstruye al importar;
   - los datos del tipo que otras funcionalidades usan: su carpeta y su nombre en el paquete exportado, y si puede
     tener bloque de conocimiento común.

   El contrato vive en `core/entity-graph` (no en `core/feature-registry`, que es para activar funcionalidades).
   Está hecho de interfaces pequeñas, para que cada consumidor dependa solo de la parte que usa.
2. **Un registro.** El composition root (`apps/api`) construye un registro con las definiciones, **una línea por
   tipo**. Al arrancar comprueba que cada valor de `EntityType` tiene exactamente una definición, y si no, la
   aplicación no arranca. Los consumidores (`search`, `portability`, `knowledge`, `links`, `adapters/rest` y la
   resolución de menciones en `apps/api`) consultan el registro en lugar de ramificar por tipo.
3. **El cableado de cada tipo va en su fichero.** El montaje de los casos de uso de un tipo pasa de los bloques de
   `Composition.kt` a un fichero de cableado por tipo en `apps/api`. `Composition.kt` solo lo llama.
4. **`EntityType` sigue siendo una lista cerrada en `core`.** Añadir un tipo sigue siendo un cambio de `core`
   (ADR-0009, consecuencias), pero se reduce a una entrada nueva en el enum.
5. **Fuera del enum no se ramifica por tipo.** No se añaden `when`, `if`, listas ni mapas sobre `EntityType` fuera
   de las definiciones y del registro. Quedan exentas las reglas que pertenecen a un tipo concreto de vínculo o de
   conocimiento: la jerarquía de ubicaciones, que solo un PJ tenga copias de conocimiento, que solo un PJ o un PNJ
   tengan clase. Esas reglas siguen en su funcionalidad. Una regla de arquitectura (Konsist) lo comprueba donde
   pueda.
6. **Web, mismo principio.** Hay un registro de tipos de entidad en el web: una entrada por tipo, que su carpeta de
   funcionalidad aporta, con ruta de la ficha, etiqueta, color, insignia y diálogo de creación si lo tiene. Las
   vistas genéricas (búsqueda, menciones, relaciones, selectores, «Mencionado en») lo consultan en lugar de tener su
   propio `switch`. El nombre del tipo en el web es el de la API (`NPC`, `WORLD_CONCEPT`…); las demás formas se
   derivan de la entrada. Un tipo sin entrada es un error de compilación de TypeScript, no un valor por defecto.
7. **Sin cambios de comportamiento.** El DM no nota nada. Los datos, la base de datos y el formato de exportación no
   cambian. La API REST solo cambia si la spec lo justifica para quitar un campo por tipo, y el cambio se recoge en
   el OpenAPI generado.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **Definición por tipo + registro en `apps/api` y en el web; `EntityType` cerrado (elegida)** | Un tipo nuevo toca su módulo, una entrada en el enum, una línea de registro, su migración y sus pantallas; los olvidos se detectan al arrancar o al compilar | Un contrato más en `core`; refactorizar unos 60 sitios del web y unos 25 del backend sin cambiar comportamiento |
| Dejarlo como está, con una lista de comprobación para tipos nuevos | Sin trabajo ahora | El coste se repite en cada tipo (`objects` y los de M1b); los olvidos silenciosos siguen |
| Ampliar `EntityDescriber` con todo lo nuevo | Un solo contrato, sin nombres nuevos | Una interfaz grande que cada funcionalidad implementa entera; los consumidores dependen de más de lo que usan |
| `EntityType` abierto (clave de texto que registra cada funcionalidad) | Un tipo nuevo no toca `core` | Se pierde la lista cerrada de ADR-0009 y la comprobación del compilador; los tipos guardados por nombre en la base de datos dependen de un registro en tiempo de ejecución |
| Núcleo genérico de "entidad simple" (P11) | Tipos nuevos casi sin código | Cambia el modelo, no solo el cableado; el propietario lo dejó para la revisión de fin de M1a |
| Solo backend ahora, web en otra spec | Spec más pequeña | El web es la mitad de la dispersión; `objects` la pagaría entera |

## Consecuencias

- **Positivas:**
  - Añadir un tipo (empezando por `objects`) toca su módulo de funcionalidad, una entrada en `EntityType`, una
    línea en cada registro (backend y web), su migración y sus pantallas.
  - Un tipo sin definición impide arrancar la aplicación o compilar el web, en vez de fallar en silencio.
  - Los agentes ya no necesitan "buscar con grep `CHARACTER_CLASS`" para encontrar dónde tocar.
- **Negativas / costes asumidos:**
  - Una spec de refactorización sin valor visible para el DM. Toda la suite (aceptación, e2e, web) es la red de
    seguridad.
  - El contrato de `core/entity-graph` crece. Cambiarlo después es un cambio de `core`.
  - Las reglas exentas (punto 5) siguen ramificando por tipo. Es intencionado: son reglas de dominio, no cableado.
- **Qué cambia para los agentes** (pasa a `CLAUDE.md` al aceptarse):
  - "Toda funcionalidad con entidades implementa `EntityDescriber` y lo registra en `apps/api`" pasa a ser "aporta
    su definición de tipo y la registra con una línea en `apps/api` y otra en el registro del web".
  - No se añaden `when`/`if`/listas sobre `EntityType` fuera de las definiciones y del registro, salvo las reglas
    exentas del punto 5.
- **Relación con ADR-0009:** amplía su punto 4 (Strategy + registro) sin cambiar el resto. Al aceptarse se añade
  una fila en `## Enmiendas` de ADR-0009 que remite a este ADR (ADR-0011, punto 2).

## Supuestos introducidos por el agente

- El contenido concreto de la definición (punto 1) sale del inventario. La lista exacta, los nombres de las
  interfaces y su reparto los fija la spec 015.
- La comprobación al arrancar (punto 2) y el error de compilación en el web (punto 6) como forma de detectar
  olvidos.
- Las reglas exentas del punto 5 son ejemplos del inventario. La spec da la lista cerrada.
- La regla de Konsist del punto 5 depende de lo que Konsist pueda expresar; si no puede, queda como regla de
  revisión.
- Usar el nombre de la API (`NPC`, `WORLD_CONCEPT`) como forma única del tipo en el web.
- Que la API REST pueda cambiar la forma de un DTO (punto 7), por ejemplo los contenidos de campaña como mapa por
  tipo, si la spec lo justifica.
- Los pasos de aceptación (`Kind`, `Labels`) son código de test: la spec decide si también usan el registro.

## Fuera de alcance

- El núcleo genérico de "entidad simple" (P11, revisión de fin de M1a) y la propia spec `objects`.
- Cambiar qué tipos de vínculo existen o qué tipos admite cada uno (`LinkKind`); como mucho, `links` deja de
  repetir esa matriz y la lee de `LinkKind`.
- Activar o desactivar funcionalidades en tiempo de ejecución (`core/feature-registry`).
- Cargar tipos como plugins o en tiempo de ejecución: el registro es estático y se monta en el composition root.
- Cambios de base de datos, del formato de exportación o de cualquier comportamiento visible.
