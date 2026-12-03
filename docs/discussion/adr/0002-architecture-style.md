---
id: ADR-0002
title: Monolito modular con Clean Architecture por módulo, puertos y adaptadores, Strategy y comunicación síncrona REST
status: accepted
superseded_by: null
date: 2026-12-02
deciders: [propietario del proyecto]
related: [ADR-0001, ADR-0005]
---

# ADR-0002 — Estilo de arquitectura

## Contexto

- La app es una **suite**: cada DM activa las funcionalidades que quiere usar.
- Hay muchas dependencias intercambiables: modelos de IA locales o en la nube,
  transcripción, almacenamiento, sistema de reglas (5e, homebrew), algoritmos de generación.
- Se busca la máxima testeabilidad y modularidad, sin complejidad prematura: el MVP es
  pequeño, pero debe poder crecer o separarse si hace falta.
- Análisis detallado: `docs/didactic/03-clean-vs-hexagonal-architecture.md`.

## Decisión

1. **Monolito modular.** Un único despliegue, dividido en módulos de Gradle:
   - `core/*`: base que comparten todas las funcionalidades (campaña, puerto del sistema
     de reglas, puertos de IA, registro de módulos activables).
   - `features/*`: una funcionalidad activable cada una (PNJs, mapas, diario…).
   - `adapters/*`: implementaciones concretas de puertos (persistencia, IA, REST…).
   - `apps/api`: punto de entrada Ktor y *composition root* (dónde se conectan puertos y adaptadores).
   - `web/`: frontend, organizado también por funcionalidad (`web/src/features/<feature>`).
2. **Clean Architecture dentro de cada módulo**: `domain` → `application` (casos de uso
   y puertos) → `presentation`. Las dependencias apuntan siempre hacia el dominio.
3. **Hexagonal en los bordes: un puerto por cada tipo de adaptador.** Toda dependencia
   externa (base de datos, IA, ficheros, reloj, aleatoriedad) entra por un puerto de
   salida; los casos de uso son los puertos de entrada que expone el adaptador REST.
4. **Patrón Strategy siempre que sea posible.** Algoritmos y proveedores
   intercambiables se modelan como estrategias tras una interfaz y se eligen por
   configuración: generadores de mapas y PNJs, sistemas de reglas y capas de homebrew,
   proveedores de IA.
5. **Sin eventos por ahora.** No hay eventos de dominio ni bus de mensajes. Si una
   funcionalidad necesita datos de otra, **declara su propio puerto** (p. ej. el diario
   declara `NpcDirectory`) y el *composition root* lo implementa llamando a un caso de
   uso público de la otra funcionalidad. Una funcionalidad **nunca importa** a otra.
6. **Comunicación exclusivamente REST/JSON**, documentada con OpenAPI. Sin gRPC.
7. Las reglas de dependencia se verifican con tests de arquitectura (Konsist).

### Gobierno de `core`

Objetivo: que `core` no pueda crecer sin un paso explícito y visible.

1. **Lista cerrada de módulos, nombrados por responsabilidad**: `core/campaign`,
   `core/rules`, `core/ai-ports`, `core/feature-registry` y `core/entity-graph` (enmienda
   2026-12-03, ADR-0009). Crear otro requiere un ADR.
   Nombres prohibidos en todo el proyecto: `common`, `shared`, `utils`, `helpers`, `misc`.
2. **Las tareas de `features/*` nunca incluyen `core/**` en sus archivos permitidos.**
   Un cambio en `core` es una tarea propia, aprobada por el propietario del proyecto.
3. **API pública congelada**: volcado `.api` por módulo (Binary Compatibility Validator);
   los tests fallan si la API cambia sin actualizar el volcado, y ese cambio se revisa a mano.
4. **Regla de admisión**: algo entra en `core` solo cuando **dos o más funcionalidades**
   ya lo usan; mientras tanto, vive en la funcionalidad que lo necesita.
5. **Contrato `MODULE.md`** por módulo de `core`: responsabilidad, API, fuera de alcance
   y dependencias permitidas.
6. **Auditoría periódica** de declaraciones de `core` con menos de dos consumidores
   (informe, no bloqueo).

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| Capas globales de Clean Architecture | Muy conocida | Capas horizontales que cruzan todas las funcionalidades; mal encaje con módulos activables |
| Microservicios | Escalado independiente | Coste operativo desproporcionado para un MVP local |
| Eventos de dominio desde el principio | Desacoplamiento temporal | Complejidad (orden, consistencia, depuración) antes de necesitarla |
| gRPC | Contratos tipados y rendimiento | Peor soporte en navegador; menos simple de depurar que REST |
| **Monolito modular + Clean por módulo + puertos, Strategy y REST síncrono (elegida)** | Simple de desplegar y depurar; módulos activables y testeables por separado; los agentes trabajan en un módulo sin pisarse | Más módulos de Gradle; hay que vigilar que `core` no crezca sin control |

## Consecuencias

- **Positivas:**
  - "Tests core" y "tests específicos" coinciden con `core/*` y `features/*`; cada
    tarea de sub-agente se limita de forma natural a un módulo.
  - **Migrar a eventos o a servicios separados** después consiste en sustituir el
    adaptador de un puerto (llamada síncrona) por otro (evento o llamada remota), sin
    tocar dominio ni casos de uso.
- **Negativas / costes asumidos:**
  - Subir algo a `core` es lento a propósito; a veces se duplicarán tipos pequeños entre funcionalidades.
  - El *composition root* concentra el cableado entre funcionalidades y crecerá.
  - Solo con REST, lo que requiera tiempo real (p. ej. mensajes privados en M2) usará
    sondeo periódico hasta que un ADR decida otra cosa.
- **Qué cambia para los agentes:** los "Allowed files" de cada tarea se expresan por
  módulo; importar de otra funcionalidad, o una librería externa fuera de un adaptador,
  es un error de arquitectura.

## Fuera de alcance

- Eventos de dominio, colas y buses de mensajes.
- gRPC, WebSockets y Server-Sent Events.
- Carga de módulos en tiempo de ejecución (plugins de terceros): los módulos se activan
  o desactivan, pero se compilan con la app.
- Microservicios o backend en la nube.

## Enmiendas

| Fecha | Cambio | Motivo | Origen |
|-------|--------|--------|--------|
| 2026-12-03 | Gobierno de `core`, punto 1: se añade `core/entity-graph` a la lista cerrada | Consecuencia directa de un ADR aceptado | ADR-0009; registrada según ADR-0011 |
