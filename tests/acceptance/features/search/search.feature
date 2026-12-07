# language: es
#
# Tags: @spec-004 -> specs/004-campaigns-npcs-locations/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-004
Característica: Búsqueda directa
  Para encontrar en segundos lo que necesito, también en plena partida
  Como DM
  Quiero escribir un texto y ver las entidades que lo contienen

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-024 @FR-025 @T06
  Esquema del escenario: Buscar sin distinguir mayúsculas
    Dado que existe el PNJ "Elira"
    Cuando busco "<texto>"
    Entonces la respuesta tiene el estado 200
    Y los resultados incluyen a "Elira"
    Y el resultado "Elira" es de tipo "NPC"
    Y el resultado "Elira" no indica campo de coincidencia

    Ejemplos:
      | texto |
      | elira |
      | ELIRA |
      | Elira |
      | eli   |

  @api @FR-024 @FR-025 @T06
  Esquema del escenario: Buscar sin distinguir tildes
    Dado que existe la ubicación "Bahía del Faro"
    Y que existe el PNJ "Bahia Gris"
    Cuando busco "<texto>"
    Entonces los resultados incluyen a "Bahía del Faro"
    Y los resultados incluyen a "Bahia Gris"
    Y el resultado "Bahía del Faro" es de tipo "LOCATION"

    Ejemplos:
      | texto |
      | Bahia |
      | Bahía |
      | bahía |
      | BAHIA |

  @api @FR-024 @T06
  Escenario: Una búsqueda vacía no devuelve resultados
    Dado que existe el PNJ "Elira"
    Cuando busco ""
    Entonces la respuesta tiene el estado 200
    Y la lista "results" de la respuesta está vacía

  @api @FR-024 @T06
  Escenario: Buscar varias palabras encuentra solo lo que las contiene todas
    Dado que existe el PNJ "Elira Vance"
    Y que existe el PNJ "Elira Gris"
    Cuando busco "elira van"
    Entonces los resultados incluyen a "Elira Vance"
    Y los resultados no incluyen a "Elira Gris"

  @api @FR-024 @T06
  Escenario: El nombre va antes que el texto
    Dado que existe el PNJ "Capitana Ines" con la descripción "Navega siempre con la marea alta"
    Y que existe la ubicación "Marea Baja"
    Cuando busco "Marea"
    Entonces el primer resultado es "Marea Baja"
    Y el resultado "Marea Baja" aparece antes que "Capitana Ines"
    Y los resultados incluyen a "Capitana Ines"

  @api @FR-024 @T06
  Escenario: El distintivo cuenta como parte del nombre
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Elira" con el distintivo "del puerto"
    Cuando busco "puerto"
    Entonces los resultados incluyen a "Elira (del puerto)"
    Y el resultado "Elira (del puerto)" no indica campo de coincidencia
    Y los resultados no incluyen a "Elira"

  @api @FR-024 @T06
  Escenario: Se devuelven como máximo 50 resultados
    Dado que existen 51 PNJs con el nombre base "Marinero"
    Cuando busco "marinero"
    Entonces hay 50 resultados

  @api @FR-025 @T06
  Esquema del escenario: Se indica la coincidencia en el texto
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Cuando completo el PNJ "Elira" con la descripción "Mercader del puerto", las motivaciones "Pagar la deuda de su hermano" y los roles "informante"
    Y completo la ubicación "Puerto Gris" con la descripción "Puerto de pescadores" y los tipos "ciudad"
    Y busco "<texto>"
    Entonces los resultados incluyen a "<resultado>"
    Y el resultado "<resultado>" indica la coincidencia en "<campo>"
    Y el fragmento del resultado "<resultado>" resalta "<texto>"

    Ejemplos:
      | texto       | resultado   | campo       |
      | mercader    | Elira       | description |
      | hermano     | Elira       | motivations |
      | informante  | Elira       | tags        |
      | pescadores  | Puerto Gris | description |
      | ciudad      | Puerto Gris | tags        |

  @api @FR-009 @FR-024 @T06
  Escenario: La búsqueda solo ve la campaña en la que se hace
    Dado que existe el PNJ "Elira"
    Y que existe la campaña "Tumbas de Sal"
    Cuando busco "elira"
    Entonces la lista "results" de la respuesta está vacía
    Cuando paso a la campaña "La Costa Rota"
    Y busco "elira"
    Entonces los resultados incluyen a "Elira"

  @api @FR-009 @T06
  Escenario: Buscar en una campaña desconocida responde con un problema
    Cuando hago una petición "GET" a "/api/campaigns/{campaignId}/search?q=elira" con una campaña desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-026 @T06
  Escenario: Tras renombrar, la búsqueda encuentra el nombre nuevo y no el antiguo
    Dado que existe el PNJ "Elira"
    Cuando renombro el PNJ "Elira" como "Marla"
    Y busco "marla"
    Entonces los resultados incluyen a "Marla"
    Cuando busco "elira"
    Entonces los resultados no incluyen a "Elira"
    Y los resultados no incluyen a "Marla"

  @api @FR-026 @T06
  Escenario: Tras cambiar el texto, la búsqueda encuentra el texto nuevo y no el antiguo
    Dado que existe la ubicación "Puerto Gris" con la descripción "Puerto de pescadores"
    Cuando busco "pescadores"
    Entonces los resultados incluyen a "Puerto Gris"
    Cuando cambio la descripción de la ubicación "Puerto Gris" a "Guarida de contrabandistas"
    Y busco "pescadores"
    Entonces los resultados no incluyen a "Puerto Gris"
    Cuando busco "contrabandistas"
    Entonces los resultados incluyen a "Puerto Gris"
    Y el resultado "Puerto Gris" indica la coincidencia en "description"

  @api @FR-026 @T06
  Escenario: Un PNJ recién creado se encuentra de inmediato
    Cuando creo el PNJ "Elira"
    Y busco "elira"
    Entonces los resultados incluyen a "Elira"

  @api @FR-029 @T06
  Esquema del escenario: Encontrar un nombre mal escrito
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Cuando busco "<texto>"
    Entonces los resultados incluyen a "<resultado>"
    Y el resultado "<resultado>" es aproximado

    Ejemplos:
      | texto    | resultado   |
      | Elria    | Elira       |
      | Eliar    | Elira       |
      | Ellira   | Elira       |
      | Elra     | Elira       |
      | Pueto    | Puerto Gris |
      | Puertto  | Puerto Gris |

  @api @FR-029 @T06
  Escenario: Encontrar un nombre a medio escribir con una errata
    Dado que existe el PNJ "Bartolomeo"
    Cuando busco "Brato"
    Entonces los resultados incluyen a "Bartolomeo"
    Y el resultado "Bartolomeo" es aproximado

  @api @FR-029 @T06
  Escenario: Las palabras largas admiten dos erratas
    Dado que existe la ubicación "Ventormenta"
    Cuando busco "Vemtormemta"
    Entonces los resultados incluyen a "Ventormenta"
    Y el resultado "Ventormenta" es aproximado

  @api @FR-029 @T06
  Escenario: Lo exacto va antes que lo aproximado
    Dado que existe el PNJ "Mara"
    Y que existe el PNJ "Marta"
    Cuando busco "Marta"
    Entonces el primer resultado es "Marta"
    Y el resultado "Marta" no es aproximado
    Y el resultado "Mara" es aproximado
    Y el resultado "Marta" aparece antes que "Mara"

  @api @FR-029 @FR-025 @T06
  Escenario: Una errata en el texto se resalta en el fragmento
    Dado que existe la ubicación "Puerto Gris" con la descripción "Puerto de pescadores"
    Cuando busco "pescaderes"
    Entonces los resultados incluyen a "Puerto Gris"
    Y el resultado "Puerto Gris" es aproximado
    Y el resultado "Puerto Gris" indica la coincidencia en "description"
    Y el fragmento del resultado "Puerto Gris" resalta "pescadores"

  @api @FR-029 @T06
  Escenario: Las palabras cortas no se buscan de forma aproximada
    Dado que existe el PNJ "Ana"
    Cuando busco "Ama"
    Entonces los resultados no incluyen a "Ana"

  @api @FR-029 @T06
  Escenario: Dos erratas en una palabra corta no encuentran nada
    Dado que existe el PNJ "Elira"
    Cuando busco "Alria"
    Entonces los resultados no incluyen a "Elira"

  @api @FR-024 @T06
  Escenario: Las palabras pueden coincidir en campos distintos
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Elira" con el distintivo "del puerto"
    Y que existe el PNJ "Capitana Ines" con la descripción "Navega siempre con la marea alta"
    Cuando busco "elira puerto"
    Entonces los resultados incluyen a "Elira (del puerto)"
    Y los resultados no incluyen a "Elira"
    Cuando busco "ines marea"
    Entonces los resultados incluyen a "Capitana Ines"

  @api @FR-030 @T06
  Escenario: Las palabras comunes se ignoran
    Dado que existe la ubicación "Bahía del Faro"
    Cuando busco "el faro de la bahía"
    Entonces los resultados incluyen a "Bahía del Faro"

  @api @FR-030 @T06
  Escenario: Buscar solo palabras comunes las busca igualmente
    Dado que existe la ubicación "El Lago Negro"
    Cuando busco "el"
    Entonces los resultados incluyen a "El Lago Negro"

  @api @FR-031 @T14
  Escenario: Encontrar un PNJ por su nombre y una ubicación que frecuenta
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Elira" con el distintivo "de la montaña"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando busco "elira puerto"
    Entonces los resultados incluyen a "Elira"
    Y el resultado "Elira" indica la coincidencia en "locations"
    Y los resultados no incluyen a "Elira (de la montaña)"

  @api @FR-031 @T14
  Escenario: Encontrar un PNJ por una ubicación que contiene la que frecuenta
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" frecuenta la ubicación "La Sirena Varada"
    Cuando busco "elira puerto"
    Entonces los resultados incluyen a "Elira"

  @api @FR-031 @T14
  Escenario: Lo que coincide en el nombre va antes que lo que coincide en sus ubicaciones
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Bran"
    Y que el PNJ "Bran" frecuenta la ubicación "Puerto Gris"
    Y que existe el PNJ "Bran" con el distintivo "del puerto"
    Cuando busco "bran puerto"
    Entonces el resultado "Bran (del puerto)" aparece antes que "Bran"

  @api @FR-031 @FR-026 @T14
  Escenario: Tras quitar la ubicación, ya no se encuentra por ella
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando quito la ubicación "Puerto Gris" al PNJ "Elira"
    Y busco "elira puerto"
    Entonces los resultados no incluyen a "Elira"

  @api @FR-031 @FR-026 @T14
  Escenario: Tras renombrar la ubicación, se encuentra por el nombre nuevo
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando renombro la ubicación "Puerto Gris" como "Puerto Ceniza"
    Y busco "elira ceniza"
    Entonces los resultados incluyen a "Elira"
    Cuando busco "elira gris"
    Entonces los resultados no incluyen a "Elira"

  @api @FR-031 @FR-026 @T14
  Escenario: Tras mover la ubicación, se encuentra por su nueva ubicación contenedora
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Ventormenta"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" frecuenta la ubicación "La Sirena Varada"
    Cuando muevo la ubicación "La Sirena Varada" dentro de "Ventormenta"
    Y busco "elira ventormenta"
    Entonces los resultados incluyen a "Elira"
    Cuando busco "elira gris"
    Entonces los resultados no incluyen a "Elira"

  @ui @FR-027 @FR-028 @T13
  Escenario: Abrir la búsqueda con el atajo de teclado sin perder la pantalla
    Dado que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Cuando abro la ficha del PNJ "Elira" en la campaña
    Y pulso Ctrl+K
    Entonces se abre la búsqueda en una superposición
    Cuando escribo "puerto" y elijo el resultado "Puerto Gris" con el teclado
    Entonces se abre la ficha de "Puerto Gris"
    Cuando pulso Ctrl+K y cierro la búsqueda con Escape
    Entonces veo la pantalla como estaba

  # --- Spec 005: PJs, organizaciones, partes secretas, filtro por tipo y organizaciones del PNJ ---

  @spec-005 @api @FR-019 @T03
  Esquema del escenario: Encontrar un PJ por su jugador, su descripción o sus vínculos
    Dado que existe el PJ "Kael"
    Cuando completo el PJ "Kael" con el jugador "Marta Quiroga", la descripción "Guerrero errante" y los vínculos "Hermano de Elira"
    Y busco "<texto>"
    Entonces los resultados incluyen a "Kael"
    Y el resultado "Kael" es de tipo "PC"
    Y el resultado "Kael" indica la coincidencia en "<campo>"
    Y el fragmento del resultado "Kael" resalta "<texto>"

    Ejemplos:
      | texto     | campo       |
      | quiroga   | player      |
      | errante   | description |
      | hermano   | bonds       |

  @spec-005 @api @FR-019 @T03
  Escenario: El nombre de un PJ va antes que el texto de otro
    Dado que existe el PJ "Kael"
    Y que existe el PNJ "Brunilda" con la descripción "Conoce a Kael desde niña"
    Cuando busco "kael"
    Entonces el primer resultado es "Kael"
    Y el resultado "Kael" no indica campo de coincidencia
    Y el resultado "Brunilda" indica la coincidencia en "description"

  @spec-005 @api @FR-019 @T03
  Esquema del escenario: Encontrar una organización por su tipo o su descripción
    Dado que existe la organización "Gremio de la Marea" con los tipos "gremio; comercio" y la descripción "Comerciantes del puerto"
    Cuando busco "<texto>"
    Entonces los resultados incluyen a "Gremio de la Marea"
    Y el resultado "Gremio de la Marea" es de tipo "ORGANIZATION"
    Y el resultado "Gremio de la Marea" indica la coincidencia en "<campo>"

    Ejemplos:
      | texto       | campo       |
      | comercio    | tags        |
      | comerciantes | description |

  @spec-005 @api @FR-019 @T03
  Escenario: Encontrar una organización por su nombre
    Dado que existe la organización "Gremio de la Marea"
    Cuando busco "marea"
    Entonces los resultados incluyen a "Gremio de la Marea"
    Y el resultado "Gremio de la Marea" no indica campo de coincidencia

  @spec-005 @api @FR-020 @T04
  Escenario: Encontrar un texto que solo está en la parte secreta
    Dado que existe el PNJ "Elira" con la descripción "Mercader del puerto"
    Y que el elemento de tipo "PNJ" "Elira" tiene la parte secreta "Es la espía del Culto del Abismo"
    Cuando busco "espía"
    Entonces los resultados incluyen a "Elira"
    Y el resultado "Elira" es de tipo "NPC"
    Y el resultado "Elira" indica la coincidencia en "secret"
    Y el fragmento del resultado "Elira" resalta "espía"

  @spec-005 @api @FR-020 @T04
  Escenario: Se encuentra la parte secreta de ubicaciones y organizaciones
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la organización "Culto del Abismo"
    Y que el elemento de tipo "ubicación" "Puerto Gris" tiene la parte secreta "Bajo el muelle hay una cripta"
    Y que el elemento de tipo "organización" "Culto del Abismo" tiene la parte secreta "Su líder es el alcalde"
    Cuando busco "cripta"
    Entonces el resultado "Puerto Gris" indica la coincidencia en "secret"
    Cuando busco "alcalde"
    Entonces el resultado "Culto del Abismo" indica la coincidencia en "secret"

  @spec-005 @api @FR-020 @T04
  Escenario: Una coincidencia en la parte secreta nunca cuenta como del nombre
    Dado que existe el PNJ "Bran"
    Y que existe el PNJ "Elira"
    Y que el elemento de tipo "PNJ" "Elira" tiene la parte secreta "Sabe dónde se esconde Bran"
    Cuando busco "bran"
    Entonces el primer resultado es "Bran"
    Y el resultado "Bran" no indica campo de coincidencia
    Y el resultado "Elira" indica la coincidencia en "secret"
    Y el resultado "Bran" aparece antes que "Elira"

  @spec-005 @api @FR-020 @T04
  Escenario: Quitar la parte secreta la quita de la búsqueda
    Dado que existe el PNJ "Elira"
    Y que el elemento de tipo "PNJ" "Elira" tiene la parte secreta "Es la espía del Culto del Abismo"
    Cuando borro la parte secreta del elemento de tipo "PNJ" "Elira"
    Y busco "espía"
    Entonces los resultados no incluyen a "Elira"

  @spec-005 @api @FR-021 @T04
  Escenario: Filtrar la búsqueda por ubicaciones
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Gris Brunilda"
    Y que existe el PJ "Gris Kael"
    Y que existe la organización "Gris Gremio"
    Cuando busco "gris" filtrando por los tipos "ubicación"
    Entonces la respuesta tiene el estado 200
    Y hay 1 resultados
    Y los resultados incluyen a "Puerto Gris"
    Y el resultado "Puerto Gris" es de tipo "LOCATION"

  @spec-005 @api @FR-021 @T04
  Escenario: Filtrar por varios tipos
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Gris Brunilda"
    Y que existe el PJ "Gris Kael"
    Y que existe la organización "Gris Gremio"
    Cuando busco "gris" filtrando por los tipos "PJ; organización"
    Entonces hay 2 resultados
    Y los resultados incluyen a "Gris Kael"
    Y los resultados incluyen a "Gris Gremio"
    Y los resultados no incluyen a "Puerto Gris"
    Y los resultados no incluyen a "Gris Brunilda"

  @spec-005 @api @FR-021 @T04
  Escenario: El filtro por tipo se aplica antes del límite de 50 resultados
    Dado que existen 51 PNJs con el nombre base "Marinero"
    Y que existe la ubicación "Muelle del Marinero"
    Cuando busco "marinero" filtrando por los tipos "ubicación"
    Entonces hay 1 resultados
    Y los resultados incluyen a "Muelle del Marinero"
    Cuando busco "marinero"
    Entonces hay 50 resultados

  @spec-005 @api @FR-021 @T04
  Escenario: El filtro por tipo también vale para las coincidencias aproximadas
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Elira" con el distintivo "la joven"
    Cuando busco "Elria" filtrando por los tipos "PJ"
    Entonces los resultados incluyen a "Elira (la joven)"
    Y los resultados no incluyen a "Elira"

  @spec-005 @ui @FR-021 @T06
  Escenario: El filtro de tipo se mantiene mientras la búsqueda está abierta
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Gris Brunilda"
    Y que existe la organización "Gris Gremio"
    Cuando pulso Ctrl+K y elijo el filtro "Ubicación"
    Y escribo "gris"
    Entonces solo veo el resultado "Puerto Gris", de tipo "Ubicación"
    Cuando cambio el texto a "gremio"
    Entonces el filtro "Ubicación" sigue elegido y no veo resultados
    Cuando elijo el filtro "Todos" con el teclado
    Entonces veo "Gris Gremio" con el distintivo "Organización"

  @spec-005 @api @FR-022 @T05
  Escenario: Encontrar un PNJ por su organización
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Elira" con el distintivo "de la montaña"
    Y que existe la organización "Gremio de la Marea"
    Y que el PNJ "Elira" es miembro de la organización "Gremio de la Marea"
    Cuando busco "elira gremio"
    Entonces los resultados incluyen a "Elira"
    Y el resultado "Elira" indica la coincidencia en "organizations"
    Y los resultados no incluyen a "Elira (de la montaña)"

  @spec-005 @api @FR-022 @T05
  Escenario: Encontrar un PJ por su organización
    Dado que existe el PJ "Kael"
    Y que existe la organización "Gremio de la Marea"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Cuando busco "kael marea"
    Entonces los resultados incluyen a "Kael"
    Y el resultado "Kael" es de tipo "PC"
    Y el resultado "Kael" indica la coincidencia en "organizations"

  @spec-005 @api @FR-022 @T05
  Escenario: Lo que coincide en el nombre va antes que lo que coincide en sus organizaciones
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PNJ "Bran"
    Y que el PNJ "Bran" es miembro de la organización "Gremio de la Marea"
    Y que existe el PNJ "Bran" con el distintivo "del gremio"
    Cuando busco "bran gremio"
    Entonces el resultado "Bran (del gremio)" aparece antes que "Bran"

  @spec-005 @api @FR-022 @FR-023 @T05
  Escenario: Tras quitar al miembro, ya no se encuentra por ella
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Y que el PNJ "Elira" es miembro de la organización "Gremio de la Marea"
    Cuando quito al PNJ "Elira" de la organización "Gremio de la Marea"
    Y busco "elira gremio"
    Entonces los resultados no incluyen a "Elira"

  @spec-005 @api @FR-022 @FR-023 @T05
  Escenario: Tras añadir al miembro, se encuentra por la organización de inmediato
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Cuando añado al PNJ "Elira" como miembro de la organización "Gremio de la Marea"
    Y busco "elira gremio"
    Entonces los resultados incluyen a "Elira"

  @spec-005 @api @FR-022 @FR-023 @T05
  Escenario: Tras renombrar la organización, se encuentra por el nombre nuevo
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio de la Marea"
    Y que el PNJ "Elira" es miembro de la organización "Gremio de la Marea"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Cuando renombro la organización "Gremio de la Marea" como "Hermandad del Faro"
    Y busco "elira hermandad"
    Entonces los resultados incluyen a "Elira"
    Cuando busco "kael hermandad"
    Entonces los resultados incluyen a "Kael"
    Cuando busco "elira gremio"
    Entonces los resultados no incluyen a "Elira"

  @spec-005 @api @FR-022 @FR-023 @T05
  Escenario: Tras cambiar el distintivo de la organización, se encuentra por el distintivo nuevo
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio de la Marea"
    Y que el PNJ "Elira" es miembro de la organización "Gremio de la Marea"
    Cuando cambio el distintivo de la organización "Gremio de la Marea" a "de Ventormenta"
    Y busco "elira ventormenta"
    Entonces los resultados incluyen a "Elira"

  @spec-005 @api @FR-023 @T03
  Escenario: Un PJ y una organización recién creados se encuentran de inmediato
    Cuando creo el PJ "Kael"
    Y busco "kael"
    Entonces los resultados incluyen a "Kael"
    Cuando creo la organización "Gremio de la Marea"
    Y busco "gremio"
    Entonces los resultados incluyen a "Gremio de la Marea"

  @spec-005 @api @FR-023 @T03
  Escenario: Tras cambiar la ficha de un PJ, la búsqueda encuentra el texto nuevo y no el antiguo
    Dado que existe el PJ "Kael" con el jugador "Marta"
    Cuando completo el PJ "Kael" con el jugador "Lucía", la descripción "Guerrero errante" y los vínculos "Hermano de Elira"
    Y busco "marta"
    Entonces los resultados no incluyen a "Kael"
    Cuando busco "lucía"
    Entonces los resultados incluyen a "Kael"

  @spec-006 @api @FR-016 @T04
  Escenario: Encontrar una información por su texto
    Dado que existe la información "Valther vende mapas falsos en el muelle"
    Cuando busco "mapas"
    Entonces la respuesta tiene el estado 200
    Y los resultados incluyen a "Valther vende mapas falsos en el muelle"
    Y el resultado "Valther vende mapas falsos en el muelle" es de tipo "INFORMATION"
    Y el resultado "Valther vende mapas falsos en el muelle" indica la coincidencia en "text"
    Y el fragmento del resultado "Valther vende mapas falsos en el muelle" resalta "mapas"

  @spec-006 @api @FR-016 @T04
  Escenario: Encontrar una información por su título
    Dado que existe la información "Vende copias falsas en el muelle" con el título "Los mapas de Valther"
    Cuando busco "mapas"
    Entonces los resultados incluyen a "Los mapas de Valther"
    Y el resultado "Los mapas de Valther" es de tipo "INFORMATION"
    Y el resultado "Los mapas de Valther" no indica campo de coincidencia

  @spec-006 @api @FR-016 @T04
  Escenario: El título va antes que el texto
    Dado que existe la información "Valther guarda un mapa del faro"
    Y que existe la información "Vende copias falsas" con el título "Mapa del muelle"
    Cuando busco "mapa"
    Entonces el primer resultado es "Mapa del muelle"
    Y el resultado "Mapa del muelle" aparece antes que "Valther guarda un mapa del faro"

  @spec-006 @api @FR-017 @T04
  Escenario: Filtrar la búsqueda por información
    Dado que existe la información "Valther vende mapas falsos"
    Y que existe el PNJ "Mapas Viejos"
    Y que existe la ubicación "Taller de mapas"
    Cuando busco "mapas" filtrando por los tipos "información"
    Entonces la respuesta tiene el estado 200
    Y los resultados incluyen a "Valther vende mapas falsos"
    Y los resultados no incluyen a "Mapas Viejos"
    Y los resultados no incluyen a "Taller de mapas"
    Cuando busco "mapas" filtrando por los tipos "PNJ; ubicación"
    Entonces los resultados no incluyen a "Valther vende mapas falsos"
    Y los resultados incluyen a "Mapas Viejos"
    Cuando busco "mapas"
    Entonces los resultados incluyen a "Valther vende mapas falsos"
    Y los resultados incluyen a "Mapas Viejos"

  @spec-006 @api @FR-016 @FR-017 @T04
  Escenario: El filtro de búsqueda acepta INFORMATION
    Dado que existe la información "Valther vende mapas falsos"
    Cuando busco "mapas" filtrando por los tipos "información"
    Entonces la respuesta tiene el estado 200
    Y hay 1 resultados

  @spec-006 @api @FR-016 @T04
  Escenario: La búsqueda no excluye borradores ni rumores
    Dado que existe la información "Valther vende mapas falsos"
    Y que existe la información "Valther cobra por los mapas"
    Y que la información "Valther vende mapas falsos" es un borrador
    Y que la información "Valther cobra por los mapas" es un rumor
    Cuando busco "mapas"
    Entonces los resultados incluyen a "Valther vende mapas falsos"
    Y los resultados incluyen a "Valther cobra por los mapas"

  @spec-006 @api @FR-018 @T04
  Escenario: Encontrar una palabra en negrita
    Dado que existe la información "El Gremio esconde un **tesoro** bajo el faro" con el título "El tesoro del faro"
    Cuando busco "tesoro"
    Entonces los resultados incluyen a "El tesoro del faro"
    Cuando busco "esconde"
    Entonces el resultado "El tesoro del faro" indica la coincidencia en "text"

  @spec-006 @api @FR-018 @T04
  Escenario: Encontrar una palabra en negrita de la descripción de un PNJ
    Dado que existe el PNJ "Elira" con la descripción "Guarda un **tesoro** del Gremio de la Marea"
    Cuando busco "tesoro"
    Entonces los resultados incluyen a "Elira"
    Y el resultado "Elira" indica la coincidencia en "description"
    Y el fragmento del resultado "Elira" resalta "tesoro"

  @spec-006 @api @FR-018 @T04
  Escenario: El fragmento no muestra la sintaxis Markdown
    Dado que existe la información con el título "Lo que se dice del faro" y el texto:
      """
      ## Rumores

      - El Gremio esconde un **tesoro** y [un mapa](https://example.org)
      """
    Cuando busco "mapa"
    Entonces los resultados incluyen a "Lo que se dice del faro"
    Y el fragmento del resultado "Lo que se dice del faro" resalta "mapa"
    Y el fragmento del resultado "Lo que se dice del faro" no contiene "**"
    Y el fragmento del resultado "Lo que se dice del faro" no contiene "]("
    Y el fragmento del resultado "Lo que se dice del faro" no contiene "##"

  @spec-006 @api @FR-019 @T04
  Escenario: Una información vinculada no hace que la entidad coincida con su texto
    Dado que existe el PNJ "Elira"
    Y que existe la información "Elira guarda un tesoro bajo el faro"
    Y que la información "Elira guarda un tesoro bajo el faro" está vinculada a la entidad de tipo "PNJ" "Elira"
    Cuando busco "tesoro"
    Entonces los resultados incluyen a "Elira guarda un tesoro bajo el faro"
    Y los resultados no incluyen a "Elira"
    Cuando busco "elira"
    Entonces los resultados incluyen a "Elira"
    Y el resultado "Elira" es de tipo "NPC"

  @spec-006 @api @FR-018 @FR-021 @T04
  Escenario: Editar o eliminar una información actualiza la búsqueda
    Dado que existe la información "Valther vende mapas falsos"
    Cuando cambio el texto de la información "Valther vende mapas falsos" a "Valther vende brújulas"
    Y busco "mapas"
    Entonces los resultados no incluyen a "Valther vende brújulas"
    Cuando busco "brújulas"
    Entonces los resultados incluyen a "Valther vende brújulas"
    Cuando elimino la información "Valther vende brújulas"
    Y busco "brújulas"
    Entonces hay 0 resultados

  @spec-007 @api @FR-009 @T03
  Escenario: El fragmento muestra el nombre, no el token
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "Dicen que @[Elira] vigila el faro"
    Cuando busco "vigila"
    Entonces los resultados incluyen a "Aviso"
    Y el fragmento del resultado "Aviso" resalta "vigila"
    Y el fragmento del resultado "Aviso" contiene "Elira"
    Y el fragmento del resultado "Aviso" no contiene "@["
    Y el fragmento del resultado "Aviso" no contiene "]("
    Y el fragmento del resultado "Aviso" no contiene "entity:"

  @spec-007 @api @FR-009 @T03
  Escenario: Los textos de las fichas también se indexan con el nombre de lo que mencionan
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Valther"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Valther" tiene el texto "Rival de @[Elira]"
    Cuando busco "rival"
    Entonces los resultados incluyen a "Valther"
    Y el fragmento del resultado "Valther" contiene "Elira"
    Y el fragmento del resultado "Valther" no contiene "entity:"
    Cuando busco "entity"
    Entonces hay 0 resultados

  @spec-007 @api @FR-009 @T03
  Escenario: Buscar el nombre de lo mencionado encuentra también el texto
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "Dicen que @[Elira] vigila el faro"
    Cuando busco "elira"
    Entonces los resultados incluyen a "Elira"
    Y los resultados incluyen a "Aviso"

  @spec-007 @api @FR-010 @T03
  Esquema del escenario: Tras renombrar, se encuentra el texto por el nombre nuevo
    Dado que existe <articulo> <tipo> "<nombre>"
    Y que existe la información con el título "Aviso" y el texto con menciones "Dicen que @[<nombre>] sabe algo"
    Cuando busco "<nuevo>"
    Entonces los resultados no incluyen a "Aviso"
    Cuando renombro el elemento de tipo "<tipo>" "<nombre>" como "<nuevo>"
    Y busco "<nuevo>"
    Entonces los resultados incluyen a "Aviso"
    Cuando busco "<nombre>"
    Entonces los resultados no incluyen a "Aviso"

    Ejemplos:
      | articulo | tipo         | nombre      | nuevo      |
      | el       | PNJ          | Elira       | Selene     |
      | el       | PJ           | Kael        | Torbellino |
      | la       | ubicación    | Puerto Gris | Bahía Roja |
      | la       | organización | Gremio      | Cofradía   |

  @spec-007 @api @FR-010 @T03
  Escenario: Al cambiar el título de una información se reindexan los textos que la mencionan
    Dado que existe la información "Valther vende mapas falsos" con el título "Plan del muelle"
    Y que existe el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Sabe del @[Plan del muelle]"
    Cuando cambio el título de la información "Plan del muelle" a "Engaño del puerto"
    Y busco "engaño"
    Entonces los resultados incluyen a "Elira"
    Cuando busco "muelle"
    Entonces los resultados no incluyen a "Elira"
    Cuando consulto el elemento de tipo "PNJ" "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Sabe del @[Engaño del puerto](información: Engaño del puerto)"

  @spec-007 @api @FR-010 @T03
  Escenario: Renombrar una entidad que menciona una información sin título renombra a quienes mencionan esa información
    Dado que existe el PNJ "Elira"
    Y que existe la información con el texto con menciones "@[Elira] prometió ayudar"
    Y que existe el PNJ "Valther"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Valther" tiene el texto "Cuenta con la @[Elira prometió ayudar]"
    Cuando renombro el elemento de tipo "PNJ" "Elira" como "Selene"
    Y busco "selene"
    Entonces los resultados incluyen a "Valther"
    Cuando consulto el elemento de tipo "PNJ" "Valther"
    Entonces el campo "description" de la respuesta es el texto con menciones "Cuenta con la @[Selene prometió ayudar](información: Elira prometió ayudar)"
    Cuando busco "elira"
    Entonces los resultados no incluyen a "Valther"

  # --- Orden de la información en la búsqueda (spec 007 FR-016, decisión del propietario 2026-12-06) ---

  @spec-007 @api @FR-016 @T07
  Escenario: Una información que solo coincide en su texto va al final
    Dado que existe la información "Hay un tesoro bajo el faro" con el título "Aviso"
    Y que existe el PNJ "Bran" con la descripción "Guarda el tesoro del Gremio"
    Y que existe la ubicación "Cueva del Tesoro"
    Cuando busco "tesoro"
    Entonces el primer resultado es "Cueva del Tesoro"
    Y el resultado "Bran" aparece antes que "Aviso"
    Y el último resultado es "Aviso"

  @spec-007 @api @FR-016 @T07
  Escenario: Una información que coincide en negrita se ordena con las demás
    Dado que existe la información "Hay un **tesoro** bajo el faro" con el título "Aviso"
    Y que existe la información "Se habla de un tesoro" con el título "Rumor"
    Y que existe el PNJ "Bran" con la descripción "Guarda el tesoro del Gremio"
    Cuando busco "tesoro"
    Entonces el último resultado es "Rumor"
    Y el resultado "Aviso" aparece antes que "Rumor"
    Y el resultado "Aviso" indica la coincidencia en "text"
    Y el fragmento del resultado "Aviso" resalta "tesoro"

  @spec-007 @api @FR-016 @T07
  Escenario: Una información que coincide en su título se ordena con las demás
    Dado que existe la información "Nadie lo sabe" con el título "El tesoro del faro"
    Y que existe la información "Se habla de un tesoro" con el título "Rumor"
    Y que existe el PNJ "Bran" con la descripción "Guarda el tesoro del Gremio"
    Cuando busco "tesoro"
    Entonces el último resultado es "Rumor"
    Y el resultado "El tesoro del faro" aparece antes que "Bran"

  # --- Bloques de conocimiento común (spec 008 FR-019) ---

  @spec-008 @api @FR-019 @T03
  Escenario: Encontrar el texto de un bloque
    Dado que existe la organización "Gremio de la Marea"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la clase u oficio "Pícaro"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Se saludan con un trébol de plata"
    Y que el conocimiento común del elemento de tipo "ubicación" "Puerto Gris" es "Aquí cuelgan un trébol en cada puerta"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Pícaro" es "Marcan las puertas con un trébol"
    Cuando busco "trebol"
    Entonces los resultados incluyen a "Gremio de la Marea"
    Y los resultados incluyen a "Puerto Gris"
    Y los resultados incluyen a "Pícaro"
    Y el resultado "Pícaro" indica la coincidencia en "commonKnowledge"
    Y el resultado "Pícaro" es de tipo "CHARACTER_CLASS"
    Y el fragmento del resultado "Pícaro" resalta "trébol"

  @spec-008 @api @FR-019 @T03
  Escenario: Un bloque que solo coincide en su texto va al final
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PNJ "Bran" con la descripción "Guarda el tesoro del Gremio"
    Y que existe la ubicación "Cueva del Tesoro"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Todos hablan de un tesoro bajo el faro"
    Cuando busco "tesoro"
    Entonces el primer resultado es "Cueva del Tesoro"
    Y el resultado "Bran" aparece antes que "Gremio de la Marea"
    Y el último resultado es "Gremio de la Marea"
    Y el resultado "Gremio de la Marea" indica la coincidencia en "commonKnowledge"

  @spec-008 @api @FR-019 @T03
  Escenario: Un bloque que coincide en negrita se ordena con los demás
    Dado que existe la organización "Gremio de la Marea"
    Y que existe la organización "Culto del Abismo"
    Y que existe el PNJ "Bran" con la descripción "Guarda el tesoro del Gremio"
    # Sin la regla de la negrita, bm25 pondría el Culto (texto corto, "tesoro" repetido) antes que el Gremio.
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Todos en el puerto hablan desde hace siglos de un **tesoro** escondido bajo el faro viejo, guardado por la marea y por los marineros más antiguos del gremio"
    Y que el conocimiento común del elemento de tipo "organización" "Culto del Abismo" es "Tesoro, tesoro, tesoro"
    Cuando busco "tesoro"
    Entonces el último resultado es "Culto del Abismo"
    Y el resultado "Gremio de la Marea" aparece antes que "Culto del Abismo"
    Y el resultado "Gremio de la Marea" indica la coincidencia en "commonKnowledge"

  @spec-008 @api @FR-019 @T03
  Escenario: Un bloque que coincide en el nombre de su fuente se ordena con los demás
    Dado que existe la organización "Hermanos del Tesoro"
    Y que existe el PNJ "Bran" con la descripción "Guarda el tesoro del Gremio"
    Y que el conocimiento común del elemento de tipo "organización" "Hermanos del Tesoro" es "Se reúnen en la taberna"
    Y que existe la organización "Culto del Abismo"
    Y que el conocimiento común del elemento de tipo "organización" "Culto del Abismo" es "Se habla de un tesoro"
    Cuando busco "tesoro"
    Entonces el último resultado es "Culto del Abismo"
    Y el resultado "Hermanos del Tesoro" aparece antes que "Culto del Abismo"

  @spec-008 @api @FR-019 @T03
  Escenario: Guardar un bloque actualiza la búsqueda
    Dado que existe la organización "Gremio de la Marea"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Se saludan con un trébol"
    Cuando busco "trebol"
    Entonces los resultados incluyen a "Gremio de la Marea"
    Cuando escribo en el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" el texto "Se saludan con un silbido"
    Y busco "trebol"
    Entonces los resultados no incluyen a "Gremio de la Marea"
    Cuando busco "silbido"
    Entonces los resultados incluyen a "Gremio de la Marea"
    Cuando vacío el conocimiento común del elemento de tipo "organización" "Gremio de la Marea"
    Y busco "silbido"
    Entonces los resultados no incluyen a "Gremio de la Marea"

  @spec-008 @api @FR-019 @T03
  Escenario: Cambiar la descripción de una fuente no borra su bloque de la búsqueda
    Dado que existe la organización "Gremio de la Marea"
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de la Marea" es "Se saludan con un trébol"
    Cuando completo la organización "Gremio de la Marea" con la descripción "Gremio de marineros" y los tipos "gremio"
    Y busco "trebol"
    Entonces los resultados incluyen a "Gremio de la Marea"


  # --- Relaciones en la búsqueda (spec 010, FR-010-FR-012; sustituye a las etiquetas de relaciones libres de spec 009 FR-018) ---

  # Spec 010 FR-011: una entidad ya no se encuentra por las etiquetas de sus relaciones; se encuentra la relación.
  # Los ocho escenarios siguientes de spec 009 FR-018 se reescriben para ese comportamiento.

  @spec-009 @spec-010 @api @FR-018 @FR-011 @T03 @pending
  Escenario: Buscar por la etiqueta encuentra la relación y no a sus extremos
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando busco "hermana"
    Entonces los resultados incluyen la relación "Elira — hermana de → Varo"
    Y los resultados no incluyen a "Elira"
    Y los resultados no incluyen a "Varo"
    Y hay 1 resultados
    Cuando busco "hermano"
    Entonces los resultados incluyen la relación "Varo — hermano de → Elira"
    Y los resultados no incluyen a "Elira"
    Y los resultados no incluyen a "Varo"
    Y hay 1 resultados

  @spec-009 @spec-010 @api @FR-018 @FR-011 @T03 @pending
  Escenario: Sin etiqueta inversa la relación se encuentra por su etiqueta y por cualquiera de sus extremos
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "debe dinero a"
    Cuando busco "dinero"
    Entonces los resultados incluyen la relación "Elira — debe dinero a → Varo"
    Y los resultados no incluyen a "Elira"
    Y los resultados no incluyen a "Varo"
    Cuando busco "dinero Varo"
    Entonces los resultados incluyen la relación "Elira — debe dinero a → Varo"
    Cuando busco "dinero Elira"
    Entonces los resultados incluyen la relación "Elira — debe dinero a → Varo"

  @spec-009 @spec-010 @api @FR-018 @FR-011 @T03 @pending
  Escenario: El nombre de un extremo encuentra a la entidad y no a su relación
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando busco "Varo"
    Entonces los resultados incluyen a "Varo"
    Y los resultados no incluyen a "Elira"
    Y ninguna relación está entre los resultados
    Cuando busco "Elira"
    Entonces los resultados incluyen a "Elira"
    Y los resultados no incluyen a "Varo"
    Y ninguna relación está entre los resultados

  @spec-009 @spec-010 @api @FR-018 @FR-011 @T03 @pending
  Escenario: Se encuentran relaciones entre entidades de cualquier tipo por sus etiquetas
    Dado que existe la organización "Gremio de la Marea"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la información "El faro lleva años apagado"
    Y que existe la relación libre de "organización: Gremio de la Marea" hacia "ubicación: Puerto Gris" con la etiqueta "controla"
    Y que existe la relación libre de "información: El faro lleva años apagado" hacia "ubicación: Puerto Gris" con la etiqueta "explica el abandono de"
    Cuando busco "controla"
    Entonces los resultados incluyen la relación "Gremio de la Marea — controla → Puerto Gris"
    Y los resultados no incluyen a "Gremio de la Marea"
    Y los resultados no incluyen a "Puerto Gris"
    Cuando busco "abandono"
    Entonces los resultados incluyen la relación "El faro lleva años apagado — explica el abandono de → Puerto Gris"
    Y los resultados no incluyen a "El faro lleva años apagado"
    Y los resultados no incluyen a "Puerto Gris"

  @spec-009 @spec-010 @api @FR-018 @FR-012 @FR-011 @T03 @pending
  Escenario: Leer una relación desde el otro extremo no cambia lo que se encuentra
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando leo desde el otro extremo la relación "hermana de"
    Y busco "hermana"
    Entonces los resultados incluyen la relación "Elira — hermana de → Varo"
    Y los resultados no incluyen a "Elira"
    Cuando busco "hermano"
    Entonces los resultados incluyen la relación "Varo — hermano de → Elira"
    Y los resultados no incluyen a "Varo"

  @spec-009 @spec-010 @ui @FR-018 @FR-011 @T04 @pending
  Escenario: El resultado de una relación muestra su insignia y sus marcas
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen el PNJ "Elira" y la organización "Gremio"
    Y existe la relación de ficha "miembro de" de "Elira" hacia "Gremio"
    Y existe la relación "maestra en" de "Elira" hacia "Gremio" sin inversa y con la marca de borrador
    Y busco "maestra" en la búsqueda general
    Entonces el resultado "Elira — maestra en → Gremio" muestra la insignia "Relación"
    Y el resultado "Elira — maestra en → Gremio" muestra el chip de ficha "miembro de"
    Y el resultado "Elira — maestra en → Gremio" muestra la marca "Borrador"
    Y no hay ningún resultado de entidad con el campo "relaciones"

  @spec-009 @spec-010 @api @FR-018 @FR-011 @FR-012 @T03 @pending
  Escenario: Editar o eliminar una relación actualiza la búsqueda de la relación
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando cambio la etiqueta de la relación "hermana de" a "prima de"
    Y busco "hermana"
    Entonces ninguna relación está entre los resultados
    Cuando busco "prima"
    Entonces los resultados incluyen la relación "Elira — prima de → Varo"
    Cuando quito la etiqueta inversa de la relación "prima de"
    Y busco "hermano"
    Entonces ninguna relación está entre los resultados
    Cuando busco "prima"
    Entonces los resultados incluyen la relación "Elira — prima de → Varo"
    Cuando elimino la relación "prima de"
    Y busco "prima"
    Entonces ninguna relación está entre los resultados

  @spec-009 @spec-010 @api @FR-018 @FR-010 @T03 @pending
  Escenario: La descripción de la relación no se busca
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y estos datos:
      | campo       | valor                          |
      | descripción | Se separaron tras el naufragio |
    Cuando busco "naufragio"
    Entonces los resultados no incluyen a "Elira"
    Y los resultados no incluyen a "Varo"
    Y ninguna relación está entre los resultados

  # --- Buscar relaciones (FR-010) ---

  @spec-010 @api @FR-010 @FR-011 @T03 @pending
  Escenario: Buscar una relación por su etiqueta y un extremo
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la relación libre de "PNJ: Varo" hacia "PNJ: Elira" con la etiqueta "hermano de" y la etiqueta inversa "hermana de"
    Cuando busco "hermano de Elira"
    Entonces los resultados incluyen la relación "Varo — hermano de → Elira"
    Cuando busco "hermano de"
    Entonces los resultados incluyen la relación "Varo — hermano de → Elira"
    Cuando busco "Elira"
    Entonces ninguna relación está entre los resultados
    Cuando busco "hermana de Varo"
    Entonces los resultados incluyen la relación "Elira — hermana de → Varo"
    Y los resultados no incluyen la relación "Varo — hermano de → Elira"

  @spec-010 @api @FR-010 @FR-011 @T03 @pending
  Escenario: Buscar una relación de ficha
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Cuando busco "miembro de Gremio"
    Entonces los resultados incluyen la relación "Elira — miembro de → Gremio"
    Y la relación "Elira — miembro de → Gremio" de los resultados lleva las relaciones de ficha "miembro de"
    Cuando busco "tiene como miembro"
    Entonces los resultados incluyen la relación "Gremio — tiene como miembro → Elira"
    Y los resultados no incluyen la relación "Elira — miembro de → Gremio"
    Y los resultados no incluyen a "Elira"
    Y los resultados no incluyen a "Gremio"

  @spec-010 @api @FR-010 @FR-011 @T03 @pending
  Esquema del escenario: Cada relación de ficha se encuentra por su lectura desde el origen y desde el destino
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
    Cuando busco "<texto>"
    Entonces los resultados incluyen la relación "<relación>"

    Ejemplos:
      | texto                | relación                          |
      | miembro de Gremio    | Elira — miembro de → Gremio       |
      | tiene como miembro   | Gremio — tiene como miembro → Elira |
      | frecuenta Puerto     | Elira — frecuenta → Puerto Gris   |
      | es frecuentada por   | Puerto Gris — es frecuentada por → Elira |
      | conoce Faro          | Kael — conoce → Faro              |
      | es conocida por      | Faro — es conocida por → Kael     |
      | opera en Puerto      | Gremio — opera en → Puerto Gris   |
      | tiene operando a     | Puerto Gris — tiene operando a → Gremio |
      | dentro de Puerto     | Faro — dentro de → Puerto Gris    |
      | contiene Faro        | Puerto Gris — contiene → Faro     |
      | actitud hacia Kael   | Elira — actitud hacia → Kael      |
      | tiene el rol Herrero | Elira — tiene el rol → Herrero    |
      | es rol de Herrero    | Herrero — es rol de → Elira       |

  @spec-010 @api @FR-010 @T03 @pending
  Escenario: El nombre solo no encuentra relaciones
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la organización "Gremio"
    Y que existe la relación libre de "PNJ: Varo" hacia "PNJ: Elira" con la etiqueta "hermano de"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Cuando busco "Elira"
    Entonces los resultados incluyen a "Elira"
    Y ninguna relación está entre los resultados
    Cuando busco "Elira Gremio"
    Entonces ninguna relación está entre los resultados
    Cuando busco "Varo Elira"
    Entonces ninguna relación está entre los resultados

  # --- El resultado (FR-011) ---

  @spec-010 @api @FR-011 @T03 @pending
  Escenario: Filtrar la búsqueda por relaciones
    Dado que existe el PNJ "Hermana Luz"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando busco "hermana"
    Entonces los resultados incluyen a "Hermana Luz"
    Y los resultados incluyen la relación "Elira — hermana de → Varo"
    Y la relación "Elira — hermana de → Varo" de los resultados aparece después del resultado "Hermana Luz"
    Cuando busco "hermana" filtrando por los tipos "relación"
    Entonces los resultados incluyen la relación "Elira — hermana de → Varo"
    Y los resultados no incluyen a "Hermana Luz"
    Cuando busco "hermana" filtrando por los tipos "PNJ"
    Entonces los resultados incluyen a "Hermana Luz"
    Y ninguna relación está entre los resultados
    Cuando busco "hermana" filtrando por los tipos "PNJ;relación"
    Entonces los resultados incluyen a "Hermana Luz"
    Y los resultados incluyen la relación "Elira — hermana de → Varo"
    Cuando busco "hermana" solo por nombre
    Entonces los resultados incluyen a "Hermana Luz"
    Y ninguna relación está entre los resultados

  @spec-010 @api @FR-011 @T03 @pending
  Escenario: La entidad ya no se encuentra por la etiqueta
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando busco "hermana"
    Entonces los resultados no incluyen a "Elira"
    Y los resultados no incluyen a "Varo"
    Y ningún resultado indica la coincidencia en "relations"
    Cuando busco "hermano"
    Entonces los resultados no incluyen a "Elira"
    Y los resultados no incluyen a "Varo"
    Y ningún resultado indica la coincidencia en "relations"

  @spec-010 @api @FR-011 @T03 @pending
  Escenario: El resultado lleva el borrador, las relaciones de ficha y el fragmento
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "maestra en"
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "espía de"
    Cuando marco la relación "espía de" como borrador
    Y busco "espía"
    Entonces los resultados incluyen la relación "Elira — espía de → Gremio"
    Y la relación "Elira — espía de → Gremio" de los resultados es un borrador
    Y la relación "Elira — espía de → Gremio" de los resultados lleva las relaciones de ficha "miembro de"
    Y el fragmento de la relación "Elira — espía de → Gremio" resalta "espía"
    Cuando busco "maestra"
    Entonces los resultados incluyen la relación "Elira — maestra en → Gremio"
    Y la relación "Elira — maestra en → Gremio" de los resultados no es un borrador

  # --- Mantener los documentos (FR-012) ---

  @spec-010 @api @FR-012 @T03 @pending
  Escenario: Leer una relación desde el otro extremo cambia el resultado
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "maestra en" y la etiqueta inversa "tiene como maestra"
    Cuando busco "maestra"
    Entonces los resultados incluyen la relación "Elira — maestra en → Gremio"
    Y la relación "Elira — maestra en → Gremio" de los resultados lleva las relaciones de ficha "miembro de"
    Cuando leo desde el otro extremo la relación "maestra en"
    Y busco "maestra"
    Entonces los resultados incluyen la relación "Gremio — tiene como maestra → Elira"
    Y la relación "Gremio — tiene como maestra → Elira" de los resultados lleva las relaciones de ficha "ninguna"
    Y los resultados no incluyen la relación "Elira — maestra en → Gremio"

  @spec-010 @api @FR-012 @T03 @pending
  Escenario: Quitar una relación de ficha la quita de la búsqueda
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio"
    Cuando busco "miembro de Gremio"
    Entonces ninguna relación está entre los resultados
    Cuando añado al PNJ "Elira" como miembro de la organización "Gremio"
    Y busco "miembro de Gremio"
    Entonces los resultados incluyen la relación "Elira — miembro de → Gremio"
    Cuando quito al PNJ "Elira" de la organización "Gremio"
    Y busco "miembro de Gremio"
    Entonces ninguna relación está entre los resultados

  @spec-010 @api @FR-012 @T03 @pending
  Escenario: Renombrar un extremo actualiza la búsqueda de sus relaciones
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la organización "Gremio"
    Y que existe la relación libre de "PNJ: Varo" hacia "PNJ: Elira" con la etiqueta "hermano de"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Cuando renombro el PNJ "Elira" como "Marla"
    Y busco "hermano de Marla"
    Entonces los resultados incluyen la relación "Varo — hermano de → Marla"
    Cuando busco "hermano de Elira"
    Entonces ninguna relación está entre los resultados
    Cuando busco "miembro de Gremio"
    Entonces los resultados incluyen la relación "Marla — miembro de → Gremio"
    Cuando renombro el PNJ "Marla" como "Marla" con el distintivo "del puerto"
    Y busco "hermano puerto"
    Entonces los resultados incluyen la relación "Varo — hermano de → Marla (del puerto)"
    Cuando renombro la organización "Gremio" como "Gremio de la Marea"
    Y busco "miembro Marea"
    Entonces los resultados incluyen la relación "Marla (del puerto) — miembro de → Gremio de la Marea"
    Cuando busco "miembro de Gremio"
    Entonces los resultados incluyen la relación "Marla (del puerto) — miembro de → Gremio de la Marea"

  @spec-010 @api @FR-012 @T03 @pending
  Escenario: Mover una ubicación actualiza la búsqueda de dentro de
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Ventormenta"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Cuando busco "dentro de Puerto"
    Entonces los resultados incluyen la relación "Faro — dentro de → Puerto Gris"
    Cuando muevo la ubicación "Faro" dentro de "Ventormenta"
    Y busco "dentro de Puerto"
    Entonces ninguna relación está entre los resultados
    Cuando busco "dentro de Ventormenta"
    Entonces los resultados incluyen la relación "Faro — dentro de → Ventormenta"
    Cuando muevo la ubicación "Faro" a la raíz
    Y busco "dentro de Ventormenta"
    Entonces ninguna relación está entre los resultados

  @spec-010 @api @FR-012 @T03 @pending
  Escenario: Eliminar una entidad quita sus relaciones de la búsqueda
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe la organización "Gremio"
    Y que existe la relación libre de "PNJ: Varo" hacia "PNJ: Elira" con la etiqueta "hermano de" y la etiqueta inversa "hermana de"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Cuando busco "hermano de"
    Entonces los resultados incluyen la relación "Varo — hermano de → Elira"
    Cuando busco "miembro de Gremio"
    Entonces los resultados incluyen la relación "Elira — miembro de → Gremio"
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Y busco "hermano de"
    Entonces ninguna relación está entre los resultados
    Cuando busco "miembro de Gremio"
    Entonces ninguna relación está entre los resultados

  @spec-010 @ui @FR-011 @T04 @pending
  Escenario: Abrir una relación desde la búsqueda filtra la sección
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" y la relación "hermana de" de "Elira" hacia "Varo" con la inversa "hermano de"
    Y existe el PNJ "Mira" y la relación "teme a" de "Varo" hacia "Mira" sin inversa
    Y pulso Ctrl+K
    Y filtro la búsqueda por el tipo "Relaciones"
    Y escribo "hermano de" en la búsqueda
    Entonces el resultado "Varo — hermano de → Elira" muestra la insignia "Relación"
    Y no veo el resultado "Elira" ni el resultado "Varo"
    Cuando abro el resultado "Varo — hermano de → Elira" con el teclado
    Entonces la sección está filtrada por las entidades "Varo" y "Elira"
    Y veo la fila "hermano de: Elira"
    Y veo una sola fila
