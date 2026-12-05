---
id: ADR-0010
title: SQLite con una base por campaña, acceso con SQLDelight y búsqueda con FTS5
status: accepted         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-03
deciders: [propietario del proyecto]
related: [ADR-0001, ADR-0002, ADR-0004, ADR-0009, US-001, US-019, US-022]
---

# ADR-0010 — Persistencia y búsqueda

## Contexto

- ADR-0001 dejó la base de datos para un ADR propio. La app es local, de un solo usuario y
  funciona sin internet (ADR-0004).
- Las campañas están totalmente separadas (US-001); se exportan e importan completas (US-022, US-023).
- La búsqueda debe ser rápida (objetivo propuesto: < 300 ms con 2.000 elementos), ignorar
  mayúsculas y tildes, ordenar por relevancia y señalar coincidencias en partes secretas (US-019).
- El dominio debe poder llevarse a Kotlin Multiplatform en la futura app nativa (ADR-0001, punto 4).
- Decidido por el propietario en la sesión técnica (T03, T04, T06).

## Decisión

1. **SQLite, una base de datos por campaña**, en su propia carpeta dentro de la carpeta de datos
   de la app: `campaigns/<campaignId>/campaign.db` + `campaigns/<campaignId>/images/`. Una base
   índice pequeña (`index.db`) guarda la lista de campañas y su fecha de último uso.
2. El acceso a datos vive en **`adapters/persistence-sqlite`** con **SQLDelight**: SQL escrito a
   mano, Kotlin tipado generado, migraciones SQL numeradas y versionadas por base.
3. Cada funcionalidad define sus puertos de repositorio en su capa `application`; el adaptador los
   implementa. Ninguna funcionalidad accede a tablas de otra.
4. **Búsqueda con SQLite FTS5** dentro de la base de la campaña, con un tokenizador que ignora
   mayúsculas y tildes (`unicode61 remove_diacritics 2`). La gestiona `features/search`:
   - cada funcionalidad envía, al guardar o borrar, su documento de búsqueda (ADR-0009,
     `EntityDescriber`) mediante su puerto `SearchIndexer`;
   - el índice se puede reconstruir completo pidiendo los documentos a todas las funcionalidades.
5. Las imágenes se guardan como ficheros en la carpeta de la campaña, gestionados por un adaptador
   de ficheros; la base guarda solo su metadato.
6. Borrar una campaña es borrar su carpeta y su fila del índice; copiarla es copiar la carpeta.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **SQLite por campaña + SQLDelight + FTS5 (elegida)** | Aislamiento por construcción; copia de seguridad = copiar carpeta; SQL tipado y multiplataforma; búsqueda incluida, sin servicios extra | Varias bases abiertas; migraciones aplicadas a cada base |
| SQLite única con `campaign_id` | Una sola base y una sola migración | Riesgo de mezclar campañas; borrar o copiar una campaña es más complejo |
| Ficheros Markdown como almacenamiento principal | Máxima portabilidad | Vínculos, visibilidad, consistencia y búsqueda mucho más complejos |
| Exposed | Muy usado con Ktor | Solo JVM |
| JDBC directo | Sin dependencias | Mucho código repetitivo y sin tipos |
| Índice en memoria (Lucene) | Búsqueda potente | Dependencia grande; reconstrucción al abrir cada campaña |
| Consultas `LIKE` | Trivial | Lento, sin relevancia ni tratamiento de tildes |

## Consecuencias

- **Positivas:** las campañas no pueden mezclarse; la exportación parte de una única carpeta; la
  persistencia y la búsqueda funcionan sin internet y sin procesos externos.
- **Negativas / costes asumidos:** gestionar el ciclo de vida de varias conexiones (abrir y cerrar
  la base de la campaña activa); las migraciones se aplican a cada campaña al abrirla; el índice de
  búsqueda debe mantenerse sincronizado con cada escritura.
- **Qué cambia para los agentes:**
  - Solo `adapters/persistence-sqlite` conoce SQLDelight y SQL; el dominio y los casos de uso no.
  - Todo cambio de esquema es una migración nueva; nunca se edita una migración publicada.
  - Toda escritura de una entidad actualiza su documento de búsqueda en la misma transacción.

## Fuera de alcance

- Ubicación de la carpeta de datos en cada sistema operativo (spec de M0).
- Cifrado de las bases de datos.
- Sincronización con la nube o entre dispositivos (M5 / app nativa).
- Búsqueda semántica o en lenguaje natural (M4) (enmienda 2026-12-05: renumeración de hitos).

## Enmiendas

| Fecha | Cambio | Motivo | Origen |
|-------|--------|--------|--------|
| 2026-12-05 | Fuera de alcance: la búsqueda semántica o en lenguaje natural pasa de M3 a M4 | Los hitos se renumeran: M3 es Narrativa compartida y la IA pasa a M4 (`roadmap.md`); la decisión no cambia | Propietario, aceptación de ADR-0015 y del plan de hitos; registrada según ADR-0011, punto 1 |
