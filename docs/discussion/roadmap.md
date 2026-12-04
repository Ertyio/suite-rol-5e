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
| **M1a — Mundo conectado** | F01 Campañas · F02 PJs · F03 PNJs · F05 Ubicaciones · F06 Organizaciones · F07 Notas · F08 Imágenes · F09 Búsqueda · F10 Visibilidad · F11 Vínculos · F12 Exportación/importación · F13 Primeros pasos | "Creo un PNJ o un lugar una vez y lo encuentro desde distintos contextos" | **Sin mapas:** crear PNJ, ubicación y organización y encontrarlos por búsqueda y navegación |
| **M1b — Continuidad y planificación** | F04 Captura rápida · F14 Sesiones · F15 Diario · F16 Asuntos pendientes · F17 Sesión activa · F18 Cronología · F19 Perspectiva · F23 Escenas · F24 Arcos · F26 Historial narrativo | "Preparo con lo que ya registré y recupero decisiones anteriores sin releer mis notas, sin confundir lo previsto con lo ocurrido" | **Planificación:** preparar un arco y dos escenas; los jugadores toman otro camino; se registra lo ocurrido; la escena no usada queda disponible; nada previsto se convierte en hecho |
| **M1c — Cartografía conectada** | F20 Mapas · F25 Modo presentación | "Importo un mapa y lo uso para acceder a mi campaña y para enseñarlo a la mesa" | **Elira** (oficial, de extremo a extremo; `introduction.md` §6) |
| **M1d — Relaciones visibles** | F22 Grafo | "Comprendo una relación y abro su contexto más fácilmente que con una lista o una nota" | Desde el grafo, comprender una relación y abrir su contexto |

Fuera de M1: F21 (constructor de mazmorras), ver §4.

### Plan de specs de M1a

Cada spec es un corte vertical (API + persistencia + web + `.feature`). Tallas estimadas, a
recalibrar tras la spec 1: **S** ≤ 4 tareas, **M** 5-8, **L** 9-12.

| Orden | Spec | Historias | Talla |
|-------|------|-----------|-------|
| 1 | `campaigns-npcs-locations` (**primer corte vertical**: valida ADR-0009 y ADR-0010) | US-001, US-005, US-008, US-009, US-019 (búsqueda por nombre y texto) | L |
| 2 | `world-entities` | US-004, US-006, US-007, US-010, US-011 | L |
| 3 | `relations-visibility-navigation` | US-012, US-018, US-020 | M |
| 4 | `notes-and-mentions` | US-013, US-017, US-021 | L |
| 5 | `campaign-images` | US-016 | S |
| 6 | `portability` | US-022, US-023 | L |
| 7 | `m1a-should` (recortable si M1a se alarga) | US-014, US-015, US-024, US-003, US-002 | L |

La búsqueda (US-019) se completa por partes: nombre y texto, mayúsculas, tildes, búsqueda aproximada y
atajo de teclado en la spec 1; filtros, partes secretas y objetivo de rendimiento en las specs 2-3; notas en la spec 4. El recorrido "sin mapas" se cierra en la spec 6.

## 4. Después del MVP

### M2 — Mesa conectada
- Jugadores desde el navegador del móvil, **sin cuenta** (enlace o QR con clave por jugador); uso puntual.
- **Consulta del material autorizado** (mapas, retratos, lo compartido). "Qué ve cada jugador"
  es un concepto propio que por defecto parte de la visibilidad del MVP.
- **Mensajes privados en ambos sentidos:** breves y excepcionales (susurro, visión, carta,
  pensamiento); el DM puede prepararlos y enviarlos con un toque; los mensajes entre jugadores
  están desactivados por defecto.
- **Resumen público de la sesión.**
- **Aventuras breves para jugadores ausentes:** escritas por el DM con plantilla; varios finales
  y un test de respuestas cerradas que suma puntos a cada final; el DM resuelve los empates.
- No contemplado: notas de jugadores, aportaciones al diario, IA para jugadores.

### M3 — Asistencia inteligente
- **Previo:** un ADR que concilie ADR-0004 con el uso de internet por la IA, qué datos salen del
  ordenador y el consentimiento de los jugadores para grabar.
- **Transcripción durante la sesión**, con identificación de quién habla, corrección de nombres
  con el glosario de la campaña y borrado del audio tras transcribir. Fuente de propuestas, nunca de verdad.
- **Extracción asistida** (resúmenes, acontecimientos, entidades, cambios de relaciones,
  conocimiento, asuntos pendientes, vínculos) y **revisión después o a petición** mediante
  resumen y preguntas cerradas en un chat. Solo el DM confirma el canon.
- **Consulta en lenguaje natural** sobre el mismo índice de búsqueda, con procedencia.
- **IA creativa:** alternativas narrativas e ideas de PNJs, escenas, lugares, organizaciones y arcos.
- **Consulta de reglas:** SRD 5.1 (2014) y SRD 5.2 (2024), elegibles por campaña, más homebrew; cita su fuente.
- Borradores de aventuras breves con IA.
- **Dónde va la IA en la interfaz:** un menú desplegable a la derecha de la barra superior de la
  campaña; el espacio queda reservado desde la spec 004.

### M4 — Narrativa compartida
- **Retratos combinatorios:** fondo + figura + objetos de oficio junto a la figura; piezas con
  licencia abierta (ADR-0003) o importadas por el DM.
- Enriquecimiento de PNJs con IA.

### M5 — Nube
- Modelos remotos y servicios de pago opcionales.

### Ideas sin hito (se valoran al terminar el MVP)
- **Generador de recompensas:** botín, objetos mágicos, recompensas narrativas, contextualizadas
  por la campaña. Lo generado no es canon hasta que el DM lo entrega.
- **Generador o adaptador de criaturas:** elegir, adaptar y crear criaturas; sin encuentros
  completos ni combate. Junto con él se decide ampliar la ficha de PJ (nivel, clase).
- **Lista de tareas del DM:** independiente de los asuntos pendientes (que son narrativos).
- **F21 Constructor de mazmorras:** generación algorítmica y editor por capas, con chinchetas.

## 5. Ampliaciones contempladas de funcionalidades del MVP

No entran en M1; se valorarán después:

- Búsqueda: sección "Relacionados" bajo los resultados directos.
- Búsqueda: configurar la lista de palabras comunes que se ignoran (añadir o quitar palabras) o desactivar
  esa característica por completo (spec 004, FR-030).
- Exportación parcial (una entidad o un arco con lo vinculado) y reutilización de mundos entre campañas.
- Biblioteca global de recursos entre campañas (retratos, mapas, música).
- Sugerencias automáticas de vínculos; relaciones tipadas entre PNJs más allá de la relación libre.
- Historial resumido o completo de ediciones.
- Archivar campañas; papelera para recuperar lo eliminado.
- Configurar si la parte secreta de las fichas se muestra plegada o desplegada.
- Crear plantillas de nota propias; crear entidades desde `@`.
- Activación y desactivación de módulos; panel de control configurable avanzado.
- Calendario configurable; edición desde el grafo; campos personalizados avanzados.
- Automatización de consecuencias narrativas; reproductor musical; sistema de combate (a valorar).
- Herramientas de desarrollo: **Dev Container** (entorno completo en un contenedor, también para
  Codespaces y el CI) cuando llegue el primer colaborador externo, se quiera usar Codespaces o
  ejecutar sub-agentes en un sandbox. Partiría de `scripts/setup.sh`.
