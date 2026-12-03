---
id: ADR-0001
title: MVP como aplicación web con frontend React + TypeScript y backend REST en Kotlin (Ktor)
status: accepted
superseded_by: null
date: 2026-12-02
deciders: [propietario del proyecto]
related: [ADR-0002, ADR-0004]
---

# ADR-0001 — Stack del MVP: aplicación web

## Contexto

- Objetivo final: escritorio (DM) + Android e iOS (jugadores).
- Antes de invertir en apps nativas queremos validar el modelo de dominio y las
  funcionalidades con un **MVP web**, más sencillo de construir, probar y distribuir.
- El escritorio del DM debe seguir siendo el anfitrión de la mesa y funcionar sin
  internet (ADR-0004).
- Experiencia previa: React (web) y Kotlin con Jetpack Compose.
- Metodología: BDD con Gherkin en español, mutation testing, tests de arquitectura.

## Decisión

1. El MVP es una **aplicación web**: SPA en **React + TypeScript** (Vite).
2. El backend es **Kotlin + Ktor**, expuesto como **API REST/JSON** documentada con OpenAPI.
3. El backend se ejecuta **en el ordenador del DM** (localhost). Los jugadores podrán
   abrir la app desde el navegador del móvil en la red local, sin app nativa (M2).
4. Dominio y casos de uso viven en módulos **Kotlin puros, sin dependencias de
   framework**, para poder llevarlos a `commonMain` de Kotlin Multiplatform cuando se
   construya la app nativa.
5. La app nativa se decidirá en un ADR posterior al MVP; la opción preferente hoy es la
   alternativa "Kotlin Multiplatform + Compose Multiplatform" de la tabla siguiente.

Herramientas de test (a concretar en la spec de andamiaje):

| Parte | Herramientas |
|-------|--------------|
| Backend | JUnit 5 o posterior (enmienda 2026-12-03) / kotlin-test, Cucumber-JVM (Gherkin en español) contra la API REST, Kover (cobertura), PIT (mutation testing), Konsist (arquitectura) |
| Frontend | Vitest + Testing Library (componentes), Playwright (end-to-end) |

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **Web: React + TS y backend Kotlin/Ktor (elegida)** | Experiencia en React; MVP rápido de iterar; dominio Kotlin reutilizable en la app nativa; ecosistema de test JVM (Cucumber en español, PIT) | Dos lenguajes (TS y Kotlin) |
| Web full TypeScript (React + Node/NestJS o Fastify) | Un solo lenguaje; tipos compartidos entre front y back | El dominio no se reutiliza en una futura app Kotlin; mutation testing y BDD menos maduros que en JVM |
| Next.js full-stack | Un único proyecto | Acopla el dominio al framework, contra ADR-0002 |
| **Kotlin Multiplatform + Compose Multiplatform, con servidor Ktor en el escritorio** | Un lenguaje en todo; Compose ya conocido; escritorio, Android e iOS desde el principio | Mayor coste inicial; iOS exige macOS; demasiada inversión antes de validar el producto. **Candidata para la app nativa posterior al MVP.** |
| Flutter | Maduro en móvil y escritorio | Dart nuevo; servidor e IA en otro lenguaje |

## Consecuencias

- **Positivas:** iteración rápida de UI; el navegador del móvil sirve de cliente de
  jugador sin publicar apps; el dominio no se tira cuando llegue la app nativa.
- **Negativas / costes asumidos:** dos lenguajes y dos cadenas de build; el navegador
  limita el acceso a archivos y hardware locales (la grabación de audio sí es posible).
- **Qué cambia para los agentes:** `scripts/setup.sh` y `scripts/test.sh` envuelven
  Gradle (backend) y npm (frontend); ningún agente los invoca directamente.

## Fuera de alcance

- Apps nativas de escritorio y móvil (ADR posterior al MVP).
- Despliegue en internet, cuentas de usuario y autenticación remota.
- Elección de base de datos, librería de inyección de dependencias o librerías de IA (ADRs propios).
- PWA con funcionamiento offline en el móvil.

## Enmiendas

| Fecha | Cambio | Motivo | Origen |
|-------|--------|--------|--------|
| 2026-12-03 | Herramientas de test del backend: "JUnit 5" pasa a "JUnit 5 o posterior" | Aclaración: JUnit 6 es el sucesor directo (misma API Jupiter, misma licencia EPL-2.0) y Cucumber-JVM 8 lo requiere; la decisión no cambia | Petición del propietario (spec 001, informe de T01); registrada según ADR-0011 |
