# language: es
#
# Tags: @spec-005 -> specs/005-world-entities/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-005
Característica: Parte secreta
  Para guardar lo que solo yo sé sin mezclarlo con lo que cuento a la mesa
  Como DM
  Quiero una parte secreta aparte de la descripción en PNJs, ubicaciones y organizaciones

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-017 @T04 @pending
  Escenario: Guardar la parte secreta de un PNJ aparte de la descripción
    Dado que existe el PNJ "Elira" con la descripción "Mercader del puerto"
    Cuando indico la parte secreta "Es la espía del Culto del Abismo" del elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 200
    Cuando consulto el elemento de tipo "PNJ" "Elira"
    Entonces el campo "secret" de la respuesta es "Es la espía del Culto del Abismo"
    Y el campo "description" de la respuesta es "Mercader del puerto"
    Cuando cambio la descripción del elemento de tipo "PNJ" "Elira" a "Mercader y cartógrafa"
    Y consulto el elemento de tipo "PNJ" "Elira"
    Entonces el campo "secret" de la respuesta es "Es la espía del Culto del Abismo"

  @api @FR-017 @T04 @pending
  Escenario: Guardar la parte secreta de una ubicación aparte de la descripción
    Dado que existe la ubicación "Puerto Gris" con la descripción "Puerto de pescadores"
    Cuando indico la parte secreta "Bajo el muelle hay una cripta" del elemento de tipo "ubicación" "Puerto Gris"
    Entonces la respuesta tiene el estado 200
    Cuando consulto el elemento de tipo "ubicación" "Puerto Gris"
    Entonces el campo "secret" de la respuesta es "Bajo el muelle hay una cripta"
    Y el campo "description" de la respuesta es "Puerto de pescadores"

  @api @FR-017 @T03 @pending
  Escenario: Guardar la parte secreta de una organización aparte de la descripción
    Dado que existe la organización "Culto del Abismo" con la descripción "Pescadores devotos"
    Cuando indico la parte secreta "Su líder es el alcalde" del elemento de tipo "organización" "Culto del Abismo"
    Entonces la respuesta tiene el estado 200
    Cuando consulto el elemento de tipo "organización" "Culto del Abismo"
    Entonces el campo "secret" de la respuesta es "Su líder es el alcalde"
    Y el campo "description" de la respuesta es "Pescadores devotos"

  @api @FR-017 @T04 @pending
  Escenario: La parte secreta es opcional y se puede borrar
    Dado que existe el PNJ "Elira"
    Cuando consulto el elemento de tipo "PNJ" "Elira"
    Entonces el campo "secret" de la respuesta no existe
    Cuando indico la parte secreta "Es la espía del Culto del Abismo" del elemento de tipo "PNJ" "Elira"
    Y borro la parte secreta del elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 200
    Cuando consulto el elemento de tipo "PNJ" "Elira"
    Entonces el campo "secret" de la respuesta no existe

  @api @FR-017 @T04 @pending
  Esquema del escenario: Una parte secreta demasiado larga se rechaza
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Cuando indico una parte secreta de 10001 caracteres en el elemento de tipo "<tipo>" "<nombre>"
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "secret" como "too-long"
    Cuando indico una parte secreta de 10000 caracteres en el elemento de tipo "<tipo>" "<nombre>"
    Entonces la respuesta tiene el estado 200

    Ejemplos:
      | tipo      | nombre      |
      | PNJ       | Elira       |
      | ubicación | Puerto Gris |

  @api @FR-017 @T03 @pending
  Escenario: Una parte secreta de organización demasiado larga se rechaza
    Dado que existe la organización "Culto del Abismo"
    Cuando indico una parte secreta de 10001 caracteres en el elemento de tipo "organización" "Culto del Abismo"
    Entonces la respuesta tiene el estado 400
    Y el problema indica el campo "secret" como "too-long"
    Cuando indico una parte secreta de 10000 caracteres en el elemento de tipo "organización" "Culto del Abismo"
    Entonces la respuesta tiene el estado 200

  @api @FR-017 @T03 @pending
  Escenario: Un PJ no tiene parte secreta
    Dado que existe el PJ "Kael"
    Cuando consulto el elemento de tipo "PJ" "Kael"
    Entonces el campo "secret" de la respuesta no existe

  @ui @FR-018 @T06 @pending
  Escenario: La parte secreta se abre plegada cada vez
    Dado que existe el PNJ "Elira" con la descripción "Mercader del puerto"
    Y que el elemento de tipo "PNJ" "Elira" tiene la parte secreta "Es la espía del Culto del Abismo"
    Cuando abro la ficha del PNJ "Elira"
    Entonces el último bloque de la ficha es "Parte secreta", con un candado, y está plegado
    Y el bloque no dice quién la conoce
    Cuando lo despliego con el teclado
    Entonces veo "Es la espía del Culto del Abismo"
    Cuando recargo la página
    Entonces la "Parte secreta" vuelve a estar plegada
