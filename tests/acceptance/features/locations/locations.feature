# language: es
#
# Tags: @spec-004 -> specs/004-campaigns-npcs-locations/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-004
Característica: Ubicaciones
  Para navegar el mundo de lo general a lo concreto y saber dónde está cada lugar
  Como DM
  Quiero crear ubicaciones y colocarlas unas dentro de otras

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-015 @FR-016 @T07
  Escenario: Crear una ubicación sin ubicación superior
    Cuando creo la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 201
    Y el campo "name" de la respuesta es "Puerto Gris"
    Y el campo "id" de la respuesta es un UUID versión 7
    Y la ubicación no tiene ubicación superior
    Y la ruta de la ubicación es "Puerto Gris"
    Y la ubicación no contiene otras ubicaciones
    Cuando consulto el árbol de ubicaciones
    Entonces la raíz del árbol de ubicaciones es, en este orden:
      | Puerto Gris |

  @api @FR-015 @FR-016 @T07
  Escenario: Crear una ubicación dentro de otra y ver su ruta
    Dado que existe la ubicación "Puerto Gris"
    Cuando creo la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Entonces la respuesta tiene el estado 201
    Y la ubicación superior es "Puerto Gris"
    Y la ruta de la ubicación es "Puerto Gris › La Sirena Varada"
    Cuando consulto la ubicación "Puerto Gris"
    Entonces las ubicaciones contenidas son "La Sirena Varada"
    Y la ruta de la ubicación es "Puerto Gris"
    Cuando consulto la ubicación "La Sirena Varada"
    Entonces la ruta de la ubicación es "Puerto Gris › La Sirena Varada"

  @api @FR-016 @T07
  Escenario: La ruta recorre todos los niveles
    Dado que existe la ubicación "Reino de Marea"
    Y que existe la ubicación "Puerto Gris" dentro de "Reino de Marea"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Cuando consulto la ubicación "La Sirena Varada"
    Entonces la ruta de la ubicación es "Reino de Marea › Puerto Gris › La Sirena Varada"

  @api @FR-017 @T07
  Escenario: Mover una ubicación con sus contenidas
    Dado que existe la ubicación "Reino de Marea"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Y que existe la ubicación "Bodega" dentro de "La Sirena Varada"
    Cuando muevo la ubicación "Puerto Gris" dentro de "Reino de Marea"
    Entonces la respuesta tiene el estado 200
    Y la ubicación superior es "Reino de Marea"
    Cuando consulto la ubicación "Bodega"
    Entonces la ruta de la ubicación es "Reino de Marea › Puerto Gris › La Sirena Varada › Bodega"
    Cuando consulto la ubicación "Reino de Marea"
    Entonces las ubicaciones contenidas son "Puerto Gris"

  @api @FR-017 @T07
  Escenario: Mover una ubicación a la raíz
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Y que existe la ubicación "Bodega" dentro de "La Sirena Varada"
    Cuando muevo la ubicación "La Sirena Varada" a la raíz
    Entonces la respuesta tiene el estado 200
    Y la ubicación no tiene ubicación superior
    Cuando consulto la ubicación "Bodega"
    Entonces la ruta de la ubicación es "La Sirena Varada › Bodega"
    Cuando consulto la ubicación "Puerto Gris"
    Entonces la ubicación no contiene otras ubicaciones

  @ui @FR-017 @T12
  Escenario: Mover una ubicación arrastrándola en el árbol
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Reino de Marea"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Cuando abro la lista de ubicaciones
    Y arrastro "Puerto Gris" sobre "Reino de Marea" en el árbol
    Entonces "Puerto Gris" aparece dentro de "Reino de Marea" en el árbol
    Y su ruta en la ficha es "Reino de Marea › Puerto Gris"
    Cuando arrastro "Puerto Gris" al área de la raíz del árbol
    Entonces "Puerto Gris" vuelve a la raíz del árbol

  @api @FR-018 @T07
  Escenario: Completar una ubicación con descripción y tipos
    Dado que existe la ubicación "Puerto Gris"
    Cuando completo la ubicación "Puerto Gris" con la descripción "Puerto de pescadores y contrabandistas" y los tipos "ciudad; puerto "
    Entonces la respuesta tiene el estado 200
    Cuando consulto la ubicación "Puerto Gris"
    Entonces el campo "description" de la respuesta es "Puerto de pescadores y contrabandistas"
    Y la lista "types" de la respuesta contiene exactamente "ciudad; puerto"

  @api @FR-018 @T07
  Escenario: Los tipos repetidos se guardan una sola vez
    Dado que existe la ubicación "Puerto Gris"
    Cuando completo la ubicación "Puerto Gris" con la descripción "Puerto" y los tipos "ciudad;  Ciudad ;ciudad"
    Entonces la respuesta tiene el estado 200
    Y la lista "types" de la respuesta tiene 1 elementos

  @api @FR-018 @T07
  Escenario: Sugerencias de tipos de ubicación
    Dado que existe la ubicación "Puerto Gris" con los tipos "ciudad; puerto"
    Y que existe la ubicación "La Sirena Varada" con los tipos "taberna"
    Cuando consulto los tipos de ubicación que empiezan por "t"
    Entonces la respuesta tiene el estado 200
    Y los elementos de la respuesta, sin importar el orden, son "taberna"
    Cuando consulto los tipos de ubicación que empiezan por "CIU"
    Entonces los elementos de la respuesta, sin importar el orden, son "ciudad"
    Cuando consulto los tipos de ubicación que empiezan por "z"
    Entonces la respuesta es una lista vacía

  @api @FR-018 @T07
  Escenario: Un tipo nuevo se acepta aunque no se haya usado
    Dado que existe la ubicación "Puerto Gris" con los tipos "ciudad"
    Cuando creo la ubicación "Faro del Cuervo" con los tipos "atalaya"
    Entonces la respuesta tiene el estado 201
    Y la lista "types" de la respuesta contiene exactamente "atalaya"

  @api @FR-019 @T07
  Escenario: Una ubicación no puede quedar dentro de sí misma
    Dado que existe la ubicación "Puerto Gris"
    Cuando muevo la ubicación "Puerto Gris" dentro de sí misma
    Entonces la respuesta tiene el estado 409
    Y el problema es "location-cycle"
    Cuando consulto la ubicación "Puerto Gris"
    Entonces la ubicación no tiene ubicación superior

  @api @FR-019 @T07
  Escenario: Ni dentro de una de sus contenidas
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Y que existe la ubicación "Bodega" dentro de "La Sirena Varada"
    Cuando muevo la ubicación "Puerto Gris" dentro de "Bodega"
    Entonces la respuesta tiene el estado 409
    Y el problema es "location-cycle"
    Cuando muevo la ubicación "Puerto Gris" dentro de "La Sirena Varada"
    Entonces la respuesta tiene el estado 409
    Y el problema es "location-cycle"
    Cuando consulto la ubicación "Bodega"
    Entonces la ruta de la ubicación es "Puerto Gris › La Sirena Varada › Bodega"
    Cuando consulto la ubicación "Puerto Gris"
    Entonces la ubicación no tiene ubicación superior

  @api @FR-020 @T07
  Escenario: El árbol ordena cada nivel sin distinguir mayúsculas ni tildes
    Dado que existe la ubicación "Zafiro"
    Y que existe la ubicación "bahía del Faro"
    Y que existe la ubicación "Ágora"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "tienda" dentro de "Puerto Gris"
    Y que existe la ubicación "Muelle" dentro de "Puerto Gris"
    Y que existe la ubicación "Árbol Seco" dentro de "Puerto Gris"
    Cuando consulto el árbol de ubicaciones
    Entonces la raíz del árbol de ubicaciones es, en este orden:
      | Ágora          |
      | bahía del Faro |
      | Puerto Gris    |
      | Zafiro         |
    Y la ubicación "Puerto Gris" del árbol contiene, en este orden:
      | Árbol Seco |
      | Muelle     |
      | tienda     |

  @ui @FR-020 @T12
  Escenario: Desplegar y plegar el árbol de ubicaciones
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Cuando abro la lista de ubicaciones
    Entonces veo "Puerto Gris" plegada en el árbol
    Y no veo "La Sirena Varada"
    Cuando despliego "Puerto Gris" con el teclado
    Entonces veo "La Sirena Varada" dentro de "Puerto Gris"
    Cuando pliego "Puerto Gris" con el teclado
    Entonces no veo "La Sirena Varada"

  @ui @FR-027 @T12
  Escenario: Un cambio en la ficha de la ubicación se guarda al salir del campo
    Dado que existe la ubicación "Puerto Gris"
    Cuando abro la ficha de la ubicación "Puerto Gris", escribo "Puerto pesquero" en la descripción y salgo del campo
    Entonces se indica que se ha guardado, sin pulsar ningún botón
    Y al recargar la página la descripción de la ubicación "Puerto Gris" es "Puerto pesquero"

  @api @FR-013 @T07
  Escenario: Ubicación con el mismo nombre
    Dado que existe la ubicación "Puerto Gris"
    Cuando creo la ubicación "puerto gris"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Puerto Gris"
    Cuando consulto el árbol de ubicaciones
    Entonces la respuesta tiene 1 elementos

  @api @FR-013 @FR-014 @T07
  Escenario: Dos ubicaciones con el mismo nombre se distinguen con un distintivo
    Dado que existe la ubicación "Puerto Gris"
    Cuando creo la ubicación "Puerto Gris" con el distintivo "de la costa norte"
    Entonces la respuesta tiene el estado 201
    Cuando creo la ubicación "Puerto Gris" con el distintivo "de la costa norte"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Puerto Gris (de la costa norte)"
    Cuando consulto el árbol de ubicaciones
    Entonces la raíz del árbol de ubicaciones es, en este orden:
      | Puerto Gris                     |
      | Puerto Gris (de la costa norte) |

  @api @FR-014 @T07
  Escenario: El distintivo se muestra en la ruta
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Puerto Gris" con el distintivo "de la costa norte"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris (de la costa norte)"
    Cuando consulto la ubicación "La Sirena Varada"
    Entonces la ruta de la ubicación es "Puerto Gris (de la costa norte) › La Sirena Varada"

  @api @FR-013 @T07
  Escenario: Renombrar una ubicación con el nombre de otra se rechaza
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Bahía del Faro"
    Cuando renombro la ubicación "Bahía del Faro" como "PUERTO GRIS"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Puerto Gris"

  @api @FR-013 @T08
  Escenario: Un PNJ y una ubicación pueden llamarse igual
    Dado que existe la ubicación "Puerto Gris"
    Cuando creo el PNJ "Puerto Gris"
    Entonces la respuesta tiene el estado 201

  @api @FR-002 @T07
  Escenario: No se crea una ubicación sin nombre
    Cuando intento crear un elemento de tipo "ubicación" con el nombre ""
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "required"
    Cuando consulto el árbol de ubicaciones
    Entonces la respuesta es una lista vacía

  @api @FR-002 @T07
  Esquema del escenario: Un campo de ubicación demasiado largo se rechaza
    Cuando intento crear una ubicación con el campo "<campo>" de <longitud> caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "<campo>" como "too-long"
    Cuando consulto el árbol de ubicaciones
    Entonces la respuesta es una lista vacía

    Ejemplos:
      | campo         | longitud |
      | name          | 121      |
      | disambiguator | 61       |
      | description   | 10001    |
      | types         | 41       |

  @api @FR-009 @T07
  Esquema del escenario: Las ubicaciones de una campaña desconocida responden con un problema
    Cuando hago una petición "<método>" a "<ruta>" con una campaña desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

    Ejemplos:
      | método | ruta                                             |
      | GET    | /api/campaigns/{campaignId}/locations            |
      | POST   | /api/campaigns/{campaignId}/locations            |
      | GET    | /api/campaigns/{campaignId}/location-types?prefix=a |

  @api @FR-009 @T07
  Escenario: Una ubicación desconocida responde con un problema
    Cuando consulto una ubicación desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-009 @T07
  Esquema del escenario: Una ubicación con un identificador mal formado no se encuentra
    Cuando hago una petición "<método>" a "<ruta>" con una ubicación de identificador mal formado
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

    Ejemplos:
      | método | ruta                                                |
      | GET    | /api/campaigns/{campaignId}/locations/{locationId}  |
      | PATCH  | /api/campaigns/{campaignId}/locations/{locationId}  |

  @api @FR-009 @T07
  Escenario: Las ubicaciones de una campaña no aparecen en otra
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la campaña "Tumbas de Sal"
    Cuando consulto el árbol de ubicaciones
    Entonces la respuesta es una lista vacía

  # --- Spec 011: los PJs que conocen una ubicación y añadir PNJs y PJs existentes desde ella ---

  @spec-011 @api @FR-010 @T01 @pending
  Escenario: Los PJs que conocen una ubicación
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Bahía del Faro"
    Y que existe el PJ "Mira" inactivo
    Y que existe el PJ "Kael"
    Y que existe el PJ "Borin"
    Y que existe el PNJ "Elira"
    Y que el PJ "Mira" frecuenta la ubicación "Puerto Gris"
    Y que el PJ "Kael" frecuenta la ubicación "Puerto Gris"
    Y que el PJ "Borin" frecuenta la ubicación "Bahía del Faro"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando consulto los PJs de la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 200
    Y los PJs de la lista están, en este orden:
      | Kael — Puerto Gris |
      | Mira — Puerto Gris |
    Y el PJ "Mira" figura como inactivo en la lista de la ubicación
    Y la lista no incluye al PJ "Borin"
    Y la lista no incluye al PJ "Elira"

  @spec-011 @api @FR-010 @T01 @pending
  Escenario: Incluir contenidas también lista los PJs
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "La Sirena Varada" dentro de "Puerto Gris"
    Y que existe la ubicación "Bodega" dentro de "La Sirena Varada"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Y que existe la ubicación "Bahía del Faro"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que existe el PJ "Borin"
    Y que el PJ "Kael" frecuenta la ubicación "Puerto Gris"
    Y que el PJ "Mira" frecuenta la ubicación "Bodega"
    Y que el PJ "Mira" frecuenta la ubicación "Faro"
    Y que el PJ "Borin" frecuenta la ubicación "Bahía del Faro"
    Cuando consulto los PJs de la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene 1 elementos
    Y la lista incluye al PJ "Kael" en la ubicación "Puerto Gris"
    Y la lista no incluye al PJ "Mira"
    Cuando consulto los PJs de la ubicación "Puerto Gris" incluyendo las contenidas
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene 3 elementos
    Y la lista incluye al PJ "Kael" en la ubicación "Puerto Gris"
    Y la lista incluye al PJ "Mira" en la ubicación "Bodega" con la ruta relativa "La Sirena Varada › Bodega"
    Y la lista incluye al PJ "Mira" en la ubicación "Faro" con la ruta relativa "Faro"
    Y la lista no incluye al PJ "Borin"

  @spec-011 @api @FR-011 @T01 @pending
  Escenario: Añadir un PNJ existente a una ubicación
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Varo"
    Cuando indico que el PNJ "Varo" frecuenta la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la lista incluye al PNJ "Varo" en la ubicación "Puerto Gris"
    Y la respuesta tiene 1 elementos
    Cuando consulto los PJs de la ubicación "Puerto Gris"
    Entonces la respuesta es una lista vacía
    Cuando consulto las ubicaciones que frecuenta el PNJ "Varo"
    Entonces la lista de ubicaciones del PNJ incluye "Puerto Gris" con la ruta "Puerto Gris"
    Cuando indico que el PNJ "Varo" frecuenta la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la respuesta tiene 1 elementos

  @spec-011 @api @FR-011 @T01 @pending
  Escenario: Añadir un PJ existente a una ubicación
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PJ "Kael"
    Y que el conocimiento común del elemento de tipo "ubicación" "Puerto Gris" es "Todos saben que el faro lleva años apagado"
    Cuando indico que el PJ "Kael" conoce la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los PJs de la ubicación "Puerto Gris"
    Entonces la lista incluye al PJ "Kael" en la ubicación "Puerto Gris"
    Y la respuesta tiene 1 elementos
    Cuando consulto las ubicaciones conocidas del PJ "Kael"
    Entonces la lista de ubicaciones del PJ incluye "Puerto Gris"
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la respuesta es una lista vacía
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la fuente del elemento de tipo "ubicación" "Puerto Gris" figura como "Sin copia"
    Cuando indico que el PJ "Kael" conoce la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los PJs de la ubicación "Puerto Gris"
    Entonces la respuesta tiene 1 elementos

  @spec-011 @api @FR-011 @T01 @pending
  Escenario: Quitar un PJ desde la ubicación
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PJ "Kael"
    Y que existe el PNJ "Varo"
    Y que el PJ "Kael" frecuenta la ubicación "Puerto Gris"
    Y que el PNJ "Varo" frecuenta la ubicación "Puerto Gris"
    Y que el conocimiento común del elemento de tipo "ubicación" "Puerto Gris" es "Todos saben que el faro lleva años apagado"
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "ubicación" "Puerto Gris"
    Cuando quito la ubicación "Puerto Gris" al PJ "Kael"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los PJs de la ubicación "Puerto Gris"
    Entonces la respuesta es una lista vacía
    Cuando consulto las ubicaciones conocidas del PJ "Kael"
    Entonces la lista de ubicaciones del PJ no incluye "Puerto Gris"
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "ubicación" "Puerto Gris" está al día
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la lista incluye al PNJ "Varo" en la ubicación "Puerto Gris"

  @spec-011 @ui @FR-011 @T03 @pending
  Escenario: El selector no ofrece los ya vinculados
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la organización "Gremio"
    Y que existen los PNJs "Elira" y "Varo"
    Y que existen los PJs "Kael" y "Mira"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que el PJ "Kael" frecuenta la ubicación "Puerto Gris"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Puerto Gris"
    Entonces "PNJs que la frecuentan" muestra "Elira" y los botones "Añadir…" y "Crear PNJ aquí"
    Cuando pulso "Añadir…" en "PNJs que la frecuentan"
    Entonces el selector ofrece "Varo (PNJ)" y "Mira (PJ)"
    Y el selector no ofrece "Elira (PNJ)", "Kael (PJ)" ni "Gremio"
    Cuando elijo "Mira (PJ)"
    Entonces "PJs que la conocen" muestra "Kael" y "Mira"
    Y la fila "Mira" de "PJs que la conocen" no tiene el botón de conocimiento común
    Cuando pulso "Añadir…" en "PNJs que la frecuentan"
    Entonces el selector ofrece "Varo (PNJ)"
    Y el selector no ofrece "Mira (PJ)"
