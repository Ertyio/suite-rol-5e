# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-014 -> specs/014-world-concepts/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-014
Característica: Información sobre conceptos y clases
  Para apuntar un hecho sobre una lengua, una cultura o un oficio sin copiar su ficha
  Como DM
  Quiero que una información trate de un concepto o de una clase u oficio, como trata de un PNJ o una ubicación

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Conceptos (FR-013, FR-014) ---

  @api @FR-013 @T02
  Escenario: Una información trata de un concepto
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe la información "La lengua ya no se habla en la costa"
    Cuando vinculo la información "La lengua ya no se habla en la costa" a la entidad de tipo "concepto" "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 204
    Y la información "La lengua ya no se habla en la costa" trata de la entidad de tipo "concepto" "Lengua de las Mareas"
    Y la información "La lengua ya no se habla en la costa" trata de 1 entidades
    Cuando consulto la lista de información con los filtros:
      | Entidad | concepto Lengua de las Mareas |
    Entonces la lista de información tiene 1 elementos
    Y en la lista de información, "La lengua ya no se habla en la costa" trata de "Lengua de las Mareas" de tipo "WORLD_CONCEPT"
    Cuando desvinculo la información "La lengua ya no se habla en la costa" de la entidad de tipo "concepto" "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 204
    Y la información "La lengua ya no se habla en la costa" trata de 0 entidades

  @api @FR-013 @T02
  Escenario: Crear una información ya vinculada a un concepto
    Dado que existe el concepto "Lengua de las Mareas"
    Cuando creo la información con el texto "Solo los ancianos la hablan" vinculada a la entidad de tipo "concepto" "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 201
    Y la información "Solo los ancianos la hablan" trata de la entidad de tipo "concepto" "Lengua de las Mareas"

  @api @FR-014 @T02
  Escenario: Una información sobre un concepto no implica nada más
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros la usan para cantar las mareas."
    Y que existe la información "Elira la habla con acento del norte"
    Cuando vinculo la información "Elira la habla con acento del norte" a la entidad de tipo "concepto" "Lengua de las Mareas"
    Y vinculo la información "Elira la habla con acento del norte" a la entidad de tipo "PNJ" "Elira"
    Y vinculo la información "Elira la habla con acento del norte" a la entidad de tipo "PJ" "Kael"
    Entonces la información "Elira la habla con acento del norte" trata de 3 entidades
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 0 filas
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta está vacía
    Y la fuente del elemento de tipo "concepto" "Lengua de las Mareas" no figura
    Cuando consulto el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la lista "assignees" de la respuesta está vacía

  @ui @FR-013 @T04
  Escenario: La ficha del concepto vincula información existente
    Dado que abro la campaña "La Costa Rota" con el concepto "Lengua de las Mareas" y la información "Solo los ancianos la hablan"
    Cuando abro la ficha de "Lengua de las Mareas"
    Entonces el grupo "Información" no lista "Solo los ancianos la hablan"
    Cuando pulso "Vincular información existente" y elijo "Solo los ancianos la hablan"
    Entonces el grupo "Información" lista "Solo los ancianos la hablan"
    Cuando pulso "×" en "Solo los ancianos la hablan" del grupo "Información"
    Entonces el grupo "Información" no lista "Solo los ancianos la hablan"
    Y la información "Solo los ancianos la hablan" sigue existiendo

  @ui @FR-013 @T04
  Escenario: El selector Vincular a… ofrece seis tipos con su marca
    Dado que abro la campaña "La Costa Rota" con el PNJ "Mara Lengua", la ubicación "Muelle de la Lengua", el PJ "Lenguaraz", la organización "Gremio de la Lengua", la clase u oficio "Lengüista" y el concepto "Lengua de las Mareas"
    Y que existe la información "Nadie recuerda el origen"
    Cuando abro la información "Nadie recuerda el origen"
    Y pulso "Vincular a…" y escribo "leng"
    Entonces veo los resultados con su marca, uno de cada tipo:
      | resultado                  | marca          |
      | Mara Lengua                | PNJ            |
      | Lenguaraz                  | PJ             |
      | Muelle de la Lengua        | Ubicación      |
      | Gremio de la Lengua        | Organización   |
      | Lengüista                  | Clase u oficio |
      | Lengua de las Mareas       | Concepto       |
    Cuando elijo "Lengua de las Mareas · Concepto"
    Entonces la ficha de la información muestra "Lengua de las Mareas" entre lo que trata

  # --- Clases y oficios (FR-013, FR-014) ---

  @api @FR-013 @T03
  Escenario: Una información trata de una clase u oficio
    Dado que existe la clase u oficio "Herrero"
    Y que existe la información "Los herreros del norte no firman sus piezas"
    Cuando vinculo la información "Los herreros del norte no firman sus piezas" a la entidad de tipo "clase u oficio" "Herrero"
    Entonces la respuesta tiene el estado 204
    Y la información "Los herreros del norte no firman sus piezas" trata de la entidad de tipo "clase u oficio" "Herrero"
    Cuando consulto la lista de información con los filtros:
      | Entidad | clase u oficio Herrero |
    Entonces la lista de información tiene 1 elementos
    Y en la lista de información, "Los herreros del norte no firman sus piezas" trata de "Herrero" de tipo "CHARACTER_CLASS"
    Cuando desvinculo la información "Los herreros del norte no firman sus piezas" de la entidad de tipo "clase u oficio" "Herrero"
    Entonces la respuesta tiene el estado 204
    Y la información "Los herreros del norte no firman sus piezas" trata de 0 entidades

  @api @FR-013 @T03
  Esquema del escenario: Una información puede tratar de seis tipos de ficha
    Dado que existe el elemento de tipo "<tipo>" "<nombre>"
    Y que existe la información "Se habla de ello en el puerto"
    Cuando vinculo la información "Se habla de ello en el puerto" a la entidad de tipo "<tipo>" "<nombre>"
    Entonces la respuesta tiene el estado 204
    Y la información "Se habla de ello en el puerto" trata de la entidad de tipo "<tipo>" "<nombre>"

    Ejemplos:
      | tipo           | nombre               |
      | PNJ            | Elira                |
      | PJ             | Kael                 |
      | ubicación      | Puerto Gris          |
      | organización   | Gremio de la Marea   |
      | clase u oficio | Herrero              |
      | concepto       | Lengua de las Mareas |

  @api @FR-014 @T03
  Escenario: Una información sobre una clase u oficio no implica nada más
    Dado que existe la clase u oficio "Herrero"
    Y que existe el PJ "Kael"
    Y que el PJ "Kael" tiene la clase u oficio "Herrero"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Herrero" es "Conocen el hierro y el fuego."
    Y que existe la información "Los herreros del norte no firman sus piezas"
    Cuando vinculo la información "Los herreros del norte no firman sus piezas" a la entidad de tipo "clase u oficio" "Herrero"
    Y vinculo la información "Los herreros del norte no firman sus piezas" a la entidad de tipo "PJ" "Kael"
    Entonces la información "Los herreros del norte no firman sus piezas" trata de 2 entidades
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 1 filas
    Y hay una fila de "PJ: Kael" hacia "clase u oficio: Herrero" solo con la relación de ficha "rol"
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta está vacía

  @api @FR-014 @T03
  Escenario: Eliminar la clase conserva la información
    Dado que existe la clase u oficio "Herrero"
    Y que existe la información "Los herreros del norte no firman sus piezas"
    Y que la información "Los herreros del norte no firman sus piezas" está vinculada a la entidad de tipo "clase u oficio" "Herrero"
    Y que existe la información "Herrero es oficio de hombres y mujeres"
    Y que la información "Herrero es oficio de hombres y mujeres" está vinculada a la entidad de tipo "clase u oficio" "Herrero"
    Cuando consulto el impacto de eliminar el elemento de tipo "clase u oficio" "Herrero"
    Entonces la respuesta tiene el estado 200
    Y el campo "links.informationItems" de la respuesta es el número 2
    Cuando elimino el elemento de tipo "clase u oficio" "Herrero"
    Entonces la respuesta tiene el estado 204
    Cuando consulto la información "Los herreros del norte no firman sus piezas"
    Entonces la respuesta tiene el estado 200
    Y la lista "about" de la respuesta está vacía
    Cuando consulto la lista de información
    Entonces la lista de información tiene 2 elementos

  @ui @FR-013 @T04
  Escenario: La ficha de la clase muestra su información
    Dado que abro la campaña "La Costa Rota" con la clase u oficio "Herrero" y la información "Los herreros del norte no firman sus piezas" sobre "Herrero"
    Cuando abro la ficha de "Herrero"
    Entonces el grupo "Información" lista "Los herreros del norte no firman sus piezas"
    Y el grupo "Información" ofrece "Vincular información existente"
    Cuando pulso "×" en "Los herreros del norte no firman sus piezas" del grupo "Información"
    Entonces el grupo "Información" no lista "Los herreros del norte no firman sus piezas"
    Y la información "Los herreros del norte no firman sus piezas" sigue existiendo
