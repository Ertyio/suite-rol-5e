# language: es
#
# Tags: @spec-005 -> specs/005-world-entities/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-005
Característica: Organizaciones
  Para registrar los gremios, cultos y casas que cruzan mi mundo
  Como DM
  Quiero crear una organización solo con su nombre y completarla después

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-012 @T03 @pending
  Escenario: Crear una organización solo con su nombre
    Cuando creo la organización "Gremio de la Marea"
    Entonces la respuesta tiene el estado 201
    Y el campo "name" de la respuesta es "Gremio de la Marea"
    Y el campo "id" de la respuesta es un UUID versión 7
    Y el campo "description" de la respuesta no existe
    Y el campo "secret" de la respuesta no existe
    Y la lista "types" de la respuesta está vacía
    Cuando consulto la lista de organizaciones
    Entonces la lista contiene a "Gremio de la Marea"

  @api @FR-012 @T03 @pending
  Escenario: Completar la ficha de una organización
    Dado que existe la organización "Gremio de la Marea"
    Cuando completo la organización "Gremio de la Marea" con la descripción "Comerciantes del puerto" y los tipos "gremio; comercio ;Gremio;gremio "
    Entonces la respuesta tiene el estado 200
    Cuando consulto la organización "Gremio de la Marea"
    Entonces el campo "description" de la respuesta es "Comerciantes del puerto"
    Y la lista "types" de la respuesta contiene exactamente "gremio; comercio"
    Y la lista "types" de la respuesta tiene 2 elementos

  @api @FR-012 @T03 @pending
  Escenario: Sugerencias de tipos de organización
    Dado que existe la organización "Gremio de la Marea" con los tipos "gremio; comercio"
    Y que existe la organización "Culto del Abismo" con los tipos "culto; comercio"
    Cuando consulto los tipos de organización que empiezan por "c"
    Entonces la respuesta tiene el estado 200
    Y los elementos de la respuesta, sin importar el orden, son "comercio; culto"
    Cuando consulto los tipos de organización que empiezan por "GRE"
    Entonces los elementos de la respuesta, sin importar el orden, son "gremio"
    Cuando consulto los tipos de organización que empiezan por "z"
    Entonces la respuesta es una lista vacía

  @api @FR-012 @T03 @pending
  Escenario: Un tipo nuevo se acepta aunque no se haya usado
    Dado que existe la organización "Gremio de la Marea" con los tipos "gremio"
    Cuando creo la organización "Casa Vance" con los tipos "casa noble"
    Entonces la respuesta tiene el estado 201
    Y la lista "types" de la respuesta contiene exactamente "casa noble"

  @api @FR-012 @T03 @pending
  Escenario: Organización con el mismo nombre
    Dado que existe la organización "Gremio de la Marea"
    Cuando creo la organización "Gremio de la Marea"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-name"
    Y el problema lista como coincidencia a "Gremio de la Marea"
    Cuando creo la organización "Gremio de la Marea" con el distintivo "de Ventormenta"
    Entonces la respuesta tiene el estado 201
    Y el campo "disambiguator" de la respuesta es "de Ventormenta"
    Cuando consulto la lista de organizaciones
    Entonces la lista contiene a "Gremio de la Marea"
    Y la lista contiene a "Gremio de la Marea (de Ventormenta)"
    Y la respuesta tiene 2 elementos

  @api @FR-012 @T03 @pending
  Escenario: La lista de organizaciones va en orden alfabético sin distinguir mayúsculas ni tildes
    Dado que existe la organización "Zafiro Negro"
    Y que existe la organización "culto del Abismo"
    Y que existe la organización "Ángeles de Hierro"
    Y que existe la organización "Casa Vance"
    Cuando consulto la lista de organizaciones
    Entonces los elementos de la lista están en este orden:
      | Ángeles de Hierro |
      | Casa Vance        |
      | culto del Abismo  |
      | Zafiro Negro      |

  @api @FR-012 @T03 @pending
  Escenario: No se crea una organización sin nombre
    Cuando intento crear un elemento de tipo "organización" con el nombre ""
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "required"
    Cuando consulto la lista de organizaciones
    Entonces la respuesta es una lista vacía

  @api @FR-012 @T03 @pending
  Esquema del escenario: Un campo demasiado largo se rechaza
    Cuando intento crear una organización con el campo "<campo>" de <longitud> caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "<campo>" como "too-long"

    Ejemplos:
      | campo         | longitud |
      | name          | 121      |
      | disambiguator | 61       |
      | description   | 10001    |
      | types         | 41       |

  @api @FR-012 @T03 @pending
  Escenario: Consultar una organización desconocida responde con un problema
    Cuando consulto una organización desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
