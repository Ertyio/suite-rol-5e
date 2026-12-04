# language: es
#
# Tags: @spec-004 -> specs/004-campaigns-npcs-locations/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-004
Característica: Un mundo conectado
  Para empezar a preparar mi mundo sin mapas
  Como DM
  Quiero crear ubicaciones y PNJs enlazados y encontrarlos buscando

  @ui @FR-001 @FR-015 @FR-021 @FR-022 @FR-024 @FR-027 @T13 @pending
  Escenario: Crear Puerto Gris, crear Elira desde allí y encontrarla buscando
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Entonces veo la barra superior con el nombre de la campaña y el cuadro de búsqueda
    Cuando voy a la sección "Ubicaciones" y creo la ubicación "Puerto Gris"
    Y creo el PNJ "Elira" desde la ficha de "Puerto Gris"
    Entonces la ficha de "Puerto Gris" muestra a "Elira" entre sus PNJs
    Cuando pulso Ctrl+K y escribo "elira"
    Entonces veo el PNJ "Elira" como resultado
    Cuando elijo el resultado "Elira"
    Entonces se abre la ficha de "Elira"
    Y la ficha de "Elira" muestra que frecuenta "Puerto Gris"
