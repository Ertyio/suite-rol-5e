# language: es
#
# Tags: @spec-007 -> specs/007-mentions-and-deletion/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-007
Característica: Menciones con @
  Para conectar lo que escribo con lo que ya existe en mi mundo
  Como DM
  Quiero mencionar a una entidad desde un texto largo y que el texto quede enlazado con ella

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Sugerencias (FR-001) ---

  @api @FR-001 @T03
  Esquema del escenario: Sugerir por el comienzo de una palabra
    Dado que existe el PNJ "Elira Vance"
    Y que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Zarpa"
    Cuando sugiero menciones para "<texto>"
    Entonces la respuesta tiene el estado 200
    Y los resultados incluyen a "<resultado>"
    Y los resultados no incluyen a "Zarpa"

    Ejemplos:
      | texto | resultado   |
      | eli   | Elira Vance |
      | van   | Elira Vance |
      | gri   | Puerto Gris |
      | PUE   | Puerto Gris |

  @api @FR-001 @T03
  Escenario: Sugerir sin distinguir tildes
    Dado que existe la ubicación "Bahía del Faro"
    Cuando sugiero menciones para "bahia"
    Entonces los resultados incluyen a "Bahía del Faro"
    Y el resultado "Bahía del Faro" es de tipo "LOCATION"

  @api @FR-001 @T03
  Escenario: Sugerir también por el distintivo
    Dado que existe el PNJ "Corvus" con el distintivo "el herrero"
    Cuando sugiero menciones para "herr"
    Entonces los resultados incluyen a "Corvus (el herrero)"

  @api @FR-001 @T03
  Escenario: Sugerir con una errata
    Dado que existe la ubicación "Puerto Gris"
    Cuando sugiero menciones para "Pueto"
    Entonces los resultados incluyen a "Puerto Gris"
    Y el resultado "Puerto Gris" es aproximado

  @api @FR-001 @T03
  Escenario: Los nombres van antes que los distintivos
    Dado que existe el PNJ "Corvus" con el distintivo "amigo de Elira"
    Y que existe el PNJ "Elira"
    Cuando sugiero menciones para "elira"
    Entonces el primer resultado es "Elira"
    Y el resultado "Elira" aparece antes que "Corvus (amigo de Elira)"

  @api @FR-001 @T03
  Escenario: Se sugiere por el nombre y no por el contenido del texto
    Dado que existe el PNJ "Elira" con la descripción "Guarda un tesoro bajo el faro"
    Cuando sugiero menciones para "tesoro"
    Entonces la respuesta tiene el estado 200
    Y hay 0 resultados

  @api @FR-001 @T03
  Escenario: Se sugieren las cuatro clases de entidad y las informaciones con título
    Dado que existe el PJ "Mirel"
    Y que existe el PNJ "Mirta"
    Y que existe la ubicación "Mirador"
    Y que existe la organización "Mirmidones"
    Y que existe la información "Mira que mira el faro" con el título "Miradas del faro"
    Cuando sugiero menciones para "mir"
    Entonces los resultados incluyen a "Mirel"
    Y el resultado "Mirel" es de tipo "PC"
    Y el resultado "Mirta" es de tipo "NPC"
    Y el resultado "Mirador" es de tipo "LOCATION"
    Y el resultado "Mirmidones" es de tipo "ORGANIZATION"
    Y el resultado "Miradas del faro" es de tipo "INFORMATION"

  @api @FR-001 @T03
  Escenario: Una información sin título no se sugiere
    Dado que existe la información "Valther vende mapas falsos"
    Cuando sugiero menciones para "valther"
    Entonces la respuesta tiene el estado 200
    Y hay 0 resultados

  @api @FR-001 @T03
  Escenario: Una información con título se sugiere con sus marcas
    Dado que existe la información "Nadie sabe si es cierto" con el título "Plan del faro"
    Y que la información "Plan del faro" es un borrador
    Y que la información "Plan del faro" es un rumor
    Cuando sugiero menciones para "plan"
    Entonces los resultados incluyen a "Plan del faro"
    Y el resultado "Plan del faro" tiene "draft" igual a "true"
    Y el resultado "Plan del faro" tiene "rumor" igual a "true"

  @api @FR-001 @T03
  Escenario: La propia ficha no se sugiere
    Dado que existe el PNJ "Elira Vance"
    Y que existe el PNJ "Elira Gris"
    Cuando sugiero menciones para "eli" sin incluir a la entidad de tipo "PNJ" "Elira Vance"
    Entonces los resultados incluyen a "Elira Gris"
    Y los resultados no incluyen a "Elira Vance"

  @api @FR-001 @T03
  Escenario: Se sugieren como máximo 8 entidades
    Dado que existen 10 PNJs con el nombre base "Mara"
    Cuando sugiero menciones para "mara"
    Entonces la respuesta tiene el estado 200
    Y hay 8 resultados

  @api @FR-001 @T03
  Escenario: Sin coincidencias no se sugiere nada
    Dado que existe el PNJ "Elira"
    Cuando sugiero menciones para "zzz"
    Entonces la respuesta tiene el estado 200
    Y hay 0 resultados

  @ui @FR-001 @T05
  Escenario: Escribir @El muestra sugerencias con su tipo
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y el PNJ "Elira"
    Y que existe la información "Elira vigila el faro de Puerto Gris" con el título "El faro vigilado"
    Cuando abro la ficha de "Puerto Gris"
    Y escribo "@El" en la descripción
    Entonces veo las sugerencias "Elira" con el distintivo "PNJ" y "El faro vigilado" con el distintivo "Información"
    Y no veo "Puerto Gris" entre las sugerencias
    Cuando escribo "zz" a continuación
    Entonces veo "Sin resultados"

  # --- Insertar la mención (FR-002) ---

  @ui @FR-002 @T05
  Escenario: Elegir una sugerencia inserta la mención
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y el PNJ "Elira"
    Cuando abro la ficha de "Puerto Gris"
    Y escribo "Aquí manda @eli" en la descripción
    Y bajo con la flecha hasta "Elira" y pulso Enter
    Entonces la descripción muestra "Elira" como mención
    Cuando recargo la página y abro la ficha de "Puerto Gris"
    Entonces la descripción muestra "Elira" como mención

  @ui @FR-002 @T05
  Escenario: Escape deja el texto como está
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y el PNJ "Elira"
    Cuando abro la ficha de "Puerto Gris"
    Y escribo "Aquí manda @eli" en la descripción
    Y pulso Escape
    Entonces no veo las sugerencias
    Y la descripción muestra el texto "Aquí manda @eli" sin menciones

  @api @FR-002 @T03
  Escenario: @Nadie no crea nada
    Dado que existe el PNJ "Nadie"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con @Nadie en el muelle"
    Cuando consulto la información "Aviso"
    Entonces el campo "text" de la respuesta es "Ojo con @Nadie en el muelle"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Nadie"
    Entonces la respuesta tiene el estado 200
    Y la respuesta es una lista vacía

  # --- Mostrar la mención (FR-003) ---

  @api @FR-003 @T03
  Escenario: La mención se guarda como token con el nombre actual
    Dado que existe el PNJ "Elira"
    Cuando creo la información con el título "Aviso" y el texto con menciones "Elira vigila el faro, dice @[Elira]"
    Entonces la respuesta tiene el estado 201
    Y el campo "text" de la respuesta es el texto con menciones "Elira vigila el faro, dice @[Elira]"

  @api @FR-003 @T03
  Escenario: La mención muestra el nombre actual
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Valther"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Valther" tiene el texto "Rival de @[Elira]"
    Cuando renombro el elemento de tipo "PNJ" "Elira" como "Elira Vance"
    Y consulto el elemento de tipo "PNJ" "Valther"
    Entonces el campo "description" de la respuesta es el texto con menciones "Rival de @[Elira Vance]"

  @api @FR-003 @T05
  Escenario: Una mención se resuelve por su id para abrir su ficha
    Dado que existe la ubicación "Puerto Gris"
    Cuando consulto la entidad del elemento de tipo "ubicación" "Puerto Gris" por su id
    Entonces la respuesta tiene el estado 200
    Y el campo "type" de la respuesta es "LOCATION"
    Y el campo "name" de la respuesta es "Puerto Gris"
    Cuando consulto una entidad desconocida por su id
    Entonces la respuesta tiene el estado 404

  @api @FR-003 @T03
  Escenario: Un token a una entidad inexistente se muestra como texto
    Cuando creo la información con el título "Aviso" y el texto con menciones "Habló con @[Fantasma](desconocida) en el muelle"
    Entonces la respuesta tiene el estado 201
    Y el campo "text" de la respuesta es "Habló con Fantasma en el muelle"

  @api @FR-003 @NFR-007 @T03
  Escenario: Un token a una entidad de otra campaña se trata como inexistente
    Dado que existe la campaña "Otra Costa"
    Y que existe el PNJ "Intruso"
    Y paso a la campaña "La Costa Rota"
    Cuando creo la información con el título "Aviso" y el texto con menciones "Vio a @[Intruso](PNJ en Otra Costa: Intruso)"
    Entonces la respuesta tiene el estado 201
    Y el campo "text" de la respuesta es "Vio a Intruso"

  @api @FR-003 @T03
  Escenario: Una ficha que se menciona a sí misma no crea referencia
    Dado que existe el PNJ "Elira"
    Cuando escribo en el campo "descripción" del elemento de tipo "PNJ" "Elira" el texto "Dicen que @[Elira] no teme a nada"
    Entonces la respuesta tiene el estado 200
    Y el campo "description" de la respuesta es "Dicen que Elira no teme a nada"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la respuesta es una lista vacía

  @ui @FR-003 @T05
  Escenario: Pulsar una mención abre su ficha
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y el PNJ "Elira"
    Y que la descripción de "Puerto Gris" menciona a "Elira"
    Cuando abro la ficha de "Puerto Gris"
    Y pulso la mención "Elira"
    Entonces se abre la ficha de "Elira"

  # --- Sincronizar las referencias (FR-004) ---

  @api @FR-004 @T03
  Esquema del escenario: Mencionar crea la referencia desde cada texto largo
    Dado que existe el PNJ "Elira"
    Y que existe <articulo> <tipo> "<origen>"
    Cuando escribo en el campo "<campo>" del elemento de tipo "<tipo>" "<origen>" el texto "Habla con @[Elira] mañana"
    Entonces la respuesta tiene el estado 200
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 200
    Y la lista de menciones tiene 1 filas
    Y la lista de menciones incluye a "<origen>" de tipo "<tipo>" en "<campo>"

    Ejemplos:
      | articulo | tipo         | origen      | campo         |
      | el       | PNJ          | Valther     | descripción   |
      | el       | PNJ          | Valther     | parte secreta |
      | la       | ubicación    | Puerto Gris | descripción   |
      | la       | ubicación    | Puerto Gris | parte secreta |
      | la       | organización | Gremio      | descripción   |
      | la       | organización | Gremio      | parte secreta |
      | el       | PJ           | Kael        | descripción   |
      | el       | PJ           | Kael        | vínculos      |

  @api @FR-004 @T03
  Escenario: Mencionar desde una información crea la referencia
    Dado que existe el PNJ "Elira"
    Cuando creo la información con el título "Aviso" y el texto con menciones "Elira ha vuelto: @[Elira]"
    Y consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la lista de menciones tiene 1 filas
    Y la lista de menciones incluye a "Aviso" de tipo "información" en "texto"

  @api @FR-004 @T03
  Escenario: Borrar la mención quita la referencia
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con @[Elira]"
    Cuando escribo el texto con menciones "Ojo con ella" en la información "Aviso"
    Y consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la respuesta es una lista vacía

  @api @FR-004 @T03
  Escenario: Cambiar la mención a otra entidad mueve la referencia
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Valther"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con @[Elira]"
    Cuando escribo el texto con menciones "Ojo con @[Valther]" en la información "Aviso"
    Y consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la respuesta es una lista vacía
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Valther"
    Entonces la lista de menciones tiene 1 filas

  @api @FR-004 @T03
  Escenario: Varias menciones de la misma entidad en un texto cuentan una vez
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "@[Elira] y @[Elira] y otra vez @[Elira]"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la lista de menciones tiene 1 filas

  @api @FR-004 @T03
  Escenario: La misma entidad mencionada en dos campos de una ficha cuenta una vez por campo
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Valther"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Valther" tiene el texto "Rival de @[Elira]"
    Y que el campo "parte secreta" del elemento de tipo "PNJ" "Valther" tiene el texto "Le debe dinero a @[Elira]"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la lista de menciones tiene 2 filas
    Y la lista de menciones incluye a "Valther" de tipo "PNJ" en "parte secreta"

  @api @FR-004 @T03
  Escenario: Mencionar a dos no los relaciona entre sí
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio de la Marea"
    Y que existe la información con el título "Aviso" y el texto con menciones "@[Elira], @[Kael] y @[Gremio de la Marea] se vieron en el muelle"
    Cuando consulto las actitudes del PNJ "Elira"
    Entonces la lista de actitudes no incluye al PJ "Kael"
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces la respuesta es una lista vacía
    Cuando consulto dónde se menciona al elemento de tipo "PJ" "Kael"
    Entonces la lista de menciones tiene 1 filas
    Y la lista de menciones no incluye a "Elira"

  @api @FR-004 @T03
  Escenario: Una mención no crea una vinculación de información
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con @[Elira]"
    Entonces la información "Aviso" trata de 0 entidades

  # --- Informaciones mencionadas (FR-005) ---

  @api @FR-005 @T03
  Escenario: Una información mencionada que pierde el título conserva sus menciones
    Dado que existe la información "Valther vende mapas falsos" con el título "Plan del muelle"
    Y que existe el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Sabe del @[Plan del muelle]"
    Cuando quito el título de la información "Plan del muelle"
    Y consulto el elemento de tipo "PNJ" "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Sabe del @[Valther vende mapas falsos](información: Valther vende mapas falsos)"
    Cuando consulto dónde se menciona al elemento de tipo "información" "Valther vende mapas falsos"
    Entonces la lista de menciones tiene 1 filas
    Y la lista de menciones incluye a "Elira" de tipo "PNJ" en "descripción"
    Cuando sugiero menciones para "valther"
    Entonces hay 0 resultados

  @api @FR-005 @T03
  Escenario: Una información sin título vuelve a sugerirse al recuperar el título
    Dado que existe la información "Valther vende mapas falsos" con el título "Plan del muelle"
    Y que existe el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Sabe del @[Plan del muelle]"
    Cuando quito el título de la información "Plan del muelle"
    Y cambio el título de la información "Valther vende mapas falsos" a "Mapas falsos"
    Y sugiero menciones para "mapas"
    Entonces los resultados incluyen a "Mapas falsos"
    Cuando consulto el elemento de tipo "PNJ" "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Sabe del @[Mapas falsos](información: Mapas falsos)"
