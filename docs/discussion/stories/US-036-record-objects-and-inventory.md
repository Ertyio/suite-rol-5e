---
id: US-036
title: registrar objetos, quién los tiene y dónde están
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante, despues]
value_level: 1           # 1 memoria narrativa | 2 perspectivas del mundo | 3 asistencia — introduction.md > Niveles de valor
product_features: [F29, F02, F03, F05, F11]
milestone: M1a
spec: "016"
features: []
created: 2026-12-10
---

# US-036 — Registrar objetos, quién los tiene y dónde están

## Historia

**Como** DM
**quiero** registrar los objetos con peso narrativo (una reliquia, un cargamento) y anotar quién los tiene y dónde
están, con una cantidad si me importa
**para** encontrarlos y seguir su rastro sin convertir la campaña en un inventario

## Contexto

Una reliquia que buscan tres facciones o un cargamento robado son hilos habituales de una campaña. Hoy solo caben en
una información o en texto. El propietario decidió una entidad Objeto orientada a la narración, no al inventario, y
que la cantidad sea un dato de la relación y no del objeto (doc 49 §3.2, §4).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la sección "Objetos", cuando creo un objeto escribiendo solo su nombre, entonces existe; sus tipos libres
   (varios), descripción y parte secreta son opcionales y no aparece ningún campo de peso, valor, rareza o estado.
2. Dado la ficha de un PNJ o de un PJ, entonces tiene un campo "Inventario" con sus objetos y su cantidad cuando la hay
   ("Lingotes de vidriacanto · 2,5 kg").
3. Dado el campo "Inventario", cuando pulso "Añadir al inventario", entonces un buscador me ofrece los objetos de la
   campaña y, si escribo uno que no existe, crearlo con ese nombre; al elegirlo se abre directamente el diálogo de la
   relación, con cantidad y unidad opcionales.
4. Dado un objeto del inventario, cuando pulso su "×", entonces la relación se quita y el objeto sigue existiendo.
5. Dado un objeto, entonces puedo indicar que está en una ubicación, con cantidad y unidad opcionales, y la ficha de la
   ubicación lo muestra entre sus objetos.
6. Dado una cantidad decimal ("2,5" y "kg"), cuando edito, exporto e importo la campaña, entonces conserva su valor y su
   unidad sin redondear.
7. Dado que un mercader tiene 2,5 kg de lingotes y un almacén tiene 120 kg de los mismos lingotes, entonces las dos
   cantidades se muestran por separado y nunca se suman.
8. Dado que un PNJ tiene un objeto, entonces la app no crea ni pide su ubicación, y mover al PNJ no mueve el objeto.
9. Dado la ficha de un objeto, entonces navego a quienes lo tienen, a la ubicación donde está, a sus relaciones libres,
   a las informaciones que tratan de él y a sus menciones.

## Alcance

- Entidad Objeto con sección propia, ficha, tipos libres múltiples, descripción y parte secreta.
- Relaciones básicas **Tiene** (PJ o PNJ → objeto) y **Está en** (objeto → ubicación), cada una con cantidad decimal
  opcional y unidad opcional; editables desde las fichas y desde la sección "Relaciones".
- Campo "Inventario" en las fichas de PJ y PNJ (decisión del propietario, 2026-12-10).
- "Trata de" desde una información hacia un objeto; búsqueda, menciones, borrado seguro, navegación y
  exportación/importación.

## Fuera de alcance

- "Tiene" desde una organización: se escribe como relación libre, porque el DM lo deduce por sus miembros o sus
  ubicaciones y así no hay que mantener dos relaciones cuando el objeto cambia de manos (propietario, 2026-12-10).
- "Tiene pistas sobre" (PNJ → objeto): pospuesta hasta las herramientas de sesión (doc 51 Q4).
- Sumar cantidades, saldo de inventario, unicidad del portador o de la ubicación, historial de posesión y objeto
  dentro de objeto (relación libre).
- Bloque de conocimiento común en los objetos; imagen de un objeto.
- Una vista derivada de "objetos de sus miembros" en la ficha de la organización (M3, doc 49 §10).

## Notas y preguntas abiertas

- Decisiones del propietario: doc 49 §3.2, §4.1, §4.2 y §9.2; doc 51 (respuestas y "Inventario").
- "Inventario" es solo el nombre en la interfaz: la relación es "Tiene" y no gestiona existencias (doc 49 §4.1).

## Supuestos introducidos por el agente

- Una relación "Tiene" o "Está en" por par; la cantidad se edita en ella (doc 51 H09).
- La interfaz admite y muestra coma decimal; el paquete usa punto. Cantidad positiva y finita; unidad de hasta 20
  caracteres; unidad sin cantidad permitida (doc 51 H10).
- La ficha de una ubicación muestra también los objetos de sus sububicaciones, con la ruta, como los PNJs (doc 51 H17).
