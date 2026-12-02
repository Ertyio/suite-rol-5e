---
id: ADR-0003
title: Solo contenido de reglas con licencia abierta (SRD 5e, CC-BY-4.0) y sin marcas registradas
status: accepted
superseded_by: null
date: 2026-12-02
deciders: [propietario del proyecto]
related: [ADR-0005]
---

# ADR-0003 — Licencias de contenido

## Contexto

- La app es open source y se distribuirá públicamente.
- Funcionalidades como el RAG de reglas, las plantillas de PNJs o el manual de reglas
  necesitan contenido de D&D 5e.
- Wizards of the Coast publica el System Reference Document (SRD 5.1 y SRD 5.2) bajo
  Creative Commons Attribution 4.0. El resto de libros (PHB, DMG, MM…) tiene copyright.
- "Dungeons & Dragons" y "D&D" son marcas registradas.

## Decisión

1. El contenido de reglas que **se distribuye con la app** procede únicamente del SRD 5e
   (CC-BY-4.0) u otras fuentes con licencia abierta compatible, con la atribución exigida.
2. El nombre, el logotipo y la publicidad de la app **no usan marcas registradas**. Se
   permite una mención descriptiva de compatibilidad ("compatible con la 5.ª edición"),
   según los términos de la licencia.
3. El usuario puede **importar su propio material** (PDFs, notas, imágenes) para uso local.
   La app nunca lo redistribuye ni lo sube a servicios de terceros sin acción explícita.
4. Assets incluidos (imágenes, música, efectos) solo con licencia que permita
   redistribución; cada asset registra su origen y su licencia.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| Solo SRD + contenido del usuario (elegida) | Legalmente seguro para un proyecto público | El SRD no incluye todo el contenido de los libros |
| Incluir contenido de los libros | Más completo | Infracción de copyright; riesgo de retirada del proyecto |

## Consecuencias

- **Positivas:** el proyecto puede publicarse sin riesgo legal en el contenido.
- **Negativas / costes asumidos:** necesitamos un sistema de importación de contenido del
  usuario y metadatos de licencia por asset.
- **Qué cambia para los agentes:** prohibido añadir texto de reglas, nombres o imágenes
  que no procedan del SRD o de una fuente con licencia registrada en el repositorio.

## Fuera de alcance

- La licencia del **código** de la app (pendiente de su propio ADR: MIT, Apache-2.0, GPL, AGPL…).
- Política de contenido generado por IA.
