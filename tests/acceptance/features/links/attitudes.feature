# language: es
#
# Tags: @spec-005 -> specs/005-world-entities/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-005
Característica: Actitud de los PNJs hacia los PJs
  Para recordar qué piensa cada PNJ de cada personaje
  Como DM
  Quiero indicar una actitud con una nota y verla también en la ficha del PJ

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"

  @api @FR-010 @T05
  Escenario: Indicar que un PNJ desconfía de un PJ con una nota
    Cuando indico que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael" con la nota "Le debe dinero"
    Entonces la respuesta tiene el estado 200
    Y el campo "value" de la respuesta es "DISTRUSTS"
    Y el campo "note" de la respuesta es "Le debe dinero"
    Cuando consulto las actitudes del PNJ "Elira"
    Entonces la lista de actitudes incluye al PJ "Kael" con la actitud "Desconfía" y la nota "Le debe dinero"

  @api @FR-010 @T05
  Escenario: Cambiar una actitud
    Dado que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael" con la nota "Le debe dinero"
    Cuando indico que el PNJ "Elira" tiene la actitud "Hostil" hacia el PJ "Kael" con la nota "Lo ha traicionado"
    Entonces la respuesta tiene el estado 200
    Cuando consulto las actitudes del PNJ "Elira"
    Entonces la respuesta tiene 1 elementos
    Y la lista de actitudes incluye al PJ "Kael" con la actitud "Hostil" y la nota "Lo ha traicionado"

  @api @FR-010 @T05
  Escenario: Cambiar la actitud sin nota borra la nota anterior
    Dado que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael" con la nota "Le debe dinero"
    Cuando indico que el PNJ "Elira" tiene la actitud "Neutral" hacia el PJ "Kael"
    Y consulto las actitudes del PNJ "Elira"
    Entonces la lista de actitudes incluye al PJ "Kael" con la actitud "Neutral" y sin nota

  @api @FR-010 @T05
  Escenario: Sin indicar borra la actitud y su nota
    Dado que el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Kael" con la nota "Le salvó la vida"
    Cuando dejo sin indicar la actitud del PNJ "Elira" hacia el PJ "Kael"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las actitudes del PNJ "Elira"
    Entonces la respuesta es una lista vacía
    Cuando consulto las actitudes hacia el PJ "Kael"
    Entonces la respuesta es una lista vacía
    Cuando indico que el PNJ "Elira" tiene la actitud "Neutral" hacia el PJ "Kael"
    Y consulto las actitudes del PNJ "Elira"
    Entonces la lista de actitudes incluye al PJ "Kael" con la actitud "Neutral" y sin nota

  @api @FR-010 @T05
  Escenario: Dejar sin indicar una actitud que no existe no falla
    Cuando dejo sin indicar la actitud del PNJ "Elira" hacia el PJ "Kael"
    Entonces la respuesta tiene el estado 204

  @api @FR-010 @T05
  Escenario: Una nota sin actitud no se guarda
    Cuando indico una nota "Le debe dinero" del PNJ "Elira" hacia el PJ "Kael" sin actitud
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Cuando consulto las actitudes del PNJ "Elira"
    Entonces la respuesta es una lista vacía

  @api @FR-010 @T05
  Escenario: Una nota demasiado larga se rechaza
    Cuando indico que el PNJ "Elira" tiene la actitud "Hostil" hacia el PJ "Kael" con una nota de 501 caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "note" como "too-long"
    Cuando indico que el PNJ "Elira" tiene la actitud "Hostil" hacia el PJ "Kael" con una nota de 500 caracteres
    Entonces la respuesta tiene el estado 200

  @api @FR-010 @T05
  Escenario: Una actitud hacia un PJ desconocido responde con un problema
    Cuando indico que el PNJ "Elira" tiene la actitud "Hostil" hacia un PJ desconocido
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-010 @FR-011 @T05
  Escenario: La actitud hacia un PJ inactivo se conserva
    Dado que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael" con la nota "Le debe dinero"
    Y que existe el PJ "Lyra" inactivo
    Cuando marco el PJ "Kael" como inactivo
    Y indico que el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Lyra"
    Y consulto las actitudes del PNJ "Elira"
    Entonces la lista de actitudes incluye al PJ "Kael" con la actitud "Desconfía" y la nota "Le debe dinero"
    Y el PJ "Kael" de la lista de actitudes figura como inactivo
    Y el PJ "Lyra" de la lista de actitudes figura como inactivo
    Cuando marco el PJ "Kael" como activo
    Y consulto las actitudes del PNJ "Elira"
    Entonces el PJ "Kael" de la lista de actitudes no figura como inactivo
    Y la lista de actitudes incluye al PJ "Kael" con la actitud "Desconfía" y la nota "Le debe dinero"

  @api @FR-004 @FR-011 @T05
  Escenario: Ver en el PJ la actitud de un PNJ
    Dado que existe el PNJ "Brunilda"
    Y que existe el PNJ "Marla"
    Y que el PNJ "Marla" tiene la actitud "Confía" hacia el PJ "Kael"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael" con la nota "Le debe dinero"
    Cuando consulto las actitudes hacia el PJ "Kael"
    Entonces la respuesta tiene el estado 200
    Y los PNJs de la lista de actitudes están en este orden:
      | Elira |
      | Marla |
    Y la lista de actitudes incluye al PNJ "Elira" con la actitud "Desconfía" y la nota "Le debe dinero"
    Y la lista de actitudes no incluye al PNJ "Brunilda"
    Y la actitud del PNJ "Elira" no está destacada en el PJ "Kael"

  @ui @FR-011 @T06
  Escenario: El bloque de actitud tiene una fila por PJ
    Dado que existe el PJ "Lyra" inactivo
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Cuando abro la ficha del PNJ "Elira"
    Entonces el bloque "Actitud hacia los PJs" tiene primero la fila de "Kael" con "Desconfía"
    Y después la fila de "Lyra" marcada como "Inactivo" con "Sin indicar"
    Cuando elijo "Hostil" y escribo la nota "Lo ha traicionado" en la fila de "Lyra"
    Y recargo la página
    Entonces la fila de "Lyra" muestra "Hostil" y la nota "Lo ha traicionado"

  @ui @FR-011 @T08 @pending
  Escenario: Sin indicar pide confirmación antes de borrar la nota
    Dado que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael" con la nota "Le pilló mintiendo"
    Cuando abro la ficha del PNJ "Elira"
    Y elijo "Sin indicar" en la fila de "Kael"
    Entonces se me pide confirmar que se borrarán la actitud y su nota
    Cuando cancelo
    Entonces la fila de "Kael" sigue mostrando "Desconfía" y la nota "Le pilló mintiendo"
    Cuando elijo "Sin indicar" en la fila de "Kael" y confirmo
    Entonces la fila de "Kael" muestra "Sin indicar" y la nota vacía

  @ui @FR-011 @T08 @pending
  Escenario: Sin indicar no pide confirmación si no hay nota
    Dado que el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Kael"
    Cuando abro la ficha del PNJ "Elira"
    Y elijo "Sin indicar" en la fila de "Kael"
    Entonces no se me pide confirmación
    Y la fila de "Kael" muestra "Sin indicar"
