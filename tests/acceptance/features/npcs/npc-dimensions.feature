# language: es
#
# Tags: @spec-005 -> specs/005-world-entities/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-005
Característica: Dimensiones de un PNJ
  Para saber de un vistazo si un PNJ está con el grupo y si sigue vivo
  Como DM
  Quiero indicar su relación con la party y su estado narrativo, y filtrar la lista por ellos

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-006 @T04 @pending
  Escenario: Un PNJ nuevo no tiene relación ni estado
    Cuando creo el PNJ "Elira"
    Entonces la respuesta tiene el estado 201
    Y el campo "partyStance" de la respuesta no existe
    Y el campo "narrativeStatus" de la respuesta no existe
    Cuando consulto el PNJ "Elira"
    Entonces el campo "partyStance" de la respuesta no existe
    Y el campo "narrativeStatus" de la respuesta no existe

  @api @FR-007 @T04 @pending
  Escenario: Indicar que un PNJ es aliado
    Dado que existe el PNJ "Elira"
    Cuando indico que el PNJ "Elira" tiene la relación con la party "Aliado"
    Entonces la respuesta tiene el estado 200
    Y el campo "partyStance" de la respuesta es "ALLY"
    Cuando consulto el PNJ "Elira"
    Entonces el campo "partyStance" de la respuesta es "ALLY"
    Y el campo "narrativeStatus" de la respuesta no existe

  @api @FR-007 @T04 @pending
  Escenario: Indicar que un PNJ ha muerto
    Dado que existe el PNJ "Elira"
    Cuando indico que el PNJ "Elira" tiene el estado narrativo "Muerto"
    Entonces la respuesta tiene el estado 200
    Y el campo "narrativeStatus" de la respuesta es "DEAD"
    Cuando consulto el PNJ "Elira"
    Entonces el campo "narrativeStatus" de la respuesta es "DEAD"
    Y el campo "partyStance" de la respuesta no existe

  @api @FR-007 @T04 @pending
  Esquema del escenario: Todas las relaciones con la party se pueden indicar
    Dado que existe el PNJ "Elira"
    Cuando indico que el PNJ "Elira" tiene la relación con la party "<relación>"
    Entonces la respuesta tiene el estado 200
    Y el campo "partyStance" de la respuesta es "<valor>"

    Ejemplos:
      | relación         | valor            |
      | Desconocido      | UNKNOWN          |
      | Aliado           | ALLY             |
      | Acompañante      | COMPANION        |
      | Ex-acompañante   | FORMER_COMPANION |
      | Enemigo          | ENEMY            |

  @api @FR-007 @T04 @pending
  Esquema del escenario: Todos los estados narrativos se pueden indicar
    Dado que existe el PNJ "Elira"
    Cuando indico que el PNJ "Elira" tiene el estado narrativo "<estado>"
    Entonces la respuesta tiene el estado 200
    Y el campo "narrativeStatus" de la respuesta es "<valor>"

    Ejemplos:
      | estado       | valor   |
      | Vivo         | ALIVE   |
      | Herido       | WOUNDED |
      | Desaparecido | MISSING |
      | Muerto       | DEAD    |

  @api @FR-007 @T04 @pending
  Escenario: Volver a dejar sin indicar
    Dado que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la relación con la party "Enemigo"
    Y que el PNJ "Elira" tiene el estado narrativo "Herido"
    Cuando dejo sin indicar la relación con la party del PNJ "Elira"
    Y dejo sin indicar el estado narrativo del PNJ "Elira"
    Entonces la respuesta tiene el estado 200
    Cuando consulto el PNJ "Elira"
    Entonces el campo "partyStance" de la respuesta no existe
    Y el campo "narrativeStatus" de la respuesta no existe

  @api @FR-008 @T04 @pending
  Escenario: La lista de PNJs trae la relación y el estado de cada uno
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Brunilda"
    Y que el PNJ "Elira" tiene la relación con la party "Aliado"
    Y que el PNJ "Elira" tiene el estado narrativo "Herido"
    Cuando consulto la lista de PNJs
    Entonces en la lista, el PNJ "Elira" tiene la relación con la party "Aliado" y el estado narrativo "Herido"
    Y en la lista, el PNJ "Brunilda" tiene la relación con la party "Sin indicar" y el estado narrativo "Sin indicar"

  @api @FR-009 @T04 @pending
  Escenario: Filtrar PNJs por relación con la party
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Brunilda"
    Y que existe el PNJ "Marla"
    Y que el PNJ "Elira" tiene la relación con la party "Aliado"
    Y que el PNJ "Brunilda" tiene la relación con la party "Enemigo"
    Cuando filtro los PNJs por relación con la party "Aliado"
    Entonces la respuesta tiene el estado 200
    Y la lista contiene a "Elira"
    Y la lista no contiene a "Brunilda"
    Y la lista no contiene a "Marla"

  @api @FR-009 @T04 @pending
  Escenario: Filtrar por relación y estado a la vez
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Brunilda"
    Y que existe el PNJ "Marla"
    Y que el PNJ "Elira" tiene la relación con la party "Aliado"
    Y que el PNJ "Elira" tiene el estado narrativo "Vivo"
    Y que el PNJ "Brunilda" tiene la relación con la party "Aliado"
    Y que el PNJ "Brunilda" tiene el estado narrativo "Muerto"
    Y que el PNJ "Marla" tiene la relación con la party "Enemigo"
    Y que el PNJ "Marla" tiene el estado narrativo "Vivo"
    Cuando filtro los PNJs por relación con la party "Aliado" y estado narrativo "Vivo"
    Entonces la lista contiene a "Elira"
    Y la lista no contiene a "Brunilda"
    Y la lista no contiene a "Marla"
    Cuando filtro los PNJs por estado narrativo "Vivo"
    Entonces la respuesta tiene 2 elementos

  @api @FR-009 @T04 @pending
  Escenario: Filtrar los PNJs sin estado
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Brunilda"
    Y que el PNJ "Elira" tiene el estado narrativo "Vivo"
    Cuando filtro los PNJs por estado narrativo "Sin indicar"
    Entonces la lista contiene a "Brunilda"
    Y la lista no contiene a "Elira"
    Cuando filtro los PNJs por relación con la party "Sin indicar" y estado narrativo "Todos"
    Entonces la respuesta tiene 2 elementos

  @api @FR-009 @T04 @pending
  Escenario: Sin filtros se listan todos los PNJs
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Brunilda"
    Y que el PNJ "Elira" tiene la relación con la party "Aliado"
    Cuando filtro los PNJs por relación con la party "Todos" y estado narrativo "Todos"
    Entonces la respuesta tiene 2 elementos

  @ui @FR-008 @FR-009 @T06 @pending
  Escenario: Los distintivos de relación y estado se ven en el listado
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Brunilda"
    Y que el PNJ "Elira" tiene la relación con la party "Aliado"
    Y que el PNJ "Elira" tiene el estado narrativo "Herido"
    Cuando voy a la sección "PNJs"
    Entonces la fila de "Elira" muestra los distintivos "Aliado" y "Herido"
    Y la fila de "Brunilda" no muestra ningún distintivo
    Cuando filtro por relación "Aliado" con el teclado
    Entonces veo a "Elira" y no veo a "Brunilda"
    Cuando filtro además por estado "Muerto"
    Entonces no veo ningún PNJ
    Cuando salgo de la sección y vuelvo a "PNJs"
    Entonces los dos filtros están en "Todos"
