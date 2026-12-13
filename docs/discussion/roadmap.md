# Hoja de ruta

> Hitos del producto, qué entra en cada uno y su estado. Lo que no aparece en un hito no está
> en alcance. Un hito posterior al MVP tiene prioridad **orientativa**: no es un compromiso.
> Ids de funcionalidad (`Fnn`): ver `modules.md`.

## 1. Estado

| Hito | Estado |
|------|--------|
| M0 — Andamiaje | Pendiente |
| M1a — Mundo conectado | Pendiente |
| M1b — Continuidad y planificación | Pendiente |
| M1c — Cartografía conectada | Pendiente |
| M1d — Relaciones visibles | Pendiente |
| M2-M5 | Después del MVP |

## 2. M0 — Andamiaje técnico

Esqueleto Gradle + React, `scripts/setup.sh` y `scripts/test.sh`, definición de sub-agentes en
`.claude/agents/`, hooks, repositorio remoto privado y CI. Sin funcionalidades de producto.

## 3. M1 — MVP: sin IA, sin móvil, en cuatro incrementos utilizables

| Incremento | Funcionalidades | Prueba de valor | Recorrido BDD |
|------------|-----------------|-----------------|---------------|
| **M1a — Mundo conectado** | F01 Campañas · F02 PJs · F03 PNJs · F05 Ubicaciones · F06 Organizaciones · F07 Información · F08 Imágenes · F09 Búsqueda · F10 Conocimiento común · F11 Vínculos · F12 Exportación/importación · F28 Conceptos del mundo · F29 Objetos | "Creo un PNJ, un lugar o una información una vez y lo encuentro desde distintos contextos; sé qué sabe de fondo cada PJ antes de empezar" | **Sin mapas:** crear PNJ, ubicación, organización e información, encontrarlos por búsqueda y navegación, y dar a un PJ el conocimiento común de una organización |
| **M1b — Continuidad y planificación** | F04 Captura rápida · F10 Revelaciones · F14 Sesiones · F15 Crónica · F16 Asuntos pendientes · F17 Preparación y pantalla de sesión · F18 Cronología · F19 Diario del PJ · F23 Escenas · F24 Arcos · F26 Historial narrativo · F27 Ganchos | "Preparo con lo que ya registré, dirijo sin detenerme a clasificar y recupero lo que sabe cada PJ y lo que quedó pendiente, sin confundir lo previsto con lo ocurrido" | **Planificación:** preparar ganchos y dos escenas; los jugadores toman otro camino; se captura lo ocurrido y se organiza después; la escena no usada queda disponible; nada previsto se convierte en hecho. **Conocimiento:** revelar a los participantes; quien se une después no lo recibe; lo revelado entre sesiones se entrega al empezar la siguiente; cambiar el mundo no reescribe el diario |
| **M1c — Cartografía conectada** | F20 Mapas · F25 Modo presentación | "Importo un mapa y lo uso para acceder a mi campaña y para enseñarlo a la mesa" | **Elira** (oficial, de extremo a extremo; `introduction.md` §6) |
| **M1d — Relaciones visibles** | F22 Grafo | "Comprendo una relación y abro su contexto más fácilmente que con una lista o una nota" | Desde el grafo, comprender una relación y abrir su contexto |

Fuera de M1: F21 (constructor de mazmorras), ver §4.

F13 (primeros pasos y campaña de ejemplo) va al cierre del MVP, después de M1d (ver "Cierre del MVP").

### Plan de specs de M1a

Cada spec es un corte vertical (API + persistencia + web + `.feature`). Tallas estimadas, a
recalibrar tras cada spec: **S** ≤ 4 tareas, **M** 5-8, **L** 9-12.

| Orden | Spec | Historias | Talla |
|-------|------|-----------|-------|
| 1 | `campaigns-npcs-locations` (**hecha**: validó ADR-0009 y ADR-0010) | US-001, US-005, US-008, US-009, US-019 (búsqueda por nombre y texto) | L |
| 2 | `world-entities` (**hecha**) | US-004, US-006, US-007, US-010, US-011 | L |
| 3 | `information` (**hecha**) | US-013 (salvo `@`), US-025, US-026 | M |
| 4 | `mentions-and-deletion` (**hecha**) | US-017, US-021, US-013-5 | M |
| 5 | `common-knowledge` (**hecha**; ADR-0015, ADR-0016) | US-027 | L |
| 6 | `free-relations` (**hecha**) | US-018 (sección global "Relaciones", categorías, vigencia) | M |
| 7 | `relations-section` (**hecha**; doc 39: relaciones de ficha en la sección "Relaciones", solo en la interfaz; las relaciones como resultado de la búsqueda) | US-034 | M |
| 8 | `contextual-navigation` (**hecha**) | US-020 | M |
| 9 | `campaign-images` (**hecha**; talla S → M al escribir la spec: dos módulos nuevos, migración, diálogo y sección) | US-016 | M |
| 10 | `portability` (**hecha**) | US-022, US-023 | L |
| 11 | `world-concepts` (ADR-0017) (**hecha**) | US-035, US-037 | L |
| 12 | `entity-type-registry` (ADR-0019; refactorización sin cambio visible: P7 de la auditoría de proceso) | Sin historia (backend y web) | L |
| 13 | `objects` (**hecha**) | US-036 | M |
| 14 | `aliases-and-filters` (ADR-0018) (**hecha**) | US-038, US-039, US-040 | L |
| 15 | `test-campaigns` (**hecha**) | Campaña de pruebas (mundo de Elira ampliado), formato v2 y contrato para IA completos, generador determinista de campañas (herramientas de pruebas, sin historia propia) | M |

- **Registro por tipo** (decisión del propietario, 2026-12-11; P7 de `process-audit.md`): antes de `objects`, para que añadir un tipo de entidad toque su módulo y una línea de registro (ADR-0019). Cubre backend y web; no cambia nada visible para el DM y no tiene recorrido `@ui`.
- **Orden:** la información y las menciones van antes que el conocimiento común (decisión del propietario,
  2026-12-05): traen más cambios y más incertidumbre, y el conocimiento común, ya definido por ADR-0015, es
  más sencillo. Se reparten en dos specs (doc 28, Q01): el borrado va con las menciones porque convierte en
  texto las menciones a lo borrado. El conocimiento común va después de las entidades del mundo, porque sus bloques son
  de organizaciones y ubicaciones y se asignan a PJs; no necesita la información. Las revelaciones sí la
  necesitan, y además las sesiones para entregarse, así que van a M1b. La navegación contextual (US-020)
  va después de la información para mostrarla desde el principio. US-012 (visibilidad) se descartó: la
  sustituyen US-027 y US-030 (ADR-0015).
- **Relaciones** (decisión del propietario, 2026-12-07): la spec `relations-navigation` se parte en dos. Las
  relaciones libres van primero porque la navegación muestra su grupo en las fichas. Se crean y editan en una
  sección global, no en las fichas; las fichas las muestran en solo lectura.
- **Sección "Relaciones" y navegación** (doc 39, 2026-12-07): las relaciones de ficha en la sección y la búsqueda
  de relaciones van en su propia spec, antes de la navegación contextual. Tocan la sección y el índice de búsqueda;
  la navegación toca todas las fichas. Juntas superarían la talla L, y "Gestionar en Relaciones" de la navegación
  enlaza a la sección ya completa.
- La búsqueda (US-019) se completa por partes: nombre y texto, mayúsculas, tildes, búsqueda aproximada y
  atajo de teclado en la spec 1; filtro por tipo, partes secretas y objetivo de rendimiento en la spec 2;
  información en la spec 3. El recorrido "sin mapas" se cierra en la spec 10.
- **Cierre de "Mundo conectado"** (decisiones del propietario, 2026-12-10, docs 49 y 51 de trabajo): conceptos del
  mundo, objetos con "tiene" y "está en" (con cantidad), descripción y especializaciones de las clases u oficios,
  "trata de" para todas las fichas, alias, menciones con texto propio, filtros por tipo y rol, "Añadir relación"
  desde la ficha, formato v2, campaña de pruebas y generador. Van antes de `fragment-organization`. Los conceptos van
  primero porque abren el formato v2 y son lo que más falta al importar campañas reales. Los alias van después de los
  tipos nuevos, porque viven en sus textos. La campaña de pruebas va al final, porque los usa todos. Cada spec amplía
  el formato con lo suyo y sigue importando la versión 1. Los filtros salen de la revisión final y entran en la spec
  13. "Tiene pistas sobre" (PNJ → objeto) queda para M1b. El prototipo de `fragment-organization` incluye la acción
  de alias, porque las dos actúan sobre una selección de texto. US-015 convierte información también en
  concepto u objeto.
- **`fragment-organization` y `m1a-should` salen de M1a** (decisión del propietario, 2026-12-13). M1a se cierra con
  `test-campaigns` y la revisión final. `fragment-organization` pasa a M1b, antes de `session-preparation`.
  `m1a-should` se disuelve, porque reunía historias sin relación entre sí:

  | Historia | Destino | Prioridad |
  |----------|---------|-----------|
  | US-015 Convertir una información en una entidad | M1b, `fragment-organization` | *must* (antes *should*): la captura rápida necesita organizar después lo apuntado |
  | US-024 Importar ficheros Markdown sueltos | M1b, `fragment-organization`; recortable | *should*: el formato v2 y su guía para IA cubren parte |
  | US-014 Plantillas de información | M1b, `session-preparation`, con los ganchos | *could* (antes *should*): la marca de rumor, los conceptos y los ganchos cubren casi todo |
  | US-033 Varias notas en una actitud | M1b, `continuity`, con el historial narrativo del PNJ (F26) | *should*: depende de las sesiones |
  | US-003 Campaña de ejemplo | Cierre del MVP, `first-steps` | *must* (antes *should*): es la entrada de un DM nuevo |
  | US-002 Primeros pasos | Cierre del MVP, `first-steps` | *should* |
- **Deudas de dinero** (propietario, 2026-12-12): puede haber deudas monetarias entre dos PJs o entre PJs y PNJs.
  Durante la campaña de pruebas se estudia cómo representarlas; hasta entonces no se decide ningún mecanismo.

### Revisión al final de M1a

Antes de dar M1a por cerrada y de concretar M1b (decisión del propietario, 2026-12-06). Nació con el foco en la
**interfaz visual**: reorganizar fichas y secciones cuando ya existan todos los componentes de M1a, no antes.
El 2026-12-11 el propietario la amplía con varias auditorías y un `DESIGN.md`. Va después de las specs del cierre de
"Mundo conectado"; los filtros que se iban a tratar aquí ya están en `aliases-and-filters`.

- **Auditorías** (propietario, 2026-12-11). Tres áreas; cada una puede desglosarse en varias auditorías según haga
  falta. `AUDIENCE.md` es la referencia de para quién se evalúa:

  | Área | Qué examina |
  |------|-------------|
  | **Comportamiento** | Si la app hace lo que debe |
  | **Modelo de datos** | El modelo y su adecuación a las necesidades de los DMs |
  | **Diseño de UI y UX** | La interfaz y la experiencia de uso |

- **`DESIGN.md`** (propietario, 2026-12-11): se crea en esta etapa. Su contenido y su ubicación se deciden entonces.
- **Pasada del agente con Playwright MCP:** un agente recorre en un navegador visible las funcionalidades de
  M1a siguiendo los guiones de prueba manual de las specs, anota lo que funciona, lo que falla y lo que resulta
  confuso, y prueba el uso solo con teclado.
- **Revisión del propietario:** su propia pasada, más la lista de arreglos y mejoras que va anotando durante las
  specs de M1a sin que correspondan a ninguna de ellas.
- **Discusión conjunta** de las auditorías y de las dos pasadas, para decidir qué se cambia: organización de las
  fichas (p. ej. las secciones de la ficha del PNJ), densidad de componentes e información en un primer vistazo (impresión de la
  prueba manual de la spec 008) y los arreglos anotados.
- **Salida:** lo decidido entra como specs nuevas o cambios de spec, con el flujo SDD habitual; la revisión no
  cambia código por sí misma.

### M1b (provisional)

Se concreta al terminar M1a, a la vista de cómo funciona el conocimiento común y con las preguntas
pendientes de M1b. Orden propuesto, siguiendo el ciclo de sesión (acontecimiento → captura →
comunicación u organización → recuperación):

| Orden | Spec | Contenido |
|-------|------|-----------|
| 1 | `sessions-and-capture` | Sesiones con participantes, captura rápida (F04), acontecimientos y bandeja de pendientes, narrativa |
| 2 | `session-knowledge` | Revelaciones, también antes de la sesión 1 (US-030), revelación parcial (US-028), entrega al empezar la sesión y diario del PJ (US-031), recuerdos recientes (US-032), conocimiento aprendido por un acontecimiento, comunicar a otros PJs lo que figura en un diario |
| 3 | `fragment-organization` (precedida de un prototipo de UX) | Organizar un fragmento de una ficha como información (US-029), convertir una información en una entidad (US-015), importar ficheros Markdown sueltos (US-024, recortable) |
| 4 | `session-preparation` | Ganchos (F27), escenas (F23), preparación y pantalla de sesión; la relación "tiene pistas sobre" (PNJ → objeto), que se discute con estas herramientas (propietario, 2026-12-10); plantillas de información (US-014, *could*) |
| 5 | `continuity` | Asuntos pendientes, historial narrativo del PNJ, varias notas en una actitud (US-033), cronología; arcos (recortable) |

### Cierre del MVP

Después de M1d, para enseñar la app completa (decisión del propietario, 2026-12-13: no se adelanta por ahora).

| Spec | Contenido |
|------|-----------|
| `first-steps` | Campaña de ejemplo (US-003, *must*) y primeros pasos guiados (US-002, *should*) (F13) |

## 4. Después del MVP

### M2 — Mesa conectada
- Jugadores desde el navegador del móvil, **sin cuenta** (enlace o QR con clave por jugador); uso
  puntual, útil también entre partidas.
- **Diario del PJ en el móvil:** el mismo diario y conocimiento común que consulta el DM, con una
  presentación adaptada: la versión del jugador, solo con lo conocido; nunca lo pendiente ni las fichas
  actuales del DM.
- **Revelaciones** con notificaciones discretas. El DM puede retirar una revelación aún no vista
  (errores de destinatario); una vez vista, no. El jugador puede eliminar entradas de su diario; qué
  conserva entonces la vista del DM se decide en M2, sin guardar por defecto copias del texto eliminado.
- **Mensajes privados en ambos sentidos:** breves y excepcionales (susurro, visión, carta, pensamiento,
  tirada, aclaración de reglas); el DM puede prepararlos y enviarlos con un toque; los mensajes entre
  jugadores están desactivados por defecto. Si un mensaje es información narrativa, el DM puede
  incorporarlo al diario sin redactarlo dos veces.
- **Material presentado:** mapas y retratos que el DM comparte explícitamente.
- **Separación efectiva de accesos:** no basta con ocultar en pantalla; también en notificaciones,
  búsquedas e imágenes. Se decide con un ADR al empezar M2.
- **Resumen general de la sesión**, sin secretos reservados a algunos personajes.
- **Aventuras breves para jugadores ausentes:** escritas por el DM con plantilla; varios finales
  y un test de respuestas cerradas que suma puntos a cada final; el DM resuelve los empates.
- No contemplado: aportaciones de los jugadores al mundo; apuntes personales del jugador e IA para
  jugadores (*could*, baja prioridad); compartir recuerdos entre jugadores (sin hito, §4).

### M3 — Narrativa compartida
- Objetivos por concretar.
- **Vistas fijadas por el DM:** un filtro guardado como acceso propio en la navegación ("Panteón" = PNJs con rol
  divinidad; "Religiones" = organizaciones de tipo religión). Decisión del propietario, 2026-12-09.
- **Explotación de relaciones sin IA:** consultas sobre caminos del grafo, p. ej. los objetos que tienen los miembros
  de una organización o los que están donde opera. Decisión del propietario, 2026-12-10.
- **Retratos combinatorios:** fondo + figura + objetos de oficio junto a la figura; piezas con
  licencia abierta (ADR-0003) o importadas por el DM.

### M4 — Asistencia inteligente (primer prototipo con IA)
- **Previo:** un ADR que fije la IA local, concilie ADR-0004 con cualquier uso de internet y decida el
  tratamiento de los datos privados.
- **IA reactiva:** la inicia el DM; sin sugerencias no solicitadas ni interrupciones durante la sesión.
  Chat general de la campaña y chat contextual abierto desde una ficha, una información o una sesión; el
  DM añade o quita contexto, también arrastrando. Respuestas concisas y ampliables, que distinguen lo
  establecido de lo sugerido y citan sus fuentes.
- **Revisión asistida de la sesión** (caso central): a petición, interpreta la crónica y la bandeja y
  propone operaciones manuales (registrar descubrimientos y conocimiento, crear o completar entidades,
  relacionarlas, recuperar ganchos), agrupadas en tablas y preguntas cerradas; el DM acepta, modifica o
  descarta cada una. Nunca cambia el canon ni revela nada sin aprobación, ni afirma que alguien
  desconoce algo por falta de registro.
- **Otras capacidades** (el alcance del primer prototipo se itera): estructurar texto libre en
  información, asociar con entidades, distribuir conocimiento, extraer revelaciones improvisadas,
  recuperar contexto, ayudar a interpretar PNJs, resúmenes adecuados a cada destinatario, consulta en
  lenguaje natural sobre el índice de búsqueda con procedencia, IA creativa (alternativas narrativas,
  ideas de PNJs, escenas, lugares, organizaciones y arcos) y enriquecimiento de PNJs.
- **Consulta de reglas:** SRD 5.1 (2014) y SRD 5.2 (2024), elegibles por campaña, más homebrew; cita su fuente.
- Borradores de aventuras breves con IA.
- **Importación asistida de campañas externas.** Hasta entonces, el formato del paquete está documentado para que una
  IA externa traduzca notas de otras herramientas, sin IA dentro de la app.
- **Dónde va la IA en la interfaz:** un menú desplegable a la derecha de la barra superior de la
  campaña; el espacio queda reservado desde la spec 004.
- IA para jugadores: *could* de alto coste, fuera del alcance previsto.

### M5 — Nube
- Modelos remotos y servicios de pago opcionales.
- **Accesibilidad:** comprobar a mano el uso solo con teclado y mejorar la accesibilidad de la web (decisión del
  owner tras las pruebas manuales de la spec 005, 2026-12-05).

### Evolución e ideas sin hito (se valoran al terminar el MVP)
- **Visión de las relaciones** (discusión de producto del propietario, 2026-12-07). Sin hito: se repasa al concretar
  M1b y M1d. Lo que no es candidato a esos hitos se valora al terminar el MVP.
  - *Explorador del mundo* (amplía F22): grafos por perspectiva (general, social, facciones, lugares, información y
    secretos, conflictos), con las referencias distinguidas de las relaciones; acceso desde cada ficha filtrado por
    la entidad. La sección "Relaciones" se fusiona con él cuando exista.
  - *Explorador de conexiones:* caminos entre dos entidades, vecinos comunes, **casting narrativo** (PNJs existentes
    que podrían cumplir una función, con el motivo y sin afirmar presencia ni conocimiento; muy valorado por el
    propietario) y consecuencias estructurales básicas (a quién podría afectar algo; decide el DM).
  - *Mapas narrativos:* situaciones, pistas y revelaciones conectadas por el DM, reutilizando escenas, ganchos e
    información; las conexiones son oportunidades, no un guion. Aquí viven las conexiones "puede revelar" o
    "provoca", que no son relaciones del mundo.
  - *En sesión:* consultas guiadas ("¿quién podría estar aquí?", "¿cómo se conecta con…?", "¿a quién podría
    afectar?"); capturar una relación con los dos extremos y la etiqueta, y enriquecerla después.
  - *Relaciones en el tiempo:* inicio y final por sesión o acontecimiento; "Revelar esta relación" crea la
    información a partir de la relación (US-030), sin transmitir nada por sí sola.
  - *Arcos como ámbito de consulta* ("arco actual", ampliable a toda la campaña); afecta a si F24 sigue siendo
    recortable.
  - *Depuración progresiva:* archivar (sigue siendo canon), descartar idea, papelera y eliminar definitivamente;
    nada archivado o descartado entra en las consultas normales.
  - *Más adelante:* reputación y notoriedad, propagación de rumores, evolución histórica de redes, análisis de
    redes (comunidades, intermediarios, sin métricas de importancia narrativa), relojes de progreso como primer
    módulo activable, módulos especializados (facciones, economía, dominios) y recuperación sobre el grafo para la
    IA (M4), que excluye la papelera y lo descartado.
- **Captura de voz y transcripción** (puede llegar antes que la IA): dictado, resúmenes narrados por el
  DM y grabaciones puntuales iniciadas a mano con indicador visible; transcripción local en segundo plano
  sin entorpecer la app; el audio se borra tras transcribir bien y se conserva si falla, hasta que el DM
  decide; consentimiento de la mesa. Sin grabar la sesión entera ni identificar a cada interlocutor. El
  texto llega a la bandeja de pendientes, nunca como canon; más adelante, los nombres de la campaña
  ayudan a corregir el reconocimiento.
- **Conocimiento de PNJs:** qué sabe un PNJ, editable libremente por el DM.
- **Relevancia contextual:** sugerir información pertinente para interpretar un PNJ a partir de
  organizaciones, lugares, relaciones y acontecimientos compartidos, explicando el motivo y con
  descarte, sin atribuir conocimiento ni saturar.
- **Más fuentes de conocimiento común:** desde M1a lo son también los conceptos del mundo (una cultura, una época;
  ADR-0017). Otras, si el uso lo pide.
- **Fichas especializadas de criaturas y conjuros** (estadísticas, vínculos mecánicos): sin hito. Se deciden junto al
  generador de criaturas y la consulta de reglas (M4). Hasta entonces, un tipo de criatura es un concepto del mundo y
  una criatura individual, un PNJ.
- **Mensajes específicos de lo aprendido:** sustituir "aprendió mucho gracias a ello" por un texto propio
  en el diario.
- **Buscador del diario y recuerdos recientes completos:** el buscador lleva al resultado en su contexto
  cronológico; sugerencias de recuerdos pertinentes con IA (M4). La versión mínima llega en M1b (US-032).
- **Perspectivas históricas:** navegar por las entidades desde la perspectiva de un PJ sin exponer la
  ficha actual del DM.
- **Subgrupos y participación por escena**, como base de recompensas, encuentros e IA.
- **Compartir recuerdos entre jugadores**, como quien cuenta una anécdota; la supervisión del DM está por decidir.
- **Comentarios y destacados del DM** sobre lo que un PJ cree o defiende.
- **Iconos por párrafo y atajos** de canon, borrador y creencia en las fichas.
- **Personalización de la pantalla de sesión**, tras usar el prototipo.
- **Generador de recompensas:** botín, objetos mágicos, recompensas narrativas, contextualizadas
  por la campaña. Lo generado no es canon hasta que el DM lo entrega.
- **Generador o adaptador de criaturas:** elegir, adaptar y crear criaturas; sin encuentros
  completos ni combate. Junto con él se decide ampliar la ficha de PJ (nivel, clase).
- **Lista de tareas del DM:** independiente de los asuntos pendientes (que son narrativos).
- **F21 Constructor de mazmorras:** generación algorítmica y editor por capas, con chinchetas.
- *Could:* calendario narrativo avanzado si aparece una necesidad independiente.

## 5. Ampliaciones contempladas de funcionalidades del MVP

No entran en M1; se valorarán después:

- Búsqueda: sección "Relacionados" bajo los resultados directos.
- Búsqueda: configurar la lista de palabras comunes que se ignoran (añadir o quitar palabras) o desactivar
  esa característica por completo (spec 004, FR-030).
- Exportación parcial (una entidad o un arco con lo vinculado), importación en una campaña existente,
  reutilización de mundos entre campañas y grupos de campañas: *should*; se decide en M3 (decisión del propietario,
  2026-12-08). La spec `portability` deja el formato preparado: ids conservados, paquete completo o parcial.
- Biblioteca global de recursos entre campañas (retratos, mapas, música).
- Sugerencias automáticas de vínculos. Las relaciones libres llevan categorías sin significado propio; tipos con
  inferencias (p. ej. genealogía) solo dentro de un módulo especializado con un caso de uso concreto.
- Historial resumido o completo de ediciones.
- Archivar campañas; papelera para recuperar lo eliminado.
- Configurar si la parte secreta de las fichas se muestra plegada o desplegada.
- Crear plantillas de información propias; crear entidades desde `@`.
- Activación y desactivación de módulos; panel de control configurable avanzado.
- Calendario configurable; edición desde el grafo; campos personalizados avanzados.
- Automatización de consecuencias narrativas; reproductor musical; sistema de combate (a valorar).
- No previstas: jerarquías políticas o geográficas múltiples, herencia de conocimiento entre fuentes, seguimiento de
  inventario, simulación de ubicaciones y secretos por PJ en las relaciones. Solo se reevalúan si el uso lo justifica
  (propietario, 2026-12-10).
- Herramientas de desarrollo: **Dev Container** (entorno completo en un contenedor, también para
  Codespaces y el CI) cuando llegue el primer colaborador externo, se quiera usar Codespaces o
  ejecutar sub-agentes en un sandbox. Partiría de `scripts/setup.sh`.
