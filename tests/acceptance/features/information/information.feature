# language: es
#
# Tags: @spec-006 -> specs/006-information/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-006
Característica: Información
  Para apuntar al momento un hecho, un rumor o un dato del mundo
  Como DM
  Quiero guardar una información con solo su texto y vincularla a lo que trata

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-001 @FR-008 @T03
  Escenario: Crear una información solo con el texto
    Cuando creo la información con el texto "Valther vende mapas falsos en el muelle"
    Entonces la respuesta tiene el estado 201
    Y el campo "id" de la respuesta es un UUID versión 7
    Y el campo "text" de la respuesta es "Valther vende mapas falsos en el muelle"
    Y el campo "title" de la respuesta no existe
    Y la lista "about" de la respuesta está vacía
    Cuando consulto la lista de información
    Entonces la lista de información contiene a "Valther vende mapas falsos en el muelle"

  @api @FR-001 @T03
  Escenario: Una información sin texto no se guarda
    Cuando creo la información con el texto "   "
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Cuando consulto la lista de información
    Entonces la respuesta es una lista vacía

  @api @FR-001 @T03
  Escenario: Vaciar el texto de una información no la borra
    Dado que existe la información "Valther vende mapas falsos"
    Cuando vacío el texto de la información "Valther vende mapas falsos"
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Cuando consulto la información "Valther vende mapas falsos"
    Entonces el campo "text" de la respuesta es "Valther vende mapas falsos"

  @api @FR-001 @T03
  Esquema del escenario: Los límites del título y del texto
    Cuando intento crear una información con el campo "<campo>" de <longitud> caracteres
    Entonces la respuesta tiene el estado <estado>

    Ejemplos:
      | campo | longitud | estado |
      | title | 120      | 201    |
      | title | 121      | 400    |
      | text  | 20000    | 201    |
      | text  | 20001    | 400    |

  @api @FR-001 @FR-008 @T03
  Escenario: Una información nueva es canon
    Cuando creo la información con el texto "El Gremio de la Marea controla el muelle"
    Entonces la respuesta tiene el estado 201
    Y el campo "draft" de la respuesta es "false"
    Y el campo "rumor" de la respuesta es "false"

  @api @FR-002 @T03
  Escenario: Ponerle título a una información
    Cuando creo la información con el título "Los mapas de Valther" y el texto "Valther vende mapas falsos en el muelle"
    Entonces la respuesta tiene el estado 201
    Y el campo "title" de la respuesta es "Los mapas de Valther"
    Y el campo "displayName" de la respuesta es "Los mapas de Valther"
    Cuando quito el título de la información "Los mapas de Valther"
    Entonces la respuesta tiene el estado 200
    Y el campo "title" de la respuesta no existe
    Y el campo "displayName" de la respuesta es "Valther vende mapas falsos en el muelle"

  @api @FR-002 @T03
  Escenario: Sin título se muestra el principio del texto
    Cuando creo la información con el texto "Se dice que bajo el faro de Puerto Gris hay una cámara sellada por el Gremio de la Marea"
    Entonces la respuesta tiene el estado 201
    Y el campo "displayName" de la respuesta es "Se dice que bajo el faro de Puerto Gris hay una cámara…"
    Cuando consulto la lista de información
    Entonces la lista de información contiene a "Se dice que bajo el faro de Puerto Gris hay una cámara…"

  @api @FR-002 @T03
  Escenario: El principio del texto no muestra la sintaxis Markdown
    Cuando creo la información con el texto "**Valther** vende *mapas* falsos"
    Entonces la respuesta tiene el estado 201
    Y el campo "displayName" de la respuesta es "Valther vende mapas falsos"
    Y el campo "text" de la respuesta es "**Valther** vende *mapas* falsos"

  @api @FR-005 @T03
  Escenario: Vincular una información a una ubicación
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la información "El faro lleva dos noches apagado"
    Cuando vinculo la información "El faro lleva dos noches apagado" a la entidad de tipo "ubicación" "Puerto Gris"
    Entonces la respuesta tiene el estado 204
    Y la información "El faro lleva dos noches apagado" trata de la entidad de tipo "ubicación" "Puerto Gris"
    Cuando consulto la lista de información
    Entonces en la lista de información, "El faro lleva dos noches apagado" trata de "Puerto Gris"
    Y en la lista de información, "El faro lleva dos noches apagado" trata de "Puerto Gris" de tipo "LOCATION"

  @api @FR-004 @FR-005 @T03
  Escenario: Crear una información ya vinculada a una entidad
    Dado que existe el PNJ "Elira"
    Cuando creo la información con el texto "Elira debe dinero al Gremio" vinculada a la entidad de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 201
    Y la información "Elira debe dinero al Gremio" trata de la entidad de tipo "PNJ" "Elira"

  @api @FR-004 @T03
  Escenario: Crear una información vinculada a una entidad que no existe
    Cuando creo la información con el texto "Un rumor sin dueño" vinculada a una entidad desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando consulto la lista de información
    Entonces la respuesta es una lista vacía

  @api @FR-005 @T03
  Escenario: Vincular una información existente desde la ficha
    Dado que existe el PNJ "Valther"
    Y que existe la información "Valther vende mapas falsos"
    Cuando vinculo la información "Valther vende mapas falsos" a la entidad de tipo "PNJ" "Valther"
    Y consulto la lista de información con los filtros:
      | Entidad | PNJ Valther |
    Entonces la lista de información contiene a "Valther vende mapas falsos"

  @api @FR-005 @T03
  Escenario: Vincular dos veces no duplica el vínculo
    Dado que existe la organización "Gremio de la Marea"
    Y que existe la información "El Gremio controla el muelle"
    Cuando vinculo la información "El Gremio controla el muelle" a la entidad de tipo "organización" "Gremio de la Marea"
    Y vinculo la información "El Gremio controla el muelle" a la entidad de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 204
    Y la información "El Gremio controla el muelle" trata de 1 entidades

  @api @FR-005 @T03
  Escenario: Una entidad desconocida no se puede vincular
    Dado que existe la información "El faro lleva dos noches apagado"
    Cuando vinculo la información "El faro lleva dos noches apagado" a una entidad desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-005 @FR-006 @T03
  Escenario: Desvincular desde cualquiera de los lados
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe la información "Elira vigila el faro de Puerto Gris"
    Y que la información "Elira vigila el faro de Puerto Gris" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Y que la información "Elira vigila el faro de Puerto Gris" está vinculada a la entidad de tipo "PNJ" "Elira"
    Cuando desvinculo la información "Elira vigila el faro de Puerto Gris" de la entidad de tipo "ubicación" "Puerto Gris"
    Entonces la respuesta tiene el estado 204
    Cuando consulto la lista de información con los filtros:
      | Entidad | ubicación Puerto Gris |
    Entonces la respuesta es una lista vacía
    Cuando consulto la lista de información con los filtros:
      | Entidad | PNJ Elira |
    Entonces la lista de información contiene a "Elira vigila el faro de Puerto Gris"
    Cuando desvinculo la información "Elira vigila el faro de Puerto Gris" de la entidad de tipo "PNJ" "Elira"
    Y consulto la información "Elira vigila el faro de Puerto Gris"
    Entonces la respuesta tiene el estado 200
    Y la lista "about" de la respuesta está vacía

  @api @FR-005 @T03
  Escenario: Quitar un vínculo que no existe no es un error
    Dado que existe el PNJ "Elira"
    Y que existe la información "Elira vigila el faro"
    Cuando desvinculo la información "Elira vigila el faro" de la entidad de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 204

  @api @FR-006 @T03
  Escenario: La ficha del PJ lista su información
    Dado que existe el PJ "Kael"
    Y que existe la información "Kael lleva la marca del Abismo"
    Y que existe la información "Kael debe una vida a Elira"
    Y que existe la información "Nadie sabe de Kael"
    Y que la información "Kael lleva la marca del Abismo" está vinculada a la entidad de tipo "PJ" "Kael"
    Y que la información "Kael debe una vida a Elira" está vinculada a la entidad de tipo "PJ" "Kael"
    Cuando consulto la lista de información con los filtros:
      | Entidad | PJ Kael |
    Entonces la respuesta tiene el estado 200
    Y la lista de información tiene 2 elementos
    Y la lista de información no contiene a "Nadie sabe de Kael"
    Y la lista de información está en este orden:
      | Kael debe una vida a Elira      |
      | Kael lleva la marca del Abismo  |

  @api @FR-007 @T03
  Escenario: La misma información desde dos fichas
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la información "Elira vigila el faro" con el título "La vigilia del faro"
    Y que la información "La vigilia del faro" está vinculada a la entidad de tipo "PNJ" "Elira"
    Y que la información "La vigilia del faro" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Cuando cambio el título de la información "La vigilia del faro" a "El faro vigilado"
    Y consulto la lista de información con los filtros:
      | Entidad | PNJ Elira |
    Entonces la lista de información contiene a "El faro vigilado"
    Cuando consulto la lista de información con los filtros:
      | Entidad | ubicación Puerto Gris |
    Entonces la lista de información contiene a "El faro vigilado"
    Cuando consulto la lista de información
    Entonces la lista de información tiene 1 elementos

  @api @FR-021 @T03
  Escenario: Eliminar una información borra sus vínculos pero no las entidades
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la información "Elira vigila el faro"
    Y que la información "Elira vigila el faro" está vinculada a la entidad de tipo "PNJ" "Elira"
    Y que la información "Elira vigila el faro" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Cuando elimino la información "Elira vigila el faro"
    Entonces la respuesta tiene el estado 204
    Cuando consulto la información "Elira vigila el faro"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando consulto la lista de información con los filtros:
      | Entidad | PNJ Elira |
    Entonces la respuesta es una lista vacía
    Cuando consulto el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 200
    Cuando consulto el elemento de tipo "ubicación" "Puerto Gris"
    Entonces la respuesta tiene el estado 200

  @api @FR-021 @T03
  Escenario: Eliminar una información desconocida
    Cuando elimino una información desconocida
    Entonces la respuesta tiene el estado 404

  @ui @FR-021 @T06
  Escenario: Eliminar una información pide confirmación
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y el PNJ "Elira"
    Y que existe la información "Elira vigila el faro de Puerto Gris" vinculada a "Puerto Gris" y a "Elira"
    Cuando abro la información "Elira vigila el faro de Puerto Gris"
    Y elijo "Eliminar" en el menú de la ficha
    Entonces veo la confirmación "Se eliminará la información y sus 2 vínculos"
    Cuando confirmo la eliminación
    Entonces se cierra la ficha
    Y la lista de información no contiene "Elira vigila el faro de Puerto Gris"
    Y la ficha de "Elira" sigue existiendo

  @ui @FR-021 @T06
  Escenario: Cancelar no elimina nada
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y el PNJ "Elira"
    Y que existe la información "Elira vigila el faro de Puerto Gris" vinculada a "Puerto Gris" y a "Elira"
    Cuando abro la información "Elira vigila el faro de Puerto Gris"
    Y elijo "Eliminar" en el menú de la ficha
    Y cancelo la eliminación
    Entonces la ficha de "Elira vigila el faro de Puerto Gris" sigue abierta
    Y la ficha de "Puerto Gris" muestra "Elira vigila el faro de Puerto Gris" en su bloque "Información"

  @ui @FR-003 @T06
  Escenario: Vaciar el texto no borra la información
    Dado que abro la campaña "La Costa Rota" con la información "Valther vende mapas falsos"
    Cuando abro la información "Valther vende mapas falsos"
    Y borro el texto de la ficha
    Entonces veo el aviso "El texto es obligatorio"
    Cuando cierro y vuelvo a abrir la información "Valther vende mapas falsos"
    Entonces el texto de la ficha es "Valther vende mapas falsos"

  @ui @FR-004 @T06
  Escenario: Añadir información desde la ficha de un PNJ la deja vinculada
    Dado que abro la campaña "La Costa Rota" con el PNJ "Elira"
    Cuando abro la ficha de "Elira"
    Y pulso "Añadir información" y escribo el texto "Elira debe dinero al Gremio"
    Y confirmo la creación
    Entonces sigo en la ficha de "Elira"
    Y el bloque "Información" de la ficha de "Elira" muestra "Elira debe dinero al Gremio"

  @ui @FR-004 @T06
  Escenario: Crear una información desde su sección la abre
    Dado que abro la campaña "La Costa Rota"
    Cuando voy a la sección "Información" y pulso "Nueva información"
    Y escribo el título "Los mapas de Valther" y el texto "Valther vende mapas falsos en el muelle"
    Y confirmo la creación
    Entonces se abre la ficha de "Los mapas de Valther"

  @spec-007 @api @FR-015 @T04 @pending
  Escenario: El resumen de una información cuenta sus vínculos y sus menciones
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la información "Valther vende mapas falsos" con el título "Plan del muelle"
    Y que la información "Plan del muelle" está vinculada a la entidad de tipo "PNJ" "Elira"
    Y que la información "Plan del muelle" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Sabe del @[Plan del muelle] y de @[Plan del muelle]"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con el @[Plan del muelle]"
    Cuando consulto el impacto de eliminar el elemento de tipo "información" "Plan del muelle"
    Entonces la respuesta tiene el estado 200
    Y el campo "name" de la respuesta es "Plan del muelle"
    Y el campo "links.about" de la respuesta es el número 2
    Y el campo "mentionedIn" de la respuesta es el número 2

  @spec-007 @api @FR-015 @T04 @pending
  Escenario: Eliminar una información mencionada deja el texto
    Dado que existe la información "Valther vende mapas falsos" con el título "Plan del muelle"
    Y que existe el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Sabe del @[Plan del muelle]"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con el @[Plan del muelle]"
    Cuando elimino la información "Plan del muelle"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el elemento de tipo "PNJ" "Elira"
    Entonces el campo "description" de la respuesta es "Sabe del Plan del muelle"
    Cuando consulto la información "Aviso"
    Entonces el campo "text" de la respuesta es "Ojo con el Plan del muelle"
    Cuando busco "plan"
    Entonces los resultados incluyen a "Aviso"
    Y los resultados incluyen a "Elira"

  @spec-007 @api @FR-015 @T04 @pending
  Escenario: Eliminar una información sin título deja su nombre derivado del texto
    Dado que existe la información "Valther vende mapas falsos"
    Y que existe el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Sabe que @[Valther vende mapas falsos]"
    Cuando elimino la información "Valther vende mapas falsos"
    Y consulto el elemento de tipo "PNJ" "Elira"
    Entonces el campo "description" de la respuesta es "Sabe que Valther vende mapas falsos"

  @spec-007 @api @FR-015 @FR-013 @T04 @pending
  Escenario: Eliminar una información mencionada no mueve el orden de la vista
    Dado que existe la información "Valther vende mapas falsos" con el título "Plan del muelle"
    Y que existe la información con el título "Antigua" y el texto con menciones "Del @[Plan del muelle]"
    Y que existe la información "El faro lleva dos noches apagado"
    Cuando elimino la información "Plan del muelle"
    Y consulto la lista de información
    Entonces la lista de información está en este orden:
      | El faro lleva dos noches apagado |
      | Antigua                          |
