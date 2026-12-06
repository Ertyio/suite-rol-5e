# language: es
#
# Tags: @spec-008 -> specs/008-common-knowledge/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-008
Característica: Un viaje por el conocimiento común
  Para preparar antes de jugar lo que sabe cada PJ
  Como DM
  Quiero escribir el conocimiento común del gremio, dárselo a Kael y verlo en su ficha

  @ui @FR-008 @FR-011 @FR-012 @FR-017 @T06 @pending
  Escenario: Escribir el conocimiento común del gremio, dárselo a Kael desde su ficha y verlo en su conocimiento común
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y voy a la sección "Organizaciones" y creo la organización "Gremio de la Marea"
    Y escribo en el bloque "Conocimiento común" el texto "Los miembros se saludan con tres golpes"
    Entonces el bloque muestra "Sin asignar"
    Cuando voy a la sección "PJs" y creo el PJ "Kael"
    Y en la pestaña "Organizaciones" añado la organización "Gremio de la Marea"
    Entonces la fila de "Gremio de la Marea" muestra el botón "Añadir conocimiento común"
    Cuando pulso "Añadir conocimiento común" en la fila de "Gremio de la Marea"
    Entonces la fila de "Gremio de la Marea" muestra "Conocimiento común al día"
    Cuando despliego la sección "Conocimiento común (1)" en la pestaña "Ficha"
    Entonces veo la pestaña "Gremio de la Marea" con el texto "Los miembros se saludan con tres golpes"
    Cuando abro la ficha de "Gremio de la Marea"
    Entonces el bloque muestra "Asignado a 1 PJs"
