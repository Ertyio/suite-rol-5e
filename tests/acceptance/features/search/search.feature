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

  @api @FR-024 @FR-025 @T06 @pending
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

  @api @FR-024 @FR-025 @T06 @pending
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

  @api @FR-024 @T06 @pending
  Escenario: Una búsqueda vacía no devuelve resultados
    Dado que existe el PNJ "Elira"
    Cuando busco ""
    Entonces la respuesta tiene el estado 200
    Y la lista "results" de la respuesta está vacía

  @api @FR-024 @T06 @pending
  Escenario: Buscar varias palabras encuentra solo lo que las contiene todas
    Dado que existe el PNJ "Elira Vance"
    Y que existe el PNJ "Elira Gris"
    Cuando busco "elira van"
    Entonces los resultados incluyen a "Elira Vance"
    Y los resultados no incluyen a "Elira Gris"

  @api @FR-024 @T06 @pending
  Escenario: El nombre va antes que el texto
    Dado que existe el PNJ "Capitana Ines" con la descripción "Navega siempre con la marea alta"
    Y que existe la ubicación "Marea Baja"
    Cuando busco "Marea"
    Entonces el primer resultado es "Marea Baja"
    Y el resultado "Marea Baja" aparece antes que "Capitana Ines"
    Y los resultados incluyen a "Capitana Ines"

  @api @FR-024 @T06 @pending
  Escenario: El distintivo cuenta como parte del nombre
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Elira" con el distintivo "del puerto"
    Cuando busco "puerto"
    Entonces los resultados incluyen a "Elira (del puerto)"
    Y el resultado "Elira (del puerto)" no indica campo de coincidencia
    Y los resultados no incluyen a "Elira"

  @api @FR-024 @T06 @pending
  Escenario: Se devuelven como máximo 50 resultados
    Dado que existen 51 PNJs con el nombre base "Marinero"
    Cuando busco "marinero"
    Entonces hay 50 resultados

  @api @FR-025 @T06 @pending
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

  @api @FR-009 @FR-024 @T06 @pending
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

  @api @FR-026 @T06 @pending
  Escenario: Tras renombrar, la búsqueda encuentra el nombre nuevo y no el antiguo
    Dado que existe el PNJ "Elira"
    Cuando renombro el PNJ "Elira" como "Marla"
    Y busco "marla"
    Entonces los resultados incluyen a "Marla"
    Cuando busco "elira"
    Entonces los resultados no incluyen a "Elira"
    Y los resultados no incluyen a "Marla"

  @api @FR-026 @T06 @pending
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

  @api @FR-026 @T06 @pending
  Escenario: Un PNJ recién creado se encuentra de inmediato
    Cuando creo el PNJ "Elira"
    Y busco "elira"
    Entonces los resultados incluyen a "Elira"

  @api @FR-029 @T06 @pending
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

  @api @FR-029 @T06 @pending
  Escenario: Encontrar un nombre a medio escribir con una errata
    Dado que existe el PNJ "Bartolomeo"
    Cuando busco "Brato"
    Entonces los resultados incluyen a "Bartolomeo"
    Y el resultado "Bartolomeo" es aproximado

  @api @FR-029 @T06 @pending
  Escenario: Las palabras largas admiten dos erratas
    Dado que existe la ubicación "Ventormenta"
    Cuando busco "Vemtormemta"
    Entonces los resultados incluyen a "Ventormenta"
    Y el resultado "Ventormenta" es aproximado

  @api @FR-029 @T06 @pending
  Escenario: Lo exacto va antes que lo aproximado
    Dado que existe el PNJ "Mara"
    Y que existe el PNJ "Marta"
    Cuando busco "Marta"
    Entonces el primer resultado es "Marta"
    Y el resultado "Marta" no es aproximado
    Y el resultado "Mara" es aproximado
    Y el resultado "Marta" aparece antes que "Mara"

  @api @FR-029 @FR-025 @T06 @pending
  Escenario: Una errata en el texto se resalta en el fragmento
    Dado que existe la ubicación "Puerto Gris" con la descripción "Puerto de pescadores"
    Cuando busco "pescaderes"
    Entonces los resultados incluyen a "Puerto Gris"
    Y el resultado "Puerto Gris" es aproximado
    Y el resultado "Puerto Gris" indica la coincidencia en "description"
    Y el fragmento del resultado "Puerto Gris" resalta "pescadores"

  @api @FR-029 @T06 @pending
  Escenario: Las palabras cortas no se buscan de forma aproximada
    Dado que existe el PNJ "Ana"
    Cuando busco "Ama"
    Entonces los resultados no incluyen a "Ana"

  @api @FR-029 @T06 @pending
  Escenario: Dos erratas en una palabra corta no encuentran nada
    Dado que existe el PNJ "Elira"
    Cuando busco "Alria"
    Entonces los resultados no incluyen a "Elira"

  @api @FR-024 @T06 @pending
  Escenario: Las palabras pueden coincidir en campos distintos
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Elira" con el distintivo "del puerto"
    Y que existe el PNJ "Capitana Ines" con la descripción "Navega siempre con la marea alta"
    Cuando busco "elira puerto"
    Entonces los resultados incluyen a "Elira (del puerto)"
    Y los resultados no incluyen a "Elira"
    Cuando busco "ines marea"
    Entonces los resultados incluyen a "Capitana Ines"

  @api @FR-030 @T06 @pending
  Escenario: Las palabras comunes se ignoran
    Dado que existe la ubicación "Bahía del Faro"
    Cuando busco "el faro de la bahía"
    Entonces los resultados incluyen a "Bahía del Faro"

  @api @FR-030 @T06 @pending
  Escenario: Buscar solo palabras comunes las busca igualmente
    Dado que existe la ubicación "El Lago Negro"
    Cuando busco "el"
    Entonces los resultados incluyen a "El Lago Negro"

  @api @FR-031 @T14 @pending
  Escenario: Encontrar un PNJ por su nombre y una ubicación que frecuenta
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Elira" con el distintivo "de la montaña"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando busco "elira puerto"
    Entonces los resultados incluyen a "Elira"
    Y el resultado "Elira" indica la coincidencia en "locations"
    Y los resultados no incluyen a "Elira (de la montaña)"

  @api @FR-031 @T14 @pending
  Escenario: Encontrar un PNJ por una ubicación que contiene la que frecuenta
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" frecuenta la ubicación "La Sirena Varada"
    Cuando busco "elira puerto"
    Entonces los resultados incluyen a "Elira"

  @api @FR-031 @T14 @pending
  Escenario: Lo que coincide en el nombre va antes que lo que coincide en sus ubicaciones
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Bran"
    Y que el PNJ "Bran" frecuenta la ubicación "Puerto Gris"
    Y que existe el PNJ "Bran" con el distintivo "del puerto"
    Cuando busco "bran puerto"
    Entonces el resultado "Bran (del puerto)" aparece antes que "Bran"

  @api @FR-031 @FR-026 @T14 @pending
  Escenario: Tras quitar la ubicación, ya no se encuentra por ella
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando quito la ubicación "Puerto Gris" al PNJ "Elira"
    Y busco "elira puerto"
    Entonces los resultados no incluyen a "Elira"

  @api @FR-031 @FR-026 @T14 @pending
  Escenario: Tras renombrar la ubicación, se encuentra por el nombre nuevo
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando renombro la ubicación "Puerto Gris" como "Puerto Ceniza"
    Y busco "elira ceniza"
    Entonces los resultados incluyen a "Elira"
    Cuando busco "elira gris"
    Entonces los resultados no incluyen a "Elira"

  @api @FR-031 @FR-026 @T14 @pending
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

  @ui @FR-027 @FR-028 @T13 @pending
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
