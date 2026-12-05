# language: es
#
# Tags: @spec-005 -> specs/005-world-entities/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-005
Característica: Personajes jugadores
  Para llevar la cuenta de quién juega en mi campaña, esté o no en la mesa
  Como DM
  Quiero registrar a los PJs con su jugador, sus vínculos y si están activos

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-001 @T03 @pending
  Escenario: Crear un PJ solo con su nombre
    Cuando creo el PJ "Kael"
    Entonces la respuesta tiene el estado 201
    Y el campo "name" de la respuesta es "Kael"
    Y el campo "id" de la respuesta es un UUID versión 7
    Y el campo "active" de la respuesta es "true"
    Y el campo "player" de la respuesta no existe
    Y el campo "description" de la respuesta no existe
    Y el campo "bonds" de la respuesta no existe
    Cuando consulto la lista de PJs
    Entonces la lista contiene a "Kael"

  @api @FR-001 @T03 @pending
  Escenario: Completar la ficha de un PJ
    Dado que existe el PJ "Kael"
    Cuando completo el PJ "Kael" con el jugador "Marta", la descripción "Guerrero errante" y los vínculos "Hermano de Elira"
    Entonces la respuesta tiene el estado 200
    Cuando consulto el PJ "Kael"
    Entonces el campo "player" de la respuesta es "Marta"
    Y el campo "description" de la respuesta es "Guerrero errante"
    Y el campo "bonds" de la respuesta es "Hermano de Elira"
    Y el campo "active" de la respuesta es "true"

  @api @FR-001 @T03 @pending
  Escenario: Un PJ con el mismo nombre que otro pide distintivo
    Dado que existe el PJ "Kael"
    Cuando creo el PJ "Kael"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Kael"
    Cuando creo el PJ "Kael" con el distintivo "el joven"
    Entonces la respuesta tiene el estado 201
    Y el campo "disambiguator" de la respuesta es "el joven"
    Cuando consulto la lista de PJs
    Entonces la respuesta tiene 2 elementos

  @api @FR-001 @T03 @pending
  Escenario: No se crea un PJ sin nombre
    Cuando intento crear un elemento de tipo "PJ" con el nombre "  "
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "required"

  @api @FR-001 @T03 @pending
  Esquema del escenario: Un campo demasiado largo se rechaza
    Cuando intento crear un PJ con el campo "<campo>" de <longitud> caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "<campo>" como "too-long"
    Cuando consulto la lista de PJs
    Entonces la respuesta es una lista vacía

    Ejemplos:
      | campo         | longitud |
      | name          | 121      |
      | disambiguator | 61       |
      | player        | 121      |
      | description   | 10001    |
      | bonds         | 10001    |

  @api @FR-001 @T03 @pending
  Escenario: Consultar un PJ desconocido responde con un problema
    Cuando consulto un PJ desconocido
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-002 @T03 @pending
  Escenario: Los PJs activos van primero y los inactivos aparte
    Dado que existe el PJ "Zoe"
    Y que existe el PJ "Ágata" inactivo
    Y que existe el PJ "bruno"
    Cuando consulto la lista de PJs
    Entonces los elementos de la lista están en este orden:
      | Ágata |
      | bruno |
      | Zoe   |
    Y el PJ "bruno" figura como activo en la lista
    Y el PJ "Zoe" figura como activo en la lista
    Y el PJ "Ágata" figura como inactivo en la lista

  @api @FR-003 @T05 @pending
  Escenario: Marcar un PJ como inactivo conserva su ficha
    Dado que existe el PJ "Kael" con el jugador "Marta"
    Y que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael" con la nota "Le debe dinero"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Cuando marco el PJ "Kael" como inactivo
    Entonces la respuesta tiene el estado 200
    Y el campo "active" de la respuesta es "false"
    Cuando consulto la lista de PJs
    Entonces el PJ "Kael" figura como inactivo en la lista
    Cuando consulto el PJ "Kael"
    Entonces el campo "player" de la respuesta es "Marta"
    Cuando consulto las actitudes hacia el PJ "Kael"
    Entonces la lista de actitudes incluye al PNJ "Elira" con la actitud "Desconfía" y la nota "Le debe dinero"
    Cuando consulto las organizaciones del PJ "Kael"
    Entonces la lista de organizaciones incluye a "Gremio de la Marea"

  @api @FR-003 @T03 @pending
  Escenario: Reactivar un PJ
    Dado que existe el PJ "Kael" inactivo
    Cuando marco el PJ "Kael" como activo
    Entonces la respuesta tiene el estado 200
    Y el campo "active" de la respuesta es "true"
    Cuando consulto la lista de PJs
    Entonces el PJ "Kael" figura como activo en la lista

  @ui @FR-002 @FR-003 @T07 @pending
  Escenario: El grupo de inactivos aparece plegado
    Dado que existe el PJ "Kael"
    Y que existe el PJ "Lyra" inactivo
    Cuando voy a la sección "PJs"
    Entonces veo a "Kael" entre los PJs activos
    Y veo el grupo "Inactivos" plegado
    Cuando despliego el grupo "Inactivos" con el teclado
    Entonces veo a "Lyra" en el grupo "Inactivos"
    Cuando abro la ficha del PJ "Lyra" y marco "Activo"
    Entonces "Lyra" aparece entre los PJs activos

  @ui @FR-024 @T07 @pending
  Escenario: Las relaciones del PJ se agrupan en pestañas plegables
    Dado que existe el PJ "Kael"
    Y que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea" con los tipos "gremio" y la descripción "Comerciantes del puerto"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael" con la nota "Le debe dinero"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Cuando abro la ficha del PJ "Kael"
    Entonces veo siempre la cabecera con el nombre, "Activo" y el hueco del retrato
    Y veo las pestañas "Destacadas", "Ficha", "PNJs (1)" y "Organizaciones (1)"
    Cuando abro la pestaña "PNJs (1)"
    Entonces la relación con "Elira" está plegada y su cabecera muestra "Desconfía"
    Cuando despliego la relación con "Elira"
    Entonces veo la nota "Le debe dinero" y un enlace a la ficha de "Elira"
    Cuando abro la pestaña "Organizaciones (1)"
    Entonces la relación con "Gremio de la Marea" está plegada y su cabecera muestra el tipo "gremio"
    Cuando despliego la relación con "Gremio de la Marea"
    Entonces veo la descripción "Comerciantes del puerto" y un enlace a su ficha
    Y no veo ninguna parte secreta

  @api @FR-025 @T05 @pending
  Escenario: Destacar una relación del PJ
    Dado que existe el PJ "Kael"
    Y que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Cuando destaco la actitud del PNJ "Elira" en el PJ "Kael"
    Entonces la respuesta tiene el estado 204
    Y la actitud del PNJ "Elira" está destacada en el PJ "Kael"
    Y la pertenencia a "Gremio de la Marea" no está destacada en el PJ "Kael"
    Cuando destaco la pertenencia a "Gremio de la Marea" en el PJ "Kael"
    Entonces la respuesta tiene el estado 204
    Y la pertenencia a "Gremio de la Marea" está destacada en el PJ "Kael"
    Cuando destaco la actitud del PNJ "Elira" en el PJ "Kael"
    Entonces la respuesta tiene el estado 204

  @api @FR-025 @T05 @pending
  Escenario: Quitar el destacado
    Dado que existe el PJ "Kael"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Y que la actitud del PNJ "Elira" está destacada en el PJ "Kael"
    Cuando quito el destacado de la actitud del PNJ "Elira" en el PJ "Kael"
    Entonces la respuesta tiene el estado 204
    Y la actitud del PNJ "Elira" no está destacada en el PJ "Kael"
    Cuando consulto las actitudes hacia el PJ "Kael"
    Entonces la lista de actitudes incluye al PNJ "Elira" con la actitud "Desconfía"

  @api @FR-025 @T05 @pending
  Escenario: El destacado de un PJ no marca al PNJ ni a otro PJ
    Dado que existe el PJ "Kael"
    Y que existe el PJ "Lyra"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Y que el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Lyra"
    Cuando destaco la actitud del PNJ "Elira" en el PJ "Kael"
    Entonces la actitud del PNJ "Elira" no está destacada en el PJ "Lyra"

  @api @FR-025 @T05 @pending
  Escenario: No se puede destacar una relación que no es del PJ
    Dado que existe el PJ "Kael"
    Y que existe el PJ "Lyra"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Lyra"
    Cuando intento destacar en el PJ "Kael" la actitud del PNJ "Elira" hacia el PJ "Lyra"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-025 @T05 @pending
  Escenario: Al quitar la actitud desaparece su destacado
    Dado que existe el PJ "Kael"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Y que la actitud del PNJ "Elira" está destacada en el PJ "Kael"
    Cuando dejo sin indicar la actitud del PNJ "Elira" hacia el PJ "Kael"
    Y indico que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Entonces la actitud del PNJ "Elira" no está destacada en el PJ "Kael"

  @api @FR-025 @T05 @pending
  Escenario: Al quitar al miembro desaparece su destacado
    Dado que existe el PJ "Kael"
    Y que existe la organización "Gremio de la Marea"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Y que la pertenencia a "Gremio de la Marea" está destacada en el PJ "Kael"
    Cuando quito al PJ "Kael" de la organización "Gremio de la Marea"
    Y añado al PJ "Kael" como miembro de la organización "Gremio de la Marea"
    Entonces la pertenencia a "Gremio de la Marea" no está destacada en el PJ "Kael"

  @api @FR-025 @T05 @pending
  Escenario: Un PJ inactivo conserva sus destacados
    Dado que existe el PJ "Kael"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Y que la actitud del PNJ "Elira" está destacada en el PJ "Kael"
    Cuando marco el PJ "Kael" como inactivo
    Entonces la actitud del PNJ "Elira" está destacada en el PJ "Kael"

  @ui @FR-025 @T07 @pending
  Escenario: La ficha del PJ se abre en Destacadas
    Dado que existe el PJ "Kael"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael" con la nota "Le debe dinero"
    Cuando abro la ficha del PJ "Kael"
    Entonces la pestaña "Destacadas" está abierta y explica cómo destacar una relación
    Cuando abro la pestaña "PNJs (1)" y marco con la estrella la relación con "Elira"
    Y abro la pestaña "Destacadas"
    Entonces veo la relación con "Elira" desplegada, con la nota "Le debe dinero"
    Cuando quito la estrella de la relación con "Elira" en "Destacadas"
    Entonces la pestaña "Destacadas" explica cómo destacar una relación

  @ui @FR-025 @T07 @pending
  Escenario: Tras crear un PJ la ficha se abre en Ficha
    Cuando voy a la sección "PJs" y creo el PJ "Kael"
    Entonces se abre la ficha de "Kael" en la pestaña "Ficha"
