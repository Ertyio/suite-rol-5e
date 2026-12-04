# Módulos y modelo funcional del MVP

> Qué hace cada funcionalidad del MVP y cómo se conecta con las demás. Es la fuente para
> escribir historias y specs: una spec no amplía lo que aquí se describe sin cambiar antes este
> documento. Nombres en código: `glossary.md`. Incremento de cada funcionalidad: `roadmap.md`.
>
> La columna "Módulo" del catálogo agrupa funcionalidades por responsabilidad de producto. El
> reparto en módulos de **código** está en §5 (ADR-0002, ADR-0009, ADR-0010).

## 1. Catálogo

| Id | Funcionalidad | Módulo | Incremento |
|----|---------------|--------|------------|
| F01 | Campañas | Campaña | M1a |
| F02 | Personajes jugadores (mínimos) | Mundo | M1a |
| F03 | PNJs | Mundo | M1a |
| F04 | Captura rápida | Sesión | M1b |
| F05 | Ubicaciones | Mundo | M1a |
| F06 | Organizaciones | Mundo | M1a |
| F07 | Notas | Notas | M1a |
| F08 | Imágenes de la campaña | Recursos | M1a |
| F09 | Búsqueda y navegación contextual | Búsqueda | M1a |
| F10 | Visibilidad | Transversal | M1a |
| F11 | Vínculos y menciones `@` | Transversal | M1a |
| F12 | Exportación e importación Markdown | Portabilidad | M1a |
| F13 | Primeros pasos y campaña de ejemplo | Campaña | M1a |
| F14 | Sesiones | Sesión | M1b |
| F15 | Diario (acontecimientos y narrativa) | Diario | M1b |
| F16 | Asuntos pendientes | Diario | M1b |
| F17 | Vista de sesión activa | Sesión | M1b |
| F18 | Cronología | Diario | M1b |
| F19 | Perspectiva de un personaje | Transversal | M1b |
| F20 | Mapas importados con chinchetas | Cartografía | M1c |
| F21 | Constructor de mazmorras | Cartografía | **Fuera del MVP** |
| F22 | Grafo de relaciones | Relaciones | M1d |
| F23 | Escenas preparadas | Planificación | M1b |
| F24 | Arcos | Planificación | M1b |
| F25 | Modo presentación | Cartografía | M1c |
| F26 | Historial narrativo del PNJ | Mundo | M1b |

## 2. Conceptos transversales

### Canon, planificación, historia y rumor
La distinción es **estructural**, no un campo. Cada pantalla deja claro de cuál de los cuatro
tipos es lo que se ve.

| Concepto | Dónde vive |
|----------|-----------|
| **Canon actual** | Fichas de entidades, incluida su parte secreta |
| **Planificación** | Escenas (F23) y arcos (F24) |
| **Historia** | Acontecimientos del diario (F15) |
| **Rumor, teoría o mentira** | Notas (F07) con la plantilla "Rumor/creencia" |

Canon y visibilidad son dimensiones distintas: algo verdadero puede no saberlo nadie, y conocer
un rumor no lo hace verdad.

### Vínculos (F11)

| Tipo | Ejemplos | Cómo se crea |
|------|----------|--------------|
| **Relación del mundo** (tipada) | PNJ *frecuenta* ubicación; PNJ o PJ *miembro de* organización; organización *opera en* ubicación; ubicación *dentro de* ubicación; PNJ *actitud hacia* PJ | Campos de la ficha |
| **Relación libre** | "Elira — hermana de — el capitán" (texto en cada sentido) | A mano, entre dos entidades cualesquiera |
| **Participación** | PNJ presente en un acontecimiento o previsto en una escena | Al registrar el acontecimiento o la escena |
| **Referencia** | Una nota menciona `@Elira` | `@` en cualquier texto |

- Una referencia no implica relación: dos PNJs mencionados en la misma nota no se conocen por ello.
- **Vínculo automático contextual:** crear algo desde una ubicación, una escena o la sesión
  activa lo vincula sin preguntar.
- El texto libre sigue siendo texto libre: solo hay vínculo si el DM lo crea (incluido con `@`).

### Visibilidad (F10) y perspectiva (F19)
- Visibilidad = **quién lo sabe dentro de la ficción**: **solo el DM** (por defecto) / **la
  party** / **PJs concretos**.
- Se aplica a la parte secreta de las fichas, a las notas, a los vínculos, a los acontecimientos
  y a los asuntos pendientes. Al cambiarla se puede anotar la sesión en la que se reveló.
- No se exige clasificarlo todo: basta con las revelaciones relevantes.
- **Perspectiva de un personaje:** filtro que muestra lo que sabe la party más lo que sabe ese PJ.
- Un jugador no es su PJ. Qué ve cada jugador en su móvil es otro concepto (M2), que por
  defecto partirá de este.

### Enriquecimiento progresivo
Toda entidad se crea **solo con su nombre**; el resto de campos es opcional.

**Única excepción — distintivo:** si ya existe otra entidad del mismo tipo con el mismo nombre, la
app avisa y, para crear la nueva, pide un **distintivo** breve (dónde o cómo la conocieron, un apodo,
algo característico). El distintivo se muestra junto al nombre en `@`, búsqueda y listados.

## 3. Funcionalidades

### F01 Campañas · F13 Primeros pasos
- Una campaña contiene todo lo demás; un DM puede tener varias. No se comparten mundos entre campañas.
  El nombre de una campaña es único (sin distinguir mayúsculas ni tildes).
- **Primeros pasos:** lista de funcionalidades básicas por campaña, a modo de mini tutorial. Cada
  paso tiene **"Ver ejemplo"** (abre la campaña de ejemplo donde ese paso ya está hecho) y
  **"Hacerlo"** (abre la acción en la campaña del DM). Los pasos se marcan solos al hacerse; la
  lista se cierra y se reabre desde la ayuda. Crece con cada incremento.
- Una campaña nueva muestra los primeros pasos y los accesos para importar material (F12) y
  abrir la **campaña de ejemplo**: pequeña pero rica, basada en el recorrido de Elira, con un
  elemento que ilustra cada paso. Debe enseñar búsqueda, planificación, relaciones y consecuencias.

### F02 Personajes jugadores
Nombre, jugador, descripción breve, retrato y **vínculos en texto libre**. En solo lectura, las
actitudes que cada PNJ tiene hacia él (se registran una sola vez, en el PNJ). Sin clase, nivel
ni estadísticas.

### F03 PNJs · F26 Historial narrativo

| Dimensión | Valores |
|-----------|---------|
| Rol o tipo | Etiquetas libres (mercader, noble, villano…) |
| Relación con la party | Desconocido, aliado, acompañante, ex-acompañante, enemigo |
| Actitud hacia cada PJ | Confía / neutral / desconfía / hostil + una nota por PJ |
| Estado narrativo | Vivo, herido, desaparecido, muerto |

Ficha: identidad y descripción breve, retrato, motivaciones, ubicaciones que frecuenta,
organizaciones, relaciones libres, las cuatro dimensiones (todas opcionales), última aparición,
parte secreta y acontecimientos en los que participa.

**F26:** los cambios de relación con la party, actitud hacia cada PJ y estado narrativo guardan
valor anterior, valor nuevo, sesión y, opcionalmente, el acontecimiento que los causó. El resto
de ediciones no se guarda.

### F04 Captura rápida
Nombre obligatorio y una **nota breve de la interacción** opcional. Desde la sesión activa, la
nota se guarda también como acontecimiento de la sesión, con el PNJ ya vinculado.

### F05 Ubicaciones
Jerarquía sencilla para navegar (taberna › barrio › ciudad › reino), sin exigir que esté
completa. Un PNJ "frecuenta" una o varias ubicaciones, sin coordenadas, agendas ni simulación. Se crean y
enriquecen a medida que hacen falta.

### F06 Organizaciones
Nombre, descripción, parte secreta, miembros (PNJs y PJs) y ubicaciones donde opera. Cubren las
relaciones que cruzan la jerarquía de ubicaciones.

### F07 Notas
Texto libre del DM con menciones `@`, vinculable a cualquier entidad. Visibilidad propia (F10).
Cuatro plantillas fijas: Nota en blanco, Rumor/creencia, Lore (cultura, historia, religión) y Gancho. Una nota se puede convertir en entidad (PNJ, ubicación…).

### F08 Imágenes de la campaña
Se sube una imagen a una entidad (retrato de PNJ o PJ, mapa) y se puede reutilizar eligiendo
entre las ya subidas en la campaña. No hay biblioteca global entre campañas.

### F09 Búsqueda y navegación contextual
1. **Búsqueda directa:** texto sobre nombres y contenido, con filtros por tipo. Solo
   coincidencias directas.
2. **Navegación contextual:** cada ficha muestra sus elementos relacionados, agrupados por tipo
   de vínculo, y permite saltar a cualquiera de ellos.

Los resultados indirectos no se mezclan con los directos.

### F12 Exportación e importación
1. Exportar la campaña completa (Markdown + imágenes, con **identificadores estables**) e
   importarla sin pérdidas.
2. Importar **ficheros Markdown sueltos** como notas, que luego pueden convertirse en entidades.
   Así se incorpora material de mundos existentes a medida que hace falta.

### F14 Sesiones · F15 Diario · F18 Cronología
- **Sesión:** cada partida, con fecha y participantes.
- **Acontecimientos** (unidad del diario): hechos breves. Se guardan **solo con texto**; los
  vínculos son opcionales, los crean los `@` y se pueden completar después. Pueden enlazar
  entidades, asuntos pendientes y la escena de la que salieron.
- **Narrativa** (opcional): el relato de la sesión.
- **Cronología:** línea temporal de acontecimientos ordenada por sesión, con una fecha del mundo
  opcional en texto libre ("3 de Ches, 1492"). Sin calendario configurable.
- Los diarios anteriores se consultan desde la preparación y desde la sesión activa.

### F16 Asuntos pendientes
Promesas, misterios, amenazas y consecuencias por retomar, siempre **narrativos** (no es una
lista de tareas). Visibilidad (F10) y estado: idea / abierto / resuelto / descartado. Al
resolverse conservan su contexto y su historial. Sin prioridades, fechas ni subtareas.

### F17 Vista de sesión activa
Reúne lo que ya existe: escenas previstas, quién está en escena, la ubicación actual (con su
mapa, lugares y PNJs), los asuntos pendientes, la captura rápida, la búsqueda y los diarios
anteriores. Sin datos propios. **Paneles que se muestran u ocultan**, y la elección se recuerda
por campaña.

### F20 Mapas · F25 Modo presentación
- **Un único tipo de mapa:** imagen importada + **chinchetas** (a una ubicación, a otro mapa o a
  una escena) + **etiqueta** libre (región, ciudad, mazmorra…).
- Al pulsar una chincheta se abre su destino; así se navega región › ciudad › mazmorra.
- Cada mapa puede ser privado o presentable.
- **F25:** abre un mapa o un retrato **limpio** (sin chinchetas, notas ni secretos) a pantalla
  completa en otra ventana, para una segunda pantalla o una tele. **Nunca muestra contenido secreto.**

### F22 Grafo de relaciones
Experimento de navegación social. Solo lectura, centrado en una entidad, profundidad 1 por
defecto y ampliable a 2. Muestra **relaciones del mundo y libres** (no participaciones ni
referencias), con filtro por tipo de entidad. Pulsar un nodo abre su ficha. No se edita desde el grafo.

### F23 Escenas preparadas
- Todo opcional salvo el nombre: **premisa**; **ubicación** y **participantes posibles** (PNJs,
  organizaciones); **ganchos y comodines** en texto libre; mapa opcional; notas.
- Existen **sin sesión**. Se pueden marcar como previstas para una o varias sesiones futuras;
  la vista de sesión activa muestra las previstas para esa sesión.
- Estado: *preparada* / *jugada* / *descartada*. Una escena preparada que no se juega sigue
  disponible para otra sesión.
- Lo que ocurre de verdad no se escribe en la escena: se registra como acontecimiento (F15), que
  puede enlazar la escena. La escena no se reescribe para coincidir con lo jugado.

### F24 Arcos
Agrupación ligera y opcional: nombre, premisa y conflicto (texto), estado (*activo* / *cerrado*),
y vínculos a escenas, PNJs, organizaciones, ubicaciones y asuntos pendientes. Sin trama lineal,
árbol de decisiones ni fases. Un elemento puede pertenecer a varios arcos.

## 4. Integraciones del MVP

| Id | Integración | Incremento |
|----|-------------|------------|
| I1 | PNJs ↔ Ubicaciones | M1a |
| I5 | Organizaciones ↔ PNJs y ubicaciones | M1a |
| I2 | Diario ↔ PNJs, organizaciones y ubicaciones | M1b |
| I3 | Sesiones ↔ Asuntos pendientes | M1b |
| I6 | Escenas y arcos ↔ PNJs, organizaciones, ubicaciones, asuntos pendientes y sesiones | M1b |
| I4 | Mapas ↔ Ubicaciones, escenas y otros mapas (chinchetas) | M1c |
| — | Búsqueda y navegación contextual sobre todo lo anterior | Desde M1a |

## 5. Módulos de código (ADR-0002, ADR-0009, ADR-0010)

| Módulo de código | Contenido | Funcionalidades | Desde |
|------------------|-----------|-----------------|-------|
| `core/campaign` | Campaña e identidad de la campaña activa | F01 | M1a |
| `core/entity-graph` | Solo tipos y puertos: `EntityRef`, `EntityType`, `Visibility`, `LinkKind`, `EntityDescriber`, `TransactionRunner` | Todas | M1a |
| `features/player-characters` | PJs y party | F02 | M1a |
| `features/npcs` | PNJs y sus dimensiones narrativas | F03 (+F04, F26 en M1b) | M1a |
| `features/locations` | Ubicaciones y su jerarquía ("dentro de") | F05 | M1a |
| `features/organizations` | Organizaciones | F06 | M1a |
| `features/notes` | Notas y plantillas de nota | F07 | M1a |
| `features/images` | Imágenes de la campaña | F08 | M1a |
| `features/links` | Almacén único de vínculos (4 tipos, con visibilidad) y sincronización de menciones | F11 | M1a |
| `features/search` | Índice FTS5, búsqueda directa y navegación contextual | F09 | M1a |
| `features/portability` | Exportación e importación (campaña completa y Markdown suelto) | F12 | M1a |
| `features/onboarding` | Primeros pasos y campaña de ejemplo | F13 | M1a |
| `adapters/persistence-sqlite` | SQLDelight, migraciones, FTS5, `TransactionRunner` | — | M1a |
| `adapters/files` | Imágenes y ficheros de exportación | — | M1a |
| `adapters/rest` | Rutas Ktor, Problem Details, OpenAPI | — | M1a |
| `apps/api` | Composition root: registra `EntityDescriber` y conecta puertos entre funcionalidades | — | M1a |
| `web/src/features/<feature>` | Frontend por funcionalidad; cliente TypeScript generado desde OpenAPI | — | M1a |

- M1b-M1d añadirán `features/sessions`, `journal`, `pending-threads`, `active-session`,
  `scenes`, `arcs`, `maps`, `presentation` y `graph`; el reparto exacto se fija en sus specs.
- `core/rules`, `core/ai-ports` y `core/feature-registry` no se crean hasta que tengan consumidores.

### Cómo se conectan
- Una funcionalidad que necesita algo de otra **declara su propio puerto**; `apps/api` lo implementa
  llamando a un caso de uso público de la otra (p. ej. `npcs` declara `LocationLinker`, implementado
  con "crear vínculo" de `links`).
- Navegación, búsqueda y exportación solo conocen `EntityDescriber`.
- Visibilidad (F10): el tipo `Visibility` está en `core/entity-graph`; cada dueño la guarda con su dato
  (parte secreta en su funcionalidad, notas en `notes`, vínculos en `links`).
- Menciones: token `@[Nombre](entity:<uuid>)` en el Markdown de los textos.

### Pendiente de las specs de cada incremento
- **Historial narrativo (F26):** registro propio en `npcs` o derivado del diario → spec de M1b.
- Escenas y arcos referencian entidades de otras funcionalidades → vínculos de `links` (M1b).
- La vista de sesión activa necesita una configuración de paneles por campaña → spec de M1b.
- Jerarquía de mapas paralela a la de ubicaciones; chinchetas → spec de M1c.
- El modo presentación debe garantizar que nunca se muestra contenido secreto → spec de M1c.
- Librerías de frontend, inyección de dependencias y carpeta de datos → spec de M0.
