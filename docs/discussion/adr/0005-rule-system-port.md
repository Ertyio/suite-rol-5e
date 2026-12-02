---
id: ADR-0005
title: El sistema de reglas es un puerto; el MVP implementa solo 5e SRD
status: accepted
superseded_by: null
date: 2026-12-02
deciders: [propietario del proyecto]
related: [ADR-0002, ADR-0003]
---

# ADR-0005 — Sistema de reglas como puerto

## Contexto

- El MVP es solo para D&D 5e; otros sistemas se estudiarán después del MVP.
- En 5e es habitual usar reglas homebrew (variantes, razas, objetos o tablas propias).
- Con la arquitectura de puertos (ADR-0002), abstraer el sistema de reglas cuesta poco.

## Decisión

1. El dominio no conoce reglas concretas de 5e: las consulta mediante un puerto
   `RuleSystem` definido en `core`.
2. El MVP incluye una única implementación: **5e SRD** (ADR-0003).
3. El homebrew se modela como **capas de configuración sobre un sistema base**
   (añadir o sustituir tablas, criaturas, objetos), no como sistemas nuevos.
4. Cada campaña declara qué sistema y qué capas de homebrew usa.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| Reglas 5e directamente en el dominio | Más rápido al principio | Homebrew y otros sistemas obligarían a reescribir el dominio |
| Puerto + 5e SRD + capas de homebrew (elegida) | Bajo coste; homebrew desde el diseño | Hay que diseñar bien el contrato del puerto |
| Motor de reglas genérico multi-sistema | Máxima flexibilidad | Sobreingeniería antes del MVP |

## Consecuencias

- **Positivas:** homebrew posible sin tocar el dominio; puerta abierta a otros sistemas.
- **Negativas / costes asumidos:** el contrato de `RuleSystem` evolucionará; hay que
  versionarlo.
- **Qué cambia para los agentes:** prohibido codificar valores de reglas 5e fuera del
  adaptador del sistema de reglas.

## Fuera de alcance

- Implementar cualquier sistema distinto de 5e.
- Editor visual de homebrew (será una funcionalidad con su propia spec).
- Automatizar reglas de combate completas.
