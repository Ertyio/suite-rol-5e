# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-017 -> specs/017-aliases-and-filters/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-017
Característica: Añadir una relación libre desde la ficha
  Para anotar una relación sin salir de la ficha que estoy leyendo
  Como DM
  Quiero un botón "Añadir relación" en el grupo "Relaciones" de cada ficha

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @ui @FR-027 @FR-028 @T04 @pending
  Escenario: Añadir relación desde la ficha
    Dado que abro la campaña "La Costa Rota" con los PNJs "Elira" y "Duque Aldren"
    Cuando abro la ficha de "Elira"
    Entonces el grupo "Relaciones" tiene el botón "Añadir relación"
    Y el grupo "Relaciones" no tiene "Gestionar en Relaciones"
    Cuando pulso "Añadir relación"
    Entonces veo el diálogo "Nueva relación" sobre la ficha de "Elira"
    Y el campo "Desde" del diálogo es "Elira"
    Cuando elijo "Duque Aldren" como destino y escribo "rival de" como etiqueta
    Y pulso "Guardar"
    Entonces el diálogo se cierra
    Y la ficha de "Elira" sigue abierta
    Y el grupo "Relaciones" muestra "rival de Duque Aldren"
    Y el grupo "Relaciones" tiene el botón "Gestionar en Relaciones"
    Y el foco está en el botón "Añadir relación"

  @ui @FR-028 @T04 @pending
  Escenario: Cancelar no crea nada
    Dado que abro la campaña "La Costa Rota" con los PNJs "Elira" y "Duque Aldren"
    Cuando abro la ficha de "Elira"
    Y pulso "Añadir relación"
    Y elijo "Duque Aldren" como destino y escribo "rival de" como etiqueta
    Y pulso "Cancelar"
    Entonces el diálogo se cierra
    Y la ficha de "Elira" sigue abierta
    Y el grupo "Relaciones" no muestra "rival de Duque Aldren"
    Y el foco está en el botón "Añadir relación"
    Cuando abro la sección "Relaciones"
    Entonces la lista de relaciones libres está vacía

  @ui @FR-027 @FR-029 @T04 @pending
  Escenario: Con relaciones el grupo mantiene Gestionar en Relaciones
    Dado que abro la campaña "La Costa Rota" con los PNJs "Elira" y "Duque Aldren"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Duque Aldren" con la etiqueta "rival de"
    Cuando abro la ficha de "Elira"
    Entonces el grupo "Relaciones" tiene el botón "Añadir relación"
    Y el grupo "Relaciones" tiene el botón "Gestionar en Relaciones"
    Y el grupo "Relaciones" no tiene el botón "Añadir en Relaciones"

  @ui @FR-027 @T04 @pending
  Escenario: El PJ tiene Añadir relación en su pestaña Relaciones
    Dado que abro la campaña "La Costa Rota" con el PJ "Kael" y el PNJ "Elira"
    Cuando abro la ficha de "Kael"
    Y abro la pestaña "Relaciones (0)"
    Entonces la pestaña tiene el botón "Añadir relación"
    Cuando pulso "Añadir relación"
    Entonces el campo "Desde" del diálogo es "Kael"
