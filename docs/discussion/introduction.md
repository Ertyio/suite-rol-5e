# Introducción — Suite de herramientas para Dungeon Masters

> Documento de contexto para sesiones y sub-agentes: léelo antes de cualquier spec o
> implementación. Límite: 300 líneas (comprobado por `scripts/check-docs.sh`). Objetivo: < 200.
> Estado: **vigente** desde 2026-12-02; conocimiento narrativo incorporado el 2026-12-05. Detalle
> funcional en `modules.md`; hitos en `roadmap.md`; términos en `glossary.md`; decisiones en `adr/`.

## 1. Propósito y posicionamiento

> **Un espacio de trabajo para preparar, dirigir y recordar tus campañas de D&D.**
> Crea tu mundo a tu manera, encuentra lo que necesitas durante la partida y conserva las
> consecuencias de las decisiones de tus jugadores. Sin depender de internet ni de la IA.

- Suite **open source** (ADR-0008) de herramientas para quien dirige partidas **presenciales**
  de **D&D 5e**. Las herramientas **comparten información** y valen más juntas que por
  separado, pero cada una resuelve por sí sola un problema real.
- **Diferenciación:** la integración entre herramientas, la **continuidad de la campaña**
  (lo que sabe cada personaje, asuntos pendientes, crónica, historial narrativo) y la **mesa
  presencial** (pantalla de sesión, modo presentación y, después del MVP, móviles de los jugadores).
  Una información creada al construir la campaña se reutiliza como gancho, revelación, recuerdo o
  contexto para interpretar un PNJ, sin volver a escribirla. Ser local y open source es una
  condición, no el argumento: ya existen gestores locales open source.
- La suite **convive** con los cuadernos, el VTT, la mensajería y las notas personales del DM y de
  los jugadores: solo sustituye una herramienta cuando la integración aporta un valor diferencial.

## 2. Personas

| Persona | Plataforma | Necesidad principal |
|---------|------------|---------------------|
| DM **constructor de mundos** (`game-master`) | Web en su ordenador (MVP) | Organizar el mundo (PNJs, lugares, organizaciones, secretos) y encontrarlo todo |
| DM **planificador narrativo** (`game-master`) | Web en su ordenador (MVP) | Preparar escenas probables, motivaciones, ganchos, comodines y arcos; recuperar decisiones y consecuencias |
| Jugador (`player`) | Navegador del móvil (M2) | Recuperar en su diario lo que su PJ ha recibido y recibir mensajes privados, sin distraerse de la mesa |

- Los dos perfiles de DM tienen la misma importancia; improvisar es una necesidad incidental de ambos.
- El público dirige **aventuras propias en mundos existentes**, empieza **campañas nuevas** y
  puede ser principiante o experto. El DM de aventuras publicadas llegará después. Detalle: `AUDIENCE.md`.

## 3. Los tres momentos del DM

| Momento | Objetivo | Interfaz |
|---------|----------|----------|
| **Antes** — preparar | Prepararse lo suficiente para sentirse seguro, sin invertir horas en lo que nadie verá | **Completa**: crear, comprender, planificar y explorar; aquí se organiza y se confirma el canon |
| **Durante** — dirigir | Encontrar, improvisar, capturar y revelar sin romper el ritmo de la mesa | **Pantalla de sesión**: lo preparado, en secciones estables; nada que clasificar |
| **Después** — revisar y recordar | Consolidar lo ocurrido y sus consecuencias sin trabajo administrativo | Bandeja de pendientes, crónica, conocimiento de los PJs y asuntos pendientes |

**Cada historia de usuario indica a qué momento sirve.**

## 4. Principios de producto

1. **Utilidad independiente:** cada módulo resuelve al menos un problema real sin los demás.
2. **Integración voluntaria:** el DM decide qué conectar y con cuánto detalle. En el MVP
   todos los módulos están activos; activarlos o desactivarlos llegará después.
3. **Una sola fuente de verdad:** una entidad o una información tiene una única identidad en toda
   la campaña. Excepción: lo comunicado a un personaje es el registro de lo que se dijo, no una
   segunda verdad (21).
4. **Registrar una vez, aprovechar en muchos contextos**, con el detalle que elija el DM:
   comunicar, preparar o recordar no obligan a redactar de nuevo.
5. **Continuidad narrativa:** las conexiones sirven para recordar decisiones y consecuencias.
6. **Dirigir por encima de documentar:** durante la partida priman la velocidad de consulta, de
   captura y de revelación; organizar y confirmar el canon se hace al preparar y al revisar.
7. **El DM decide el canon:** solo el DM lo confirma y puede cambiarlo, incluso hacia atrás, sin
   justificarlo. Lo que escribe es canon salvo que lo marque como borrador; lo ocurrido en la
   sesión es canon y se puede matizar al revisarlo. Una verdad privada del DM es canon aunque
   nadie la haya descubierto; un plan no es un hecho; un rumor no es una verdad; organizar no es confirmar.
8. **Desactivar un módulo no borra nada.**
9. **Enriquecimiento progresivo:** todo se crea con lo mínimo (un nombre) y se completa
   cuando se quiera; ningún campo es obligatorio salvo el nombre.
10. **La app enriquece la mesa, no compite con ella:** el móvil, con interacciones breves y
    puntuales; la pantalla del DM, solo con lo que necesita para dirigir.
11. **Offline-first:** todo el MVP funciona sin internet; el ordenador del DM es el anfitrión
    de la mesa en red local (ADR-0004).
12. **IA opcional y reactiva:** todo flujo manual es útil sin IA; la IA la inicia el DM, propone
    operaciones que el DM podría hacer a mano y el DM decide.
13. **Contenido abierto:** solo SRD y material con licencia abierta (ADR-0003); homebrew como
    ciudadano de primera (ADR-0005).
14. **Privacidad:** los datos de la mesa se quedan en el ordenador del DM.
15. **Respuestas con procedencia:** toda consulta indica de dónde sale la información y
    distingue lo establecido, lo planificado, lo ocurrido y lo incierto.
16. **Vistas simples por defecto:** la complejidad, solo a petición.
17. **Sin dependencia:** los datos se exportan e importan en formatos abiertos (Markdown).
18. **Crear no es fricción:** el DM disfruta parte de la preparación; se reduce el trabajo
    administrativo, no el creativo.
19. **Libertad de dirección:** la app no impone una forma de preparar, registrar o interpretar;
    el DM decide qué merece documentarse.
20. **Conocimiento individual:** cada personaje sabe lo que ha recibido. Unirse a un grupo o reunirse
    no transmite nada por sí solo; que no haya registro no significa que no lo sepa.
21. **Continuidad histórica:** lo revelado a un personaje no se reescribe al cambiar el mundo; una
    rectificación es una revelación nueva. El conocimiento común de fondo, en cambio, lo ajusta el DM
    libremente (ADR-0015).
22. **Propiedad del diario:** el diario del PJ es del jugador: el DM añade, pero no reescribe lo que
    el PJ ya conoce. Las reglas de retirada y eliminación se fijan en M2.
23. **Relevancia contextual:** las relaciones ayudan a recuperar lo pertinente, sin confundir
    relevancia con conocimiento y sin saturar.

### Niveles de valor

| Nivel | Valor | Dónde |
|-------|-------|-------|
| **1 Memoria narrativa** | Registrar, organizar, consultar, comunicar y recuperar lo ocurrido y lo que sabe cada personaje | M1 (DM) y M2 (jugadores) |
| **2 Perspectivas del mundo** | Entender cómo viven los personajes una misma realidad y aprovechar las conexiones | Sin fase; semillas en M1 |
| **3 Asistencia a la continuidad** | Interpretar el contexto acumulado y proponer cambios bajo supervisión del DM | M4 (IA) |

- Cada nivel es útil sin el siguiente: ninguna historia exige un nivel superior.
- El nivel 1 registra la **procedencia** (sesión de origen, fuente de lo comunicado, de dónde sale
  una información): el diario y la revisión la necesitan y no se puede reconstruir después.
- El nivel 2 distingue lo registrado de lo contextual y nunca afirma desconocimiento.
- El nivel 3 solo propone operaciones del nivel 1; el DM las aprueba.

Cada historia indica su nivel (`value_level`). Cada spec responde a seis preguntas y justifica
cualquier "sí": ¿obliga a clasificar durante la sesión? ¿transmite conocimiento por pertenencia o
por una relación? ¿reescribe algo ya comunicado? ¿exige IA para ser útil? ¿expone la ficha actual
del DM a un jugador? ¿obliga a redactar dos veces lo mismo?

## 5. Alcance del MVP (M1)

El MVP es un **prototipo de investigación** utilizable en partidas reales, **sin IA y sin app
de jugadores**. Sirve para estudiar capacidades, conexiones e interfaces antes de depurar el
producto. La prioridad es **búsqueda, navegación e interfaces pulidas**, por encima de añadir
herramientas. Se entrega en cuatro incrementos utilizables (detalle en `roadmap.md`):

| Incremento | Contenido |
|------------|-----------|
| **M1a — Mundo conectado** | Campañas, PJs mínimos (activos e inactivos), PNJs, ubicaciones, organizaciones, información narrativa (canon y borradores), conocimiento común de los PJs, imágenes de la campaña, búsqueda directa y navegación contextual, vínculos y menciones `@`, exportación/importación Markdown |
| **M1b — Continuidad y planificación** | Sesiones con participantes, captura y bandeja de pendientes, crónica, revelaciones y diario de cada PJ, recuerdos recientes, preparación y pantalla de sesión, ganchos, asuntos pendientes, escenas, cronología, historial narrativo del PNJ, arcos |
| **M1c — Cartografía conectada** | Mapas importados con chinchetas, navegación entre mapas, modo presentación |
| **M1d — Relaciones visibles** | Grafo de relaciones sociales, de solo lectura. Después, el cierre del MVP: primeros pasos y campaña de ejemplo |

### Conceptos que atraviesan todo el MVP

- **Canon, planificación, historia y rumor** se distinguen sobre todo por **dónde viven**: fichas
  e información (canon actual, incluida su parte secreta) · escenas, ganchos y arcos
  (planificación) · acontecimientos de la crónica (historia). Dos marcas ligeras completan la
  distinción: **borrador** (idea aún no confirmada) y **creencia o rumor** (lo que alguien cree o cuenta).
- **Información y acontecimiento** son conceptos distintos: la información describe el mundo y suele
  nacer al crear la campaña (más a menudo borrador o reeditada); el acontecimiento es lo ocurrido en
  una sesión, canon por defecto y matizable al revisarlo.
- **Cuatro tipos de vínculo:** relación del mundo (tipada), relación libre, participación y
  referencia (`@`). Una referencia no implica relación, y ningún vínculo transmite conocimiento.
- **Conocimiento** = qué ha recibido cada personaje en la ficción (ADR-0015). Todo es del DM hasta que lo
  comunica a personajes concretos: **conocimiento común** (bloques de fondo de organizaciones, ubicaciones,
  clases u oficios o conceptos del mundo, que el DM ajusta libremente; M1a) o **revelaciones** (datos concretos que van al
  **diario** y no se reescriben; M1b). Lo comunicado queda pendiente hasta la siguiente sesión (o
  "Actualizar") y pasa a conocido: el DM ve ambos; el jugador, en M2, solo lo conocido.

## 6. Criterio de aceptación del MVP: el recorrido de Elira

Recorrido oficial de aceptación de M1 y escenario BDD de extremo a extremo que crece con cada incremento:

1. Preparación: crear Puerto Gris e importar el mapa de la región con su chincheta.
2. Sesión 1: conocer a Elira, crearla con solo su nombre y vincularla a Puerto Gris.
3. Después: anotar su promesa como asunto pendiente.
4. Sesión 3: abrir la ciudad desde el mapa y encontrar a Elira, su última aparición y la promesa.
5. Consecuencia: Elira cumple, se registra en la crónica y el asunto queda resuelto con su historial.

Cada incremento tiene además su propio recorrido (`roadmap.md`). Elira es también la base de la
campaña de ejemplo.

## 7. Fuera de alcance del producto

- Tablero virtual (VTT) con fichas y niebla de guerra; juego remoto en tiempo real.
- Hojas de personaje completas; simulación del movimiento de PNJs.
- Sistemas de juego distintos de 5e hasta después del MVP (ADR-0005).
- Contenido de reglas con copyright fuera del SRD (ADR-0003).
- Controlar el metajuego, arbitrar la coherencia narrativa o registrar todo lo que saben las personas
  de la mesa.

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
| Audiencia | `docs/discussion/AUDIENCE.md` |
| Módulos y modelo funcional | `docs/discussion/modules.md` |
| Glosario | `docs/discussion/glossary.md` |
| Historias de usuario | `docs/discussion/stories/` |
| Decisiones (ADR) | `docs/discussion/adr/` |
| Specs (SDD) | `specs/<id>-<slug>/` |
| Escenarios BDD | `tests/acceptance/features/` |
| Informes de sub-agentes | `docs/reports/<spec>/` |
| Plantillas | `docs/templates/` |
