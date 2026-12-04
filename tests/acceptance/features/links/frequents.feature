# language: es
#
# Tags: @spec-004 -> specs/004-campaigns-npcs-locations/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-004
Característica: PNJs que frecuentan ubicaciones
  Para saber quién puede aparecer cuando los jugadores llegan a un lugar
  Como DM
  Quiero vincular un PNJ con las ubicaciones que frecuenta y crear PNJs desde una ubicación

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-021 @FR-023 @T09 @pending
  Escenario: Indicar que un PNJ frecuenta una ubicación
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Cuando indico que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 200
    Y la lista incluye al PNJ "Elira" en la ubicación "Puerto Gris"
    Cuando consulto las ubicaciones que frecuenta el PNJ "Elira"
    Entonces la lista de ubicaciones del PNJ incluye "Puerto Gris" con la ruta "Puerto Gris"

  @api @FR-021 @T09 @pending
  Escenario: Indicarlo otra vez no duplica el vínculo
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando indico que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la respuesta tiene 1 elementos
    Cuando consulto las ubicaciones que frecuenta el PNJ "Elira"
    Entonces la respuesta tiene 1 elementos

  @api @FR-021 @T09 @pending
  Escenario: Quitar una ubicación a un PNJ
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando quito la ubicación "Puerto Gris" al PNJ "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la respuesta es una lista vacía
    Cuando consulto las ubicaciones que frecuenta el PNJ "Elira"
    Entonces la respuesta es una lista vacía

  @api @FR-021 @T09 @pending
  Escenario: Un PNJ en dos ubicaciones
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Bahía del Faro"
    Cuando indico que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y indico que el PNJ "Elira" frecuenta la ubicación "Bahía del Faro"
    Y consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la lista incluye al PNJ "Elira" en la ubicación "Puerto Gris"
    Cuando consulto los PNJs de la ubicación "Bahía del Faro"
    Entonces la lista incluye al PNJ "Elira" en la ubicación "Bahía del Faro"
    Cuando consulto las ubicaciones que frecuenta el PNJ "Elira"
    Entonces la respuesta tiene 2 elementos
    Y la lista de ubicaciones del PNJ incluye "Puerto Gris" con la ruta "Puerto Gris"
    Y la lista de ubicaciones del PNJ incluye "Bahía del Faro" con la ruta "Bahía del Faro"

  @api @FR-021 @FR-009 @T09 @pending
  Escenario: Un PNJ o una ubicación desconocidos responden con un problema
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Cuando indico que un PNJ desconocido frecuenta la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando indico que el PNJ "Elira" frecuenta una ubicación desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-022 @T09 @pending
  Escenario: Crear un PNJ desde una ubicación lo vincula
    Dado que existe la ubicación "Puerto Gris"
    Cuando creo el PNJ "Elira" desde la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 201
    Y el campo "name" de la respuesta es "Elira"
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la lista incluye al PNJ "Elira" en la ubicación "Puerto Gris"
    Cuando consulto las ubicaciones que frecuenta el PNJ "Elira"
    Entonces la lista de ubicaciones del PNJ incluye "Puerto Gris" con la ruta "Puerto Gris"
    Cuando consulto la lista de PNJs
    Entonces la lista contiene a "Elira"

  @api @FR-022 @T09 @pending
  Escenario: Si el PNJ no se puede crear desde una ubicación, no queda nada
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Cuando creo el PNJ "Elira" desde la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la respuesta es una lista vacía
    Cuando creo un PNJ sin nombre desde la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Cuando consulto la lista de PNJs
    Entonces la respuesta tiene 1 elementos

  @api @FR-022 @FR-009 @T09 @pending
  Escenario: Crear un PNJ desde una ubicación desconocida no crea nada
    Cuando creo el PNJ "Elira" desde una ubicación desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando consulto la lista de PNJs
    Entonces la respuesta es una lista vacía

  @api @FR-022 @FR-013 @T09 @pending
  Escenario: Crear desde una ubicación un PNJ con distintivo
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Cuando creo el PNJ "Elira" con el distintivo "del puerto" desde la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 201
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la lista incluye al PNJ "Elira (del puerto)" en la ubicación "Puerto Gris"
    Y la lista no incluye al PNJ "Elira"

  @api @FR-023 @T09 @pending
  Escenario: Ver los PNJs de las ubicaciones contenidas
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Y que existe la ubicación "Bodega" dentro de "La Sirena Varada"
    Y que existe la ubicación "Bahía del Faro"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Brunilda"
    Y que existe el PNJ "Tomás"
    Y que el PNJ "Elira" frecuenta la ubicación "Bodega"
    Y que el PNJ "Brunilda" frecuenta la ubicación "Puerto Gris"
    Y que el PNJ "Tomás" frecuenta la ubicación "Bahía del Faro"
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la lista incluye al PNJ "Brunilda" en la ubicación "Puerto Gris"
    Y la lista no incluye al PNJ "Elira"
    Y la lista no incluye al PNJ "Tomás"
    Cuando consulto los PNJs de la ubicación "Puerto Gris" incluyendo las contenidas
    Entonces la lista incluye al PNJ "Brunilda" en la ubicación "Puerto Gris"
    Y la lista incluye al PNJ "Elira" en la ubicación "Bodega" con la ruta relativa "La Sirena Varada › Bodega"
    Y la lista no incluye al PNJ "Tomás"
    Y la respuesta tiene 2 elementos

  @api @FR-023 @T09 @pending
  Escenario: Un PNJ aparece una vez por cada ubicación contenida que frecuenta
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Y que existe la ubicación "Muelle" dentro de "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" frecuenta la ubicación "La Sirena Varada"
    Y que el PNJ "Elira" frecuenta la ubicación "Muelle"
    Cuando consulto los PNJs de la ubicación "Puerto Gris" incluyendo las contenidas
    Entonces la respuesta tiene 2 elementos
    Y la lista incluye al PNJ "Elira" en la ubicación "La Sirena Varada" con la ruta relativa "La Sirena Varada"
    Y la lista incluye al PNJ "Elira" en la ubicación "Muelle" con la ruta relativa "Muelle"

  @api @FR-023 @FR-014 @T09 @pending
  Escenario: La ficha del PNJ muestra la ruta de cada ubicación que frecuenta
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" frecuenta la ubicación "La Sirena Varada"
    Cuando consulto las ubicaciones que frecuenta el PNJ "Elira"
    Entonces la lista de ubicaciones del PNJ incluye "La Sirena Varada" con la ruta "Puerto Gris › La Sirena Varada"
