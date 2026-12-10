---
id: ADR-0018
title: Una mención puede conservar el texto con que se escribió en lugar de mostrar el nombre actual
status: accepted         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-10
deciders: [propietario del proyecto]
related: [ADR-0009, ADR-0011, US-021, US-022, US-023, US-038]
---

# ADR-0018 — Menciones con texto propio

## Contexto

- ADR-0009 §3: una mención es el token `@[Nombre](entity:<uuid>)`; "al mostrarse, el token se sustituye por el nombre
  **actual** de la entidad". Al importar un paquete, el texto de un enlace a una entidad se descarta y la mención
  muestra su nombre (formato v1).
- Por eso no se puede mencionar una entidad con otras palabras sin cambiar la prosa: un plural ("los Architects"), un
  artículo ("el Recent Awakening"), un gentilicio ("un Ruin-Holder") o un alias ("Whispering Valley" por The
  Heartlands).
- Al traducir Valdris al formato, **947 enlaces se quedaron como texto plano** por ese motivo (doc 50, L04; doc 51,
  §6).
- Decisiones del propietario:
  - los alias se marcan en el texto y se pueden usar en `@` (doc 49 §5.3);
  - "se ha decidido añadir la capacidad de remarcar parte del texto como contenido mencionable con su propio id, lo
    cual incluye la problemática de los alias" (doc 50, Q3);
  - entre las tres opciones del doc 51, Q1: "Seguir recomendación" (A, esta).
- Por ADR-0011, cambiar ADR-0009 §3 necesita un ADR nuevo.

## Decisión

1. **Dos clases de mención.**
   - Una mención que **sigue al nombre** muestra siempre el nombre actual de la entidad, como hasta ahora.
   - Una mención **de texto propio** muestra siempre el texto con que se escribió, aunque la entidad cambie de nombre.
   - Las dos guardan el id de la entidad: la identidad, la navegación, "Mencionada en" y el borrado no cambian.
2. **Al escribir.**
   - Si el DM elige la entidad en `@` por su nombre, la mención sigue al nombre.
   - Si la elige por un alias, la mención es de texto propio, con el texto del alias.
   - El DM puede dar a cualquier mención un texto propio (un plural, un artículo) o devolverla a seguir el nombre.
3. **Al borrar la entidad**, la mención pasa a texto plano con el texto que mostraba: su último nombre o su texto
   propio (US-021).
4. **Exportar e importar.**
   - El enlace exportado lleva el texto que se muestra.
   - Al importar, un enlace a una entidad cuyo texto coincide con su nombre (sin distinguir mayúsculas ni tildes) da
     una mención que sigue al nombre.
   - Si el texto es otro, da una mención de texto propio, en lugar de perder ese texto.
   - Los paquetes de la versión 1 se siguen importando igual que hoy en todo lo que coincide con el nombre.
5. **Búsqueda.** Se indexa el texto que se muestra.
6. **No cambia:** una mención no implica relación ni transmite conocimiento (ADR-0009, ADR-0015), y sigue
   sincronizando su vínculo `MENTION` al guardar el texto.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **Texto propio en la mención (elegida)** | Cubre alias, plurales, artículos y gentilicios con un solo mecanismo; los alias no necesitan id; la prosa importada no cambia | Hay dos clases de mención que explicar; una mención de texto propio no sigue los cambios de nombre (a propósito) |
| Alias con id propio, al que apunta la mención (lectura literal del doc 50, Q3) | El alias es un objeto con identidad | Más complejo; si se quita la marca, la mención queda huérfana; no cubre plurales ni artículos |
| Mostrar siempre el nombre actual (ADR-0009 §3 sin cambios) | Nada que cambiar | La prosa cambia o el enlace se pierde; en Valdris, 947 enlaces sin mención |

## Consecuencias

- **Positivas:**
  - la prosa del DM no cambia por mencionar algo;
  - una campaña importada conserva sus enlaces con su texto (en Valdris, hasta 947 menciones más);
  - los alias funcionan en `@` sin estructura propia.
- **Negativas / costes asumidos:**
  - renombrar una entidad no actualiza sus menciones de texto propio: "The Gear-Blessed" sigue diciendo eso, que es
    lo que se quiere, pero el DM debe saberlo;
  - el formato del paquete (v2) y el contrato para IA (doc 46) deben describir las dos clases de mención.
- **Qué cambia para los agentes:**
  - al aceptarse, ADR-0009 §3 recibe una enmienda que remite a este ADR (aprobada por el propietario y en su propio
    commit);
  - la base del token sigue siendo `@[…](entity:<uuid>)`;
  - la spec de alias fija cómo se distingue una mención de texto propio y lo documenta en FORMATO.md v2.

## Supuestos introducidos por el agente

El propietario los aceptó con el ADR el 2026-12-10.

- La comparación con el nombre, sin distinguir mayúsculas ni tildes, como el resto de la app.
- Que el DM pueda editar el texto de una mención ya escrita, y devolverla a seguir el nombre.
- Que la búsqueda indexe el texto propio.
- La regla de importación del punto 4.

## Fuera de alcance

- La marca de alias en el texto, su búsqueda y su presentación (spec de alias, doc 49 §5.3).
- La forma concreta del token de texto propio (spec de alias y FORMATO.md v2).
- Mencionar una parte de una entidad (fragmentos organizados, F07).
