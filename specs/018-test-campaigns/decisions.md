# Spec 018 — Owner's decisions and DM walkthrough

> Companion of `spec.md`, for the owner's review, the orchestrator's traceability (plan §8), the reviewer and the
> test-writer of the walkthrough's `@ui` scenarios. Implementers do not need it: the FRs and the `.feature` files
> carry everything they build. English, with the owner's answers and the UI texts quoted in Spanish (ADR-0007).

## Owner's decisions → requirements

| Source and answer (quoted) | FR(s) |
|----------------------------|-------|
| Doc 51 Q3: "Lo que quiero es básicamente ampliar la campaña que tenemos sobre Elira para que también sirva a propósitos de testeo sobre conceptos nuevos que tenemos que incorporar dado el análisis de casos reales como Valdris." | FR-001, FR-007 |
| Doc 51 Q9: "Seguir recomendación." (one world, Elira's, with the 14 cases) | FR-001, FR-007 |
| Doc 51 C2: "Valdris y Azgaarnoth sólo las usaremos en local para pruebas puntuales." | §3, NFR-002 |
| Doc 51 Q4: "quiero que pospongamos su inclusión a después de M1a" ("Tiene pistas sobre") | §3, FR-007 case 5 |
| Doc 51, "Tiene" of an organization: "lo dejaría como relación libre" | §3 |
| Doc 46 Q1: "Sí. El prompt opcional no es necesario incluirlo." (AI contract) | FR-010, FR-011, §3 |
| Doc 51 C4: "Esa recomendación desde ChatGPT es demasiado técnica y tú tienes mejor base para resolverlo." | FR-013-FR-016 |
| Chat, 2026-12-13: "Me parece bien" (light instead of sound as the motif; outline first, texts reviewed in the app; short guide and minimal example without ids) | FR-007, FR-010, FR-011 |
| Chat, 2026-12-13: "no quiero pruebas con contenido minimalista sino algo más extenso. De forma que cuando se hagan las pruebas se pueda probar casos más cercanos a la realidad" | FR-002, FR-004, FR-005 |
| Chat, 2026-12-13 (E01): "425 entidades está bien […] No limites el número, simplemente haz las Relaciones coherentes y cuentalas después. Además reduciría las informaciones a 100 y aumentaría Clases a 40, Conceptos a 45 y Objetos a 55." | FR-002, FR-004 |
| Chat, 2026-12-13 (E01): "4 regiones, 22 mazmorras o puntos de campaña como "Fuerte del Bosque" o "Cabaña de Alira", 6 sean pueblos y ciudades, y 6 adyacentes como "El Puerto" o "Granja de los Mathew", y los 22 restantes sean ubicaciones dentro de los pueblos y ciudades como "Barracones", "Castillo Viejo", "Posada Tres Dedos", "Casa de la Vida", etc." | FR-003 |
| Chat, 2026-12-13 (E01): "Me gusta como propones la distribución de Roles; incluye uno para el panteón tipo "Divinidad". No pasa nada si la concentración de NPCs es mayor en algunas Ubicaciones que en otras" | FR-005 |
| Chat, 2026-12-13 (E02): "Los hilos están bien. Me gusta en general, pero incluye también más cosas de en tierra, no sólo todo relacionado con marineros, bajos fondos y el mar. Esto permitirá mayor riqueza expresiva, trasfondo de donde vienen los NPCs y relaciones más complejas." | FR-006 |
| Chat, 2026-12-13 (E03): "Basta con la opción B. El testeo lo trabajaré en profundidad en la revisión del final de M1a." (B: import and the 14 cases only) | FR-007, FR-009, §3 |
| Chat, 2026-12-13 (list of names, L01): "Me parece bien la recomendación sobre los adyacentes." (inside the region, with the free relation "está junto a" to the town) | FR-003 |
| Chat, 2026-12-13: "apruebo la lista tal y como está" (the 425 names, roles and links) | FR-002, FR-004, FR-005, FR-007 |
| Chat, 2026-12-13: "El cambio de recorrido está bien." (walkthrough 1: the item is in "Información", not in "Mencionada en") | FR-007 |
| Chat, 2026-12-13: "creo que es preferible cambiar a las de la app donde haya equivalente para las categorías de las relaciones" (free relations of La Costa Rota) | FR-004, FR-007 |
| Chat, 2026-12-13: "Deja como está el título del embargo; ese tipo de contradicciones por información desactualizada viene hasta bien" (review F7 (a)) | FR-007 |

## DM walkthrough

> Both start with the test campaign already imported. Each is a `@ui` scenario.

1. **"De la Aguja del Alba a su mundo"** (doc 52 §5.1). The game master searches "Aguja" and opens **Aguja del Alba**.
   The sheet shows who has it, Yvaine Torsk, and no location. Under its relations they see the Orden del Segundo Faro,
   which claims it, and open it. From the Orden they open the concept **Doctrina de la Segunda Luz**, and in
   its block "Información" the item **La luz que no responde**, which is linked to it. With "atrás" they return step by step to the Aguja.
2. **"Alias, negrita y homónimos"** (doc 52 §5.2). The game master searches "Tintados" and finds the Compañía
   Cartográfica de Puerto Gris by its alias. In its description "los Tintados" is an alias and "Casa Ledrán" is plain
   bold. They search "Maren" and see two NPCs, told apart by "herrera" and "barquera", and the islet. In the information
   item **No confundir a las Maren**, each of the three mentions opens its own sheet.
