# language: es
#
# Tags: @spec-006 -> specs/006-information/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-006
Característica: Marcas de la información
  Para no confundir lo que es canon con lo que solo es una idea o una creencia
  Como DM
  Quiero marcar una información como borrador o como rumor sin perder lo que he organizado

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-009 @T03 @pending
  Escenario: Marcar una información como borrador
    Dado que existe la información "Valther es en realidad un espía del Gremio"
    Cuando marco la información "Valther es en realidad un espía del Gremio" como borrador
    Entonces la respuesta tiene el estado 200
    Y el campo "draft" de la respuesta es "true"
    Y el campo "rumor" de la respuesta es "false"
    Y el campo "text" de la respuesta es "Valther es en realidad un espía del Gremio"

  @api @FR-009 @T03 @pending
  Escenario: Quitar la marca de borrador
    Dado que existe la información "Valther es en realidad un espía del Gremio"
    Y que la información "Valther es en realidad un espía del Gremio" es un borrador
    Cuando quito la marca de borrador a la información "Valther es en realidad un espía del Gremio"
    Entonces la respuesta tiene el estado 200
    Y el campo "draft" de la respuesta es "false"
    Y el campo "text" de la respuesta es "Valther es en realidad un espía del Gremio"
    Cuando consulto la lista de información con los filtros:
      | Canon | Canon |
    Entonces la lista de información contiene a "Valther es en realidad un espía del Gremio"

  @api @FR-010 @T03 @pending
  Escenario: Editar o vincular no confirma el canon
    Dado que existe el PNJ "Valther"
    Y que existe la información "Valther es un espía"
    Y que la información "Valther es un espía" es un borrador
    Y que la información "Valther es un espía" es un rumor
    Cuando cambio el título de la información "Valther es un espía" a "El espía del Gremio"
    Entonces el campo "draft" de la respuesta es "true"
    Y el campo "rumor" de la respuesta es "true"
    Cuando cambio el texto de la información "El espía del Gremio" a "Valther espía para el Gremio de la Marea"
    Entonces el campo "draft" de la respuesta es "true"
    Y el campo "rumor" de la respuesta es "true"
    Cuando vinculo la información "El espía del Gremio" a la entidad de tipo "PNJ" "Valther"
    Y consulto la información "El espía del Gremio"
    Entonces el campo "draft" de la respuesta es "true"
    Y el campo "rumor" de la respuesta es "true"
    Cuando desvinculo la información "El espía del Gremio" de la entidad de tipo "PNJ" "Valther"
    Y consulto la información "El espía del Gremio"
    Entonces el campo "draft" de la respuesta es "true"
    Y el campo "rumor" de la respuesta es "true"

  @api @FR-009 @T03 @pending
  Escenario: Marcar como creencia o rumor
    Dado que existe la información "En Puerto Gris dicen que el faro está maldito"
    Cuando marco la información "En Puerto Gris dicen que el faro está maldito" como rumor
    Entonces la respuesta tiene el estado 200
    Y el campo "rumor" de la respuesta es "true"
    Y el campo "draft" de la respuesta es "false"
    Cuando quito la marca de rumor a la información "En Puerto Gris dicen que el faro está maldito"
    Entonces el campo "rumor" de la respuesta es "false"

  @api @FR-009 @T03 @pending
  Escenario: Las dos marcas a la vez
    Dado que existe la información "El Gremio planea hundir el muelle"
    Cuando marco la información "El Gremio planea hundir el muelle" como borrador
    Y marco la información "El Gremio planea hundir el muelle" como rumor
    Entonces el campo "draft" de la respuesta es "true"
    Y el campo "rumor" de la respuesta es "true"
    Cuando quito la marca de borrador a la información "El Gremio planea hundir el muelle"
    Entonces el campo "draft" de la respuesta es "false"
    Y el campo "rumor" de la respuesta es "true"

  @api @FR-011 @T03 @pending
  Escenario: Las marcas se ven en el listado y en las fichas
    Dado que existe el PJ "Kael"
    Y que existe la información "Kael es hijo de un noble"
    Y que existe la información "Kael nació en Puerto Gris"
    Y que existe la información "Kael sirvió al Gremio"
    Y que la información "Kael es hijo de un noble" es un borrador
    Y que la información "Kael nació en Puerto Gris" es un rumor
    Y que la información "Kael es hijo de un noble" está vinculada a la entidad de tipo "PJ" "Kael"
    Y que la información "Kael nació en Puerto Gris" está vinculada a la entidad de tipo "PJ" "Kael"
    Cuando consulto la lista de información
    Entonces en la lista de información, "Kael es hijo de un noble" tiene "draft" igual a "true"
    Y en la lista de información, "Kael es hijo de un noble" tiene "rumor" igual a "false"
    Y en la lista de información, "Kael nació en Puerto Gris" tiene "rumor" igual a "true"
    Y en la lista de información, "Kael sirvió al Gremio" tiene "draft" igual a "false"
    Y en la lista de información, "Kael sirvió al Gremio" tiene "rumor" igual a "false"
    Cuando consulto la lista de información con los filtros:
      | Entidad | PJ Kael |
    Entonces en la lista de información, "Kael es hijo de un noble" tiene "draft" igual a "true"
    Y en la lista de información, "Kael nació en Puerto Gris" tiene "rumor" igual a "true"

  @api @FR-011 @T04 @pending
  Escenario: Las marcas se ven en la búsqueda
    Dado que existe la información "Valther guarda un mapa del faro"
    Y que existe la información "Valther cobra por sus mapas"
    Y que existe la información "Valther odia el mar"
    Y que la información "Valther guarda un mapa del faro" es un borrador
    Y que la información "Valther cobra por sus mapas" es un rumor
    Cuando busco "valther"
    Entonces el resultado "Valther guarda un mapa del faro" es de tipo "INFORMATION"
    Y el resultado "Valther guarda un mapa del faro" tiene "draft" igual a "true"
    Y el resultado "Valther guarda un mapa del faro" tiene "rumor" igual a "false"
    Y el resultado "Valther cobra por sus mapas" tiene "rumor" igual a "true"
    Y el resultado "Valther odia el mar" tiene "draft" igual a "false"
    Y el resultado "Valther odia el mar" tiene "rumor" igual a "false"

  @ui @FR-011 @T06 @pending
  Escenario: Las marcas se distinguen en la ficha vinculada
    Dado que abro la campaña "La Costa Rota" con el PNJ "Elira"
    Y que existe la información "Elira vende secretos" vinculada a "Elira" y marcada como "Borrador"
    Y que existe la información "Elira nació en Puerto Gris" vinculada a "Elira" y marcada como "Rumor"
    Y que existe la información "Elira es hermana de Kael" vinculada a "Elira"
    Cuando abro la ficha de "Elira"
    Entonces en el bloque "Información" veo "Elira vende secretos" con la insignia "Borrador"
    Y en el bloque "Información" veo "Elira nació en Puerto Gris" con la insignia "Rumor"
    Y en el bloque "Información" veo "Elira es hermana de Kael" sin insignias
