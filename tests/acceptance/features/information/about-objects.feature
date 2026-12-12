# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-016 -> specs/016-objects/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-016
Característica: Información sobre objetos
  Para apuntar un hecho sobre una reliquia o un cargamento sin copiar su ficha
  Como DM
  Quiero que una información trate de un objeto, como trata de un PNJ o una ubicación

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-020 @T02 @pending
  Escenario: Una información trata de un objeto
    Dado que existe el objeto "Aguja del Alba"
    Y que existe la información "Nadie sabe dónde se forjó"
    Cuando vinculo la información "Nadie sabe dónde se forjó" a la entidad de tipo "objeto" "Aguja del Alba"
    Entonces la respuesta tiene el estado 204
    Y la información "Nadie sabe dónde se forjó" trata de la entidad de tipo "objeto" "Aguja del Alba"
    Y la información "Nadie sabe dónde se forjó" trata de 1 entidades
    Cuando consulto la lista de información con los filtros:
      | Entidad | objeto Aguja del Alba |
    Entonces la lista de información tiene 1 elementos
    Y en la lista de información, "Nadie sabe dónde se forjó" trata de "Aguja del Alba" de tipo "ITEM"
    Cuando desvinculo la información "Nadie sabe dónde se forjó" de la entidad de tipo "objeto" "Aguja del Alba"
    Entonces la respuesta tiene el estado 204
    Y la información "Nadie sabe dónde se forjó" trata de 0 entidades

  @api @FR-020 @T02 @pending
  Escenario: Crear una información ya vinculada a un objeto
    Dado que existe el objeto "Aguja del Alba"
    Cuando creo la información con el texto "Brilla al amanecer" vinculada a la entidad de tipo "objeto" "Aguja del Alba"
    Entonces la respuesta tiene el estado 201
    Y la información "Brilla al amanecer" trata de la entidad de tipo "objeto" "Aguja del Alba"

  @api @FR-020 @T03 @pending
  Escenario: Una información sobre un objeto no implica nada más
    Dado que existe el objeto "Aguja del Alba"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la información "Elira la lleva siempre encima"
    Cuando vinculo la información "Elira la lleva siempre encima" a la entidad de tipo "objeto" "Aguja del Alba"
    Y vinculo la información "Elira la lleva siempre encima" a la entidad de tipo "PNJ" "Elira"
    Y vinculo la información "Elira la lleva siempre encima" a la entidad de tipo "PJ" "Kael"
    Entonces la información "Elira la lleva siempre encima" trata de 3 entidades
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 0 filas
    Cuando consulto el inventario del PNJ "Elira"
    Entonces la respuesta es una lista vacía
    Cuando consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta es una lista vacía
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta está vacía

  @api @FR-020 @T02 @pending
  Escenario: Eliminar el objeto conserva la información
    Dado que existe el objeto "Aguja del Alba"
    Y que existe la información "Nadie sabe dónde se forjó"
    Y que la información "Nadie sabe dónde se forjó" está vinculada a la entidad de tipo "objeto" "Aguja del Alba"
    Y que existe la información "Brilla al amanecer"
    Y que la información "Brilla al amanecer" está vinculada a la entidad de tipo "objeto" "Aguja del Alba"
    Cuando consulto el impacto de eliminar el elemento de tipo "objeto" "Aguja del Alba"
    Entonces la respuesta tiene el estado 200
    Y el campo "informationItems" de la respuesta es el número 2
    Cuando elimino el elemento de tipo "objeto" "Aguja del Alba"
    Entonces la respuesta tiene el estado 204
    Cuando consulto la información "Nadie sabe dónde se forjó"
    Entonces la respuesta tiene el estado 200
    Y la lista "about" de la respuesta está vacía
    Cuando consulto la lista de información
    Entonces la lista de información tiene 2 elementos
