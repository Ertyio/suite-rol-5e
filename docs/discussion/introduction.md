# Introducción — Suite de herramientas para Dungeon Masters

> Documento de contexto para sesiones y sub-agentes. Límite: 300 líneas
> (comprobado por `scripts/check-docs.sh`). Objetivo: < 200 líneas.
> Estado: **borrador** — el alcance del MVP está pendiente de aceptación.

## 1. Propósito

Suite **open source** de herramientas para quien dirige partidas de **D&D 5e**. Cada DM
activa solo las funcionalidades que le interesan: la app no impone un flujo de trabajo,
ofrece piezas que se combinan.

## 2. Personas

| Persona | Plataforma | Necesidad principal |
|---------|------------|---------------------|
| Dungeon Master (`game-master`) | Web en su ordenador (MVP); escritorio nativo después | Preparar la campaña, construir el mundo, dirigir y registrar las sesiones |
| Jugador (`player`) | Navegador del móvil (MVP); app Android/iOS después | Recibir información privada, aportar a la historia dentro y fuera de la mesa |

## 3. Propuesta de valor

1. Herramientas algorítmicas para preparar partidas: mapas por capas, PNJs, ubicaciones.
2. Memoria de la campaña: diario de sesiones con hechos estructurados y lore consultable.
3. Nuevas dinámicas de mesa: mensajes privados y side stories para jugadores ausentes.
4. IA opcional, local por defecto, que potencia las funcionalidades sin ser imprescindible.

## 4. Alcance del producto (MVP)

<!-- Pendiente de aceptación. Propuesta: solo escritorio, sin IA: núcleo de campaña,
     PNJs con categorías, ubicaciones, diario manual, búsqueda de texto y constructor
     de mapas recortado. -->

## 5. Fuera de alcance del producto

<!-- Pendiente de validar: tablero virtual (VTT), juego remoto en tiempo real,
     hojas de personaje completas, sistemas distintos de 5e. -->

- Sistemas de juego distintos de 5e hasta después del MVP (ADR-0005).
- Contenido de reglas con copyright fuera del SRD (ADR-0003).

## 6. Principios

1. **Modular:** cada funcionalidad se puede activar o desactivar (ADR-0002).
2. **Offline-first:** el escritorio funciona sin internet y es el anfitrión de la mesa
   en red local (ADR-0004).
3. **IA opcional e intercambiable:** modelos locales por defecto, nube como opción;
   la IA propone y el DM decide qué es canon.
4. **Contenido abierto:** solo SRD 5e y material con licencia abierta; el material del
   usuario es local (ADR-0003).
5. **Homebrew como ciudadano de primera:** el sistema de reglas es un puerto (ADR-0005).
6. **Privacidad:** los datos de la mesa (incluidas grabaciones) se quedan en el
   dispositivo del DM salvo acción explícita.

## 7. Restricciones

- Plataformas: MVP web; objetivo final escritorio (DM) + Android e iOS (jugadores).
- Stack del MVP: aplicación web, React + TypeScript y backend REST en Kotlin/Ktor
  ejecutado en el ordenador del DM (ADR-0001). Apps nativas después del MVP.
- Licencia del código: pendiente.

## 8. Mapa de documentación

| Qué | Dónde |
|-----|-------|
| Historias de usuario | `docs/discussion/stories/` |
| Decisiones (ADR) | `docs/discussion/adr/` |
| Glosario | `docs/discussion/glossary.md` |
| Specs (SDD) | `specs/<id>-<slug>/` |
| Escenarios BDD | `tests/acceptance/features/` |
| Informes de sub-agentes | `docs/reports/<spec>/` |
| Plantillas | `docs/templates/` |
