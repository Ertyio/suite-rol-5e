# Introducción — Suite de herramientas para Dungeon Masters

> Documento de contexto para sesiones y sub-agentes: léelo antes de cualquier spec o
> implementación. Límite: 300 líneas (comprobado por `scripts/check-docs.sh`). Objetivo: < 200.
> Estado: **vigente** desde 2026-12-02. Detalle funcional en `modules.md`; hitos en `roadmap.md`;
> términos en `glossary.md`; decisiones en `adr/`.

## 1. Propósito y posicionamiento

> **Un espacio de trabajo para preparar, dirigir y recordar tus campañas de D&D.**
> Crea tu mundo a tu manera, encuentra lo que necesitas durante la partida y conserva las
> consecuencias de las decisiones de tus jugadores. Sin depender de internet ni de la IA.

- Suite **open source** (ADR-0008) de herramientas para quien dirige partidas **presenciales**
  de **D&D 5e**. Las herramientas **comparten información** y valen más juntas que por
  separado, pero cada una resuelve por sí sola un problema real.
- **Diferenciación:** la integración entre herramientas, la **continuidad de la campaña**
  (asuntos pendientes, diario, historial narrativo) y la **mesa presencial** (vista de sesión
  activa, modo presentación y, después del MVP, móviles de los jugadores). Ser local y open
  source es una condición, no el argumento: ya existen gestores locales open source.
- La suite puede crecer y complementar o sustituir otras herramientas del DM, sin compromiso
  de cubrirlas todas.

## 2. Personas

| Persona | Plataforma | Necesidad principal |
|---------|------------|---------------------|
| DM **constructor de mundos** (`game-master`) | Web en su ordenador (MVP) | Organizar el mundo (PNJs, lugares, organizaciones, secretos) y encontrarlo todo |
| DM **planificador narrativo** (`game-master`) | Web en su ordenador (MVP) | Preparar escenas probables, motivaciones, ganchos, comodines y arcos; recuperar decisiones y consecuencias |
| Jugador (`player`) | Navegador del móvil (M2) | Consultar lo que el DM comparte y recibir mensajes privados, sin distraerse de la mesa |

- Los dos perfiles de DM tienen la misma importancia; improvisar es una necesidad incidental de ambos.
- El público dirige **aventuras propias en mundos existentes**, empieza **campañas nuevas** y
  puede ser principiante o experto. El DM de aventuras publicadas llegará después.

## 3. Los tres momentos del DM

| Momento | Objetivo | Interfaz |
|---------|----------|----------|
| **Antes** — preparar | Prepararse lo suficiente para sentirse seguro, sin invertir horas en lo que nadie verá | **Completa**: crear, comprender, planificar y explorar |
| **Durante** — dirigir | Encontrar, improvisar y capturar sin romper el ritmo de la mesa | **Vista de sesión activa**: sencilla, configurable, usable de forma activa u ocasional |
| **Después** — recordar | Conservar lo ocurrido y sus consecuencias sin trabajo administrativo | Diario, asuntos pendientes y cronología |

**Cada historia de usuario indica a qué momento sirve.**

## 4. Principios de producto

1. **Utilidad independiente:** cada módulo resuelve al menos un problema real sin los demás.
2. **Integración voluntaria:** el DM decide qué conectar y con cuánto detalle. En el MVP
   todos los módulos están activos; activarlos o desactivarlos llegará después.
3. **Una sola fuente de verdad:** una entidad tiene una única identidad en toda la campaña.
4. **Registrar una vez, aprovechar en muchos contextos**, con el detalle que elija el DM.
5. **Continuidad narrativa:** las conexiones sirven para recordar decisiones y consecuencias.
6. **Dirigir por encima de documentar:** durante la partida priman la velocidad de consulta y de captura.
7. **El DM decide el canon:** solo el DM lo confirma. Una verdad privada del DM es canon aunque
   nadie la haya descubierto; un plan no es un hecho; un rumor no es una verdad.
8. **Desactivar un módulo no borra nada.**
9. **Enriquecimiento progresivo:** todo se crea con lo mínimo (un nombre) y se completa
   cuando se quiera; ningún campo es obligatorio salvo el nombre.
10. **El móvil enriquece la mesa, no compite con ella:** interacciones breves y puntuales.
11. **Offline-first:** todo el MVP funciona sin internet; el ordenador del DM es el anfitrión
    de la mesa en red local (ADR-0004).
12. **IA opcional:** todo flujo manual es útil sin IA; la IA propone y el DM decide.
13. **Contenido abierto:** solo SRD y material con licencia abierta (ADR-0003); homebrew como
    ciudadano de primera (ADR-0005).
14. **Privacidad:** los datos de la mesa se quedan en el ordenador del DM.
15. **Respuestas con procedencia:** toda consulta indica de dónde sale la información y
    distingue lo establecido, lo planificado, lo ocurrido y lo incierto.
16. **Vistas simples por defecto:** la complejidad, solo a petición.
17. **Sin dependencia:** los datos se exportan e importan en formatos abiertos (Markdown).
18. **Crear no es fricción:** el DM disfruta parte de la preparación; se reduce el trabajo
    administrativo, no el creativo.

## 5. Alcance del MVP (M1)

El MVP es un **prototipo de investigación** utilizable en partidas reales, **sin IA y sin app
de jugadores**. Sirve para estudiar capacidades, conexiones e interfaces antes de depurar el
producto. La prioridad es **búsqueda, navegación e interfaces pulidas**, por encima de añadir
herramientas. Se entrega en cuatro incrementos utilizables (detalle en `roadmap.md`):

| Incremento | Contenido |
|------------|-----------|
| **M1a — Mundo conectado** | Campañas, PJs mínimos, PNJs, ubicaciones, organizaciones, notas, imágenes de la campaña, búsqueda directa y navegación contextual, visibilidad, vínculos y menciones `@`, exportación/importación Markdown, primeros pasos y campaña de ejemplo |
| **M1b — Continuidad y planificación** | Captura rápida, sesiones, diario, asuntos pendientes, vista de sesión activa, cronología, perspectiva de un personaje, historial narrativo del PNJ, escenas preparadas, arcos |
| **M1c — Cartografía conectada** | Mapas importados con chinchetas, navegación entre mapas, modo presentación |
| **M1d — Relaciones visibles** | Grafo de relaciones sociales, de solo lectura |

### Conceptos que atraviesan todo el MVP

- **Canon, planificación, historia y rumor** se distinguen por **dónde viven**, no por un campo:
  fichas de entidades (canon actual, incluida su parte secreta) · escenas y arcos (planificación)
  · acontecimientos del diario (historia) · notas "Rumor/creencia" (rumores, teorías, mentiras).
- **Cuatro tipos de vínculo:** relación del mundo (tipada), relación libre, participación y
  referencia (`@`). Una referencia no implica relación.
- **Visibilidad** = quién lo sabe dentro de la ficción: solo el DM (por defecto) / la party /
  PJs concretos. Un jugador no es su PJ: qué ve cada jugador en su móvil es otro concepto (M2).

## 6. Criterio de aceptación del MVP: el recorrido de Elira

Recorrido oficial de aceptación de M1 y escenario BDD de extremo a extremo que crece con cada incremento:

1. Preparación: crear Puerto Gris e importar el mapa de la región con su chincheta.
2. Sesión 1: conocer a Elira, crearla con solo su nombre y vincularla a Puerto Gris.
3. Después: anotar su promesa como asunto pendiente.
4. Sesión 3: abrir la ciudad desde el mapa y encontrar a Elira, su última aparición y la promesa.
5. Consecuencia: Elira cumple, se registra en el diario y el asunto queda resuelto con su historial.

Cada incremento tiene además su propio recorrido (`roadmap.md`). Elira es también la base de la
campaña de ejemplo.

## 7. Fuera de alcance del producto

- Tablero virtual (VTT) con fichas y niebla de guerra; juego remoto en tiempo real.
- Hojas de personaje completas; simulación del movimiento de PNJs.
- Sistemas de juego distintos de 5e hasta después del MVP (ADR-0005).
- Contenido de reglas con copyright fuera del SRD (ADR-0003).

Lo que queda **fuera del MVP pero dentro del producto** está en `roadmap.md` §4-§5.

## 8. Validación

- **Fases:** (1) el propietario, con campañas cortas; (2) un posible compañero técnico, para
  depurar; (3) tres DMs externos, con una versión depurada; (4) más adelante, campañas largas
  y automatización.
- **Qué se observa:** se separa lo que se introduce de lo que se consulta y aprovecha. La
  referencia es la alternativa habitual del DM (papel, wiki, documento).
- **Decisiones al terminar el MVP, por orden:** qué conservar, qué automatizar, qué
  interacciones necesitan móvil y si la propuesta global justifica continuar.

## 9. Restricciones

- Plataformas: MVP web; después, apps nativas de escritorio (DM) y Android/iOS (jugadores).
- Stack del MVP: React + TypeScript y backend REST en Kotlin/Ktor en el ordenador del DM (ADR-0001).
- Arquitectura: monolito modular con puertos y Strategy, REST síncrono (ADR-0002).
- Licencia del código: AGPL-3.0-or-later (ADR-0008).
- Idiomas: documentación de producto y Gherkin en español; código y specs en inglés (ADR-0007).

## 10. Mapa de documentación

| Qué | Dónde |
|-----|-------|
| Hitos e incrementos | `docs/discussion/roadmap.md` |
| Módulos y modelo funcional | `docs/discussion/modules.md` |
| Glosario | `docs/discussion/glossary.md` |
| Historias de usuario | `docs/discussion/stories/` |
| Decisiones (ADR) | `docs/discussion/adr/` |
| Specs (SDD) | `specs/<id>-<slug>/` |
| Escenarios BDD | `tests/acceptance/features/` |
| Informes de sub-agentes | `docs/reports/<spec>/` |
| Plantillas | `docs/templates/` |
