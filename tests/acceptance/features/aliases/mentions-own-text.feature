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
# Una mención de texto propio se escribe en los pasos como @[texto](tipo: Nombre)?own y se guarda como
# @[texto](entity:<uuid>?own) (ADR-0018, plan 017 §2.1). Sin ?own, la mención sigue al nombre.
@spec-017
Característica: Menciones con su propio texto
  Para que mi prosa no cambie cuando renombro una entidad
  Como DM
  Quiero que una mención muestre el texto que escribí o el nombre de la entidad, a mi elección

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Seguir el nombre o tener texto propio (FR-009, FR-012, FR-015) ---

  @api @FR-009 @FR-012 @FR-015 @T02 @pending
  Escenario: Renombrar cambia las menciones por nombre y no las de texto propio
    Dado que existe la organización "Gremio de Mercaderes" con la descripción "Los llaman [la Hermandad de la Sal]{.alias}"
    Y que existe el PNJ "Varo"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Varo" tiene el texto "Le sirve @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Y que existe el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Debe a @[Gremio de Mercaderes], a @[la Hermandad de la Sal](organización: Gremio de Mercaderes)?own y a @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Cuando renombro el elemento de tipo "organización" "Gremio de Mercaderes" como "Gremio de la Sal"
    Y consulto dónde se menciona al elemento de tipo "organización" "Gremio de la Sal"
    Entonces la lista de menciones incluye a "Varo" de tipo "PNJ" en "descripción"
    Y la lista de menciones incluye a "Elira" de tipo "PNJ" en "descripción"
    Cuando consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Debe a @[Gremio de la Sal], a @[la Hermandad de la Sal](organización: Gremio de la Sal)?own y a @[los Mercaderes](organización: Gremio de la Sal)?own"
    Cuando cambio la descripción del elemento de tipo "organización" "Gremio de la Sal" a "Ya no tiene alias"
    Y consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Debe a @[Gremio de la Sal], a @[la Hermandad de la Sal](organización: Gremio de la Sal)?own y a @[los Mercaderes](organización: Gremio de la Sal)?own"

  @api @FR-009 @T02 @pending
  Escenario: Guardar un texto no reescribe la mención de texto propio
    Dado que existe la organización "Gremio de Mercaderes"
    Y que existe el PNJ "Elira"
    Cuando escribo en el campo "descripción" del elemento de tipo "PNJ" "Elira" el texto "Compra a @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Entonces la respuesta tiene el estado 200
    Y el campo "description" de la respuesta es el texto con menciones "Compra a @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Cuando consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Compra a @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Cuando consulto dónde se menciona al elemento de tipo "organización" "Gremio de Mercaderes"
    Entonces la lista de menciones incluye a "Elira" de tipo "PNJ" en "descripción"

  @api @FR-009 @T02 @pending
  Escenario: Una mención de texto propio lleva a la misma entidad
    Dado que existe la organización "Gremio de Mercaderes"
    Y que existe el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Compra a @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Cuando consulto dónde se menciona al elemento de tipo "organización" "Gremio de Mercaderes"
    Entonces la lista de menciones incluye a "Elira" de tipo "PNJ" en "descripción"
    Cuando busco "Mercaderes"
    Entonces los resultados incluyen a "Elira"
    Y el resultado "Elira" indica la coincidencia en "description"

  # --- Borrar la entidad (FR-013) ---

  @api @FR-013 @T02 @pending
  Escenario: Borrar una entidad deja el texto que mostraba la mención
    Dado que existe la organización "Gremio de Mercaderes"
    Y que existe el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Debe a @[Gremio de Mercaderes] y a @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Cuando elimino el elemento de tipo "organización" "Gremio de Mercaderes"
    Y consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es "Debe a Gremio de Mercaderes y a los Mercaderes"

  # --- El diálogo "Texto de la mención" (FR-011, FR-014) ---

  @ui @FR-011 @FR-014 @T04 @pending
  Escenario: Dar texto propio a una mención y devolverla al nombre
    Dado que abro la campaña "La Costa Rota" con la organización "Gremio de Mercaderes" y el PNJ "Elira"
    Cuando abro la ficha de "Elira"
    Y escribo "Compra a @Gremio" en la descripción
    Y bajo con la flecha hasta "Gremio de Mercaderes" y pulso Enter
    Entonces la descripción muestra "Gremio de Mercaderes" como mención
    Cuando selecciono la mención "Gremio de Mercaderes" con las flechas
    Y pulso "Texto de la mención" en la barra de la descripción
    Entonces veo el diálogo "Texto de la mención" con el texto "Gremio de Mercaderes" y el nombre "Gremio de Mercaderes"
    Cuando escribo "los Mercaderes" en el diálogo y pulso "Guardar"
    Entonces la descripción muestra "los Mercaderes" como mención
    Y la mención "los Mercaderes" tiene la descripción accesible "Gremio de Mercaderes"
    Cuando abro la ficha de "Gremio de Mercaderes" y la renombro como "Gremio de la Sal"
    Y abro la ficha de "Elira"
    Entonces la descripción muestra "los Mercaderes" como mención
    Cuando coloco el cursor junto a la mención "los Mercaderes"
    Y pulso "Texto de la mención" en la barra de la descripción
    Y pulso "Mostrar el nombre"
    Entonces la descripción muestra "Gremio de la Sal" como mención

  @ui @FR-011 @T04 @pending
  Escenario: Cancelar el texto de una mención no cambia nada
    Dado que abro la campaña "La Costa Rota" con la organización "Gremio de Mercaderes" y el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Compra a @[Gremio de Mercaderes]"
    Cuando abro la ficha de "Elira"
    Y selecciono la mención "Gremio de Mercaderes" con las flechas
    Y pulso "Texto de la mención" en la barra de la descripción
    Y escribo "los Mercaderes" en el diálogo y pulso "Cancelar"
    Entonces la descripción muestra "Gremio de Mercaderes" como mención
    Y el foco está en la mención "Gremio de Mercaderes"
    Cuando selecciono la mención "Gremio de Mercaderes" con las flechas
    Y pulso "Texto de la mención" en la barra de la descripción
    Y escribo "los Mercaderes" en el diálogo y pulso Escape
    Entonces la descripción muestra "Gremio de Mercaderes" como mención
    Y el foco está en la mención "Gremio de Mercaderes"

  @ui @FR-011 @T04 @pending
  Escenario: No se guarda un texto vacío, y uno igual al nombre sigue al nombre
    Dado que abro la campaña "La Costa Rota" con la organización "Gremio de Mercaderes" y el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Compra a @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Cuando abro la ficha de "Elira"
    Y selecciono la mención "los Mercaderes" con las flechas
    Y pulso "Texto de la mención" en la barra de la descripción
    Y borro el texto del diálogo
    Entonces el botón "Guardar" del diálogo está desactivado
    Cuando escribo "GREMIO DE MERCADERES" en el diálogo y pulso "Guardar"
    Entonces la descripción muestra "Gremio de Mercaderes" como mención

  @ui @FR-011 @T04 @pending
  Escenario: Un clic en una mención sigue abriendo su ficha
    Dado que abro la campaña "La Costa Rota" con la organización "Gremio de Mercaderes" y el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Compra a @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Cuando abro la ficha de "Elira"
    Y pulso la mención "los Mercaderes"
    Entonces veo la ficha de "Gremio de Mercaderes"
