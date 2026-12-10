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
Característica: Conceptos del mundo
  Para dar un lugar a los idiomas, culturas, pueblos, materiales y doctrinas de mi mundo
  Como DM
  Quiero crear un concepto solo con su nombre, tipificarlo con etiquetas libres y completarlo después

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Crear y listar (FR-001, FR-002) ---

  @api @FR-001 @FR-002 @T02 @pending
  Escenario: Crear un concepto solo con su nombre
    Cuando creo el concepto "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 201
    Y el campo "name" de la respuesta es "Lengua de las Mareas"
    Y el campo "id" de la respuesta es un UUID versión 7
    Y el campo "description" de la respuesta no existe
    Y el campo "secret" de la respuesta no existe
    Y la lista "types" de la respuesta está vacía
    Cuando consulto la lista de conceptos
    Entonces la lista contiene a "Lengua de las Mareas"

  @api @FR-002 @T02 @pending
  Escenario: La lista de conceptos va en orden alfabético sin distinguir mayúsculas ni tildes
    Dado que existe el concepto "Zafiro de Hielo"
    Y que existe el concepto "lengua común"
    Y que existe el concepto "Ámbar Antiguo"
    Y que existe el concepto "Marea" con el distintivo "la corriente"
    Y que existe el concepto "Marea" con el distintivo "el culto"
    Y que existe el concepto "Cuna del Sol"
    Cuando consulto la lista de conceptos
    Entonces los elementos de la lista están en este orden:
      | Ámbar Antiguo         |
      | Cuna del Sol          |
      | lengua común          |
      | Marea (el culto)      |
      | Marea (la corriente)  |
      | Zafiro de Hielo       |

  @api @FR-001 @T02 @pending
  Escenario: Concepto con el mismo nombre pide distintivo
    Dado que existe el concepto "Lengua de las Mareas"
    Cuando creo el concepto "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Lengua de las Mareas"
    Cuando creo el concepto "lengua de las mareas"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Cuando creo el concepto "Lengua de las Mareas" con el distintivo "de los pescadores"
    Entonces la respuesta tiene el estado 201
    Y el campo "disambiguator" de la respuesta es "de los pescadores"
    Cuando consulto la lista de conceptos
    Entonces la lista contiene a "Lengua de las Mareas"
    Y la lista contiene a "Lengua de las Mareas (de los pescadores)"
    Y la respuesta tiene 2 elementos

  @api @FR-001 @T02 @pending
  Escenario: Un concepto y una organización pueden llamarse igual
    Dado que existe la organización "Marea Negra"
    Y que existe el PNJ "Marea Negra"
    Cuando creo el concepto "Marea Negra"
    Entonces la respuesta tiene el estado 201
    Cuando consulto la lista de conceptos
    Entonces la lista contiene a "Marea Negra"
    Y la respuesta tiene 1 elementos

  @api @FR-001 @T02 @pending
  Escenario: No se crea un concepto sin nombre
    Cuando intento crear un elemento de tipo "concepto" con el nombre " "
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "required"
    Cuando consulto la lista de conceptos
    Entonces la respuesta es una lista vacía

  @api @FR-001 @FR-004 @T02 @pending
  Esquema del escenario: Un campo demasiado largo se rechaza
    Cuando intento crear un concepto con el campo "<campo>" de <longitud> caracteres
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
  Escenario: Consultar un concepto desconocido responde con un problema
    Cuando consulto un concepto desconocido
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @ui @FR-002 @T04 @pending
  Escenario: Sin conceptos la sección invita a crear el primero
    Dado que abro la campaña "La Costa Rota"
    Cuando voy a la sección "Conceptos del mundo"
    Entonces veo "Todavía no hay conceptos. Crea el primero."
    Cuando pulso "Nuevo concepto"
    Entonces veo el diálogo de creación con los campos "Nombre" y "Distintivo"
    Cuando escribo "Lengua de las Mareas" en "Nombre" y pulso "Crear"
    Entonces se abre la ficha de "Lengua de las Mareas"

  @ui @FR-002 @T04 @pending
  Escenario: La sección lista los conceptos con sus tipos
    Dado que abro la campaña "La Costa Rota" con el concepto "Lengua de las Mareas" de tipos "idioma" y "tradición" y el concepto "Ámbar Antiguo"
    Entonces la barra lateral muestra "Conceptos del mundo" justo después de "Clases y oficios"
    Cuando voy a la sección "Conceptos del mundo"
    Entonces veo los conceptos "Ámbar Antiguo" y "Lengua de las Mareas", en ese orden
    Y la fila de "Lengua de las Mareas" muestra los tipos "idioma" y "tradición"
    Y la fila de "Ámbar Antiguo" no muestra tipos
    Y no veo "Todavía no hay conceptos. Crea el primero."

  # --- Tipos libres (FR-003) ---

  @api @FR-003 @T02 @pending
  Escenario: Varios tipos libres
    Dado que existe el concepto "Lengua de las Mareas"
    Cuando completo el concepto "Lengua de las Mareas" con la descripción "Se canta" y los tipos "idioma; tradición ;Idioma;idioma "
    Entonces la respuesta tiene el estado 200
    Y la lista "types" de la respuesta contiene exactamente "idioma; tradición"
    Y la lista "types" de la respuesta tiene 2 elementos
    Cuando cambio los tipos del concepto "Lengua de las Mareas" a "tradición"
    Entonces la lista "types" de la respuesta contiene exactamente "tradición"
    Cuando cambio los tipos del concepto "Lengua de las Mareas" a ""
    Entonces la lista "types" de la respuesta está vacía
    Cuando creo el concepto "Cuenca de Sal" con los tipos "tipo que nadie ha usado"
    Entonces la respuesta tiene el estado 201
    Y la lista "types" de la respuesta contiene exactamente "tipo que nadie ha usado"

  @api @FR-003 @T02 @pending
  Escenario: Se sugieren los tipos de partida y los usados
    Cuando consulto los tipos de concepto que empiezan por ""
    Entonces la respuesta tiene el estado 200
    Y los elementos de la respuesta, en este orden, son:
      | idioma     |
      | cultura    |
      | pueblo     |
      | material   |
      | doctrina   |
      | tradición  |
      | tecnología |
      | historia   |
      | criatura   |
      | fenómeno   |
    Dado que existe el concepto "Cantos de la Costa" con los tipos "costumbre; Tradición"
    Y que existe el concepto "Los Silenciosos" con los tipos "zarpar; costumbre"
    Cuando consulto los tipos de concepto que empiezan por ""
    Entonces los elementos de la respuesta, en este orden, son:
      | idioma     |
      | cultura    |
      | pueblo     |
      | material   |
      | doctrina   |
      | tradición  |
      | tecnología |
      | historia   |
      | criatura   |
      | fenómeno   |
      | costumbre  |
      | zarpar     |
    Cuando consulto los tipos de concepto que empiezan por "c"
    Entonces los elementos de la respuesta, en este orden, son:
      | cultura   |
      | criatura  |
      | costumbre |
    Cuando consulto los tipos de concepto que empiezan por "TRADICION"
    Entonces los elementos de la respuesta, en este orden, son:
      | tradición |
    Cuando consulto los tipos de concepto que empiezan por "Z"
    Entonces los elementos de la respuesta, en este orden, son:
      | zarpar |
    Cuando consulto los tipos de concepto que empiezan por "q"
    Entonces la respuesta es una lista vacía

  @api @FR-003 @T02 @pending
  Escenario: Un tipo escrito igual que otro usa el existente
    Dado que existe el concepto "Cantos de la Costa" con los tipos "Costumbre"
    Cuando creo el concepto "Los Silenciosos" con los tipos "costumbre; TRADICION; Idioma"
    Entonces la respuesta tiene el estado 201
    Y la lista "types" de la respuesta contiene exactamente "Costumbre; tradición; idioma"
    Y la lista "types" de la respuesta tiene 3 elementos

  @ui @FR-003 @T04 @pending
  Escenario: Escribir tipos con sugerencias y quitarlos
    Dado que abro la campaña "La Costa Rota" con el concepto "Lengua de las Mareas"
    Cuando abro la ficha de "Lengua de las Mareas"
    Y enfoco "Tipos" sin escribir nada
    Entonces veo las diez sugerencias "idioma", "cultura", "pueblo", "material", "doctrina", "tradición", "tecnología", "historia", "criatura" y "fenómeno", en ese orden
    Cuando escribo "tr" en "Tipos"
    Entonces veo la sugerencia "tradición"
    Y no veo la sugerencia "idioma"
    Cuando elijo "tradición"
    Y escribo "costumbre de puerto" en "Tipos" y pulso Intro
    Entonces la ficha muestra los tipos "tradición" y "costumbre de puerto"
    Cuando quito el tipo "tradición"
    Entonces la ficha muestra solo el tipo "costumbre de puerto"
    Cuando cierro y vuelvo a abrir la ficha de "Lengua de las Mareas"
    Entonces la ficha muestra solo el tipo "costumbre de puerto"

  # --- La ficha (FR-004) ---

  @api @FR-004 @T02 @pending
  Escenario: Descripción y parte secreta opcionales
    Dado que existe el concepto "Lengua de las Mareas"
    Cuando consulto el concepto "Lengua de las Mareas"
    Entonces el campo "description" de la respuesta no existe
    Y el campo "secret" de la respuesta no existe
    Cuando indico una descripción de 10000 caracteres en el elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 200
    Cuando indico una parte secreta de 10000 caracteres en el elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 200
    Cuando indico una descripción de 10001 caracteres en el elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 400
    Y el problema indica el campo "description" como "too-long"
    Cuando indico una parte secreta de 10001 caracteres en el elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 400
    Y el problema indica el campo "secret" como "too-long"
    Cuando borro la parte secreta del elemento de tipo "concepto" "Lengua de las Mareas"
    Y consulto el concepto "Lengua de las Mareas"
    Entonces el campo "secret" de la respuesta no existe

  @ui @FR-004 @FR-005 @T04 @pending
  Escenario: La ficha del concepto
    Dado que abro la campaña "La Costa Rota" con el PJ "Mira" y el concepto "Lengua de las Mareas" que tiene una parte secreta
    Y existe la relación "habla" de "Mira" hacia "Lengua de las Mareas"
    Cuando abro la ficha de "Lengua de las Mareas"
    Entonces la ficha muestra, en este orden, el nombre y el distintivo, "Descripción", "Conocimiento común", "Tipos", "Relaciones", "Información", "Mencionada en" y la parte secreta
    Y el grupo "Relaciones" lista "Mira — habla → Lengua de las Mareas"
    Y la dirección de la página es la de la ficha de "Lengua de las Mareas"
    Cuando recargo la página
    Entonces sigue abierta la ficha de "Lengua de las Mareas"

  @ui @FR-004 @T04 @pending
  Esquema del escenario: Cerrar la ficha con un guardado pendiente y volver a abrirla muestra lo guardado
    Dado que abro la campaña "La Costa Rota" con el concepto "Lengua de las Mareas"
    Cuando abro la ficha de "Lengua de las Mareas"
    Y escribo "<primero>" en "<campo>" y cierro la ficha sin esperar al guardado
    Y vuelvo a abrir la ficha de "Lengua de las Mareas"
    Entonces "<campo>" muestra "<primero>"
    Cuando escribo "<segundo>" en "<campo>" sin tocar nada más
    Entonces el guardado envía solo "<segundo>" para "<campo>"
    Y "<campo>" muestra "<segundo>"

    Ejemplos:
      | campo              | primero                       | segundo                         |
      | Descripción        | La hablan los pescadores      | La cantan los pescadores        |
      | Conocimiento común | Se usa para cantar las mareas | Se usa para contar los muertos  |
      | Parte secreta      | Los ahogados la entienden     | Los ahogados la responden       |

  # --- Relaciones libres (FR-005) ---

  @api @FR-005 @T02 @pending
  Escenario: Relación libre con un concepto
    Dado que existe el PJ "Mira"
    Y que existe el concepto "Lengua de las Mareas"
    Y que existe la ubicación "Puerto Gris"
    Cuando creo la relación libre de "PJ: Mira" hacia "concepto: Lengua de las Mareas" con la etiqueta "habla"
    Entonces la respuesta tiene el estado 201
    Y la relación "habla" de la respuesta va de "PJ: Mira" hacia "concepto: Lengua de las Mareas"
    Cuando creo la relación libre de "concepto: Lengua de las Mareas" hacia "ubicación: Puerto Gris" con la etiqueta "se canta en"
    Entonces la respuesta tiene el estado 201
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 2 filas
    Y todas las filas tienen relación libre
    Y ninguna fila lleva relaciones de ficha
    Cuando intento añadir al PJ "Mira" como miembro del concepto "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-005 @T02 @pending
  Escenario: La ficha del concepto muestra sus relaciones
    Dado que existe el PJ "Mira"
    Y que existe el PNJ "Elira"
    Y que existe el concepto "Lengua de las Mareas"
    Y que existe la relación libre de "PJ: Mira" hacia "concepto: Lengua de las Mareas" con la etiqueta "habla"
    Y que existe la relación libre de "concepto: Lengua de las Mareas" hacia "PNJ: Elira" con la etiqueta "enseñó a"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo   | valor                          |
      | entidad | concepto: Lengua de las Mareas |
    Entonces la respuesta tiene 2 filas
    Y la fila de "PJ: Mira" hacia "concepto: Lengua de las Mareas" con la relación libre "habla" lleva las relaciones de ficha "ninguna"
    Y la fila de "concepto: Lengua de las Mareas" hacia "PNJ: Elira" con la relación libre "enseñó a" lleva las relaciones de ficha "ninguna"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo        | valor                          |
      | entidad      | concepto: Lengua de las Mareas |
      | otra entidad | PNJ: Elira                     |
    Entonces la respuesta tiene 1 filas

  # --- Búsqueda, menciones y contenidos (FR-006, FR-007) ---

  @api @FR-006 @T02 @pending
  Escenario: Buscar un concepto por su nombre
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el PNJ "Mareo"
    Cuando busco "lengua mareas"
    Entonces los resultados incluyen a "Lengua de las Mareas"
    Y el resultado "Lengua de las Mareas" es de tipo "WORLD_CONCEPT"
    Y el resultado "Lengua de las Mareas" no indica campo de coincidencia

  @api @FR-006 @T02 @pending
  Esquema del escenario: Buscar un concepto por su tipo o su descripción
    Dado que existe el concepto "Lengua de las Mareas" con los tipos "idioma; tradición" y la descripción "La hablan los pescadores del puerto"
    Cuando busco "<texto>"
    Entonces los resultados incluyen a "Lengua de las Mareas"
    Y el resultado "Lengua de las Mareas" es de tipo "WORLD_CONCEPT"
    Y el resultado "Lengua de las Mareas" indica la coincidencia en "<campo>"

    Ejemplos:
      | texto       | campo       |
      | idioma      | tags        |
      | tradicion   | tags        |
      | pescadores  | description |

  @api @FR-006 @T02 @pending
  Escenario: Filtrar la búsqueda por concepto
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe la organización "Gremio de la Marea"
    Y que existe el PNJ "Marea"
    Cuando busco "marea"
    Entonces los resultados incluyen a "Lengua de las Mareas"
    Y los resultados incluyen a "Gremio de la Marea"
    Y los resultados incluyen a "Marea"
    Cuando busco "marea" filtrando por los tipos "concepto"
    Entonces los resultados incluyen a "Lengua de las Mareas"
    Y los resultados no incluyen a "Gremio de la Marea"
    Y los resultados no incluyen a "Marea"
    Cuando busco "marea" filtrando por los tipos "concepto; organización"
    Entonces los resultados incluyen a "Lengua de las Mareas"
    Y los resultados incluyen a "Gremio de la Marea"
    Y los resultados no incluyen a "Marea"

  @api @FR-006 @T02 @pending
  Escenario: La parte secreta del concepto se marca
    Dado que existe el concepto "Lengua de las Mareas" con los tipos "idioma" y la descripción "La hablan los pescadores"
    Y que el elemento de tipo "concepto" "Lengua de las Mareas" tiene la parte secreta "Los ahogados la entienden"
    Cuando busco "ahogados"
    Entonces los resultados incluyen a "Lengua de las Mareas"
    Y el resultado "Lengua de las Mareas" indica la coincidencia en "secret"
    Y el fragmento del resultado "Lengua de las Mareas" resalta "ahogados"
    Cuando busco "pescadores"
    Entonces el resultado "Lengua de las Mareas" indica la coincidencia en "description"

  @api @FR-006 @T02 @pending
  Escenario: Encontrar el bloque de un concepto
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el PNJ "Bran" con la descripción "Guarda el tesoro del Gremio"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros la usan para cantar dónde está el tesoro"
    Cuando busco "tesoro"
    Entonces los resultados incluyen a "Lengua de las Mareas"
    Y el resultado "Lengua de las Mareas" indica la coincidencia en "commonKnowledge"
    Y el fragmento del resultado "Lengua de las Mareas" resalta "tesoro"
    Y el resultado "Bran" aparece antes que "Lengua de las Mareas"
    Cuando vacío el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Y busco "tesoro"
    Entonces los resultados no incluyen a "Lengua de las Mareas"

  @ui @FR-006 @T04 @pending
  Escenario: Buscar un concepto en el buscador
    Dado que abro la campaña "La Costa Rota" con el concepto "Lengua de las Mareas" y el PNJ "Mareo"
    Cuando abro el buscador y escribo "marea"
    Entonces el resultado "Lengua de las Mareas" lleva la marca "Concepto"
    Y el resultado "Mareo" lleva la marca "PNJ"
    Cuando elijo el filtro de tipo "Concepto"
    Entonces veo el resultado "Lengua de las Mareas"
    Y no veo el resultado "Mareo"
    Cuando abro el resultado "Lengua de las Mareas"
    Entonces se abre la ficha de "Lengua de las Mareas"

  @api @FR-006 @T02 @pending
  Escenario: Mencionar un concepto
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el PNJ "Elira"
    Cuando sugiero menciones para "lengua"
    Entonces los resultados incluyen a "Lengua de las Mareas"
    Y el resultado "Lengua de las Mareas" es de tipo "WORLD_CONCEPT"
    Cuando escribo en el campo "descripción" del elemento de tipo "PNJ" "Elira" el texto "Habla @[Lengua de las Mareas]"
    Y consulto dónde se menciona al elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la lista de menciones tiene 1 filas
    Y la lista de menciones incluye a "Elira" de tipo "PNJ" en "descripción"

  @api @FR-006 @T02 @pending
  Escenario: Mencionada en nombra el campo del concepto
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el concepto "Lengua de las Mareas"
    Cuando escribo en el campo "descripción" del elemento de tipo "concepto" "Lengua de las Mareas" el texto "La hablan en @[Puerto Gris]"
    Y escribo en el campo "parte secreta" del elemento de tipo "concepto" "Lengua de las Mareas" el texto "Nació en @[Puerto Gris]"
    Y escribo en el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" el texto "Se oye en @[Puerto Gris]"
    Y consulto dónde se menciona al elemento de tipo "ubicación" "Puerto Gris"
    Entonces la lista de menciones tiene 3 filas
    Y la lista de menciones incluye a "Lengua de las Mareas" de tipo "concepto" en "descripción"
    Y la lista de menciones incluye a "Lengua de las Mareas" de tipo "concepto" en "parte secreta"
    Y la lista de menciones incluye a "Lengua de las Mareas" de tipo "concepto" en el conocimiento común

  @api @FR-007 @T02 @pending
  Escenario: La campaña cuenta sus conceptos
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el concepto "Cantos de la Costa"
    Y que existe la clase u oficio "Herrero"
    Y que existe el PNJ "Elira"
    Cuando consulto la campaña "La Costa Rota"
    Entonces la respuesta tiene el estado 200
    Y el campo "contents.worldConcepts" de la respuesta es el número 2
    Y el campo "contents.characterClasses" de la respuesta es el número 1
    Y el campo "contents.npcs" de la respuesta es el número 1

  # --- Eliminar (FR-008) ---

  @api @FR-008 @FR-014 @T02 @pending
  Escenario: Eliminar un concepto muestra su impacto
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Habla @[Lengua de las Mareas]"
    Y que existe la relación libre de "PJ: Mira" hacia "concepto: Lengua de las Mareas" con la etiqueta "habla"
    Y que existe la información "La lengua ya no se habla en la costa"
    Y que la información "La lengua ya no se habla en la costa" está vinculada a la entidad de tipo "concepto" "Lengua de las Mareas"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros la usan para cantar las mareas."
    Y que los PJs "Kael;Mira" tienen la copia del conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Cuando consulto el impacto de eliminar el elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 200
    Y el campo "mentions" de la respuesta es el número 1
    Y el campo "freeRelations" de la respuesta es el número 1
    Y el campo "informationItems" de la respuesta es el número 1
    Y el campo "copiesKept" de la respuesta es el número 2
    Cuando consulto el impacto de eliminar un elemento desconocido de tipo "concepto"
    Entonces la respuesta tiene el estado 404

  @api @FR-008 @FR-014 @T02 @pending
  Escenario: Eliminar un concepto deja sus menciones como texto y conserva las copias
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Habla @[Lengua de las Mareas]"
    Y que existe la relación libre de "PJ: Mira" hacia "concepto: Lengua de las Mareas" con la etiqueta "habla"
    Y que existe la información "La lengua ya no se habla en la costa"
    Y que la información "La lengua ya no se habla en la costa" está vinculada a la entidad de tipo "concepto" "Lengua de las Mareas"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros la usan para cantar las mareas."
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Cuando elimino el elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el concepto "Lengua de las Mareas"
    Entonces la respuesta tiene el estado 404
    Cuando consulto la lista de conceptos
    Entonces la respuesta es una lista vacía
    Cuando consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es "Habla Lengua de las Mareas"
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 0 filas
    Cuando consulto la información "La lengua ya no se habla en la costa"
    Entonces la respuesta tiene el estado 200
    Y la lista "about" de la respuesta está vacía
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la respuesta tiene el estado 200
    Y la copia del elemento de tipo "concepto" "Lengua de las Mareas" tiene el texto con menciones "Los marineros la usan para cantar las mareas."
    Y la copia del elemento de tipo "concepto" "Lengua de las Mareas" conserva el nombre "Lengua de las Mareas" y su fuente ya no existe
    Y la copia del elemento de tipo "concepto" "Lengua de las Mareas" está al día
    Cuando busco "Lengua de las Mareas"
    Entonces los resultados no incluyen a "Lengua de las Mareas"
