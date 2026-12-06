# language: es
#
# Tags: @spec-008 -> specs/008-common-knowledge/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-008
Característica: Conocimiento común
  Para preparar antes de jugar lo que sabe cada PJ
  Como DM
  Quiero escribir el conocimiento común una sola vez en un bloque y dar a cada PJ una copia cuando yo lo decida

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Los bloques (FR-008) ---

  @api @FR-008 @T03
  Esquema del escenario: Escribir el conocimiento común de una fuente
    Dado que existe el elemento de tipo "<tipo>" "<nombre>"
    Cuando escribo en el conocimiento común del elemento de tipo "<tipo>" "<nombre>" el texto "<texto>"
    Entonces la respuesta tiene el estado 200
    Y el campo "text" de la respuesta es "<texto>"
    Y el campo "source.name" de la respuesta es "<nombre>"
    Y la lista "assignees" de la respuesta está vacía
    Cuando consulto el conocimiento común del elemento de tipo "<tipo>" "<nombre>"
    Entonces el campo "text" de la respuesta es "<texto>"

    Ejemplos:
      | tipo           | nombre             | texto                                         |
      | organización   | Gremio de la Marea | Los miembros se saludan con tres golpes       |
      | ubicación      | Puerto Gris        | Todos saben que el faro lleva años apagado    |
      | clase u oficio | Pícaro             | Los ladrones marcan las puertas con un trébol |

  @api @FR-008 @T03
  Escenario: Solo las organizaciones, las ubicaciones y las clases tienen bloque
    Dado que existe el PNJ "Elira"
    Cuando escribo en el conocimiento común del elemento de tipo "PNJ" "Elira" el texto "Sabe demasiado"
    Entonces la respuesta tiene el estado 400
    Cuando consulto el conocimiento común de un elemento desconocido
    Entonces la respuesta tiene el estado 404

  @api @FR-008 @T03
  Escenario: Una mención en un bloque aparece en Mencionada en
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Cuando escribo en el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" el texto "Todos respetan a @[Elira]"
    Entonces la respuesta tiene el estado 200
    Y el campo "text" de la respuesta es el texto con menciones "Todos respetan a @[Elira]"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la lista de menciones tiene 1 filas
    Y la lista de menciones incluye a "Gremio de la Marea" de tipo "organización" en el conocimiento común

  @api @FR-008 @T03
  Escenario: Vaciar un bloque lo quita
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Todos respetan a @[Elira]"
    Cuando vacío el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 200
    Y el campo "text" de la respuesta no existe
    Cuando consulto el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces el campo "text" de la respuesta no existe
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la lista de menciones tiene 0 filas

  @api @FR-008 @T03
  Escenario: Un texto en blanco también vacía el bloque
    Dado que existe la organización "Gremio de la Marea"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Algo"
    Cuando escribo en el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" el texto "   "
    Entonces el campo "text" de la respuesta no existe

  # --- Los PJs asignados (FR-009) ---

  @api @FR-009 @T03
  Escenario: Un bloque sin copias está sin asignar
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Cuando consulto el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces la lista "assignees" de la respuesta está vacía

  @api @FR-009 @T03
  Escenario: El bloque cuenta los PJs asignados
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que existe el PJ "Borin"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que los PJs "Kael;Mira" tienen la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con cuatro golpes"
    Y que el PJ "Mira" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando consulto el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces la lista "assignees" de la respuesta tiene 2 elementos
    Y el PJ "Kael" figura en el bloque como "Desactualizado"
    Y el PJ "Mira" figura en el bloque como "Al día"

  # --- Cambiar o quitar lo que se copió no toca la copia (FR-010, FR-016) ---

  @api @FR-010 @T03
  Escenario: Cambiar el bloque no cambia la copia
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando escribo en el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" el texto "Los miembros se saludan con un silbido"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de la Marea" tiene el texto con menciones "Los miembros se saludan con tres golpes"
    Y la copia del elemento de tipo "organización" "Gremio de la Marea" está desactualizada

  @api @FR-010 @T03
  Escenario: Vaciar el bloque no cambia la copia ni quita a los asignados
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando vacío el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Y consulto el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces la lista "assignees" de la respuesta tiene 1 elementos
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de la Marea" tiene el texto con menciones "Los miembros se saludan con tres golpes"

  @api @FR-010 @T03
  Escenario: Cambiar la descripción no cambia la copia
    Dado que existe la organización "Gremio de la Marea" con la descripción "Gremio de marineros"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando completo la organización "Gremio de la Marea" con la descripción "Ahora es un gremio de contrabandistas" y los tipos "gremio"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de la Marea" tiene el texto con menciones "Los miembros se saludan con tres golpes"
    Y la copia del elemento de tipo "organización" "Gremio de la Marea" está al día

  @api @FR-016 @T03
  Escenario: Dejar la organización conserva la copia
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando quito al PJ "Kael" de la organización "Gremio de la Marea"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de la Marea" está al día

  @api @FR-016 @T04
  Escenario: Dejar de conocer una ubicación conserva la copia
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PJ "Mira"
    Y que el PJ "Mira" frecuenta la ubicación "Puerto Gris"
    Y que el conocimiento común del elemento de tipo "ubicación" "Puerto Gris" es "Todos saben que el faro lleva años apagado"
    Y que el PJ "Mira" tiene la copia del conocimiento común del elemento de tipo "ubicación" "Puerto Gris"
    Cuando quito la ubicación "Puerto Gris" al PJ "Mira"
    Y consulto el conocimiento común del PJ "Mira"
    Entonces la copia del elemento de tipo "ubicación" "Puerto Gris" está al día
    Y la fuente del elemento de tipo "ubicación" "Puerto Gris" no figura

  @api @FR-016 @T04
  Escenario: Quitar una clase u oficio a un PJ conserva la copia
    Dado que existe la clase u oficio "Pícaro"
    Y que existe el PJ "Borin"
    Y que el PJ "Borin" tiene la clase u oficio "Pícaro"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Pícaro" es "Los ladrones marcan las puertas con un trébol"
    Y que el PJ "Borin" tiene la copia del conocimiento común del elemento de tipo "clase u oficio" "Pícaro"
    Cuando quito la clase u oficio "Pícaro" al PJ "Borin"
    Y consulto el conocimiento común del PJ "Borin"
    Entonces la copia del elemento de tipo "clase u oficio" "Pícaro" tiene el texto con menciones "Los ladrones marcan las puertas con un trébol"

  @api @FR-010 @FR-016 @T03
  Escenario: Borrar la fuente conserva la copia
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando elimino el elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la respuesta tiene el estado 200
    Y la copia del elemento de tipo "organización" "Gremio de la Marea" tiene el texto con menciones "Los miembros se saludan con tres golpes"
    Y la copia del elemento de tipo "organización" "Gremio de la Marea" conserva el nombre "Gremio de la Marea" y su fuente ya no existe
    Y la copia del elemento de tipo "organización" "Gremio de la Marea" está al día

  @api @FR-016 @T03
  Escenario: Una copia muestra el nombre actual de su fuente
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando renombro la organización "Gremio de la Marea" como "Hermandad de la Marea"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Hermandad de la Marea" muestra el nombre "Hermandad de la Marea" de su fuente

  # --- Añadir o actualizar copias (FR-011, FR-012) ---

  @api @FR-011 @T03
  Escenario: Añadir el conocimiento común desde la organización del PJ
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Cuando actualizo la copia del PJ "Kael" del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 200
    Y el PJ "Kael" figura en el bloque como "Al día"
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta tiene 1 elementos
    Y la copia del elemento de tipo "organización" "Gremio de la Marea" tiene el texto con menciones "Los miembros se saludan con tres golpes"
    Y la copia del elemento de tipo "organización" "Gremio de la Marea" está al día

  @api @FR-011 @T03
  Escenario: Actualizar una copia desactualizada
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con un silbido"
    Cuando actualizo la copia del PJ "Kael" del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 200
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta tiene 1 elementos
    Y la copia del elemento de tipo "organización" "Gremio de la Marea" tiene el texto con menciones "Los miembros se saludan con un silbido"
    Y la copia del elemento de tipo "organización" "Gremio de la Marea" está al día

  @api @FR-011 @T03
  Escenario: Actualizar una copia que ya está al día no cambia nada
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando consulto el conocimiento común del PJ "Kael"
    Y anoto la hora de la copia del elemento de tipo "organización" "Gremio de la Marea"
    Y actualizo la copia del PJ "Kael" del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 200
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta tiene 1 elementos
    Y la hora de la copia del elemento de tipo "organización" "Gremio de la Marea" no ha cambiado

  @api @FR-011 @T03
  Escenario: No se copia desde una fuente sin conocimiento común
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Cuando actualizo la copia del PJ "Kael" del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 409
    Y el problema es "no-common-knowledge"
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta está vacía

  @api @FR-011 @T03
  Escenario: Un PJ desconocido no cambia nada
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Cuando actualizo el conocimiento común de "organización" "Gremio de la Marea" para un PJ desconocido y el PJ "Kael"
    Entonces la respuesta tiene el estado 404
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta está vacía

  @api @FR-011 @T03
  Escenario: Una fuente desconocida no crea copias
    Dado que existe el PJ "Kael"
    Cuando actualizo el conocimiento común de un elemento desconocido para el PJ "Kael"
    Entonces la respuesta tiene el estado 404
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta está vacía

  @api @FR-012 @T04
  Escenario: Las fuentes del PJ muestran si falta la copia, está desactualizada o al día
    Dado que existe la organización "Gremio de la Marea"
    Y que existe la organización "Culto del Abismo"
    Y que existe la organización "Hermandad sin bloque"
    Y que existe la ubicación "Puerto Gris"
    Y que existe el PJ "Kael"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Y que el PJ "Kael" es miembro de la organización "Culto del Abismo"
    Y que el PJ "Kael" es miembro de la organización "Hermandad sin bloque"
    Y que el PJ "Kael" frecuenta la ubicación "Puerto Gris"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el conocimiento común del elemento de tipo "organización" "Culto del Abismo" es "Rezan al amanecer"
    Y que el conocimiento común del elemento de tipo "ubicación" "Puerto Gris" es "Todos saben que el faro lleva años apagado"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Culto del Abismo"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "ubicación" "Puerto Gris"
    Y que el conocimiento común del elemento de tipo "ubicación" "Puerto Gris" es "Todos saben que el faro se encendió ayer"
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la respuesta tiene el estado 200
    Y la fuente del elemento de tipo "organización" "Gremio de la Marea" figura como "Sin copia"
    Y la fuente del elemento de tipo "organización" "Culto del Abismo" figura como "Al día"
    Y la fuente del elemento de tipo "ubicación" "Puerto Gris" figura como "Desactualizada"
    Y la fuente del elemento de tipo "organización" "Hermandad sin bloque" no figura

  @ui @FR-011 @FR-012 @T06
  Escenario: La fila muestra Añadir, Actualizar o al día
    Dado que abro la campaña "La Costa Rota" con el PJ "Kael" miembro de la organización "Gremio de la Marea" que tiene conocimiento común
    Cuando abro la ficha de "Kael" en la pestaña "Organizaciones"
    Entonces la fila de "Gremio de la Marea" muestra el botón "Añadir conocimiento común"
    Cuando pulso "Añadir conocimiento común" en la fila de "Gremio de la Marea"
    Entonces la fila de "Gremio de la Marea" muestra "Conocimiento común al día" y ningún botón
    Cuando cambio el conocimiento común de "Gremio de la Marea"
    Y abro la ficha de "Kael" en la pestaña "Organizaciones"
    Entonces la fila de "Gremio de la Marea" muestra el botón "Actualizar conocimiento común"

  # --- Las clases de un PJ (FR-013) ---

  @api @FR-013 @T04
  Escenario: Actualizar el conocimiento común de las clases de un PJ
    Dado que existe el PJ "Borin"
    Y que existe la organización "Gremio de la Marea"
    Y que existe la clase u oficio "Pícaro"
    Y que existe la clase u oficio "Bardo"
    Y que existe la clase u oficio "Guerrero"
    Y que el PJ "Borin" tiene la clase u oficio "Pícaro"
    Y que el PJ "Borin" tiene la clase u oficio "Bardo"
    Y que el PJ "Borin" tiene la clase u oficio "Guerrero"
    Y que el PJ "Borin" es miembro de la organización "Gremio de la Marea"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Pícaro" es "Los ladrones marcan las puertas con un trébol"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Bardo" es "Los bardos nunca pagan en las tabernas"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Cuando actualizo las clases del PJ "Borin"
    Entonces la respuesta tiene el estado 200
    Y la lista "copies" de la respuesta tiene 2 elementos
    Y la copia del elemento de tipo "clase u oficio" "Pícaro" tiene el texto con menciones "Los ladrones marcan las puertas con un trébol"
    Y la copia del elemento de tipo "clase u oficio" "Bardo" tiene el texto con menciones "Los bardos nunca pagan en las tabernas"
    Y el PJ no tiene copia del elemento de tipo "clase u oficio" "Guerrero"
    Y el PJ no tiene copia del elemento de tipo "organización" "Gremio de la Marea"
    Y la fuente del elemento de tipo "clase u oficio" "Pícaro" figura como "Al día"
    Y la fuente del elemento de tipo "clase u oficio" "Guerrero" no figura

  @api @FR-013 @T04
  Escenario: Actualizar las clases reemplaza las copias desactualizadas y deja las demás
    Dado que existe el PJ "Borin"
    Y que existe la clase u oficio "Pícaro"
    Y que existe la clase u oficio "Bardo"
    Y que el PJ "Borin" tiene la clase u oficio "Pícaro"
    Y que el PJ "Borin" tiene la clase u oficio "Bardo"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Pícaro" es "Los ladrones marcan las puertas con un trébol"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Bardo" es "Los bardos nunca pagan en las tabernas"
    Y que el PJ "Borin" tiene la copia del conocimiento común del elemento de tipo "clase u oficio" "Pícaro"
    Y que el PJ "Borin" tiene la copia del conocimiento común del elemento de tipo "clase u oficio" "Bardo"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Pícaro" es "Los ladrones marcan las puertas con una estrella"
    Cuando consulto el conocimiento común del PJ "Borin"
    Y anoto la hora de la copia del elemento de tipo "clase u oficio" "Bardo"
    Y actualizo las clases del PJ "Borin"
    Entonces la respuesta tiene el estado 200
    Y la copia del elemento de tipo "clase u oficio" "Pícaro" tiene el texto con menciones "Los ladrones marcan las puertas con una estrella"
    Y la copia del elemento de tipo "clase u oficio" "Pícaro" está al día
    Y la lista "copies" de la respuesta tiene 2 elementos
    Cuando consulto el conocimiento común del PJ "Borin"
    Entonces la hora de la copia del elemento de tipo "clase u oficio" "Bardo" no ha cambiado

  # --- Dar el conocimiento a varios PJs (FR-014) ---

  @api @FR-014 @T03
  Escenario: Actualizar el conocimiento común de los PJs activos
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que existe el PJ "Lyra" inactivo
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Cuando actualizo el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" para los PJs activos
    Entonces la respuesta tiene el estado 200
    Y la lista "assignees" de la respuesta tiene 2 elementos
    Y el PJ "Kael" figura en el bloque como "Al día"
    Y el PJ "Mira" figura en el bloque como "Al día"
    Cuando consulto el conocimiento común del PJ "Lyra"
    Entonces la lista "copies" de la respuesta está vacía

  @api @FR-014 @T03
  Escenario: Un PJ inactivo puede recibirlo a mano
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Lyra" inactivo
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Cuando actualizo el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" para los PJs "Lyra"
    Entonces la respuesta tiene el estado 200
    Y el PJ "Lyra" figura en el bloque como "Al día"

  @api @FR-014 @T03
  Escenario: Un PJ activado después no lo recibe
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Lyra" inactivo
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Cuando actualizo el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" para los PJs activos
    Y marco el PJ "Lyra" como activo
    Y consulto el conocimiento común del PJ "Lyra"
    Entonces la lista "copies" de la respuesta está vacía
    Cuando consulto el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces la lista "assignees" de la respuesta tiene 1 elementos

  @api @FR-014 @T03
  Escenario: Dejar un PJ sin marcar no quita su copia
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que los PJs "Kael;Mira" tienen la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con un silbido"
    Cuando actualizo el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" para los PJs "Kael"
    Entonces la respuesta tiene el estado 200
    Y la lista "assignees" de la respuesta tiene 2 elementos
    Y el PJ "Kael" figura en el bloque como "Al día"
    Y el PJ "Mira" figura en el bloque como "Desactualizado"

  @ui @FR-014 @T06
  Escenario: El diálogo ofrece Todos y Los activos
    Dado que abro la campaña "La Costa Rota" con la organización "Gremio de la Marea" con conocimiento común, los PJs "Kael" y "Mira" y el PJ inactivo "Lyra"
    Cuando abro la ficha de "Gremio de la Marea"
    Y pulso "Actualizar conocimiento común" en el bloque
    Entonces veo el diálogo con los PJs "Kael", "Mira" y "Lyra" sin marcar, y "Lyra" señalada como inactiva
    Cuando pulso "Los activos" en el diálogo
    Entonces están marcados "Kael" y "Mira" y no "Lyra"
    Cuando pulso "Todos" en el diálogo
    Entonces están marcados "Kael", "Mira" y "Lyra"
    Cuando pulso "Actualizar" en el diálogo
    Entonces el bloque muestra "Asignado a 3 PJs"

  # --- Desactualizado (FR-015) ---

  @api @FR-015 @T03
  Escenario: Una copia distinta del bloque está desactualizada
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de la Marea" está al día
    Cuando escribo en el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" el texto "Los miembros se saludan con un silbido"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de la Marea" está desactualizada
    Cuando escribo en el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" el texto "Los miembros se saludan con tres golpes"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de la Marea" está al día

  @api @FR-015 @T03
  Escenario: Una copia sin bloque no está desactualizada
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando vacío el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de la Marea" está al día

  @api @FR-015 @T03
  Escenario: Renombrar una entidad mencionada no desactualiza la copia
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Todos respetan a @[Elira]"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando renombro el elemento de tipo "PNJ" "Elira" como "Selene"
    Y consulto el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces el campo "text" de la respuesta es el texto con menciones "Todos respetan a @[Selene](PNJ: Selene)"
    Y el PJ "Kael" figura en el bloque como "Al día"
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de la Marea" está al día

  # --- Quitar una copia (FR-016, FR-017) ---

  @api @FR-016 @FR-017 @T03
  Escenario: Quitar una copia
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Los miembros se saludan con tres golpes"
    Y que los PJs "Kael;Mira" tienen la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando quito al PJ "Kael" el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta está vacía
    Cuando consulto el conocimiento común del PJ "Mira"
    Entonces la lista "copies" de la respuesta tiene 1 elementos
    Cuando consulto el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Entonces el campo "text" de la respuesta es "Los miembros se saludan con tres golpes"
    Y la lista "assignees" de la respuesta tiene 1 elementos

  @ui @FR-016 @FR-017 @T06
  Escenario: El conocimiento común del PJ está plegado y tiene una pestaña por fuente
    Dado que abro la campaña "La Costa Rota" con el PJ "Kael" con copias de "Gremio de la Marea" y "Puerto Gris"
    Cuando abro la ficha de "Kael"
    Entonces veo la sección "Conocimiento común (2)" plegada
    Cuando despliego la sección "Conocimiento común (2)"
    Entonces veo las pestañas "Gremio de la Marea" y "Puerto Gris", en ese orden
    Y la pestaña "Gremio de la Marea" muestra el texto copiado y el botón "Quitar"
    Cuando pulso "Quitar" y confirmo
    Entonces veo la sección "Conocimiento común (1)"

  # --- Las menciones de una copia no cuentan (FR-018) ---

  @api @FR-018 @T03
  Escenario: Una copia no aparece en Mencionada en ni en la búsqueda
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Todos respetan a @[Elira] y temen al trébol"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando vacío el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Y consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la lista de menciones tiene 0 filas
    Cuando busco "trébol"
    Entonces hay 0 resultados
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de la Marea" tiene el texto con menciones "Todos respetan a @[Elira] y temen al trébol"

  @api @FR-018 @T03
  Escenario: Una copia muestra el nombre actual de quien menciona, o texto si ya no existe
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Borin"
    Y que existe la organización "Gremio de la Marea"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "@[Elira] y @[Borin] dirigen el gremio"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Cuando renombro el elemento de tipo "PNJ" "Elira" como "Elira la Sabia"
    Y elimino el elemento de tipo "PNJ" "Borin"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de la Marea" tiene el texto con menciones "@[Elira la Sabia] y Borin dirigen el gremio"

  # --- Un PNJ no recibe copias (FR-005, FR-006: ver roles-and-known-locations.feature) ---
