---
id: US-038
title: marcar alias en el texto y mencionar con otras palabras
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante, despues]
value_level: 1           # 1 memoria narrativa | 2 perspectivas del mundo | 3 asistencia — introduction.md > Niveles de valor
product_features: [F09, F11, F12]
milestone: M1a
spec: "017"
features: []
created: 2026-12-10
---

# US-038 — Marcar alias en el texto y mencionar con otras palabras

## Historia

**Como** DM
**quiero** marcar en el texto de una ficha los otros nombres de una entidad y mencionarla con las palabras que me
convengan
**para** encontrarla por cualquiera de sus nombres y escribir con naturalidad sin que la app cambie mi prosa

## Contexto

En las campañas reales una misma entidad tiene varios nombres ("Whispering Valley" y "The Heartlands"; "el
Encapuchado", que en secreto es el duque) y se nombra en plural o con artículo. Hoy la búsqueda no prioriza esos
nombres, `@` solo busca por el nombre y una mención muestra siempre el nombre actual: al traducir Valdris, 947 enlaces
quedaron como texto plano (doc 50 L04). El propietario decidió marcar alias con una acción del editor, distinta de la
negrita (doc 49 §5.3), y que la mención conserve el texto que escribió el DM (ADR-0018).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la descripción de una organización, cuando selecciono "Imperio del Terror" y lo marco como alias, entonces se
   ve con una presentación discreta y distinta de la negrita; puedo marcar varios alias y desmarcarlos.
2. Dado ese alias, cuando busco "Imperio del Terror", entonces la organización aparece como coincidencia fuerte, con
   su nombre y su distintivo, sin crear otra entidad.
3. Dado ese alias, cuando escribo `@Imperio` y elijo la organización por su alias, entonces la mención muestra
   "Imperio del Terror" y lleva a la organización; si renombro la organización, la mención sigue diciendo "Imperio del
   Terror".
4. Dado una mención escrita con el nombre, cuando renombro la entidad, entonces muestra el nombre nuevo.
5. Dado una mención, entonces puedo darle otro texto ("los Architects") o devolverla a mostrar el nombre.
6. Dado otra palabra en negrita normal en esa descripción, entonces no es un alias: no aparece en `@` ni cuenta como
   coincidencia fuerte, aunque se siga encontrando como texto.
7. Dado un alias marcado en la parte secreta ("el Encapuchado" del duque), cuando lo busco, entonces el resultado se
   marca como secreto, como cualquier coincidencia en una parte secreta.
8. Dado dos entidades con el mismo alias, entonces `@` y la búsqueda muestran las dos con el alias que coincidió y su
   distintivo, y la mención guarda la que elijo.
9. Dado una campaña con alias y menciones de texto propio, cuando la exporto y la importo, entonces se conservan; al
   importar, un enlace cuyo texto no es el nombre de la entidad da una mención con ese texto.

## Alcance

- Acción del editor para marcar y desmarcar alias en el texto principal y en la parte secreta de las fichas.
- Alias en la búsqueda (coincidencia fuerte de su entidad) y en las sugerencias de `@`.
- Menciones de texto propio (ADR-0018) y su exportación/importación (formato v2).

## Fuera de alcance

- Un campo o formulario de alias.
- Deducir alias de forma automática, con IA o desde la negrita.
- Que el importador interprete documentos de terceros que no estén en el formato de la app.
- Alias en la información: su título y su texto ya son coincidencia fuerte por título y negrita (spec 007).

## Notas y preguntas abiertas

- Decisiones del propietario: doc 49 §5.2, §5.3 y §9.5 (escenario 4); doc 51 Q1 y Q2.
- La sintaxis de la marca y del texto propio en el Markdown se fija en la spec y en FORMATO.md v2.

## Supuestos introducidos por el agente

- La marca se admite en el texto principal de cada ficha (descripción, descripción corta del PJ) y en la parte
  secreta; no en la información (doc 51 H04).
- Las sugerencias de `@` muestran el alias que coincidió ("Lengua de las Mareas · alias: la lengua vieja") (doc 51
  H15).
