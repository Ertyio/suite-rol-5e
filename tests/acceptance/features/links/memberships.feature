# language: es
#
# Tags: @spec-005 -> specs/005-world-entities/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-005
Característica: Miembros de una organización y dónde opera
  Para saber quién pertenece a cada organización y en qué lugares actúa
  Como DM
  Quiero vincular PNJs, PJs y ubicaciones con una organización desde cualquiera de los dos lados

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"
    Y que existe la organización "Gremio de la Marea"

  @api @FR-014 @T05
  Escenario: Añadir un PNJ como miembro
    Dado que existe el PNJ "Elira"
    Cuando añado al PNJ "Elira" como miembro de la organización "Gremio de la Marea"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces la lista de miembros incluye al PNJ "Elira"
    Cuando consulto las organizaciones del PNJ "Elira"
    Entonces la lista de organizaciones incluye a "Gremio de la Marea"

  @api @FR-014 @T05
  Escenario: Añadir un PJ como miembro
    Dado que existe el PJ "Kael"
    Cuando añado al PJ "Kael" como miembro de la organización "Gremio de la Marea"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces la lista de miembros incluye al PJ "Kael"
    Cuando consulto las organizaciones del PJ "Kael"
    Entonces la lista de organizaciones incluye a "Gremio de la Marea"

  @api @FR-014 @T05
  Escenario: Hacerse miembro desde la ficha del PNJ
    Dado que existe el PNJ "Elira"
    Cuando añado la organización "Gremio de la Marea" al PNJ "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces la lista de miembros incluye al PNJ "Elira"

  @api @FR-014 @T05
  Escenario: Hacerse miembro desde la ficha del PJ
    Dado que existe el PJ "Kael"
    Cuando añado la organización "Gremio de la Marea" al PJ "Kael"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces la lista de miembros incluye al PJ "Kael"

  @api @FR-014 @T05
  Escenario: Añadir otra vez al mismo miembro no duplica el vínculo
    Dado que existe el PNJ "Elira"
    Y que el PNJ "Elira" es miembro de la organización "Gremio de la Marea"
    Cuando añado al PNJ "Elira" como miembro de la organización "Gremio de la Marea"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces la respuesta tiene 1 elementos
    Cuando consulto las organizaciones del PNJ "Elira"
    Entonces la respuesta tiene 1 elementos

  @api @FR-014 @T05
  Escenario: Quitar un miembro
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que el PNJ "Elira" es miembro de la organización "Gremio de la Marea"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Cuando quito al PNJ "Elira" de la organización "Gremio de la Marea"
    Entonces la respuesta tiene el estado 204
    Cuando quito al PJ "Kael" de la organización "Gremio de la Marea"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces la respuesta es una lista vacía
    Cuando consulto las organizaciones del PNJ "Elira"
    Entonces la respuesta es una lista vacía
    Cuando consulto las organizaciones del PJ "Kael"
    Entonces la respuesta es una lista vacía

  @api @FR-014 @T05
  Escenario: Quitar a quien no es miembro no falla
    Dado que existe el PNJ "Elira"
    Cuando quito al PNJ "Elira" de la organización "Gremio de la Marea"
    Entonces la respuesta tiene el estado 204

  @api @FR-014 @T05
  Escenario: No se puede añadir un miembro desconocido ni una ubicación
    Dado que existe la ubicación "Puerto Gris"
    Cuando añado a un PNJ desconocido como miembro de la organización "Gremio de la Marea"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando añado la ubicación "Puerto Gris" como miembro de la organización "Gremio de la Marea"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-013 @T05
  Escenario: Los miembros van primero los PNJs y luego los PJs
    Dado que existe el PNJ "Zoe"
    Y que existe el PNJ "Brunilda"
    Y que existe el PJ "Marta"
    Y que existe el PJ "Kael"
    Y que el PNJ "Zoe" es miembro de la organización "Gremio de la Marea"
    Y que el PNJ "Brunilda" es miembro de la organización "Gremio de la Marea"
    Y que el PJ "Marta" es miembro de la organización "Gremio de la Marea"
    Y que el PJ "Kael" es miembro de la organización "Gremio de la Marea"
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces los miembros están en este orden:
      | Brunilda |
      | Zoe      |
      | Kael     |
      | Marta    |

  @api @FR-005 @T05
  Escenario: Los PJs inactivos se marcan al elegir miembros
    Dado que existe el PJ "Ágata" inactivo
    Y que existe el PJ "Zoe"
    Y que existe el PJ "Bruno"
    Y que el PJ "Ágata" es miembro de la organización "Gremio de la Marea"
    Y que el PJ "Zoe" es miembro de la organización "Gremio de la Marea"
    Y que el PJ "Bruno" es miembro de la organización "Gremio de la Marea"
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces los miembros están en este orden:
      | Bruno |
      | Zoe   |
      | Ágata |
    Y el miembro "Ágata" figura como inactivo
    Y el miembro "Zoe" no figura como inactivo

  @api @FR-004 @FR-024 @T05
  Escenario: La ficha del PJ muestra sus organizaciones sin su parte secreta
    Dado que existe el PJ "Kael"
    Y que existe la organización "Culto del Abismo" con los tipos "culto" y la descripción "Adoran lo que duerme bajo el mar"
    Y que el elemento de tipo "organización" "Culto del Abismo" tiene la parte secreta "Su líder es el alcalde"
    Y que el PJ "Kael" es miembro de la organización "Culto del Abismo"
    Cuando consulto las organizaciones del PJ "Kael"
    Entonces la organización "Culto del Abismo" de la lista tiene los tipos "culto" y la descripción "Adoran lo que duerme bajo el mar"
    Y la respuesta no contiene el texto "Su líder es el alcalde"

  @api @FR-015 @T05
  Escenario: Indicar dónde opera una organización
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Muelle Viejo" dentro de "Puerto Gris"
    Cuando indico que la organización "Gremio de la Marea" opera en la ubicación "Muelle Viejo"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las ubicaciones donde opera la organización "Gremio de la Marea"
    Entonces la lista de ubicaciones de la organización incluye "Muelle Viejo" con la ruta "Puerto Gris › Muelle Viejo"
    Cuando consulto las organizaciones de la ubicación "Muelle Viejo"
    Entonces la lista incluye a la organización "Gremio de la Marea" en la ubicación "Muelle Viejo"

  @api @FR-015 @T05
  Escenario: Indicar dónde opera otra vez no duplica el vínculo
    Dado que existe la ubicación "Puerto Gris"
    Y que la organización "Gremio de la Marea" opera en la ubicación "Puerto Gris"
    Cuando indico que la organización "Gremio de la Marea" opera en la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las ubicaciones donde opera la organización "Gremio de la Marea"
    Entonces la respuesta tiene 1 elementos
    Cuando consulto las organizaciones de la ubicación "Puerto Gris"
    Entonces la respuesta tiene 1 elementos

  @api @FR-015 @T05
  Escenario: Quitar una ubicación donde opera
    Dado que existe la ubicación "Puerto Gris"
    Y que la organización "Gremio de la Marea" opera en la ubicación "Puerto Gris"
    Cuando quito la ubicación "Puerto Gris" a la organización "Gremio de la Marea"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las ubicaciones donde opera la organización "Gremio de la Marea"
    Entonces la respuesta es una lista vacía
    Cuando consulto las organizaciones de la ubicación "Puerto Gris"
    Entonces la respuesta es una lista vacía

  @api @FR-015 @T05
  Escenario: Una organización desconocida no puede operar en una ubicación
    Dado que existe la ubicación "Puerto Gris"
    Cuando indico que una organización desconocida opera en la ubicación "Puerto Gris"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-015 @T05
  Escenario: Ver las organizaciones de las ubicaciones contenidas
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Muelle Viejo" dentro de "Puerto Gris"
    Y que existe la ubicación "Almacén 3" dentro de "Muelle Viejo"
    Y que existe la organización "Culto del Abismo"
    Y que la organización "Gremio de la Marea" opera en la ubicación "Puerto Gris"
    Y que la organización "Gremio de la Marea" opera en la ubicación "Almacén 3"
    Y que la organización "Culto del Abismo" opera en la ubicación "Muelle Viejo"
    Cuando consulto las organizaciones de la ubicación "Puerto Gris"
    Entonces la respuesta tiene 1 elementos
    Y la lista incluye a la organización "Gremio de la Marea" en la ubicación "Puerto Gris"
    Y la lista no incluye a la organización "Culto del Abismo"
    Cuando consulto las organizaciones de la ubicación "Puerto Gris" incluyendo las contenidas
    Entonces la respuesta tiene 3 elementos
    Y la lista incluye a la organización "Gremio de la Marea" en la ubicación "Puerto Gris"
    Y la lista incluye a la organización "Culto del Abismo" en la ubicación "Muelle Viejo" con la ruta relativa "Muelle Viejo"
    Y la lista incluye a la organización "Gremio de la Marea" en la ubicación "Almacén 3" con la ruta relativa "Muelle Viejo › Almacén 3"

  @ui @FR-016 @T07
  Escenario: Añadir un miembro con el selector buscable
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Lyra" inactivo
    Cuando abro la ficha de la organización "Gremio de la Marea"
    Y pulso "Añadir miembro" y escribo "eli" con el teclado
    Entonces veo a "Elira" entre las opciones y no veo a los ya añadidos
    Cuando elijo "Elira" con el teclado
    Entonces la ficha muestra a "Elira" entre los miembros con un enlace a su ficha
    Cuando pulso "Añadir miembro" y escribo "l"
    Entonces veo primero a "Kael" y después a "Lyra" marcada como "Inactivo"
    Cuando quito a "Elira" con el botón "×"
    Entonces la ficha ya no muestra a "Elira"

  @ui @FR-027 @T08 @pending
  Escenario: Crear un miembro nuevo desde el selector
    Cuando abro la ficha de la organización "Gremio de la Marea"
    Y pulso "Añadir miembro" y escribo "Brunilda"
    Entonces veo las opciones "Crear PNJ «Brunilda»" y "Crear PJ «Brunilda»"
    Cuando elijo "Crear PNJ «Brunilda»"
    Entonces se abre el diálogo "Nuevo PNJ" con el nombre "Brunilda"
    Cuando lo guardo
    Entonces la ficha muestra a "Brunilda" entre los miembros con un enlace a su ficha
    Y sigo en la ficha de la organización "Gremio de la Marea"

  @ui @FR-027 @T08 @pending
  Escenario: Crear una organización nueva desde la ficha de un PNJ
    Dado que existe el PNJ "Elira"
    Cuando abro la ficha del PNJ "Elira"
    Y pulso "Añadir organización" y escribo "Hermandad del Faro"
    Y elijo "Crear organización «Hermandad del Faro»" y guardo el diálogo
    Entonces el bloque "Organizaciones" de "Elira" muestra "Hermandad del Faro"
    Y la organización "Hermandad del Faro" existe

  @ui @FR-027 @T08 @pending
  Escenario: Crear una ubicación nueva donde opera la organización
    Cuando abro la ficha de la organización "Gremio de la Marea"
    Y pulso "Añadir ubicación" y escribo "Muelle Viejo"
    Y elijo "Crear ubicación «Muelle Viejo»" y guardo el diálogo
    Entonces "Muelle Viejo" aparece donde opera la organización

  @ui @FR-027 @T08 @pending
  Escenario: Un nombre repetido al crear desde el selector pide distintivo
    Dado que existe el PNJ "Elira"
    Cuando abro la ficha de la organización "Gremio de la Marea"
    Y pulso "Añadir miembro" y escribo "Elira"
    Y elijo "Crear PNJ «Elira»"
    Y guardo el diálogo
    Entonces se me avisa de que ya existe un PNJ "Elira" y se me pide un distintivo
