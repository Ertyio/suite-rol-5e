# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-010 -> specs/010-relations-section/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-010
Característica: Relaciones de ficha en la sección Relaciones
  Para ver en un solo sitio todo lo que une a dos entidades
  Como DM
  Quiero que la sección Relaciones muestre, junto a las relaciones libres, las relaciones de ficha (miembro de,
  frecuenta, conoce, opera en, dentro de, actitud hacia y rol), y poder crearlas, editarlas y quitarlas desde ella

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Listar (FR-001, FR-002) ---

  @api @FR-001 @FR-002 @T03 @pending
  Escenario: La sección muestra las relaciones de ficha
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Y que existe la clase u oficio "Herrero"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que el PJ "Kael" es miembro de la organización "Gremio"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que el PJ "Kael" frecuenta la ubicación "Faro"
    Y que la organización "Gremio" opera en la ubicación "Puerto Gris"
    Y que el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Kael" con la nota "Le debe un favor"
    Y que el PNJ "Elira" tiene la clase u oficio "Herrero"
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene 8 filas
    Y hay una fila de "PNJ: Elira" hacia "organización: Gremio" solo con la relación de ficha "miembro de"
    Y hay una fila de "PJ: Kael" hacia "organización: Gremio" solo con la relación de ficha "miembro de"
    Y hay una fila de "PNJ: Elira" hacia "ubicación: Puerto Gris" solo con la relación de ficha "frecuenta"
    Y hay una fila de "PJ: Kael" hacia "ubicación: Faro" solo con la relación de ficha "conoce"
    Y hay una fila de "organización: Gremio" hacia "ubicación: Puerto Gris" solo con la relación de ficha "opera en"
    Y hay una fila de "ubicación: Faro" hacia "ubicación: Puerto Gris" solo con la relación de ficha "dentro de"
    Y hay una fila de "PNJ: Elira" hacia "PJ: Kael" solo con la relación de ficha "actitud hacia"
    Y hay una fila de "PNJ: Elira" hacia "clase u oficio: Herrero" solo con la relación de ficha "rol"
    Y la relación de ficha "actitud hacia" de la fila de "PNJ: Elira" hacia "PJ: Kael" tiene la actitud "Confía"
    Y la relación de ficha "actitud hacia" de la fila de "PNJ: Elira" hacia "PJ: Kael" tiene la nota "Le debe un favor"

  @api @FR-001 @T03 @pending
  Escenario: Las menciones no son relaciones
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la información "El faro lleva años apagado"
    Y que la información "El faro lleva años apagado" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Cuando escribo en el campo "descripción" del elemento de tipo "PNJ" "Elira" el texto "Conoce a @[Varo]"
    Y consulto las relaciones de la sección
    Entonces la respuesta tiene el estado 200
    Y la respuesta es una lista vacía

  @ui @FR-002 @FR-003 @T04 @pending
  Escenario: La relación de ficha es un chip aparte
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen el PNJ "Elira", el PJ "Kael" y la organización "Gremio"
    Y existe la relación de ficha "miembro de" de "Elira" hacia "Gremio"
    Y existe la relación de ficha "miembro de" de "Kael" hacia "Gremio"
    Y existe la relación de ficha "actitud hacia" de "Elira" hacia "Kael" con el valor "Confía" y la nota "Le debe un favor"
    Y existe la relación "maestra en" de "Elira" hacia "Gremio" con la inversa "tiene como maestra"
    Y voy a la sección "Relaciones"
    Entonces la fila "Elira — maestra en → Gremio" muestra el chip de ficha "miembro de" antes de sus categorías
    Y el chip de ficha "miembro de" de la fila "Elira — maestra en → Gremio" está relleno y lleva el icono de su relación
    Y no veo la fila "Elira — miembro de → Gremio"
    Y la fila "Elira — actitud hacia → Kael" muestra el chip de ficha "actitud hacia · Confía"
    Y la fila "Elira — actitud hacia → Kael" no muestra estrella, vigencia ni borrador
    Cuando despliego la fila "Elira — actitud hacia → Kael"
    Entonces veo "Le debe un favor"
    Cuando filtro por la entidad "Gremio"
    Entonces veo la fila "Gremio — tiene como miembro → Kael"
    Y veo la fila "tiene como maestra: Elira"
    Y veo el chip de ficha "tiene como miembro" en la fila "tiene como maestra: Elira"

  # --- Una fila por pareja y sentido (FR-003) ---

  @api @FR-003 @T03 @pending
  Escenario: Una relación libre lleva el chip de la relación de ficha del mismo par
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "maestra en"
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "espía de"
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene 2 filas
    Y la fila de "PNJ: Elira" hacia "organización: Gremio" con la relación libre "maestra en" lleva las relaciones de ficha "miembro de"
    Y la fila de "PNJ: Elira" hacia "organización: Gremio" con la relación libre "espía de" lleva las relaciones de ficha "miembro de"

  @api @FR-003 @T03 @pending
  Escenario: Sin relación libre, la de ficha tiene su fila
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que existe la relación libre de "organización: Gremio" hacia "PNJ: Elira" con la etiqueta "tiene como maestra"
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene 2 filas
    Y la fila de "organización: Gremio" hacia "PNJ: Elira" con la relación libre "tiene como maestra" lleva las relaciones de ficha "ninguna"
    Y hay una fila de "PNJ: Elira" hacia "organización: Gremio" solo con la relación de ficha "miembro de"

  @api @FR-003 @T03 @pending
  Escenario: Filtrar por el otro extremo lee la relación de ficha desde él
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la organización "Gremio"
    Y que existe la organización "Hermandad"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que el PNJ "Varo" es miembro de la organización "Hermandad"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo   | valor                |
      | entidad | organización: Gremio |
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene 1 filas
    Y hay una fila de "PNJ: Elira" hacia "organización: Gremio" solo con la relación de ficha "miembro de"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo        | valor                |
      | entidad      | organización: Gremio |
      | otra entidad | PNJ: Elira           |
    Entonces la respuesta tiene 1 filas
    Y hay una fila de "PNJ: Elira" hacia "organización: Gremio" solo con la relación de ficha "miembro de"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo        | valor                |
      | entidad      | PNJ: Elira           |
      | otra entidad | organización: Gremio |
    Entonces la respuesta tiene 1 filas
    Cuando consulto las relaciones de la sección con los filtros:
      | campo        | valor                |
      | entidad      | organización: Gremio |
      | otra entidad | PNJ: Varo            |
    Entonces la respuesta es una lista vacía

  # --- Filtrar (FR-004) ---

  @api @FR-004 @T03 @pending
  Escenario: Filtrar por una relación de ficha
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio"
    Y que existe la ubicación "Puerto Gris"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "maestra en" y estos datos:
      | campo      | valor      |
      | categorías | jerárquica |
    Cuando consulto las relaciones de la sección con los filtros:
      | campo             | valor       |
      | relación de ficha | miembro de  |
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene 1 filas
    Y hay una fila de "PNJ: Elira" hacia "organización: Gremio" solo con la relación de ficha "miembro de"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo     | valor      |
      | categoría | jerárquica |
    Entonces la respuesta tiene 1 filas
    Y la fila de "PNJ: Elira" hacia "organización: Gremio" con la relación libre "maestra en" lleva las relaciones de ficha "miembro de"

  @api @FR-004 @T03 @pending
  Escenario: Filtrar solo libres o solo de ficha
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la organización "Gremio"
    Y que existe la ubicación "Puerto Gris"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "maestra en"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "rival de"
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 3 filas
    Cuando consulto las relaciones de la sección con los filtros:
      | campo | valor  |
      | clase | Todas  |
    Entonces la respuesta tiene 3 filas
    Cuando consulto las relaciones de la sección con los filtros:
      | campo | valor  |
      | clase | Libres |
    Entonces la respuesta tiene 2 filas
    Y todas las filas tienen relación libre
    Y ninguna fila lleva relaciones de ficha
    Cuando consulto las relaciones de la sección con los filtros:
      | campo | valor    |
      | clase | De ficha |
    Entonces la respuesta tiene 2 filas
    Y ninguna fila tiene relación libre
    Y hay una fila de "PNJ: Elira" hacia "organización: Gremio" solo con la relación de ficha "miembro de"
    Y hay una fila de "PNJ: Elira" hacia "ubicación: Puerto Gris" solo con la relación de ficha "frecuenta"

  @api @FR-004 @T03 @pending
  Escenario: Los filtros contradictorios dan una lista vacía
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "maestra en" y estos datos:
      | campo      | valor      |
      | categorías | jerárquica |
    Cuando consulto las relaciones de la sección con los filtros:
      | campo             | valor      |
      | clase             | Libres     |
      | relación de ficha | miembro de |
    Entonces la respuesta tiene el estado 200
    Y la respuesta es una lista vacía
    Cuando consulto las relaciones de la sección con los filtros:
      | campo     | valor      |
      | clase     | De ficha   |
      | categoría | jerárquica |
    Entonces la respuesta tiene el estado 200
    Y la respuesta es una lista vacía
    Cuando consulto las relaciones de la sección con los filtros:
      | campo    | valor    |
      | clase    | De ficha |
      | vigencia | Vigente  |
    Entonces la respuesta tiene el estado 200
    Y la respuesta es una lista vacía

  @api @FR-004 @T03 @pending
  Escenario: Un filtro mal escrito da 400 y una entidad desconocida 404
    Dado que existe el PNJ "Elira"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo             | valor     |
      | relación de ficha | inventada |
    Entonces la respuesta tiene el estado 400
    Cuando consulto las relaciones de la sección con los filtros:
      | campo | valor     |
      | clase | inventada |
    Entonces la respuesta tiene el estado 400
    Cuando consulto las relaciones de la sección con los filtros:
      | campo    | valor     |
      | vigencia | inventada |
    Entonces la respuesta tiene el estado 400
    Cuando consulto las relaciones de la sección con los filtros:
      | campo   | valor       |
      | entidad | desconocida |
    Entonces la respuesta tiene el estado 404
    Cuando consulto las relaciones de la sección con los filtros:
      | campo        | valor       |
      | entidad      | PNJ: Elira  |
      | otra entidad | desconocida |
    Entonces la respuesta tiene el estado 404

  @ui @FR-004 @T04 @pending
  Escenario: El filtro de clase se conserva al volver atrás
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen el PNJ "Elira", el PNJ "Varo" y la organización "Gremio"
    Y existe la relación de ficha "miembro de" de "Elira" hacia "Gremio"
    Y existe la relación "rival de" de "Elira" hacia "Varo" sin inversa
    Y voy a la sección "Relaciones"
    Entonces el filtro de categoría ofrece primero el grupo "De ficha" con las siete relaciones de ficha y después las categorías libres
    Y el filtro "Clase" ofrece "Todas", "Libres" y "De ficha" y vale "Todas"
    Cuando filtro por la clase "De ficha"
    Entonces veo la fila "Elira — miembro de → Gremio"
    Y no veo la fila "Elira — rival de → Varo"
    Y la dirección contiene la clase "De ficha" y ningún otro filtro
    Cuando pulso el enlace "Elira" de la fila "Elira — miembro de → Gremio"
    Y vuelvo atrás
    Entonces el filtro de clase sigue siendo "De ficha"
    Cuando filtro por la clase "Libres"
    Entonces veo la fila "Elira — rival de → Varo"
    Y no veo la fila "Elira — miembro de → Gremio"
    Cuando filtro por la categoría "miembro de"
    Entonces veo el texto "Ninguna relación cumple el filtro"

  # --- Sin indicar y fechas (FR-005) ---

  @api @FR-005 @T03 @pending
  Escenario: Las relaciones de ficha cuentan como sin indicar
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la organización "Gremio"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "rival de" y estos datos:
      | campo    | valor  |
      | vigencia | Pasada |
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "aliada de" y estos datos:
      | campo    | valor  |
      | vigencia | Futura |
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "conoce a" y estos datos:
      | campo    | valor   |
      | vigencia | Vigente |
    Y pasa un instante
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Cuando consulto las relaciones de la sección
    Entonces las filas están en este orden:
      | Elira — miembro de → Gremio |
      | Elira — conoce a → Varo     |
      | Elira — aliada de → Varo    |
      | Elira — rival de → Varo     |
    Cuando consulto las relaciones de la sección con los filtros:
      | campo    | valor       |
      | vigencia | Sin indicar |
    Entonces las filas están en este orden:
      | Elira — miembro de → Gremio |
    Cuando consulto las relaciones de la sección con los filtros:
      | campo    | valor   |
      | vigencia | Vigente |
    Entonces las filas están en este orden:
      | Elira — conoce a → Varo |
    Cuando consulto las relaciones de la sección con los filtros:
      | campo    | valor  |
      | vigencia | Pasada |
    Entonces las filas están en este orden:
      | Elira — rival de → Varo |

  @api @FR-005 @T03 @pending
  Escenario: Las filas de ficha van por su cambio más reciente y dentro de por el de la ubicación
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Y pasa un instante
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y pasa un instante
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando consulto las relaciones de la sección
    Entonces las filas están en este orden:
      | Elira — frecuenta → Puerto Gris |
      | Elira — miembro de → Gremio     |
      | Faro — dentro de → Puerto Gris  |
    Cuando pasa un instante
    Y renombro la ubicación "Faro" como "Faro Viejo"
    Y consulto las relaciones de la sección
    Entonces las filas están en este orden:
      | Faro Viejo — dentro de → Puerto Gris |
      | Elira — frecuenta → Puerto Gris      |
      | Elira — miembro de → Gremio          |

  # --- Sección vacía (FR-006) ---

  @ui @FR-006 @T04 @pending
  Escenario: La sección vacía
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y voy a la sección "Relaciones"
    Entonces veo el texto "Aún no hay relaciones"
    Y veo el botón "Nueva relación"
    Cuando existen el PNJ "Elira" y la organización "Gremio" y la relación de ficha "miembro de" de "Elira" hacia "Gremio"
    Y recargo la página
    Entonces veo la fila "Elira — miembro de → Gremio"
    Y no veo el texto "Aún no hay relaciones"

  # --- Crear relaciones de ficha (FR-007) ---

  @ui @FR-007 @T04 @pending
  Escenario: Crear una relación de ficha desde Nueva relación
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen el PNJ "Elira", el PNJ "Varo" y la organización "Gremio"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Elira" en "Desde" y elijo "Gremio" en "Hacia"
    Entonces el diálogo muestra la línea "Relación de ficha:" con el botón "miembro de" y ningún otro
    Cuando elijo "Gremio" en "Desde" y elijo "Elira" en "Hacia"
    Entonces el diálogo no muestra la línea "Relación de ficha:"
    Cuando elijo "Elira" en "Desde" y elijo "Varo" en "Hacia"
    Entonces el diálogo no muestra la línea "Relación de ficha:"
    Cuando elijo "Elira" en "Desde" y elijo "Gremio" en "Hacia"
    Y pulso el botón de ficha "miembro de"
    Entonces el diálogo se cierra
    Y veo la fila "Elira — miembro de → Gremio"
    Y la organización "Gremio" tiene a "Elira" como miembro
    Cuando pulso "Nueva relación"
    Y elijo "Elira" en "Desde" y elijo "Gremio" en "Hacia"
    Entonces el diálogo no muestra el botón de ficha "miembro de"

  @ui @FR-007 @T04 @pending
  Escenario: Crear una actitud pide su valor
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen el PNJ "Elira" y el PJ "Kael"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Elira" en "Desde" y elijo "Kael" en "Hacia"
    Y pulso el botón de ficha "actitud hacia"
    Entonces se abre el diálogo de actitud
    Y el diálogo de actitud no deja guardar
    Cuando elijo el valor "Confía" en el diálogo de actitud y escribo la nota "Le debe un favor"
    Y guardo el diálogo de actitud
    Entonces veo la fila "Elira — actitud hacia → Kael"
    Y la fila "Elira — actitud hacia → Kael" muestra el chip de ficha "actitud hacia · Confía"
    Y el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Kael" con la nota "Le debe un favor"

  @api @FR-007 @T03 @pending
  Escenario: No se ofrece dentro de a una ubicación con padre
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Y que existe la ubicación "Ventormenta"
    Cuando muevo la ubicación "Puerto Gris" dentro de "Faro"
    Entonces la respuesta tiene el estado 409
    Y el problema es "location-cycle"
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 1 filas
    Y hay una fila de "ubicación: Faro" hacia "ubicación: Puerto Gris" solo con la relación de ficha "dentro de"
    Cuando muevo la ubicación "Faro" dentro de "Ventormenta"
    Y consulto las relaciones de la sección
    Entonces la respuesta tiene 1 filas
    Y hay una fila de "ubicación: Faro" hacia "ubicación: Ventormenta" solo con la relación de ficha "dentro de"

  # --- Editar y quitar (FR-008) ---

  @api @FR-008 @T03 @pending
  Escenario: Editar una actitud desde la sección
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Kael" con la nota "Le debe un favor"
    Cuando indico que el PNJ "Elira" tiene la actitud "Hostil" hacia el PJ "Kael" con la nota "Descubrió su engaño"
    Y consulto las relaciones de la sección
    Entonces la respuesta tiene 1 filas
    Y la relación de ficha "actitud hacia" de la fila de "PNJ: Elira" hacia "PJ: Kael" tiene la actitud "Hostil"
    Y la relación de ficha "actitud hacia" de la fila de "PNJ: Elira" hacia "PJ: Kael" tiene la nota "Descubrió su engaño"

  @api @FR-008 @T03 @pending
  Escenario: Quitar una relación de ficha
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Y que existe la clase u oficio "Herrero"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que el PJ "Kael" frecuenta la ubicación "Faro"
    Y que la organización "Gremio" opera en la ubicación "Puerto Gris"
    Y que el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Kael"
    Y que el PNJ "Elira" tiene la clase u oficio "Herrero"
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 7 filas
    Cuando quito al PNJ "Elira" de la organización "Gremio"
    Y quito la ubicación "Puerto Gris" al PNJ "Elira"
    Y quito la ubicación "Faro" al PJ "Kael"
    Y quito la ubicación "Puerto Gris" a la organización "Gremio"
    Y consulto las relaciones de la sección
    Entonces la respuesta tiene 3 filas
    Y no hay ninguna fila de "PNJ: Elira" hacia "organización: Gremio"
    Cuando dejo sin indicar la actitud del PNJ "Elira" hacia el PJ "Kael"
    Y quito la clase u oficio "Herrero" al PNJ "Elira"
    Y muevo la ubicación "Faro" a la raíz
    Y consulto las relaciones de la sección
    Entonces la respuesta es una lista vacía

  @api @FR-008 @T03 @pending
  Escenario: Al borrar la libre queda la de ficha
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "maestra en"
    Cuando elimino la relación "maestra en"
    Y consulto las relaciones de la sección
    Entonces la respuesta tiene 1 filas
    Y hay una fila de "PNJ: Elira" hacia "organización: Gremio" solo con la relación de ficha "miembro de"

  # --- Aviso de relación de ficha existente (FR-009) ---

  @ui @FR-009 @T04 @pending
  Escenario: Dos extremos con relación de ficha lo avisan
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen el PNJ "Elira", el PNJ "Varo", la organización "Gremio" y la ubicación "Puerto Gris"
    Y existe la relación de ficha "miembro de" de "Elira" hacia "Gremio"
    Y existe la relación de ficha "frecuenta" de "Elira" hacia "Puerto Gris"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Elira" en "Desde" y elijo "Gremio" en "Hacia"
    Entonces veo el aviso "Elira ya es miembro de Gremio. Añade lo que esta relación tiene de propio."
    Cuando elijo "Elira" en "Desde" y elijo "Puerto Gris" en "Hacia"
    Entonces veo el aviso "Elira ya frecuenta Puerto Gris. Añade lo que esta relación tiene de propio."
    Cuando elijo "Elira" en "Desde" y elijo "Varo" en "Hacia"
    Entonces no veo ningún aviso de relación de ficha existente
    Cuando elijo "Elira" en "Desde", escribo "maestra en" en "Etiqueta" y elijo "Gremio" en "Hacia"
    Y guardo el diálogo
    Entonces veo la fila "Elira — maestra en → Gremio"
    Y la fila "Elira — maestra en → Gremio" muestra el chip de ficha "miembro de"

  # --- Teclado (NFR-005) ---

  @ui @NFR-005 @T04 @pending
  Escenario: La sección con relaciones de ficha se maneja solo con el teclado
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen el PNJ "Elira", el PJ "Kael" y la organización "Gremio"
    Y existe la relación de ficha "miembro de" de "Elira" hacia "Gremio"
    Y existe la relación de ficha "actitud hacia" de "Elira" hacia "Kael" con el valor "Confía" y la nota "Le debe un favor"
    Y voy a la sección "Relaciones"
    Y uso solo el teclado
    Entonces el foco llega, en este orden, a "Clase", al filtro de categoría y a "Nueva relación"
    Cuando elijo con el teclado la clase "De ficha"
    Entonces veo la fila "Elira — miembro de → Gremio"
    Cuando despliego con el teclado la fila "Elira — actitud hacia → Kael"
    Entonces el foco puede llegar a "Editar actitud" y a "Quitar" de esa fila
    Cuando pulso Intro en "Editar actitud"
    Entonces se abre el diálogo de actitud con el foco dentro
    Cuando elijo con el teclado el valor "Hostil" en el diálogo de actitud y lo guardo con Intro
    Entonces la fila "Elira — actitud hacia → Kael" muestra el chip de ficha "actitud hacia · Hostil"
    Cuando abro "Nueva relación" con el teclado y elijo con el teclado "Elira" en "Desde" y "Gremio" en "Hacia"
    Entonces el foco puede llegar a los botones de "Relación de ficha:" y al aviso
    Cuando cierro el diálogo con Escape
    Entonces el foco vuelve al botón "Nueva relación"
