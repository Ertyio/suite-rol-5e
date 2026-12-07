# language: es
#
# Tags: @spec-007 -> specs/007-mentions-and-deletion/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-007
Característica: Eliminar entidades
  Para quitar lo que ya no sirve sin dejar rastros rotos
  Como DM
  Quiero eliminar un PNJ, un PJ, una ubicación o una organización sabiendo antes qué se lleva por delante

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- El resumen (FR-011) ---

  @api @FR-011 @T04
  Escenario: El resumen cuenta vínculos y menciones
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio de la Marea"
    Y que existe la ubicación "Puerto Gris"
    Y que el PNJ "Elira" es miembro de la organización "Gremio de la Marea"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que existe la información "Elira vigila el faro"
    Y que la información "Elira vigila el faro" está vinculada a la entidad de tipo "PNJ" "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "@[Elira] y otra vez @[Elira]"
    Y que existe el PNJ "Valther"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Valther" tiene el texto "Rival de @[Elira]"
    Cuando consulto el impacto de eliminar el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 200
    Y el campo "name" de la respuesta es "Elira"
    Y el campo "links.memberships" de la respuesta es el número 1
    Y el campo "links.attitudes" de la respuesta es el número 1
    Y el campo "links.frequents" de la respuesta es el número 1
    Y el campo "links.operatesIn" de la respuesta es el número 0
    Y el campo "links.about" de la respuesta es el número 1
    Y el campo "mentionedIn" de la respuesta es el número 2
    Y el campo "contained" de la respuesta no existe

  @api @FR-011 @T04
  Escenario: Pedir el resumen no cambia nada
    Dado que existe el PNJ "Elira"
    Cuando consulto el impacto de eliminar el elemento de tipo "PNJ" "Elira"
    Y consulto el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 200

  @api @FR-011 @T04
  Escenario: Un PNJ sin nada alrededor tiene un resumen vacío
    Dado que existe el PNJ "Elira"
    Cuando consulto el impacto de eliminar el elemento de tipo "PNJ" "Elira"
    Entonces el campo "links.memberships" de la respuesta es el número 0
    Y el campo "links.attitudes" de la respuesta es el número 0
    Y el campo "links.frequents" de la respuesta es el número 0
    Y el campo "links.about" de la respuesta es el número 0
    Y el campo "links.highlights" de la respuesta es el número 0
    Y el campo "mentionedIn" de la respuesta es el número 0

  @api @FR-011 @T04
  Escenario: El resumen de un PJ cuenta sus destacados
    Dado que existe el PJ "Kael"
    Y que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Y que el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Kael"
    Y que la actitud del PNJ "Elira" está destacada en el PJ "Kael"
    Y que la pertenencia a "Gremio de la Marea" está destacada en el PJ "Kael"
    Cuando consulto el impacto de eliminar el elemento de tipo "PJ" "Kael"
    Entonces el campo "links.memberships" de la respuesta es el número 1
    Y el campo "links.attitudes" de la respuesta es el número 1
    Y el campo "links.highlights" de la respuesta es el número 2

  @api @FR-011 @T04
  Escenario: El resumen de una organización cuenta sus miembros y dónde opera
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la ubicación "Puerto Gris"
    Y que el PNJ "Elira" es miembro de la organización "Gremio de la Marea"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Y que la organización "Gremio de la Marea" opera en la ubicación "Puerto Gris"
    Cuando consulto el impacto de eliminar el elemento de tipo "organización" "Gremio de la Marea"
    Entonces el campo "links.memberships" de la respuesta es el número 2
    Y el campo "links.operatesIn" de la respuesta es el número 1

  @api @FR-011 @T04
  Esquema del escenario: El resumen de algo que no existe
    Cuando consulto el impacto de eliminar un elemento desconocido de tipo "<tipo>"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

    Ejemplos:
      | tipo         |
      | PNJ          |
      | PJ           |
      | ubicación    |
      | organización |
      | información  |

  @ui @FR-011 @T06
  Escenario: Eliminar pide confirmación
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y el PNJ "Elira"
    Y que el PNJ "Elira" frecuenta "Puerto Gris" y está mencionada en 2 textos
    Cuando abro la ficha de "Elira"
    Y elijo "Eliminar" en el menú de la ficha
    Entonces veo el diálogo "Eliminar a Elira" con "1 ubicación frecuentada" y "mencionada en 2 textos"
    Y veo que las menciones quedarán como texto y que no se puede deshacer
    Cuando pulso "Eliminar" en el diálogo
    Entonces se cierra la ficha
    Y "Elira" no aparece en la lista de PNJs ni en la búsqueda

  @ui @FR-011 @T06
  Escenario: Se pide confirmación aunque no haya vínculos
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y el PNJ "Elira"
    Cuando abro la ficha de "Elira"
    Y elijo "Eliminar" en el menú de la ficha
    Entonces veo el diálogo "Eliminar a Elira" con el botón "Eliminar"

  @ui @FR-011 @T06
  Escenario: Cancelar no elimina nada
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y el PNJ "Elira"
    Cuando abro la ficha de "Elira"
    Y elijo "Eliminar" en el menú de la ficha
    Y pulso "Cancelar" en el diálogo
    Entonces la ficha de "Elira" sigue abierta
    Y "Elira" sigue en la lista de PNJs

  # --- Eliminar (FR-012) ---

  @api @FR-012 @T04
  Escenario: Eliminar un PNJ borra sus vínculos
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio de la Marea"
    Y que existe la ubicación "Puerto Gris"
    Y que el PNJ "Elira" es miembro de la organización "Gremio de la Marea"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Y que la actitud del PNJ "Elira" está destacada en el PJ "Kael"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces la respuesta es una lista vacía
    Cuando consulto las actitudes hacia el PJ "Kael"
    Entonces la lista de actitudes no incluye al PNJ "Elira"
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la lista no incluye al PNJ "Elira"
    Cuando consulto la lista de PNJs
    Entonces la lista no contiene a "Elira"
    Cuando busco "elira"
    Entonces hay 0 resultados

  @api @FR-012 @T04
  Escenario: Eliminar un PJ borra sus vínculos y destacados
    Dado que existe el PJ "Kael"
    Y que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Y que el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Kael"
    Y que la pertenencia a "Gremio de la Marea" está destacada en el PJ "Kael"
    Cuando elimino el elemento de tipo "PJ" "Kael"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el elemento de tipo "PJ" "Kael"
    Entonces la respuesta tiene el estado 404
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces la respuesta es una lista vacía
    Cuando consulto las actitudes del PNJ "Elira"
    Entonces la lista de actitudes no incluye al PJ "Kael"
    Cuando busco "kael"
    Entonces hay 0 resultados

  @api @FR-012 @T04
  Escenario: Eliminar una organización borra sus miembros y reindexa a los PJs
    Dado que existe el PJ "Kael"
    Y que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Y que existe la ubicación "Puerto Gris"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Y que el PNJ "Elira" es miembro de la organización "Gremio de la Marea"
    Y que la organización "Gremio de la Marea" opera en la ubicación "Puerto Gris"
    Cuando busco "kael gremio"
    Entonces los resultados incluyen a "Kael"
    Cuando elimino el elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 404
    Cuando consulto las organizaciones del PNJ "Elira"
    Entonces la respuesta es una lista vacía
    Cuando consulto las organizaciones de la ubicación "Puerto Gris"
    Entonces la respuesta es una lista vacía
    Cuando busco "gremio"
    Entonces hay 0 resultados
    Cuando busco "kael gremio"
    Entonces los resultados no incluyen a "Kael"
    Cuando busco "kael"
    Entonces los resultados incluyen a "Kael"

  @api @FR-012 @T04
  Escenario: Eliminar una ubicación borra sus vínculos y reindexa a los PNJs
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que la organización "Gremio de la Marea" opera en la ubicación "Puerto Gris"
    Cuando busco "elira puerto"
    Entonces los resultados incluyen a "Elira"
    Cuando elimino la ubicación "Puerto Gris" sin indicar qué hacer con las contenidas
    Entonces la respuesta tiene el estado 204
    Cuando consulto el elemento de tipo "ubicación" "Puerto Gris"
    Entonces la respuesta tiene el estado 404
    Cuando consulto las ubicaciones que frecuenta el PNJ "Elira"
    Entonces la respuesta es una lista vacía
    Cuando consulto las ubicaciones donde opera la organización "Gremio de la Marea"
    Entonces la respuesta es una lista vacía
    Cuando busco "elira puerto"
    Entonces los resultados no incluyen a "Elira"
    Cuando busco "elira"
    Entonces los resultados incluyen a "Elira"

  @api @FR-012 @T04
  Esquema del escenario: Eliminar algo que no existe
    Cuando elimino un elemento desconocido de tipo "<tipo>"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

    Ejemplos:
      | tipo         |
      | PNJ          |
      | PJ           |
      | ubicación    |
      | organización |

  @api @FR-012 @T04
  Escenario: Eliminar dos veces
    Dado que existe el PNJ "Elira"
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Y elimino el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 404

  @api @FR-012 @T04
  Escenario: Las menciones quedan como texto con el último nombre
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Valther"
    Y que existe el PJ "Kael"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la organización "Gremio de la Marea"
    Y que existe la información con el título "Aviso" y el texto con menciones "Dicen que @[Elira] vigila el faro"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Valther" tiene el texto "Rival de @[Elira]"
    Y que el campo "vínculos" del elemento de tipo "PJ" "Kael" tiene el texto "Le debe una a @[Elira]"
    Y que el campo "parte secreta" del elemento de tipo "ubicación" "Puerto Gris" tiene el texto "La protege @[Elira]"
    Y que el campo "descripción" del elemento de tipo "organización" "Gremio de la Marea" tiene el texto "Paga a @[Elira]"
    Cuando renombro el elemento de tipo "PNJ" "Elira" como "Elira Vance"
    Y elimino el elemento de tipo "PNJ" "Elira Vance"
    Entonces la respuesta tiene el estado 204
    Cuando consulto la información "Aviso"
    Entonces el campo "text" de la respuesta es "Dicen que Elira Vance vigila el faro"
    Cuando consulto el elemento de tipo "PNJ" "Valther"
    Entonces el campo "description" de la respuesta es "Rival de Elira Vance"
    Cuando consulto el elemento de tipo "PJ" "Kael"
    Entonces el campo "bonds" de la respuesta es "Le debe una a Elira Vance"
    Cuando consulto el elemento de tipo "ubicación" "Puerto Gris"
    Entonces el campo "secret" de la respuesta es "La protege Elira Vance"
    Cuando consulto el elemento de tipo "organización" "Gremio de la Marea"
    Entonces el campo "description" de la respuesta es "Paga a Elira Vance"

  @api @FR-012 @T04
  Escenario: Los textos reescritos se encuentran por el nombre que les queda
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "Dicen que @[Elira] vigila el faro"
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Y busco "vigila"
    Entonces los resultados incluyen a "Aviso"
    Y el fragmento del resultado "Aviso" contiene "Elira vigila"
    Y el fragmento del resultado "Aviso" no contiene "entity:"
    Cuando busco "elira"
    Entonces los resultados incluyen a "Aviso"

  @api @FR-012 @T04
  Escenario: Las informaciones vinculadas no se borran
    Dado que existe el PNJ "Elira"
    Y que existe la información "Elira vigila el faro"
    Y que la información "Elira vigila el faro" está vinculada a la entidad de tipo "PNJ" "Elira"
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Y consulto la información "Elira vigila el faro"
    Entonces la respuesta tiene el estado 200
    Y la información "Elira vigila el faro" trata de 0 entidades
    Cuando consulto la lista de información con los filtros:
      | Vínculos | Sin vincular |
    Entonces la lista de información contiene a "Elira vigila el faro"

  # --- Sin cambiar el orden (FR-013) ---

  @api @FR-013 @T04
  Escenario: Reescribir menciones no cambia el orden
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Antigua" y el texto con menciones "Elira lo sabía: @[Elira]"
    Y que existe la información "Valther vende mapas falsos"
    Y que existe la información "El faro lleva dos noches apagado"
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Y consulto la lista de información
    Entonces la lista de información está en este orden:
      | El faro lleva dos noches apagado |
      | Valther vende mapas falsos       |
      | Antigua                          |

  @api @FR-013 @T04
  Escenario: Reescribir menciones no cambia el orden de Mencionada en
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Valther"
    Y que existe la información con el título "Antigua" y el texto con menciones "@[Valther] y @[Elira]"
    Y que existe la información con el título "Reciente" y el texto con menciones "@[Valther] sabe de @[Elira]"
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Y consulto dónde se menciona al elemento de tipo "PNJ" "Valther"
    Entonces las menciones están en este orden:
      | Reciente |
      | Antigua  |

  # --- Ubicaciones con contenidas (FR-014) ---

  @api @FR-014 @T04
  Escenario: El resumen de una ubicación sigue la elección
    Dado que existe la ubicación "Costa Rota"
    Y que existe la ubicación "Puerto Gris" dentro de "Costa Rota"
    Y que existe la ubicación "Muelle" dentro de "Puerto Gris"
    Y que existe la ubicación "Almacén" dentro de "Muelle"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Valther"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que el PNJ "Valther" frecuenta la ubicación "Muelle"
    Cuando consulto el impacto de eliminar la ubicación "Puerto Gris" subiendo las contenidas un nivel
    Entonces la respuesta tiene el estado 200
    Y el campo "name" de la respuesta es "Puerto Gris"
    Y el campo "links.frequents" de la respuesta es el número 1
    Cuando consulto el impacto de eliminar la ubicación "Puerto Gris" y también las contenidas
    Entonces el campo "contained" de la respuesta es el número 2
    Y el campo "links.frequents" de la respuesta es el número 2

  @api @FR-014 @T04
  Escenario: Subir un nivel las ubicaciones contenidas
    Dado que existe la ubicación "Costa Rota"
    Y que existe la ubicación "Puerto Gris" dentro de "Costa Rota"
    Y que existe la ubicación "Muelle" dentro de "Puerto Gris"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Y que existe la ubicación "Almacén" dentro de "Muelle"
    Cuando elimino la ubicación "Puerto Gris" subiendo las contenidas un nivel
    Entonces la respuesta tiene el estado 204
    Cuando consulto la ubicación "Muelle"
    Entonces la ubicación superior es "Costa Rota"
    Y la ruta de la ubicación es "Costa Rota › Muelle"
    Cuando consulto la ubicación "Faro"
    Entonces la ubicación superior es "Costa Rota"
    Cuando consulto la ubicación "Almacén"
    Entonces la ubicación superior es "Muelle"
    Y la ruta de la ubicación es "Costa Rota › Muelle › Almacén"
    Cuando consulto el árbol de ubicaciones
    Entonces la ubicación "Puerto Gris" no aparece en el árbol

  @api @FR-014 @T04
  Escenario: Subir un nivel desde la raíz deja las contenidas en la raíz
    Dado que existe la ubicación "Costa Rota"
    Y que existe la ubicación "Puerto Gris" dentro de "Costa Rota"
    Cuando elimino la ubicación "Costa Rota" subiendo las contenidas un nivel
    Entonces la respuesta tiene el estado 204
    Cuando consulto la ubicación "Puerto Gris"
    Entonces la ubicación no tiene ubicación superior

  @api @FR-014 @T04
  Escenario: Eliminar también las contenidas
    Dado que existe la ubicación "Costa Rota"
    Y que existe la ubicación "Puerto Gris" dentro de "Costa Rota"
    Y que existe la ubicación "Muelle" dentro de "Puerto Gris"
    Y que existe la ubicación "Almacén" dentro de "Muelle"
    Y que existe el PNJ "Valther"
    Y que el PNJ "Valther" frecuenta la ubicación "Almacén"
    Y que existe la información con el título "Aviso" y el texto con menciones "Se esconde en el @[Almacén]"
    Cuando elimino la ubicación "Puerto Gris" y también las contenidas
    Entonces la respuesta tiene el estado 204
    Cuando consulto el elemento de tipo "ubicación" "Muelle"
    Entonces la respuesta tiene el estado 404
    Cuando consulto el elemento de tipo "ubicación" "Almacén"
    Entonces la respuesta tiene el estado 404
    Cuando consulto la ubicación "Costa Rota"
    Entonces la ubicación no contiene otras ubicaciones
    Cuando consulto las ubicaciones que frecuenta el PNJ "Valther"
    Entonces la respuesta es una lista vacía
    Cuando consulto la información "Aviso"
    Entonces el campo "text" de la respuesta es "Se esconde en el Almacén"

  @api @FR-014 @T04
  Escenario: Una ubicación con contenidas pide elegir
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Muelle" dentro de "Puerto Gris"
    Cuando elimino la ubicación "Puerto Gris" sin indicar qué hacer con las contenidas
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Cuando consulto el elemento de tipo "ubicación" "Puerto Gris"
    Entonces la respuesta tiene el estado 200

  @ui @FR-014 @T06
  Escenario: El diálogo de una ubicación con contenidas ofrece dos opciones
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y la ubicación "Muelle" dentro de "Puerto Gris"
    Cuando abro la ficha de "Puerto Gris"
    Y elijo "Eliminar" en el menú de la ficha
    Entonces veo el diálogo "Eliminar Puerto Gris" con el botón principal "Subirlas un nivel" y el botón rojo "Eliminar también las 1 contenidas"
    Cuando pulso "Eliminar también las 1 contenidas" en el diálogo
    Entonces veo que el resumen se recalcula para la elección

  # --- Conocimiento común (spec 008 FR-020) ---

  @spec-008 @api @FR-020 @T03
  Escenario: El resumen cuenta las copias que se conservan
    Dado que existe la organización "Gremio de la Marea"
    Y que existe la ubicación "Puerto Gris"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que existe el PNJ "Elira"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el conocimiento común del elemento de tipo "ubicación" "Puerto Gris" es "Todos saben que el faro lleva años apagado"
    Y que los PJs "Kael;Mira" tienen la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "ubicación" "Puerto Gris"
    Cuando consulto el impacto de eliminar el elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 200
    Y el campo "commonKnowledgeCopies" de la respuesta es el número 2
    Cuando consulto el impacto de eliminar el elemento de tipo "ubicación" "Puerto Gris"
    Entonces el campo "commonKnowledgeCopies" de la respuesta es el número 1
    Cuando consulto el impacto de eliminar el elemento de tipo "PNJ" "Elira"
    Entonces el campo "commonKnowledgeCopies" de la respuesta es el número 0

  @spec-008 @api @FR-020 @T03
  Escenario: Eliminar una fuente no cambia el recuento de copias
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando consulto el impacto de eliminar el elemento de tipo "PJ" "Kael"
    Entonces el campo "commonKnowledgeCopies" de la respuesta es el número 1
    Cuando elimino el elemento de tipo "organización" "Gremio de la Marea"
    Y consulto el impacto de eliminar el elemento de tipo "PJ" "Kael"
    Entonces el campo "commonKnowledgeCopies" de la respuesta es el número 1

  @spec-008 @api @FR-020 @T03
  Escenario: Eliminar un PJ borra sus copias
    Dado que existe la organización "Gremio de la Marea"
    Y que existe la ubicación "Puerto Gris"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el conocimiento común del elemento de tipo "ubicación" "Puerto Gris" es "Todos saben que el faro lleva años apagado"
    Y que los PJs "Kael;Mira" tienen la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "ubicación" "Puerto Gris"
    Cuando consulto el impacto de eliminar el elemento de tipo "PJ" "Kael"
    Entonces el campo "commonKnowledgeCopies" de la respuesta es el número 2
    Cuando elimino el elemento de tipo "PJ" "Kael"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces la lista "assignees" de la respuesta tiene 1 elementos
    Y el PJ "Mira" figura en el bloque como "Al día"
    Cuando consulto el conocimiento común del elemento de tipo "ubicación" "Puerto Gris"
    Entonces la lista "assignees" de la respuesta está vacía
    Cuando consulto el impacto de eliminar el elemento de tipo "organización" "Gremio de la Marea"
    Entonces el campo "commonKnowledgeCopies" de la respuesta es el número 1

  @spec-008 @api @FR-020 @T04
  Escenario: Eliminar un PJ borra sus clases u oficios
    Dado que existe la clase u oficio "Pícaro"
    Y que existe el PJ "Borin"
    Y que el PJ "Borin" tiene la clase u oficio "Pícaro"
    Cuando consulto el impacto de eliminar el elemento de tipo "clase u oficio" "Pícaro"
    Entonces el campo "links.roles" de la respuesta es el número 1
    Cuando elimino el elemento de tipo "PJ" "Borin"
    Entonces la respuesta tiene el estado 204
    Cuando consulto quién tiene la clase u oficio "Pícaro"
    Entonces la respuesta es una lista vacía
    Cuando consulto el impacto de eliminar el elemento de tipo "clase u oficio" "Pícaro"
    Entonces el campo "links.roles" de la respuesta es el número 0

  # --- Relaciones libres (spec 009, FR-019) ---

  @spec-009 @api @FR-019 @T03
  Esquema del escenario: El resumen de cada tipo cuenta sus relaciones libres
    Dado que existe el PNJ "Varo"
    Y que existe el PJ "Kael"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la organización "Gremio de la Marea"
    Y que existe la información "El mapa robado"
    Y que existe la clase u oficio "Herrero"
    Y que existe la relación libre de "<tipo>: <nombre>" hacia "PNJ: Varo" con la etiqueta "conoce a"
    Y que existe la relación libre de "PNJ: Varo" hacia "<tipo>: <nombre>" con la etiqueta "busca a"
    Cuando consulto el impacto de eliminar el elemento de tipo "<tipo>" "<nombre>"
    Entonces la respuesta tiene el estado 200
    Y el campo "links.freeRelations" de la respuesta es el número 2

    Ejemplos:
      | tipo           | nombre             |
      | PJ             | Kael               |
      | ubicación      | Puerto Gris        |
      | organización   | Gremio de la Marea |
      | información    | El mapa robado     |
      | clase u oficio | Herrero            |

  @spec-009 @api @FR-019 @T03
  Escenario: El resumen de una ubicación con sus contenidas cuenta también sus relaciones libres
    Dado que existe la ubicación "Costa Rota"
    Y que existe la ubicación "Puerto Gris" dentro de "Costa Rota"
    Y que existe la ubicación "Muelle" dentro de "Puerto Gris"
    Y que existe el PNJ "Varo"
    Y que existe la relación libre de "ubicación: Puerto Gris" hacia "PNJ: Varo" con la etiqueta "acoge a"
    Y que existe la relación libre de "PNJ: Varo" hacia "ubicación: Muelle" con la etiqueta "vigila"
    Cuando consulto el impacto de eliminar la ubicación "Puerto Gris" subiendo las contenidas un nivel
    Entonces el campo "links.freeRelations" de la respuesta es el número 1
    Cuando consulto el impacto de eliminar la ubicación "Puerto Gris" y también las contenidas
    Entonces el campo "links.freeRelations" de la respuesta es el número 2

  @spec-009 @api @FR-019 @T03
  Escenario: El resumen cuenta las relaciones libres
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la organización "Gremio de la Marea"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Y que existe la relación libre de "PNJ: Varo" hacia "PNJ: Elira" con la etiqueta "debe dinero a"
    Y que existe la relación libre de "organización: Gremio de la Marea" hacia "PNJ: Elira" con la etiqueta "vigila a"
    Cuando consulto el impacto de eliminar el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 200
    Y el campo "links.freeRelations" de la respuesta es el número 3
    Cuando consulto el impacto de eliminar el elemento de tipo "PNJ" "Varo"
    Entonces el campo "links.freeRelations" de la respuesta es el número 2
    Cuando consulto el impacto de eliminar el elemento de tipo "organización" "Gremio de la Marea"
    Entonces el campo "links.freeRelations" de la respuesta es el número 1

  @spec-009 @api @FR-019 @T03
  Escenario: Una entidad sin relaciones libres tiene el recuento a cero
    Dado que existe el PNJ "Elira"
    Cuando consulto el impacto de eliminar el elemento de tipo "PNJ" "Elira"
    Entonces el campo "links.freeRelations" de la respuesta es el número 0

  @spec-009 @api @FR-019 @T03
  Escenario: Eliminar una entidad elimina sus relaciones libres
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Y que existe la relación libre de "ubicación: Puerto Gris" hacia "PNJ: Elira" con la etiqueta "vio nacer a"
    Y que existe la relación libre de "PNJ: Varo" hacia "ubicación: Puerto Gris" con la etiqueta "teme a"
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto la relación "hermana de"
    Entonces la respuesta tiene el estado 404
    Cuando consulto la relación "vio nacer a"
    Entonces la respuesta tiene el estado 404
    Cuando consulto las relaciones libres
    Entonces la respuesta tiene 1 elementos
    Y la respuesta incluye la relación "teme a"
    Cuando consulto el impacto de eliminar el elemento de tipo "PNJ" "Varo"
    Entonces el campo "links.freeRelations" de la respuesta es el número 1
    Cuando consulto el PNJ "Varo"
    Entonces la respuesta tiene el estado 200

  # Spec 010 FR-011 changes this spec 009 scenario: entities are no longer found by their relations' labels; the
  # relation itself is found, and deleting one end removes it from search (spec 010 FR-012).
  @spec-009 @spec-010 @api @FR-019 @FR-012 @T03
  Escenario: Eliminar una entidad quita de la búsqueda su relación con el otro extremo
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando busco "hermano"
    Entonces los resultados incluyen la relación "Varo — hermano de → Elira"
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Y busco "hermano"
    Entonces ninguna relación está entre los resultados

  @spec-009 @ui @FR-019 @T04
  Escenario: El diálogo de eliminar muestra las relaciones libres
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" con las relaciones "hermana de" y "rival de" de "Elira" hacia "Varo"
    Y abro la ficha del PNJ "Elira" y pulso "Eliminar"
    Entonces el diálogo de eliminar muestra "2 relaciones libres"
    Cuando confirmo la eliminación
    Y voy a la sección "Relaciones"
    Entonces veo el texto "Aún no hay relaciones libres"
