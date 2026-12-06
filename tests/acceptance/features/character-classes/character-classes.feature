# language: es
#
# Tags: @spec-008 -> specs/008-common-knowledge/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-008
Característica: Clases y oficios
  Para dar a cada personaje el conocimiento que le corresponde por lo que es
  Como DM
  Quiero registrar las clases y oficios de mi campaña y saber quién los tiene

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- La lista y la creación (FR-001) ---

  @api @FR-001 @T03 @pending
  Escenario: Crear una clase u oficio
    Cuando creo la clase u oficio "Pícaro"
    Entonces la respuesta tiene el estado 201
    Y el campo "name" de la respuesta es "Pícaro"
    Y el campo "id" de la respuesta es un UUID versión 7
    Cuando consulto la lista de clases y oficios
    Entonces la lista contiene a "Pícaro"

  @api @FR-001 @T03 @pending
  Escenario: No se repite el nombre de una clase u oficio
    Dado que existe la clase u oficio "Pícaro"
    Cuando creo la clase u oficio "picaro"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Pícaro"
    Cuando consulto la lista de clases y oficios
    Entonces la respuesta tiene 1 elementos

  @api @FR-001 @T03 @pending
  Escenario: No se crea una clase u oficio sin nombre
    Cuando intento crear un elemento de tipo "clase u oficio" con el nombre " "
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "required"
    Cuando consulto la lista de clases y oficios
    Entonces la respuesta es una lista vacía

  @api @FR-001 @T03 @pending
  Escenario: La lista va por orden alfabético sin mirar mayúsculas ni acentos
    Dado que existe la clase u oficio "Pícaro"
    Y que existe la clase u oficio "bardo"
    Y que existe la clase u oficio "Álquimista"
    Y que existe la clase u oficio "Clérigo"
    Cuando consulto la lista de clases y oficios
    Entonces los elementos de la lista están en este orden:
      | Álquimista |
      | bardo      |
      | Clérigo    |
      | Pícaro     |

  @api @FR-001 @FR-002 @T03 @pending
  Escenario: Renombrar una clase u oficio
    Dado que existe la clase u oficio "Pícaro"
    Y que existe la clase u oficio "Bardo"
    Cuando renombro el elemento de tipo "clase u oficio" "Pícaro" como "Ladrón"
    Entonces la respuesta tiene el estado 200
    Y el campo "name" de la respuesta es "Ladrón"
    Cuando renombro el elemento de tipo "clase u oficio" "Ladrón" como "bardo"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"

  @ui @FR-001 @T05 @pending
  Escenario: La sección lista las clases y oficios
    Dado que abro la campaña "La Costa Rota" con las clases u oficios "Pícaro" y "Bardo"
    Cuando voy a la sección "Clases y oficios"
    Entonces veo las clases u oficios "Bardo" y "Pícaro", en ese orden
    Cuando creo la clase u oficio "Alquimista" desde la sección
    Entonces se abre la ficha de "Alquimista"

  # --- La ficha (FR-002) ---

  @api @FR-002 @T04 @pending
  Escenario: La ficha de la clase lista quién la tiene
    Dado que existe la clase u oficio "Pícaro"
    Y que existe el PJ "Borin"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Valther"
    Y que el PJ "Borin" tiene la clase u oficio "Pícaro"
    Y que el PNJ "Elira" tiene la clase u oficio "Pícaro"
    Cuando consulto quién tiene la clase u oficio "Pícaro"
    Entonces la respuesta tiene el estado 200
    Y los elementos de la lista están en este orden:
      | Borin |
      | Elira |
    Y el titular "Borin" es de tipo "PJ"
    Y el titular "Elira" es de tipo "PNJ"
    Cuando consulto la clase u oficio "Pícaro"
    Entonces el campo "description" de la respuesta no existe
    Y el campo "secret" de la respuesta no existe

  # --- Búsqueda, menciones y contenidos (FR-003) ---

  @api @FR-003 @T03 @pending
  Escenario: Buscar una clase u oficio
    Dado que existe la clase u oficio "Pícaro"
    Y que existe el PNJ "Picarón"
    Cuando busco "picaro"
    Entonces los resultados incluyen a "Pícaro"
    Y el resultado "Pícaro" es de tipo "CHARACTER_CLASS"
    Cuando busco "pica" filtrando por los tipos "clase u oficio"
    Entonces los resultados incluyen a "Pícaro"
    Y los resultados no incluyen a "Picarón"

  @api @FR-003 @T03 @pending
  Escenario: Mencionar una clase u oficio
    Dado que existe la clase u oficio "Pícaro"
    Y que existe el PNJ "Valther"
    Cuando sugiero menciones para "pic"
    Entonces los resultados incluyen a "Pícaro"
    Y el resultado "Pícaro" es de tipo "CHARACTER_CLASS"
    Cuando escribo en el campo "descripción" del elemento de tipo "PNJ" "Valther" el texto "Antes fue @[Pícaro]"
    Y consulto dónde se menciona al elemento de tipo "clase u oficio" "Pícaro"
    Entonces la lista de menciones tiene 1 filas
    Y la lista de menciones incluye a "Valther" de tipo "PNJ" en "descripción"

  @api @FR-003 @T03 @pending
  Escenario: Los contenidos de la campaña cuentan las clases y oficios
    Dado que existe la clase u oficio "Pícaro"
    Y que existe la clase u oficio "Bardo"
    Y que existe el PNJ "Elira"
    Cuando consulto la campaña "La Costa Rota"
    Entonces la respuesta tiene el estado 200
    Y el campo "contents.characterClasses" de la respuesta es el número 2
    Y el campo "contents.npcs" de la respuesta es el número 1

  # --- Eliminar (FR-004) ---

  @api @FR-004 @T04 @pending
  Escenario: El resumen de una clase u oficio cuenta quién la tiene y dónde se menciona
    Dado que existe la clase u oficio "Pícaro"
    Y que existe el PJ "Borin"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Valther"
    Y que el PJ "Borin" tiene la clase u oficio "Pícaro"
    Y que el PNJ "Elira" tiene la clase u oficio "Pícaro"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Valther" tiene el texto "Antes fue @[Pícaro]"
    Cuando consulto el impacto de eliminar el elemento de tipo "clase u oficio" "Pícaro"
    Entonces la respuesta tiene el estado 200
    Y el campo "name" de la respuesta es "Pícaro"
    Y el campo "links.roles" de la respuesta es el número 2
    Y el campo "mentionedIn" de la respuesta es el número 1
    Y el campo "commonKnowledgeCopies" de la respuesta es el número 0

  @api @FR-004 @T04 @pending
  Escenario: Eliminar una clase u oficio la quita de los roles
    Dado que existe la clase u oficio "Pícaro"
    Y que existe el PJ "Borin"
    Y que existe el PNJ "Elira"
    Y que el PJ "Borin" tiene la clase u oficio "Pícaro"
    Y que el PNJ "Elira" tiene la clase u oficio "Pícaro"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Ladrona, antes @[Pícaro]"
    Cuando elimino el elemento de tipo "clase u oficio" "Pícaro"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las clases u oficios del PJ "Borin"
    Entonces la respuesta es una lista vacía
    Cuando consulto las clases u oficios del PNJ "Elira"
    Entonces la respuesta es una lista vacía
    Cuando consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta no contiene "entity:"
    Cuando consulto la lista de clases y oficios
    Entonces la respuesta es una lista vacía

  @api @FR-004 @T03 @pending
  Escenario: Eliminar una clase u oficio conserva las copias
    Dado que existe la clase u oficio "Pícaro"
    Y que existe el PJ "Borin"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Pícaro" es "Los ladrones marcan las puertas con un trébol"
    Y que el PJ "Borin" tiene la copia del conocimiento común del elemento de tipo "clase u oficio" "Pícaro"
    Cuando consulto el impacto de eliminar el elemento de tipo "clase u oficio" "Pícaro"
    Entonces el campo "commonKnowledgeCopies" de la respuesta es el número 1
    Cuando elimino el elemento de tipo "clase u oficio" "Pícaro"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el conocimiento común del PJ "Borin"
    Entonces la respuesta tiene el estado 200
    Y la copia del elemento de tipo "clase u oficio" "Pícaro" tiene el texto con menciones "Los ladrones marcan las puertas con un trébol"
    Y la copia del elemento de tipo "clase u oficio" "Pícaro" conserva el nombre "Pícaro" y su fuente ya no existe
    Y la copia del elemento de tipo "clase u oficio" "Pícaro" está al día
