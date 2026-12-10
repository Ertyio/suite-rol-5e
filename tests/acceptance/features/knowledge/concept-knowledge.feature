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
Característica: Conocimiento común de los conceptos del mundo
  Para que mis PJs sepan lo que sabe cualquiera de la costa sobre una lengua, una cultura o una doctrina
  Como DM
  Quiero escribir el bloque de un concepto y dárselo yo a los PJs que decida, sin que nada se copie solo

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- El bloque de un concepto (FR-009, FR-010) ---

  @api @FR-009 @FR-010 @T02 @pending
  Escenario: Copiar el bloque de un concepto a los PJs activos
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que existe el PJ "Borin" inactivo
    Cuando consulto el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la lista "assignees" de la respuesta está vacía
    Cuando escribo en el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" el texto "Los marineros de la costa la usan para cantar las mareas."
    Entonces la respuesta tiene el estado 200
    Y el campo "source.name" de la respuesta es "Lengua de las Mareas"
    Y el campo "source.type" de la respuesta es "WORLD_CONCEPT"
    Y la lista "assignees" de la respuesta está vacía
    Cuando actualizo el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" para los PJs activos
    Entonces la respuesta tiene el estado 200
    Y la lista "assignees" de la respuesta tiene 2 elementos
    Y el PJ "Kael" figura en el bloque como "Al día"
    Y el PJ "Mira" figura en el bloque como "Al día"
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta tiene 1 elementos
    Y la copia del elemento de tipo "concepto" "Lengua de las Mareas" tiene el texto con menciones "Los marineros de la costa la usan para cantar las mareas."
    Y la copia del elemento de tipo "concepto" "Lengua de las Mareas" es de una fuente de tipo "concepto"
    Y la copia del elemento de tipo "concepto" "Lengua de las Mareas" está al día
    Cuando consulto el conocimiento común del PJ "Borin"
    Entonces el PJ no tiene copia del elemento de tipo "concepto" "Lengua de las Mareas"

  @api @FR-009 @T02 @pending
  Escenario: Cambiar el bloque marca la copia desactualizada
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros de la costa la usan para cantar las mareas."
    Y que los PJs "Kael;Mira" tienen la copia del conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Cuando escribo en el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" el texto "Los marineros de la costa la usan para cantar las mareas y contar los muertos."
    Y consulto el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la lista "assignees" de la respuesta tiene 2 elementos
    Y el PJ "Kael" figura en el bloque como "Desactualizado"
    Y el PJ "Mira" figura en el bloque como "Desactualizado"
    Cuando consulto el conocimiento común del PJ "Mira"
    Entonces la copia del elemento de tipo "concepto" "Lengua de las Mareas" tiene el texto con menciones "Los marineros de la costa la usan para cantar las mareas."
    Y la copia del elemento de tipo "concepto" "Lengua de las Mareas" está desactualizada
    Cuando actualizo la copia del PJ "Mira" del conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Y consulto el conocimiento común del PJ "Mira"
    Entonces la copia del elemento de tipo "concepto" "Lengua de las Mareas" tiene el texto con menciones "Los marineros de la costa la usan para cantar las mareas y contar los muertos."
    Y la copia del elemento de tipo "concepto" "Lengua de las Mareas" está al día
    Cuando consulto el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces el PJ "Kael" figura en el bloque como "Desactualizado"
    Y el PJ "Mira" figura en el bloque como "Al día"

  @api @FR-009 @T02 @pending
  Escenario: Vaciar el bloque no cambia la copia ni quita a los asignados
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros de la costa la usan para cantar las mareas."
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Cuando vacío el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 200
    Y el campo "text" de la respuesta no existe
    Y la lista "assignees" de la respuesta tiene 1 elementos
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "concepto" "Lengua de las Mareas" tiene el texto con menciones "Los marineros de la costa la usan para cantar las mareas."

  @api @FR-009 @FR-010 @T02 @pending
  Escenario: El botón de clases del PJ no copia el bloque de un concepto
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe la clase u oficio "Herrero"
    Y que existe el PJ "Mira"
    Y que el PJ "Mira" tiene la clase u oficio "Herrero"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros de la costa la usan para cantar las mareas."
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Herrero" es "Conocen el hierro y el fuego."
    Y que existe la relación libre de "PJ: Mira" hacia "concepto: Lengua de las Mareas" con la etiqueta "habla"
    Cuando actualizo las clases del PJ "Mira"
    Entonces la respuesta tiene el estado 200
    Y la lista "copies" de la respuesta tiene 1 elementos
    Y la copia del elemento de tipo "clase u oficio" "Herrero" tiene el texto con menciones "Conocen el hierro y el fuego."
    Y el PJ no tiene copia del elemento de tipo "concepto" "Lengua de las Mareas"
    Y la fuente del elemento de tipo "concepto" "Lengua de las Mareas" no figura

  @ui @FR-009 @T04 @pending
  Escenario: La copia lleva la marca Concepto
    Dado que abro la campaña "La Costa Rota" con el PJ "Kael" y el concepto "Lengua de las Mareas" con el conocimiento común "Los marineros de la costa la usan para cantar las mareas."
    Y que "Kael" tiene la copia del conocimiento común de "Lengua de las Mareas"
    Cuando abro la ficha de "Kael"
    Y despliego la sección "Conocimiento común (1)" en la pestaña "Ficha"
    Entonces veo la pestaña "Lengua de las Mareas" con la marca "Concepto"
    Y la pestaña "Lengua de las Mareas" muestra el texto "Los marineros de la costa la usan para cantar las mareas."
    Y la pestaña "Lengua de las Mareas" no muestra "Desactualizado"
    Y la ficha de "Kael" no tiene ningún botón de conocimiento común para "Lengua de las Mareas"

  # --- Una relación no enseña nada (FR-011) ---

  @api @FR-011 @T02 @pending
  Escenario: Una relación libre con un concepto no da su conocimiento
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el PJ "Mira"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros de la costa la usan para cantar las mareas."
    Cuando creo la relación libre de "PJ: Mira" hacia "concepto: Lengua de las Mareas" con la etiqueta "habla"
    Entonces la respuesta tiene el estado 201
    Cuando consulto el conocimiento común del PJ "Mira"
    Entonces la respuesta tiene el estado 200
    Y la lista "copies" de la respuesta está vacía
    Y la fuente del elemento de tipo "concepto" "Lengua de las Mareas" no figura
    Cuando consulto el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la lista "assignees" de la respuesta está vacía

  # --- El límite del bloque (FR-012) ---

  @api @FR-012 @T02 @pending
  Esquema del escenario: Un bloque admite 20 000 caracteres
    Dado que existe el elemento de tipo "<tipo>" "<nombre>"
    Cuando escribo en el conocimiento común del elemento de tipo "<tipo>" "<nombre>" un texto de 20000 caracteres
    Entonces la respuesta tiene el estado 200
    Cuando consulto el conocimiento común del elemento de tipo "<tipo>" "<nombre>"
    Entonces el campo "text" de la respuesta tiene 20000 caracteres

    Ejemplos:
      | tipo           | nombre               |
      | organización   | Gremio de la Marea   |
      | ubicación      | Puerto Gris          |
      | clase u oficio | Herrero              |
      | concepto       | Lengua de las Mareas |

  @api @FR-012 @T02 @pending
  Esquema del escenario: Un bloque de más de 20 000 se rechaza
    Dado que existe el elemento de tipo "<tipo>" "<nombre>"
    Y que el conocimiento común del elemento de tipo "<tipo>" "<nombre>" es "Texto anterior"
    Cuando escribo en el conocimiento común del elemento de tipo "<tipo>" "<nombre>" un texto de 20001 caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "text" como "too-long"
    Cuando consulto el conocimiento común del elemento de tipo "<tipo>" "<nombre>"
    Entonces el campo "text" de la respuesta es "Texto anterior"

    Ejemplos:
      | tipo           | nombre               |
      | organización   | Gremio de la Marea   |
      | ubicación      | Puerto Gris          |
      | clase u oficio | Herrero              |
      | concepto       | Lengua de las Mareas |

  @api @FR-012 @T02 @pending
  Escenario: Los demás textos siguen en 10 000 caracteres
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe la organización "Gremio de la Marea"
    Cuando indico una descripción de 10001 caracteres en el elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 400
    Y el problema indica el campo "description" como "too-long"
    Cuando indico una descripción de 10001 caracteres en el elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 400
    Y el problema indica el campo "description" como "too-long"
    Cuando indico una parte secreta de 10001 caracteres en el elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 400
    Y el problema indica el campo "secret" como "too-long"
