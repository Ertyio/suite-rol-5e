---
id: US-035
title: registrar conceptos del mundo
status: done             # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, despues]
value_level: 1           # 1 memoria narrativa | 2 perspectivas del mundo | 3 asistencia — introduction.md > Niveles de valor
product_features: [F28, F07, F10, F11]
milestone: M1a
spec: "014"
features: []
created: 2026-12-10
---

# US-035 — Registrar conceptos del mundo

## Historia

**Como** DM
**quiero** registrar idiomas, culturas, pueblos, doctrinas, materiales, tradiciones o hitos de la historia como
conceptos del mundo con tipos libres
**para** conectarlos con el resto de la campaña, encontrarlos y dar su saber de fondo a los PJs, sin forzarlos a ser
una organización o una información

## Contexto

Al traducir Valdris, 115 informaciones eran en realidad un pueblo, una época, un material o un idioma (doc 50 §4). La
civilización desaparecida era lo más enlazado de la campaña y no tenía ficha. El propietario decidió una entidad
propia, acotada y con tipos libres, que no es un cajón de sastre (doc 49 §3.1).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la sección "Conceptos del mundo", cuando creo un concepto escribiendo solo su nombre, entonces existe y puedo
   añadir y quitar varios tipos libres, con sugerencias de los ya usados en la campaña.
2. Dado un concepto, entonces puedo escribir su descripción, su parte secreta y su bloque de conocimiento común, todos
   opcionales y con menciones `@`.
3. Dado un concepto con bloque, cuando lo copio a un PJ y después cambio el bloque, entonces la copia del PJ no cambia
   y se marca "Desactualizado" (ADR-0016, ADR-0017).
4. Dado un PJ con una relación libre hacia un concepto, entonces el PJ no recibe su conocimiento común sin que el DM
   lo copie.
5. Dado un concepto, entonces lo encuentro en la búsqueda (también filtrando por su tipo de entidad), lo menciono con
   `@`, veo su "Mencionada en" y lo puedo relacionar libremente con cualquier entidad.
6. Dado una información, entonces puede tratar de un concepto y de una clase u oficio, además de los tipos de hoy.
7. Dado dos conceptos con el mismo nombre, entonces el segundo pide un distintivo; un concepto y una organización
   pueden llamarse igual.
8. Dado un concepto, cuando lo elimino, entonces veo antes su impacto, sus menciones pasan a texto y las copias de los
   PJs se conservan.
9. Dado una campaña exportada con conceptos, cuando la importo, entonces los conceptos vuelven con sus tipos, textos,
   bloque, relaciones y menciones; una campaña exportada antes de existir los conceptos se sigue importando.

## Alcance

- Entidad, sección propia en la barra lateral, ficha, tipos libres múltiples, descripción, parte secreta y bloque de
  conocimiento común.
- "Trata de" desde una información hacia conceptos y clases u oficios.
- Búsqueda, menciones, relaciones libres, borrado seguro, navegación contextual y exportación/importación.
- Límite del bloque de conocimiento común: 20 000 caracteres, para todas las fuentes (doc 51 Q8).

## Fuera de alcance

- Campos especiales según el tipo elegido; jerarquía obligatoria entre conceptos (un dialecto de un idioma es una
  relación libre).
- Entidades especializadas de idioma, cultura, religión, nación, era, criatura o conjuro (doc 49 §3.1).
- Un vínculo tipado de PJ o PNJ a concepto ("habla", "pertenece a"): relación libre.
- Convertir una información en concepto (va con US-014/US-015).

## Notas y preguntas abiertas

- Decisiones del propietario: doc 49 §3.1, §5.1 y §9.1; doc 51 Q6 y Q8.
- Distinción con la información: "Lengua de las Mareas" es un concepto; "la lengua ya no se habla en la costa" es una
  información sobre él (doc 49 §3.1).

## Supuestos introducidos por el agente

- **Nuevo:** tipos sugeridos de partida para una campaña sin conceptos (idioma, cultura, pueblo, material, doctrina,
  tradición, tecnología, historia, criatura, fenómeno), como las categorías de relación; sin "acontecimiento", que es
  un término de M1b (doc 51 H05, H06).
- Que el límite de 20 000 se aplique a todos los bloques y no solo a los de conceptos.
