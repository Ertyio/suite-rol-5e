# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-017 -> specs/017-aliases-and-filters/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
#
# Un alias se escribe en un texto como [alias]{.alias} (plan 017 §2.1). Un resultado de búsqueda por alias trae
# "alias" y, si el alias está en la parte secreta, la coincidencia en "secret".
@spec-017
Característica: Alias de las entidades
  Para encontrar a una entidad por cualquiera de sus nombres
  Como DM
  Quiero marcar alias en el texto de una ficha y que la búsqueda y @ los reconozcan

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Marcar alias (FR-001, FR-003) ---

  @ui @FR-001 @FR-002 @T04 @pending
  Escenario: Marcar y desmarcar un alias
    Dado que abro la campaña "La Costa Rota" con la organización "Gremio de Mercaderes"
    Cuando abro la ficha de "Gremio de Mercaderes"
    Y escribo "En los muelles los llaman la Hermandad de la Sal. Controlan la **Lonja**." en la descripción
    Y selecciono "la Hermandad de la Sal" en la descripción
    Y pulso "Alias" en la barra de la descripción
    Entonces la descripción muestra "la Hermandad de la Sal" como alias con subrayado de puntos
    Y el alias "la Hermandad de la Sal" tiene la descripción accesible "Alias"
    Y la descripción muestra "Lonja" en negrita y no como alias
    Cuando recargo la página y abro la ficha de "Gremio de Mercaderes"
    Entonces la descripción muestra "la Hermandad de la Sal" como alias con subrayado de puntos
    Cuando selecciono "la Hermandad de la Sal" en la descripción
    Y pulso "Alias" en la barra de la descripción
    Entonces la descripción no muestra ningún alias
    Y la descripción muestra "Lonja" en negrita y no como alias

  @ui @FR-001 @T04 @pending
  Escenario: Solo la descripción y la parte secreta tienen la acción Alias
    Dado que abro la campaña "La Costa Rota" con el PNJ "Elira"
    Cuando abro la ficha de "Elira"
    Entonces la barra de la descripción tiene la acción "Alias"
    Y la barra de la parte secreta tiene la acción "Alias"
    Y la barra de las motivaciones no tiene la acción "Alias"

  @ui @FR-003 @T04 @pending
  Escenario: Un alias no puede contener una mención
    Dado que abro la campaña "La Costa Rota" con la organización "Gremio de Mercaderes" y el PNJ "Elira"
    Cuando abro la ficha de "Gremio de Mercaderes"
    Y escribo "Lo dirige @Eli" en la descripción
    Y bajo con la flecha hasta "Elira" y pulso Enter
    Y selecciono "Lo dirige Elira" en la descripción
    Entonces la acción "Alias" de la barra de la descripción está desactivada
    Cuando selecciono "Lo" en la descripción
    Entonces la acción "Alias" de la barra de la descripción está activada
    Cuando coloco el cursor al final de la descripción
    Entonces la acción "Alias" de la barra de la descripción está desactivada

  @api @FR-003 @T02 @pending
  Escenario: Un alias en blanco no es un alias
    Dado que existe la organización "Gremio de Mercaderes" con la descripción "Hay [   ]{.alias} un vacío y [la Lonja]{.alias}"
    Cuando sugiero menciones para "lonja"
    Entonces los resultados incluyen a "Gremio de Mercaderes"
    Y el resultado "Gremio de Mercaderes" tiene el alias "la Lonja"
    Cuando busco "vacío"
    Entonces el resultado "Gremio de Mercaderes" indica la coincidencia en "description"
    Y el resultado "Gremio de Mercaderes" no tiene alias

  # --- Buscar por alias (FR-004, FR-005) ---

  @api @FR-004 @T02 @pending
  Escenario: Un alias es coincidencia por nombre
    Dado que existe la organización "Gremio de Mercaderes" con la descripción "En los muelles los llaman [la Hermandad de la Sal]{.alias}. Controlan la Lonja."
    Y que existe el PNJ "Elira" con la descripción "La Hermandad de la Sal le debe un favor"
    Cuando busco "hermandad sal"
    Entonces la respuesta tiene el estado 200
    Y el primer resultado es "Gremio de Mercaderes"
    Y el resultado "Gremio de Mercaderes" tiene el alias "la Hermandad de la Sal"
    Y el resultado "Gremio de Mercaderes" no indica campo de coincidencia
    Y el resultado "Gremio de Mercaderes" solo aparece una vez
    Y el resultado "Gremio de Mercaderes" aparece antes que "Elira"

  @api @FR-004 @T02 @pending
  Escenario: Las palabras repartidas en dos alias no son una coincidencia de alias
    Dado que existe la organización "Gremio de Mercaderes" con la descripción "Los llaman [la Hermandad]{.alias} y [la Sal]{.alias}"
    Cuando busco "hermandad sal"
    Entonces los resultados incluyen a "Gremio de Mercaderes"
    Y el resultado "Gremio de Mercaderes" indica la coincidencia en "description"
    Y el resultado "Gremio de Mercaderes" no tiene alias

  @api @FR-005 @T02 @pending
  Escenario: Un alias de la parte secreta se encuentra y se marca como secreto
    Dado que existe el PNJ "Duque Aldren"
    Y que el elemento de tipo "PNJ" "Duque Aldren" tiene la parte secreta "En secreto es [el Encapuchado]{.alias}"
    Cuando busco "encapuchado"
    Entonces el primer resultado es "Duque Aldren"
    Y el resultado "Duque Aldren" tiene el alias "el Encapuchado"
    Y el resultado "Duque Aldren" indica la coincidencia en "secret"

  @ui @FR-004 @FR-005 @T05 @pending
  Escenario: Un alias de la parte secreta sale como secreto
    Dado que abro la campaña "La Costa Rota" con el PNJ "Duque Aldren"
    Cuando abro la ficha de "Duque Aldren"
    Y escribo "En secreto es el Encapuchado" en la parte secreta
    Y selecciono "el Encapuchado" en la parte secreta
    Y pulso "Alias" en la barra de la parte secreta
    Y abro la búsqueda y escribo "encapuchado"
    Entonces el primer resultado es "Duque Aldren"
    Y el resultado "Duque Aldren" muestra "alias: el Encapuchado"
    Y el resultado "Duque Aldren" lleva la marca de secreto

  # --- @ por alias (FR-006, FR-007, FR-008) ---

  @api @FR-006 @T02 @pending
  Escenario: Sugerir por el comienzo de un alias
    Dado que existe la organización "Gremio de Mercaderes" con la descripción "Los llaman [la Hermandad de la Sal]{.alias}"
    Y que existe el PNJ "Zarpa"
    Cuando sugiero menciones para "herm"
    Entonces la respuesta tiene el estado 200
    Y los resultados incluyen a "Gremio de Mercaderes"
    Y el resultado "Gremio de Mercaderes" tiene el alias "la Hermandad de la Sal"
    Y los resultados no incluyen a "Zarpa"
    Y hay 1 resultados

  @api @FR-006 @T02 @pending
  Escenario: Una entidad hallada por nombre y por alias sale una vez, por el nombre
    Dado que existe la organización "Gremio de Mercaderes" con la descripción "Los llaman [el Gremio Viejo]{.alias}"
    Cuando sugiero menciones para "gremio"
    Entonces hay 1 resultados
    Y el resultado "Gremio de Mercaderes" no tiene alias

  @ui @FR-006 @FR-010 @T04 @pending
  Escenario: Mencionar con un alias
    Dado que abro la campaña "La Costa Rota" con la organización "Gremio de Mercaderes" y el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "organización" "Gremio de Mercaderes" tiene el texto "En los muelles los llaman [la Hermandad de la Sal]{.alias}. Controlan la **Lonja**."
    Cuando abro la ficha de "Elira"
    Y escribo "Le debe dinero a @Herm" en la descripción
    Entonces veo las sugerencias "Gremio de Mercaderes · alias: la Hermandad de la Sal"
    Cuando bajo con la flecha hasta "Gremio de Mercaderes · alias: la Hermandad de la Sal" y pulso Enter
    Entonces la descripción muestra "la Hermandad de la Sal" como mención
    Cuando recargo la página y abro la ficha de "Elira"
    Entonces la descripción muestra "la Hermandad de la Sal" como mención
    Cuando escribo "Compra a @Lonja" a continuación
    Entonces no veo las sugerencias
    Cuando escribo "Compra a @Gremio" a continuación
    Entonces veo las sugerencias "Gremio de Mercaderes"
    Y no veo "alias:" entre las sugerencias

  @api @FR-007 @T02 @pending
  Escenario: La negrita no es un alias
    Dado que existe la organización "Gremio de Mercaderes" con la descripción "Controlan la **Lonja**."
    Cuando sugiero menciones para "lonja"
    Entonces hay 0 resultados
    Cuando busco "lonja"
    Entonces los resultados incluyen a "Gremio de Mercaderes"
    Y el resultado "Gremio de Mercaderes" indica la coincidencia en "description"
    Y el resultado "Gremio de Mercaderes" no tiene alias

  @api @FR-008 @T02 @pending
  Escenario: Dos entidades con el mismo alias
    Dado que existe el PNJ "Aldren" con el distintivo "el duque"
    Y que existe el PNJ "Aldren" con el distintivo "el espía"
    Y que el elemento de tipo "PNJ" "Aldren (el duque)" tiene la descripción "Se hace llamar [el Encapuchado]{.alias}"
    Y que el elemento de tipo "PNJ" "Aldren (el espía)" tiene la descripción "Lo imita: [el Encapuchado]{.alias}"
    Cuando sugiero menciones para "encap"
    Entonces hay 2 resultados
    Y el resultado "Aldren (el duque)" tiene el alias "el Encapuchado"
    Y el resultado "Aldren (el espía)" tiene el alias "el Encapuchado"
    Cuando busco "encapuchado"
    Entonces hay 2 resultados
    Y el resultado "Aldren (el duque)" tiene el alias "el Encapuchado"
    Y el resultado "Aldren (el espía)" tiene el alias "el Encapuchado"
