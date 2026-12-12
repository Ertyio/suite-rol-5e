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
Característica: Objetos
  Para seguir la pista de una reliquia, un cargamento robado o cualquier cosa que importe a la historia
  Como DM
  Quiero crear un objeto solo con su nombre, tipificarlo con etiquetas libres y completarlo después

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Crear y listar (FR-001, FR-002) ---

  @api @FR-001 @FR-002 @T02 @pending
  Escenario: Crear un objeto solo con su nombre
    Cuando creo el objeto "Aguja del Alba"
    Entonces la respuesta tiene el estado 201
    Y el campo "name" de la respuesta es "Aguja del Alba"
    Y el campo "id" de la respuesta es un UUID versión 7
    Y el campo "description" de la respuesta no existe
    Y el campo "secret" de la respuesta no existe
    Y la lista "types" de la respuesta está vacía
    Cuando consulto la lista de objetos
    Entonces la lista contiene a "Aguja del Alba"

  @api @FR-002 @T02 @pending
  Escenario: La lista de objetos va en orden alfabético sin distinguir mayúsculas ni tildes
    Dado que existe el objeto "Zafiro de Hielo"
    Y que existe el objeto "lingotes de vidriacanto"
    Y que existe el objeto "Ámbar Antiguo"
    Y que existe el objeto "Llave" con el distintivo "del faro"
    Y que existe el objeto "Llave" con el distintivo "de la cripta"
    Y que existe el objeto "Cuerno de Bruma"
    Cuando consulto la lista de objetos
    Entonces los elementos de la lista están en este orden:
      | Ámbar Antiguo           |
      | Cuerno de Bruma         |
      | Llave (de la cripta)    |
      | Llave (del faro)        |
      | lingotes de vidriacanto |
      | Zafiro de Hielo         |

  @api @FR-001 @T02 @pending
  Escenario: Objeto con el mismo nombre pide distintivo
    Dado que existe el objeto "Aguja del Alba"
    Cuando creo el objeto "Aguja del Alba"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Aguja del Alba"
    Cuando creo el objeto "aguja del alba"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Cuando creo el objeto "Aguja del Alba" con el distintivo "falsa"
    Entonces la respuesta tiene el estado 201
    Y el campo "disambiguator" de la respuesta es "falsa"
    Cuando consulto la lista de objetos
    Entonces la lista contiene a "Aguja del Alba"
    Y la lista contiene a "Aguja del Alba (falsa)"
    Y la respuesta tiene 2 elementos

  @api @FR-001 @T02 @pending
  Escenario: Un objeto y un PNJ pueden llamarse igual
    Dado que existe el PNJ "Marea Negra"
    Y que existe la organización "Marea Negra"
    Cuando creo el objeto "Marea Negra"
    Entonces la respuesta tiene el estado 201
    Cuando consulto la lista de objetos
    Entonces la lista contiene a "Marea Negra"
    Y la respuesta tiene 1 elementos

  @api @FR-001 @T02 @pending
  Escenario: No se crea un objeto sin nombre
    Cuando intento crear un elemento de tipo "objeto" con el nombre " "
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "required"
    Cuando consulto la lista de objetos
    Entonces la respuesta es una lista vacía

  @api @FR-001 @FR-004 @T02 @pending
  Esquema del escenario: Un campo demasiado largo se rechaza
    Cuando intento crear un objeto con el campo "<campo>" de <longitud> caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "<campo>" como "too-long"

    Ejemplos:
      | campo         | longitud |
      | name          | 121      |
      | disambiguator | 61       |
      | description   | 10001    |
      | types         | 41       |

  @api @FR-001 @T02 @pending
  Escenario: Consultar un objeto desconocido responde con un problema
    Cuando consulto un objeto desconocido
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @ui @FR-002 @T04 @pending
  Escenario: Sin objetos la sección invita a crear el primero
    Dado que abro la campaña "La Costa Rota"
    Cuando voy a la sección "Objetos"
    Entonces veo "Todavía no hay objetos. Crea el primero."
    Cuando pulso "Nuevo objeto"
    Entonces veo el diálogo de creación con los campos "Nombre" y "Distintivo"
    Cuando escribo "Aguja del Alba" en "Nombre" y pulso "Crear"
    Entonces se abre la ficha de "Aguja del Alba"

  @ui @FR-002 @T04 @pending
  Escenario: La sección lista los objetos con sus tipos
    Dado que abro la campaña "La Costa Rota" con el objeto "Aguja del Alba" de tipos "reliquia" y "mágico" y el objeto "Ámbar Antiguo"
    Entonces la barra lateral muestra "Objetos" justo después de "Conceptos del mundo"
    Cuando voy a la sección "Objetos"
    Entonces veo los objetos "Ámbar Antiguo" y "Aguja del Alba", en ese orden
    Y la fila de "Aguja del Alba" muestra los tipos "reliquia" y "mágico"
    Y la fila de "Ámbar Antiguo" no muestra tipos
    Y no veo "Todavía no hay objetos. Crea el primero."

  # --- Tipos libres (FR-003) ---

  @api @FR-003 @T02 @pending
  Escenario: Varios tipos libres
    Dado que existe el objeto "Aguja del Alba"
    Cuando completo el objeto "Aguja del Alba" con la descripción "Forjada en el alba" y los tipos "reliquia; mágico ;Reliquia;reliquia "
    Entonces la respuesta tiene el estado 200
    Y la lista "types" de la respuesta contiene exactamente "reliquia; mágico"
    Y la lista "types" de la respuesta tiene 2 elementos
    Cuando cambio los tipos del objeto "Aguja del Alba" a "mágico"
    Entonces la lista "types" de la respuesta contiene exactamente "mágico"
    Cuando cambio los tipos del objeto "Aguja del Alba" a ""
    Entonces la lista "types" de la respuesta está vacía
    Cuando creo el objeto "Cuerno de Bruma" con los tipos "tipo que nadie ha usado"
    Entonces la respuesta tiene el estado 201
    Y la lista "types" de la respuesta contiene exactamente "tipo que nadie ha usado"

  @api @FR-003 @T02 @pending
  Escenario: Se sugieren los tipos de partida y los usados
    Cuando consulto los tipos de objeto que empiezan por ""
    Entonces la respuesta tiene el estado 200
    Y los elementos de la respuesta, en este orden, son:
      | reliquia  |
      | mágico    |
      | mundano   |
      | material  |
      | arma      |
      | documento |
      | tesoro    |
    Dado que existe el objeto "Cofre de la Marea" con los tipos "cargamento; Mágico"
    Y que existe el objeto "Mapa del Faro" con los tipos "navegación; cargamento"
    Cuando consulto los tipos de objeto que empiezan por ""
    Entonces los elementos de la respuesta, en este orden, son:
      | reliquia    |
      | mágico      |
      | mundano     |
      | material    |
      | arma        |
      | documento   |
      | tesoro      |
      | cargamento  |
      | navegación  |
    Cuando consulto los tipos de objeto que empiezan por "m"
    Entonces los elementos de la respuesta, en este orden, son:
      | mágico   |
      | mundano  |
      | material |
    Cuando consulto los tipos de objeto que empiezan por "MAGICO"
    Entonces los elementos de la respuesta, en este orden, son:
      | mágico |
    Cuando consulto los tipos de objeto que empiezan por "N"
    Entonces los elementos de la respuesta, en este orden, son:
      | navegación |
    Cuando consulto los tipos de objeto que empiezan por "q"
    Entonces la respuesta es una lista vacía

  @api @FR-003 @T02 @pending
  Escenario: Un tipo escrito igual que otro usa el existente
    Dado que existe el objeto "Cofre de la Marea" con los tipos "Cargamento"
    Cuando creo el objeto "Mapa del Faro" con los tipos "cargamento; MAGICO; Reliquia"
    Entonces la respuesta tiene el estado 201
    Y la lista "types" de la respuesta contiene exactamente "Cargamento; mágico; reliquia"
    Y la lista "types" de la respuesta tiene 3 elementos

  # --- La ficha (FR-004) ---

  @api @FR-004 @T02 @pending
  Escenario: Descripción y parte secreta opcionales
    Dado que existe el objeto "Aguja del Alba"
    Cuando consulto el objeto "Aguja del Alba"
    Entonces el campo "description" de la respuesta no existe
    Y el campo "secret" de la respuesta no existe
    Cuando indico una descripción de 10000 caracteres en el elemento de tipo "objeto" "Aguja del Alba"
    Entonces la respuesta tiene el estado 200
    Cuando indico una parte secreta de 10000 caracteres en el elemento de tipo "objeto" "Aguja del Alba"
    Entonces la respuesta tiene el estado 200
    Cuando indico una descripción de 10001 caracteres en el elemento de tipo "objeto" "Aguja del Alba"
    Entonces la respuesta tiene el estado 400
    Y el problema indica el campo "description" como "too-long"
    Cuando indico una parte secreta de 10001 caracteres en el elemento de tipo "objeto" "Aguja del Alba"
    Entonces la respuesta tiene el estado 400
    Y el problema indica el campo "secret" como "too-long"
    Cuando borro la parte secreta del elemento de tipo "objeto" "Aguja del Alba"
    Y consulto el objeto "Aguja del Alba"
    Entonces el campo "secret" de la respuesta no existe

  @api @FR-004 @T02 @pending
  Escenario: La ficha no tiene peso, valor ni rareza
    Dado que existe el objeto "Aguja del Alba" con los tipos "reliquia" y la descripción "Forjada en el alba"
    Cuando consulto el objeto "Aguja del Alba"
    Entonces la respuesta tiene el estado 200
    Y la respuesta no tiene ningún campo de peso, valor, rareza, estado, portador ni ubicación

  @ui @FR-004 @T04 @pending
  Escenario: La ficha del objeto
    Dado que abro la campaña "La Costa Rota" con el PJ "Mira" y el objeto "Aguja del Alba" que tiene una parte secreta
    Y existe la relación "la busca" de "Mira" hacia "Aguja del Alba"
    Cuando abro la ficha de "Aguja del Alba"
    Entonces la ficha muestra, en este orden, el nombre y el distintivo, "Descripción", "Tipos", "Lo tienen", "Está en", "Relaciones", "Información", "Mencionada en" y la parte secreta
    Y la ficha no muestra "Conocimiento común" ni campos de peso, valor, rareza o estado
    Y el grupo "Relaciones" lista "Mira — la busca → Aguja del Alba"
    Y la dirección de la página es la de la ficha de "Aguja del Alba"
    Cuando recargo la página
    Entonces sigue abierta la ficha de "Aguja del Alba"

  @ui @FR-004 @T04 @pending
  Esquema del escenario: Cerrar la ficha con un guardado pendiente y volver a abrirla muestra lo guardado
    Dado que abro la campaña "La Costa Rota" con el objeto "Aguja del Alba"
    Cuando abro la ficha de "Aguja del Alba"
    Y escribo "<primero>" en "<campo>" y cierro la ficha sin esperar al guardado
    Y vuelvo a abrir la ficha de "Aguja del Alba"
    Entonces "<campo>" muestra "<primero>"
    Cuando escribo "<segundo>" en "<campo>" sin tocar nada más
    Entonces el guardado envía solo "<segundo>" para "<campo>"
    Y "<campo>" muestra "<segundo>"

    Ejemplos:
      | campo         | primero                   | segundo                    |
      | Descripción   | Forjada por los herreros  | Forjada por una herrera    |
      | Parte secreta | Late cuando hay peligro   | Late cuando hay un traidor |

  # --- Relaciones libres (FR-005) ---

  @api @FR-005 @T02 @pending
  Escenario: Relación libre con un objeto
    Dado que existe el PJ "Mira"
    Y que existe el objeto "Aguja del Alba"
    Y que existe la ubicación "Puerto Gris"
    Cuando creo la relación libre de "PJ: Mira" hacia "objeto: Aguja del Alba" con la etiqueta "la busca"
    Entonces la respuesta tiene el estado 201
    Y la relación "la busca" de la respuesta va de "PJ: Mira" hacia "objeto: Aguja del Alba"
    Cuando creo la relación libre de "objeto: Aguja del Alba" hacia "ubicación: Puerto Gris" con la etiqueta "se vio en"
    Entonces la respuesta tiene el estado 201
    Cuando consulto las relaciones de la sección con los filtros:
      | campo   | valor                    |
      | entidad | objeto: Aguja del Alba   |
    Entonces la respuesta tiene 2 filas
    Y todas las filas tienen relación libre
    Y ninguna fila lleva relaciones de ficha

  # --- Búsqueda, menciones y contenidos (FR-006, FR-007) ---

  @api @FR-006 @T02 @pending
  Escenario: Buscar un objeto por su nombre
    Dado que existe el objeto "Aguja del Alba"
    Y que existe el PNJ "Alba"
    Cuando busco "aguja alba"
    Entonces los resultados incluyen a "Aguja del Alba"
    Y el resultado "Aguja del Alba" es de tipo "ITEM"
    Y el resultado "Aguja del Alba" no indica campo de coincidencia

  @api @FR-006 @T02 @pending
  Esquema del escenario: Buscar un objeto por su tipo o su descripción
    Dado que existe el objeto "Aguja del Alba" con los tipos "reliquia; mágico" y la descripción "La forjaron los herreros del puerto"
    Cuando busco "<texto>"
    Entonces los resultados incluyen a "Aguja del Alba"
    Y el resultado "Aguja del Alba" es de tipo "ITEM"
    Y el resultado "Aguja del Alba" indica la coincidencia en "<campo>"

    Ejemplos:
      | texto     | campo       |
      | reliquia  | tags        |
      | magico    | tags        |
      | herreros  | description |

  @api @FR-006 @T02 @pending
  Escenario: Filtrar la búsqueda por objeto
    Dado que existe el objeto "Aguja de Marea"
    Y que existe la organización "Gremio de la Marea"
    Y que existe el PNJ "Marea"
    Cuando busco "marea"
    Entonces los resultados incluyen a "Aguja de Marea"
    Y los resultados incluyen a "Gremio de la Marea"
    Y los resultados incluyen a "Marea"
    Cuando busco "marea" filtrando por los tipos "objeto"
    Entonces los resultados incluyen a "Aguja de Marea"
    Y los resultados no incluyen a "Gremio de la Marea"
    Y los resultados no incluyen a "Marea"
    Cuando busco "marea" filtrando por los tipos "objeto; organización"
    Entonces los resultados incluyen a "Aguja de Marea"
    Y los resultados incluyen a "Gremio de la Marea"
    Y los resultados no incluyen a "Marea"

  @api @FR-006 @T02 @pending
  Escenario: La parte secreta del objeto se marca
    Dado que existe el objeto "Aguja del Alba" con los tipos "reliquia" y la descripción "La forjaron los herreros del puerto"
    Y que el elemento de tipo "objeto" "Aguja del Alba" tiene la parte secreta "Late cuando hay un traidor"
    Cuando busco "traidor"
    Entonces los resultados incluyen a "Aguja del Alba"
    Y el resultado "Aguja del Alba" indica la coincidencia en "secret"
    Y el fragmento del resultado "Aguja del Alba" resalta "traidor"
    Cuando busco "herreros"
    Entonces el resultado "Aguja del Alba" indica la coincidencia en "description"

  @ui @FR-006 @T04 @pending
  Escenario: Buscar un objeto en el buscador
    Dado que abro la campaña "La Costa Rota" con el objeto "Aguja de Marea" y el PNJ "Mareo"
    Cuando abro el buscador y escribo "marea"
    Entonces el resultado "Aguja de Marea" lleva la marca "Objeto"
    Y el resultado "Mareo" lleva la marca "PNJ"
    Cuando elijo el filtro de tipo "Objeto"
    Entonces veo el resultado "Aguja de Marea"
    Y no veo el resultado "Mareo"
    Cuando abro el resultado "Aguja de Marea"
    Entonces se abre la ficha de "Aguja de Marea"

  @api @FR-006 @T02 @pending
  Escenario: Mencionar un objeto
    Dado que existe el objeto "Aguja del Alba"
    Y que existe el PNJ "Elira"
    Cuando sugiero menciones para "aguja"
    Entonces los resultados incluyen a "Aguja del Alba"
    Y el resultado "Aguja del Alba" es de tipo "ITEM"
    Cuando escribo en el campo "descripción" del elemento de tipo "PNJ" "Elira" el texto "Forjó la @[Aguja del Alba]"
    Y consulto dónde se menciona al elemento de tipo "objeto" "Aguja del Alba"
    Entonces la lista de menciones tiene 1 filas
    Y la lista de menciones incluye a "Elira" de tipo "PNJ" en "descripción"

  @api @FR-006 @T02 @pending
  Escenario: Mencionada en nombra el campo del objeto
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el objeto "Aguja del Alba"
    Cuando escribo en el campo "descripción" del elemento de tipo "objeto" "Aguja del Alba" el texto "Se guarda en @[Puerto Gris]"
    Y escribo en el campo "parte secreta" del elemento de tipo "objeto" "Aguja del Alba" el texto "La robaron en @[Puerto Gris]"
    Y consulto dónde se menciona al elemento de tipo "ubicación" "Puerto Gris"
    Entonces la lista de menciones tiene 2 filas
    Y la lista de menciones incluye a "Aguja del Alba" de tipo "objeto" en "descripción"
    Y la lista de menciones incluye a "Aguja del Alba" de tipo "objeto" en "parte secreta"

  @api @FR-007 @T02 @pending
  Escenario: La campaña cuenta sus objetos
    Dado que existe el objeto "Aguja del Alba"
    Y que existe el objeto "Cuerno de Bruma"
    Y que existe el concepto "Lengua de las Mareas"
    Y que existe el PNJ "Elira"
    Cuando consulto la campaña "La Costa Rota"
    Entonces la respuesta tiene el estado 200
    Y el campo "contents.ITEM" de la respuesta es el número 2
    Y el campo "contents.WORLD_CONCEPT" de la respuesta es el número 1
    Y el campo "contents.NPC" de la respuesta es el número 1

  # --- Eliminar (FR-008) ---

  @api @FR-008 @T03 @pending
  Escenario: Eliminar un objeto muestra su impacto
    Dado que existe el objeto "Aguja del Alba"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que existe la ubicación "Puerto Gris"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Forjó la @[Aguja del Alba]"
    Y que existe la relación libre de "PJ: Mira" hacia "objeto: Aguja del Alba" con la etiqueta "la busca"
    Y que existe la información "Nadie sabe dónde se forjó"
    Y que la información "Nadie sabe dónde se forjó" está vinculada a la entidad de tipo "objeto" "Aguja del Alba"
    Y que el PNJ "Elira" tiene el objeto "Aguja del Alba"
    Y que el PJ "Kael" tiene el objeto "Aguja del Alba"
    Y que el objeto "Aguja del Alba" está en la ubicación "Puerto Gris"
    Cuando consulto el impacto de eliminar el elemento de tipo "objeto" "Aguja del Alba"
    Entonces la respuesta tiene el estado 200
    Y el campo "mentions" de la respuesta es el número 1
    Y el campo "freeRelations" de la respuesta es el número 1
    Y el campo "informationItems" de la respuesta es el número 1
    Y el campo "holders" de la respuesta es el número 2
    Y el campo "locations" de la respuesta es el número 1
    Cuando consulto el impacto de eliminar un elemento desconocido de tipo "objeto"
    Entonces la respuesta tiene el estado 404

  @api @FR-008 @T03 @pending
  Escenario: Eliminar un objeto quita sus relaciones y deja sus menciones como texto
    Dado que existe el objeto "Aguja del Alba"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que existe la ubicación "Puerto Gris"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Forjó la @[Aguja del Alba]"
    Y que existe la relación libre de "PJ: Mira" hacia "objeto: Aguja del Alba" con la etiqueta "la busca"
    Y que existe la información "Nadie sabe dónde se forjó"
    Y que la información "Nadie sabe dónde se forjó" está vinculada a la entidad de tipo "objeto" "Aguja del Alba"
    Y que el PNJ "Elira" tiene el objeto "Aguja del Alba"
    Y que el PJ "Kael" tiene el objeto "Aguja del Alba"
    Y que el objeto "Aguja del Alba" está en la ubicación "Puerto Gris"
    Cuando elimino el elemento de tipo "objeto" "Aguja del Alba"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el objeto "Aguja del Alba"
    Entonces la respuesta tiene el estado 404
    Cuando consulto la lista de objetos
    Entonces la respuesta es una lista vacía
    Cuando consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es "Forjó la Aguja del Alba"
    Cuando consulto el inventario del PNJ "Elira"
    Entonces la respuesta es una lista vacía
    Cuando consulto el inventario del PJ "Kael"
    Entonces la respuesta es una lista vacía
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 0 filas
    Cuando consulto la información "Nadie sabe dónde se forjó"
    Entonces la respuesta tiene el estado 200
    Y la lista "about" de la respuesta está vacía
    Cuando consulto los objetos de la ubicación "Puerto Gris"
    Entonces la respuesta es una lista vacía
    Cuando busco "Aguja del Alba"
    Entonces los resultados no incluyen a "Aguja del Alba"
    Y los resultados incluyen a "Elira"
