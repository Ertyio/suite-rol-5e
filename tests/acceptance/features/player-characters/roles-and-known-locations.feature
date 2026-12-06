# language: es
#
# Tags: @spec-008 -> specs/008-common-knowledge/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-008
Característica: Roles y ubicaciones conocidas de los PJs
  Para saber qué es cada PJ y qué lugares conoce
  Como DM
  Quiero anotar los roles de un PJ, con sus clases u oficios, y las ubicaciones que conoce

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Roles (FR-005, FR-006) ---

  @api @FR-005 @T04 @pending
  Escenario: Un PJ tiene roles
    Cuando creo el PJ "Borin" con los roles "mercenario; líder del grupo"
    Entonces la respuesta tiene el estado 201
    Y la lista "roles" de la respuesta contiene exactamente "mercenario; líder del grupo"
    Cuando cambio los roles del PJ "Borin" a "mercenario;  Mercenario ;explorador"
    Entonces la respuesta tiene el estado 200
    Y la lista "roles" de la respuesta contiene exactamente "mercenario; explorador"
    Y la lista "roles" de la respuesta tiene 2 elementos
    Cuando consulto el PJ "Borin"
    Entonces la lista "roles" de la respuesta contiene exactamente "mercenario; explorador"

  @api @FR-005 @T04 @pending
  Escenario: Los roles libres se sugieren juntos para PJs y PNJs
    Dado que existe el PJ "Borin" con los roles "mercenario"
    Y que existe el PNJ "Elira" con los roles "mercader"
    Cuando consulto los roles de PJ que empiezan por "mer"
    Entonces los elementos de la respuesta, sin importar el orden, son "mercenario; mercader"
    Cuando consulto los roles que empiezan por "mer"
    Entonces los elementos de la respuesta, sin importar el orden, son "mercenario; mercader"

  @api @FR-005 @T04 @pending
  Escenario: Los roles de un PJ no pasan de 40 caracteres
    Dado que existe el PJ "Borin"
    Cuando cambio los roles del PJ "Borin" a un rol de 41 caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "roles" como "too-long"

  @api @FR-006 @T04 @pending
  Escenario: Añadir una clase u oficio a los roles de un PJ
    Dado que existe el PJ "Borin" con los roles "mercenario"
    Y que existe la clase u oficio "Pícaro"
    Cuando añado la clase u oficio "Pícaro" al PJ "Borin"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las clases u oficios del PJ "Borin"
    Entonces la lista contiene a "Pícaro"
    Cuando consulto el PJ "Borin"
    Entonces la lista "roles" de la respuesta contiene exactamente "mercenario"
    Cuando añado la clase u oficio "Pícaro" al PJ "Borin"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las clases u oficios del PJ "Borin"
    Entonces la respuesta tiene 1 elementos

  @api @FR-006 @T04 @pending
  Escenario: Quitar la clase u oficio de un PJ o de un PNJ solo quita el vínculo
    Dado que existe la clase u oficio "Pícaro"
    Y que existe el PJ "Borin"
    Y que existe el PNJ "Elira"
    Y que el PJ "Borin" tiene la clase u oficio "Pícaro"
    Y que el PNJ "Elira" tiene la clase u oficio "Pícaro"
    Cuando quito la clase u oficio "Pícaro" al PJ "Borin"
    Entonces la respuesta tiene el estado 204
    Cuando quito la clase u oficio "Pícaro" al PNJ "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las clases u oficios del PJ "Borin"
    Entonces la respuesta es una lista vacía
    Cuando consulto las clases u oficios del PNJ "Elira"
    Entonces la respuesta es una lista vacía
    Cuando consulto la lista de clases y oficios
    Entonces la lista contiene a "Pícaro"

  @api @FR-006 @T04 @pending
  Escenario: Un PNJ con una clase u oficio no tiene conocimiento común
    Dado que existe la clase u oficio "Pícaro"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la clase u oficio "Pícaro"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Pícaro" es "Los ladrones marcan las puertas con un trébol"
    Cuando consulto las clases u oficios del PNJ "Elira"
    Entonces la lista contiene a "Pícaro"
    Cuando consulto el conocimiento común del PNJ "Elira" como si fuera un PJ
    Entonces la respuesta tiene el estado 404
    Cuando actualizo el conocimiento común del elemento de tipo "clase u oficio" "Pícaro" para el PNJ "Elira"
    Entonces la respuesta tiene el estado 404

  @ui @FR-006 @T05 @pending
  Escenario: Crear una clase u oficio desde los roles
    Dado que abro la campaña "La Costa Rota" con el PJ "Borin"
    Cuando abro la ficha de "Borin"
    Y escribo "Pícaro" en el campo "Roles"
    Entonces veo la sugerencia "Crear clase u oficio «Pícaro»"
    Cuando elijo "Crear clase u oficio «Pícaro»"
    Entonces veo el chip "Pícaro" con la insignia "Clase u oficio" antes de los roles libres
    Cuando pulso el chip "Pícaro"
    Entonces se abre la ficha de "Pícaro"

  # --- Ubicaciones conocidas (FR-007) ---

  @api @FR-007 @T04 @pending
  Escenario: Un PJ conoce una ubicación
    Dado que existe el PJ "Mira"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Bahía del Faro" dentro de "Puerto Gris"
    Cuando indico que el PJ "Mira" conoce la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 204
    Cuando indico que el PJ "Mira" conoce la ubicación "Bahía del Faro"
    Cuando consulto las ubicaciones conocidas del PJ "Mira"
    Entonces la respuesta tiene el estado 200
    Y la lista de ubicaciones del PJ incluye "Puerto Gris"
    Y la lista de ubicaciones del PJ incluye "Bahía del Faro"
    Cuando indico que el PJ "Mira" conoce la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las ubicaciones conocidas del PJ "Mira"
    Entonces la respuesta tiene 2 elementos
    Cuando quito la ubicación "Puerto Gris" al PJ "Mira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las ubicaciones conocidas del PJ "Mira"
    Entonces la lista de ubicaciones del PJ no incluye "Puerto Gris"
    Y la lista de ubicaciones del PJ incluye "Bahía del Faro"

  @api @FR-007 @T04 @pending
  Escenario: Una ubicación desconocida no se puede añadir a un PJ
    Dado que existe el PJ "Mira"
    Cuando indico que el PJ "Mira" conoce una ubicación desconocida
    Entonces la respuesta tiene el estado 404

  @api @FR-007 @T04 @pending
  Escenario: Buscar un PJ por una ubicación que conoce
    Dado que existe el PJ "Mira"
    Y que existe la ubicación "Puerto Gris"
    Y que el PJ "Mira" frecuenta la ubicación "Puerto Gris"
    Cuando busco "gris"
    Entonces los resultados incluyen a "Mira"
    Y los resultados incluyen a "Puerto Gris"
    Cuando renombro el elemento de tipo "ubicación" "Puerto Gris" como "Cala Azul"
    Y busco "gris"
    Entonces los resultados no incluyen a "Mira"
    Cuando busco "azul"
    Entonces los resultados incluyen a "Mira"

  @api @FR-005 @T04 @pending
  Escenario: Buscar un PJ por sus roles
    Dado que existe el PJ "Borin" con los roles "mercenario"
    Cuando busco "mercenario"
    Entonces los resultados incluyen a "Borin"
