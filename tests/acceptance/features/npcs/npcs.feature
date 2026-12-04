# language: es
#
# Tags: @spec-004 -> specs/004-campaigns-npcs-locations/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-004
Característica: PNJs
  Para registrar personajes sin el coste de rellenar una ficha completa
  Como DM
  Quiero crear un PNJ solo con su nombre y completarlo después

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-010 @FR-011 @NFR-003 @T08
  Escenario: Crear un PNJ solo con su nombre
    Cuando creo el PNJ "Elira"
    Entonces la respuesta tiene el estado 201
    Y el campo "name" de la respuesta es "Elira"
    Y el campo "id" de la respuesta es un UUID versión 7
    Y el campo "description" de la respuesta no existe
    Y el campo "motivations" de la respuesta no existe
    Y la lista "roles" de la respuesta está vacía
    Cuando consulto la lista de PNJs
    Entonces la lista contiene a "Elira"

  @api @FR-010 @FR-011 @T08
  Escenario: Completar la ficha de un PNJ
    Dado que existe el PNJ "Elira"
    Cuando completo el PNJ "Elira" con la descripción "Mercader del puerto", las motivaciones "Pagar la deuda de su hermano" y los roles "mercader; informante "
    Entonces la respuesta tiene el estado 200
    Cuando consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es "Mercader del puerto"
    Y el campo "motivations" de la respuesta es "Pagar la deuda de su hermano"
    Y la lista "roles" de la respuesta contiene exactamente "mercader; informante"

  @api @FR-011 @T08
  Escenario: Los roles repetidos se guardan una sola vez
    Dado que existe el PNJ "Elira"
    Cuando completo el PNJ "Elira" con la descripción "Mercader del puerto", las motivaciones "Pagar la deuda" y los roles "mercader;  informante ;Mercader;mercader "
    Entonces la respuesta tiene el estado 200
    Y la lista "roles" de la respuesta contiene exactamente "mercader; informante"
    Y la lista "roles" de la respuesta tiene 2 elementos

  @api @FR-002 @T08
  Escenario: No se crea un PNJ sin nombre
    Cuando intento crear un elemento de tipo "PNJ" con el nombre ""
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "required"
    Cuando consulto la lista de PNJs
    Entonces la respuesta es una lista vacía

  @api @FR-002 @T08
  Escenario: Un nombre de solo espacios cuenta como vacío
    Cuando intento crear un elemento de tipo "PNJ" con el nombre "   "
    Entonces la respuesta tiene el estado 400
    Y el problema indica el campo "name" como "required"

  @api @FR-002 @T08
  Esquema del escenario: Un campo demasiado largo se rechaza
    Cuando intento crear un PNJ con el campo "<campo>" de <longitud> caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "<campo>" como "too-long"
    Cuando consulto la lista de PNJs
    Entonces la respuesta es una lista vacía

    Ejemplos:
      | campo          | longitud |
      | name           | 121      |
      | disambiguator  | 61       |
      | description    | 10001    |
      | motivations    | 10001    |
      | roles          | 41       |

  @api @FR-002 @T08
  Esquema del escenario: Los límites de longitud se aceptan
    Cuando intento crear un PNJ con el campo "<campo>" de <longitud> caracteres
    Entonces la respuesta tiene el estado 201

    Ejemplos:
      | campo       | longitud |
      | name        | 120      |
      | description | 10000    |
      | roles       | 40       |

  @api @FR-012 @T08
  Escenario: Sugerencias de roles ya usados
    Dado que existe el PNJ "Elira" con los roles "mercader; informante"
    Y que existe el PNJ "Brunilda" con los roles "marinera; mercader"
    Cuando consulto los roles que empiezan por "m"
    Entonces la respuesta tiene el estado 200
    Y los elementos de la respuesta, sin importar el orden, son "marinera; mercader"
    Cuando consulto los roles que empiezan por "MER"
    Entonces los elementos de la respuesta, sin importar el orden, son "mercader"
    Cuando consulto los roles que empiezan por "z"
    Entonces la respuesta es una lista vacía

  @api @FR-012 @T08
  Escenario: Un rol nuevo se acepta aunque no se haya usado
    Dado que existe el PNJ "Elira" con los roles "mercader"
    Cuando creo el PNJ "Brunilda" con los roles "cartógrafa"
    Entonces la respuesta tiene el estado 201
    Y la lista "roles" de la respuesta contiene exactamente "cartógrafa"

  @ui @FR-012 @T11
  Escenario: Se sugieren roles al escribir
    Dado que existe el PNJ "Elira" con los roles "mercader; informante"
    Cuando abro la ficha del PNJ "Elira" y escribo "mer" en el campo de roles
    Entonces se sugiere el rol "mercader"
    Y puedo añadir el rol "cartógrafa" aunque no se haya usado

  @ui @FR-027 @T11 @pending
  Escenario: Un cambio en la ficha del PNJ se guarda al salir del campo
    Dado que existe el PNJ "Elira"
    Cuando abro la ficha del PNJ "Elira", escribo "Vende mapas falsos" en la descripción y salgo del campo
    Entonces se indica que se ha guardado, sin pulsar ningún botón
    Y al recargar la página la descripción del PNJ "Elira" es "Vende mapas falsos"

  @api @FR-013 @T08
  Escenario: Aviso de PNJ con el mismo nombre
    Dado que existe el PNJ "Elira"
    Cuando creo el PNJ "Elira"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Elira"
    Cuando consulto la lista de PNJs
    Entonces la respuesta tiene 1 elementos

  @api @FR-013 @FR-014 @T08
  Escenario: Crear un segundo PNJ con distintivo
    Dado que existe el PNJ "Elira"
    Cuando creo el PNJ "Elira" con el distintivo "del puerto"
    Entonces la respuesta tiene el estado 201
    Y el campo "disambiguator" de la respuesta es "del puerto"
    Cuando consulto la lista de PNJs
    Entonces la lista contiene a "Elira"
    Y la lista contiene a "Elira (del puerto)"
    Y la respuesta tiene 2 elementos

  @api @FR-013 @T08
  Escenario: El aviso lista todos los PNJs con ese nombre
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Elira" con el distintivo "del puerto"
    Cuando creo el PNJ "Elira"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Elira"
    Y el problema lista como coincidencia a "Elira (del puerto)"

  @api @FR-013 @T08
  Escenario: Un distintivo repetido para el mismo nombre se rechaza
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Elira" con el distintivo "del puerto"
    Cuando creo el PNJ "Elira" con el distintivo "del puerto"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Elira (del puerto)"

  @api @FR-013 @T08
  Esquema del escenario: El mismo nombre sin tildes ni mayúsculas cuenta como repetido
    Dado que existe el PNJ "Elíra"
    Cuando creo el PNJ "<otro nombre>"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Elíra"

    Ejemplos:
      | otro nombre |
      | Elira       |
      | ELÍRA       |
      | eLiRa       |

  @api @FR-013 @T08
  Escenario: Los espacios sobrantes no distinguen un nombre de otro
    Dado que existe el PNJ "Elira Vance"
    Cuando creo el PNJ "  elira    VANCE "
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Elira Vance"

  @api @FR-013 @T08
  Escenario: Renombrar un PNJ con el nombre de otro se rechaza
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Brunilda"
    Cuando renombro el PNJ "Brunilda" como "elira"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Elira"
    Cuando consulto el PNJ "Brunilda"
    Entonces el campo "name" de la respuesta es "Brunilda"

  @api @FR-013 @T08
  Escenario: Renombrar un PNJ con el nombre de otro y un distintivo se acepta
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Brunilda"
    Cuando renombro el PNJ "Brunilda" como "Elira" con el distintivo "la herrera"
    Entonces la respuesta tiene el estado 200
    Y el campo "disambiguator" de la respuesta es "la herrera"

  @api @FR-014 @T08
  Escenario: La lista de PNJs va en orden alfabético sin distinguir mayúsculas ni tildes
    Dado que existe el PNJ "Zoe"
    Y que existe el PNJ "bruno"
    Y que existe el PNJ "Ángel"
    Y que existe el PNJ "Ágata"
    Y que existe el PNJ "Carla"
    Cuando consulto la lista de PNJs
    Entonces los elementos de la lista están en este orden:
      | Ágata |
      | Ángel |
      | bruno |
      | Carla |
      | Zoe   |

  @api @FR-009 @T08
  Esquema del escenario: Los PNJs de una campaña desconocida responden con un problema
    Cuando hago una petición "<método>" a "<ruta>" con una campaña desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

    Ejemplos:
      | método | ruta                                                      |
      | GET    | /api/campaigns/{campaignId}/npcs                          |
      | POST   | /api/campaigns/{campaignId}/npcs                          |
      | GET    | /api/campaigns/{campaignId}/npc-roles?prefix=a            |

  @api @FR-009 @T08
  Escenario: Un PNJ desconocido responde con un problema
    Cuando consulto un PNJ desconocido
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-009 @T08
  Esquema del escenario: Un PNJ con un identificador mal formado no se encuentra
    Cuando hago una petición "<método>" a "<ruta>" con un PNJ de identificador mal formado
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

    Ejemplos:
      | método | ruta                                       |
      | GET    | /api/campaigns/{campaignId}/npcs/{npcId}   |
      | PATCH  | /api/campaigns/{campaignId}/npcs/{npcId}   |
