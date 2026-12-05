# language: es
#
# Tags: @spec-004 -> specs/004-campaigns-npcs-locations/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-004
Característica: Campañas
  Para mantener separadas las historias que dirijo y entrar en la que toca preparar
  Como DM
  Quiero crear, abrir, renombrar y eliminar campañas

  Antecedentes:
    Dado que el servidor está en marcha

  @api @FR-001 @NFR-003 @T05
  Escenario: Crear una campaña y verla en la lista
    Cuando creo la campaña "La Costa Rota" con la descripción "Piratas, mareas y deudas"
    Entonces la respuesta tiene el estado 201
    Y el campo "name" de la respuesta es "La Costa Rota"
    Y el campo "description" de la respuesta es "Piratas, mareas y deudas"
    Y el campo "id" de la respuesta es un UUID versión 7
    Y existe la base de datos de la campaña "La Costa Rota"
    Cuando consulto la lista de campañas
    Entonces la respuesta tiene el estado 200
    Y los elementos de la lista están en este orden:
      | La Costa Rota |

  @api @FR-002 @T05
  Esquema del escenario: No se crea una campaña sin nombre
    Cuando intento crear un elemento de tipo "campaña" con el nombre "<nombre>"
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "required"
    Cuando consulto la lista de campañas
    Entonces la respuesta es una lista vacía

    Ejemplos:
      | nombre |
      |        |

  @api @FR-002 @T05
  Escenario: Un nombre de solo espacios cuenta como vacío
    Cuando intento crear un elemento de tipo "campaña" con el nombre "     "
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "required"

  @api @FR-002 @T05
  Escenario: Un nombre demasiado largo se rechaza
    Cuando intento crear un elemento de tipo "campaña" con un nombre de 121 caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "too-long"
    Cuando consulto la lista de campañas
    Entonces la respuesta es una lista vacía

  @api @FR-002 @T05
  Escenario: Un nombre de 120 caracteres se acepta
    Cuando intento crear un elemento de tipo "campaña" con un nombre de 120 caracteres
    Entonces la respuesta tiene el estado 201

  @api @FR-002 @T05
  Escenario: Una descripción demasiado larga se rechaza
    Cuando creo la campaña "La Costa Rota" con una descripción de 501 caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "description" como "too-long"
    Cuando consulto la lista de campañas
    Entonces la respuesta es una lista vacía

  @api @FR-003 @T05
  Esquema del escenario: No se crean dos campañas con el mismo nombre
    Dado que existe la campaña "La Costa Rota"
    Cuando creo la campaña "<otro nombre>"
    Entonces la respuesta tiene el estado 409
    Y el problema es "campaign-name-taken"
    Cuando consulto la lista de campañas
    Entonces la respuesta tiene 1 elementos

    Ejemplos:
      | otro nombre     |
      | La Costa Rota   |
      | la costa rota   |
      | La  Costa   Rota |
      | LA COSTA ROTÁ   |

  @api @FR-003 @T05
  Escenario: No se renombra una campaña con el nombre de otra
    Dado que existe la campaña "La Costa Rota"
    Y que existe la campaña "Tumbas de Sal"
    Cuando renombro la campaña "Tumbas de Sal" como "la costa rota"
    Entonces la respuesta tiene el estado 409
    Y el problema es "campaign-name-taken"
    Cuando consulto la campaña "Tumbas de Sal"
    Entonces el campo "name" de la respuesta es "Tumbas de Sal"

  @api @FR-004 @T05
  Escenario: Una campaña nunca abierta cuenta como usada al crearla
    Dado que existe la campaña "La Costa Rota"
    Y que existe la campaña "Tumbas de Sal"
    Y que existe la campaña "Las Islas Brumosas"
    Cuando consulto la lista de campañas
    Entonces los elementos de la lista están en este orden:
      | Las Islas Brumosas |
      | Tumbas de Sal      |
      | La Costa Rota      |

  @api @FR-004 @T05
  Escenario: Las campañas se listan por último uso
    Dado que existe la campaña "La Costa Rota"
    Y que existe la campaña "Tumbas de Sal"
    Y que existe la campaña "Las Islas Brumosas"
    Cuando abro la campaña "La Costa Rota"
    Y consulto la lista de campañas
    Entonces los elementos de la lista están en este orden:
      | La Costa Rota      |
      | Las Islas Brumosas |
      | Tumbas de Sal      |
    Cuando abro la campaña "Tumbas de Sal"
    Y consulto la lista de campañas
    Entonces los elementos de la lista están en este orden:
      | Tumbas de Sal      |
      | La Costa Rota      |
      | Las Islas Brumosas |

  @api @FR-005 @NFR-004 @T05
  Escenario: Abrir una campaña registra su último uso
    Dado que existe la campaña "La Costa Rota"
    Y que existe la campaña "Tumbas de Sal"
    Cuando abro la campaña "La Costa Rota"
    Entonces la respuesta tiene el estado 200
    Y el campo "name" de la respuesta es "La Costa Rota"
    Y el campo "lastUsedAt" de la respuesta es posterior al campo "createdAt"

  @api @FR-005 @T05
  Escenario: Se puede abrir una campaña tras abrir otra
    Dado que existe la campaña "La Costa Rota"
    Y que existe la campaña "Tumbas de Sal"
    Cuando abro la campaña "La Costa Rota"
    Y abro la campaña "Tumbas de Sal"
    Y abro la campaña "La Costa Rota"
    Entonces la respuesta tiene el estado 200
    Y el campo "name" de la respuesta es "La Costa Rota"

  @api @FR-006 @T05
  Escenario: Una campaña de una versión más nueva no se abre
    Dado que existe la campaña "La Costa Rota"
    Y que existe la campaña "Tumbas de Sal"
    Y que la base de datos de la campaña "La Costa Rota" se creó con una versión más nueva de la aplicación
    Cuando abro la campaña "La Costa Rota"
    Entonces la respuesta tiene el estado 409
    Y el problema es "campaign-newer-version"
    Y el fichero de base de datos de la campaña "La Costa Rota" no ha cambiado

  @api @FR-007 @T05
  Escenario: Renombrar una campaña
    Dado que existe la campaña "La Costa Rota" con la descripción "Piratas y mareas"
    Cuando renombro la campaña "La Costa Rota" como "La Costa Partida"
    Entonces la respuesta tiene el estado 200
    Y el campo "name" de la respuesta es "La Costa Partida"
    Cuando consulto la lista de campañas
    Entonces los elementos de la lista están en este orden:
      | La Costa Partida |
    Cuando consulto la campaña "La Costa Partida"
    Entonces el campo "name" de la respuesta es "La Costa Partida"
    Y el campo "description" de la respuesta es "Piratas y mareas"

  @api @FR-007 @T05
  Escenario: Cambiar la descripción de una campaña
    Dado que existe la campaña "La Costa Rota" con la descripción "Piratas y mareas"
    Cuando cambio la descripción de la campaña "La Costa Rota" a "Intriga en el puerto"
    Entonces la respuesta tiene el estado 200
    Y la campaña "La Costa Rota" tiene la descripción "Intriga en el puerto"

  @api @FR-008 @T05
  Escenario: Eliminar una campaña confirmando su nombre
    Dado que existe la campaña "La Costa Rota"
    Y que existe la campaña "Tumbas de Sal"
    Cuando elimino la campaña "La Costa Rota" confirmando "La Costa Rota"
    Entonces la respuesta tiene el estado 204
    Y no existe la carpeta de la campaña "La Costa Rota"
    Cuando consulto la lista de campañas
    Entonces los elementos de la lista están en este orden:
      | Tumbas de Sal |
    Cuando consulto la campaña "La Costa Rota"
    Entonces la respuesta tiene el estado 404

  @api @FR-008 @T05
  Esquema del escenario: Sin confirmar el nombre no se elimina
    Dado que existe la campaña "La Costa Rota"
    Cuando elimino la campaña "La Costa Rota" confirmando "<confirmación>"
    Entonces la respuesta tiene el estado 400
    Y el problema es "deletion-not-confirmed"
    Y existe la base de datos de la campaña "La Costa Rota"
    Cuando consulto la lista de campañas
    Entonces los elementos de la lista están en este orden:
      | La Costa Rota |

    Ejemplos:
      | confirmación  |
      |               |
      | la costa rota |
      | La Costa      |

  @api @FR-008 @T05
  Escenario: Eliminar sin indicar la confirmación no elimina
    Dado que existe la campaña "La Costa Rota"
    Cuando elimino la campaña "La Costa Rota" sin indicar la confirmación
    Entonces la respuesta tiene el estado 400
    Y el problema es "deletion-not-confirmed"
    Y existe la base de datos de la campaña "La Costa Rota"

  @api @FR-008 @FR-009 @T09
  Escenario: La campaña indica cuántos elementos contiene
    Dado que existe la campaña "La Costa Rota"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Brunilda"
    Y que existe la ubicación "Puerto Gris"
    Cuando consulto la campaña "La Costa Rota"
    Entonces la respuesta tiene el estado 200
    Y el campo "contents.npcs" de la respuesta es el número 2
    Y el campo "contents.locations" de la respuesta es el número 1

  @spec-005 @api @FR-026 @T03
  Escenario: La campaña cuenta también sus PJs, activos o no, y sus organizaciones
    Dado que existe la campaña "La Costa Rota"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Lyra" inactivo
    Y que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la organización "Gremio de la Marea"
    Y que existe la organización "Culto del Abismo"
    Cuando consulto la campaña "La Costa Rota"
    Entonces la respuesta tiene el estado 200
    Y el campo "contents.pcs" de la respuesta es el número 2
    Y el campo "contents.npcs" de la respuesta es el número 1
    Y el campo "contents.locations" de la respuesta es el número 1
    Y el campo "contents.organizations" de la respuesta es el número 2

  @spec-005 @ui @FR-026 @T07
  Escenario: El diálogo de eliminar muestra los cuatro recuentos
    Dado que existe la campaña "La Costa Rota" con 1 PJ, 2 PNJs, 1 ubicación y 1 organización
    Cuando pido eliminar la campaña "La Costa Rota" en la lista de campañas
    Entonces veo que contiene 1 PJ, 2 PNJs, 1 ubicación y 1 organización

  @ui @FR-008 @T10
  Escenario: El botón de eliminar se activa al escribir el nombre
    Dado que existe la campaña "La Costa Rota" con 2 PNJs y 1 ubicación
    Cuando pido eliminar la campaña "La Costa Rota" en la lista de campañas
    Entonces veo que contiene 0 PJs, 2 PNJs, 1 ubicación y 0 organizaciones
    Y el botón de eliminar está desactivado
    Cuando escribo "la costa rota" como confirmación
    Entonces el botón de eliminar sigue desactivado
    Cuando escribo "La Costa Rota" como confirmación
    Entonces el botón de eliminar está activado

  @api @FR-009 @T08
  Escenario: Lo creado en una campaña no aparece en otra
    Dado que existe la campaña "La Costa Rota"
    Y que existe el PNJ "Elira"
    Y que existe la campaña "Tumbas de Sal"
    Cuando consulto la lista de PNJs
    Entonces la respuesta es una lista vacía
    Cuando consulto el PNJ "Elira" de la campaña "La Costa Rota" desde la campaña actual
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando paso a la campaña "La Costa Rota"
    Y consulto la lista de PNJs
    Entonces la lista contiene a "Elira"

  @api @FR-009 @T05
  Esquema del escenario: Una campaña desconocida responde con un problema
    Cuando hago una petición "<método>" a "<ruta>" con una campaña desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

    Ejemplos:
      | método | ruta                                         |
      | GET    | /api/campaigns/{campaignId}                  |
      | PATCH  | /api/campaigns/{campaignId}                  |
      | DELETE | /api/campaigns/{campaignId}?confirmName=Algo |
      | POST   | /api/campaigns/{campaignId}/open             |

  @api @FR-007 @T05
  Esquema del escenario: Una campaña con un identificador mal formado no se encuentra
    Cuando hago una petición "<método>" a "<ruta>" con una campaña de identificador mal formado
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

    Ejemplos:
      | método | ruta                                  |
      | GET    | /api/campaigns/{campaignId}           |
      | GET    | /api/campaigns/{campaignId}/search?q=a |

  @spec-006 @api @FR-020 @T03 @pending
  Escenario: La campaña cuenta también su información
    Dado que existe la campaña "La Costa Rota"
    Y que existe la información "Valther vende mapas falsos"
    Y que existe la información "El faro lleva dos noches apagado"
    Y que existe el PNJ "Elira"
    Cuando consulto la campaña "La Costa Rota"
    Entonces la respuesta tiene el estado 200
    Y el campo "contents.information" de la respuesta es el número 2
    Y el campo "contents.npcs" de la respuesta es el número 1
    Cuando elimino la información "El faro lleva dos noches apagado"
    Y consulto la campaña "La Costa Rota"
    Entonces el campo "contents.information" de la respuesta es el número 1

  @spec-006 @ui @FR-020 @T06 @pending
  Escenario: El diálogo de eliminar muestra también la información
    Dado que existe la campaña "La Costa Rota" con 1 PJ, 2 PNJs, 1 ubicación, 1 organización y 3 informaciones
    Cuando pido eliminar la campaña "La Costa Rota" en la lista de campañas
    Entonces veo que contiene 1 PJ, 2 PNJs, 1 ubicación, 1 organización y 3 informaciones
