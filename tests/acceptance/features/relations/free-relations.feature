# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-009 -> specs/009-free-relations/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-009
Característica: Relaciones libres
  Para relacionar dos entidades cualesquiera con una etiqueta y mirar todas las relaciones juntas
  Como DM
  Quiero crear, enriquecer, filtrar, invertir, destacar y eliminar relaciones libres en la sección Relaciones

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"

  # --- Crear (FR-001) ---

  @api @FR-001 @FR-004 @FR-005 @T03
  Escenario: Crear una relación libre con solo la etiqueta
    Cuando creo la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Entonces la respuesta tiene el estado 201
    Y el campo "id" de la respuesta es un UUID versión 7
    Y el campo "label" de la respuesta es "hermana de"
    Y el campo "source.name" de la respuesta es "Elira"
    Y el campo "target.name" de la respuesta es "Varo"
    Y el campo "inverseLabel" de la respuesta no existe
    Y la lista "categories" de la respuesta está vacía
    Y la vigencia de la respuesta es "Sin indicar"
    Y el campo "draft" de la respuesta es "false"
    Y el campo "highlighted" de la respuesta es "false"

  @api @FR-001 @T03
  Escenario: Relacionar dos informaciones
    Dado que existe la información "El faro lleva años apagado"
    Y que existe la información "El farero desapareció hace diez años"
    Cuando creo la relación libre de "información: El faro lleva años apagado" hacia "información: El farero desapareció hace diez años" con la etiqueta "explica a"
    Entonces la respuesta tiene el estado 201
    Y el campo "source.type" de la respuesta es "INFORMATION"
    Y el campo "target.type" de la respuesta es "INFORMATION"

  @api @FR-001 @T03
  Escenario: Relacionar un PJ con una clase u oficio
    Dado que existe el PJ "Kael"
    Y que existe la clase u oficio "Pícaro"
    Cuando creo la relación libre de "PJ: Kael" hacia "clase u oficio: Pícaro" con la etiqueta "admira a los"
    Entonces la respuesta tiene el estado 201
    Y el campo "source.type" de la respuesta es "PC"
    Y el campo "target.type" de la respuesta es "CHARACTER_CLASS"

  @api @FR-001 @T03
  Escenario: Relacionar entidades de cualquier tipo
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la organización "Gremio de la Marea"
    Cuando creo la relación libre de "organización: Gremio de la Marea" hacia "ubicación: Puerto Gris" con la etiqueta "controla"
    Entonces la respuesta tiene el estado 201
    Cuando creo la relación libre de "ubicación: Puerto Gris" hacia "PNJ: Elira" con la etiqueta "vio nacer a"
    Entonces la respuesta tiene el estado 201

  @api @FR-001 @T03
  Escenario: Una relación con un extremo desconocido se rechaza
    Cuando creo una relación libre de un elemento desconocido hacia "PNJ: Varo" con la etiqueta "hermana de"
    Entonces la respuesta tiene el estado 404

  @api @FR-001 @T03
  Escenario: Una relación no cruza campañas
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Y que existe la campaña "Otra Costa"
    Cuando consulto las relaciones libres
    Entonces la respuesta es una lista vacía

  # --- Rechazos (FR-002, FR-003) ---

  @api @FR-002 @T03
  Escenario: Una entidad no se relaciona consigo misma
    Cuando creo la relación libre de "PNJ: Elira" hacia "PNJ: Elira" con la etiqueta "hermana de"
    Entonces la respuesta tiene el estado 400
    Y el problema es "same-entity"

  @api @FR-002 @T03
  Escenario: No se repite la misma relación
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Cuando creo la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-relation"

  @api @FR-002 @T03
  Escenario: Se repite aunque cambien las mayúsculas y los acentos
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "Protegé a"
    Cuando creo la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "PROTEGE A"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-relation"

  @api @FR-002 @T03
  Escenario: Dos relaciones distintas entre el mismo par
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Cuando creo la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "debe dinero a"
    Entonces la respuesta tiene el estado 201
    Cuando creo la relación libre de "PNJ: Varo" hacia "PNJ: Elira" con la etiqueta "hermana de"
    Entonces la respuesta tiene el estado 201
    Cuando consulto las relaciones libres
    Entonces la respuesta tiene 3 elementos

  @api @FR-002 @FR-012 @T05
  Escenario: Cambiar la lectura de una relación que choca con otra se rechaza
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Y que existe la relación libre de "PNJ: Varo" hacia "PNJ: Elira" con la etiqueta "hermano de"
    Cuando leo desde el otro extremo la relación "hermana de"
    Entonces la respuesta tiene el estado 409
    Y el problema es "duplicate-relation"

  @api @FR-003 @T03
  Esquema del escenario: Una etiqueta demasiado larga se rechaza
    Cuando intento crear una relación libre de "PNJ: Elira" hacia "PNJ: Varo" con el campo "<campo>" de <largo> caracteres
    Entonces la respuesta tiene el estado <estado>

    Ejemplos:
      | campo        | largo | estado |
      | label        | 80    | 201    |
      | label        | 81    | 400    |
      | inverseLabel | 80    | 201    |
      | inverseLabel | 81    | 400    |

  @api @FR-003 @T03
  Escenario: Los campos de etiqueta señalan el error
    Cuando intento crear una relación libre de "PNJ: Elira" hacia "PNJ: Varo" con el campo "label" de 81 caracteres
    Entonces el problema indica el campo "label" como "too-long"
    Cuando intento crear una relación libre de "PNJ: Elira" hacia "PNJ: Varo" con el campo "inverseLabel" de 81 caracteres
    Entonces el problema indica el campo "inverseLabel" como "too-long"

  @api @FR-003 @T03
  Escenario: Una etiqueta en blanco o de dos líneas se rechaza
    Cuando intento crear una relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta en blanco
    Entonces la respuesta tiene el estado 400
    Cuando intento crear una relación libre de "PNJ: Elira" hacia "PNJ: Varo" con una etiqueta de dos líneas
    Entonces la respuesta tiene el estado 400

  @api @FR-003 @T03
  Escenario: Las etiquetas se recortan y una inversa vacía es ninguna
    Cuando creo la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "  hermana de  " y la etiqueta inversa "   "
    Entonces la respuesta tiene el estado 201
    Y el campo "label" de la respuesta es "hermana de"
    Y el campo "inverseLabel" de la respuesta no existe

  # --- Enriquecer y editar (FR-004, FR-005, FR-011, FR-012) ---

  @api @FR-003 @FR-004 @T03
  Escenario: Enriquecer una relación con categorías, vigencia, borrador y descripción
    Cuando creo la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y estos datos:
      | campo            | valor                           |
      | etiqueta inversa | hermano de                      |
      | categorías       | parentesco;íntima               |
      | vigencia         | Pasada                          |
      | borrador         | sí                              |
      | descripción      | Se separaron tras el naufragio. |
    Entonces la respuesta tiene el estado 201
    Y el campo "inverseLabel" de la respuesta es "hermano de"
    Y la lista "categories" de la respuesta contiene exactamente "parentesco;íntima"
    Y la vigencia de la respuesta es "Pasada"
    Y el campo "draft" de la respuesta es "true"
    Y el campo "description" de la respuesta es "Se separaron tras el naufragio."

  @api @FR-004 @T03
  Escenario: Las tres vigencias y ninguna
    Cuando creo la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "aliada de" y estos datos:
      | campo    | valor   |
      | vigencia | Vigente |
    Entonces la vigencia de la respuesta es "Vigente"
    Cuando creo la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "juró lealtad a" y estos datos:
      | campo    | valor  |
      | vigencia | Futura |
    Entonces la vigencia de la respuesta es "Futura"
    Cuando creo la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "conoce a"
    Entonces la vigencia de la respuesta es "Sin indicar"

  @api @FR-004 @T03
  Escenario: Una categoría demasiado larga se rechaza
    Cuando intento crear una relación libre de "PNJ: Elira" hacia "PNJ: Varo" con una categoría de 40 caracteres
    Entonces la respuesta tiene el estado 201
    Cuando intento crear una relación libre de "PNJ: Elira" hacia "PNJ: Varo" con una categoría de 41 caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema indica el campo "categories" como "too-long"

  @api @FR-004 @FR-005 @FR-012 @T03
  Escenario: Editar una relación
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando cambio la etiqueta de la relación "hermana de" a "media hermana de"
    Entonces la respuesta tiene el estado 200
    Y el campo "label" de la respuesta es "media hermana de"
    Y el campo "updatedAt" de la respuesta es posterior al campo "createdAt"
    Cuando cambio la etiqueta inversa de la relación "media hermana de" a "medio hermano de"
    Y cambio las categorías de la relación "media hermana de" a "parentesco"
    Y cambio la vigencia de la relación "media hermana de" a "Futura"
    Y cambio la descripción de la relación "media hermana de" a "Lo descubrirán pronto."
    Y marco la relación "media hermana de" como borrador
    Entonces la respuesta tiene el estado 200
    Y el campo "inverseLabel" de la respuesta es "medio hermano de"
    Y la lista "categories" de la respuesta contiene exactamente "parentesco"
    Y la vigencia de la respuesta es "Futura"
    Y el campo "description" de la respuesta es "Lo descubrirán pronto."
    Y el campo "draft" de la respuesta es "true"
    Cuando quito la etiqueta inversa de la relación "media hermana de"
    Entonces el campo "inverseLabel" de la respuesta no existe
    Cuando consulto la relación "media hermana de"
    Entonces la respuesta tiene el estado 200
    Y el campo "source.name" de la respuesta es "Elira"
    Y el campo "target.name" de la respuesta es "Varo"

  @api @FR-012 @T05
  Escenario: Leer una relación desde el otro extremo
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando leo desde el otro extremo la relación "hermana de"
    Entonces la respuesta tiene el estado 200
    Y la relación "hermano de" de la respuesta va de "PNJ: Varo" hacia "PNJ: Elira"
    Y el campo "label" de la respuesta es "hermano de"
    Y el campo "inverseLabel" de la respuesta es "hermana de"

  @api @FR-012 @T05
  Escenario: Sin etiqueta inversa no se cambia la lectura
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "rival de"
    Cuando leo desde el otro extremo la relación "rival de"
    Entonces la respuesta tiene el estado 400
    Y el problema es "no-inverse-label"

  @api @FR-012 @T03
  Escenario: Una relación o una entidad de filtro desconocidas dan 404
    Cuando consulto una relación desconocida
    Entonces la respuesta tiene el estado 404
    Cuando consulto las relaciones libres con los filtros:
      | campo   | valor       |
      | entidad | desconocida |
    Entonces la respuesta tiene el estado 404

  # --- Destacar y ordenar (FR-010, FR-013) ---

  @api @FR-013 @T03
  Escenario: Destacar una relación
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Cuando destaco la relación "hermana de"
    Entonces la respuesta tiene el estado 200
    Y el campo "highlighted" de la respuesta es "true"

  @api @FR-013 @T03
  Escenario: Quitar el destacado
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Y que la relación "hermana de" está destacada
    Cuando quito el destacado de la relación "hermana de"
    Entonces la respuesta tiene el estado 200
    Y el campo "highlighted" de la respuesta es "false"

  @api @FR-005 @FR-010 @T03
  Escenario: Las destacadas van primero y las pasadas al final
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "pasada antigua" y estos datos:
      | campo    | valor  |
      | vigencia | Pasada |
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "futura lejana" y estos datos:
      | campo    | valor  |
      | vigencia | Futura |
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "sin indicar vieja"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "vigente nueva" y estos datos:
      | campo    | valor   |
      | vigencia | Vigente |
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "pasada destacada" y estos datos:
      | campo    | valor  |
      | vigencia | Pasada |
    Y que la relación "pasada destacada" está destacada
    Cuando consulto las relaciones libres
    Entonces las relaciones de la lista están en este orden:
      | pasada destacada  |
      | vigente nueva     |
      | sin indicar vieja |
      | futura lejana     |
      | pasada antigua    |

  @api @FR-005 @FR-010 @T03
  Escenario: Dentro de cada grupo va primero el cambio más reciente
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "primera"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "segunda"
    Cuando cambio la descripción de la relación "primera" a "Retocada"
    Y consulto las relaciones libres
    Entonces las relaciones de la lista están en este orden:
      | primera |
      | segunda |

  # --- Filtrar (FR-008) ---

  @api @FR-008 @T03
  Escenario: Filtrar por una entidad lee las relaciones desde ella
    Dado que existe el PNJ "Mira"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Y que existe la relación libre de "PNJ: Mira" hacia "PNJ: Elira" con la etiqueta "sirve a"
    Y que existe la relación libre de "PNJ: Mira" hacia "PNJ: Varo" con la etiqueta "teme a"
    Cuando consulto las relaciones libres con los filtros:
      | campo   | valor      |
      | entidad | PNJ: Varo |
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene 2 elementos
    Y la respuesta incluye la relación "hermana de"
    Y la respuesta incluye la relación "teme a"
    Y la respuesta no incluye la relación "sirve a"
    Y la relación "hermana de" de la respuesta va de "PNJ: Elira" hacia "PNJ: Varo"
    Y la relación "hermana de" de la respuesta tiene la etiqueta inversa "hermano de"
    Y la relación "teme a" de la respuesta no tiene etiqueta inversa

  @api @FR-008 @T03
  Escenario: Filtrar por dos entidades
    Dado que existe el PNJ "Mira"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Y que existe la relación libre de "PNJ: Varo" hacia "PNJ: Elira" con la etiqueta "debe dinero a"
    Y que existe la relación libre de "PNJ: Mira" hacia "PNJ: Varo" con la etiqueta "teme a"
    Cuando consulto las relaciones libres con los filtros:
      | campo        | valor      |
      | entidad      | PNJ: Elira |
      | otra entidad | PNJ: Varo  |
    Entonces la respuesta tiene 2 elementos
    Y la respuesta incluye la relación "hermana de"
    Y la respuesta incluye la relación "debe dinero a"
    Cuando consulto las relaciones libres con los filtros:
      | campo        | valor      |
      | entidad      | PNJ: Varo  |
      | otra entidad | PNJ: Elira |
    Entonces la respuesta tiene 2 elementos
    Y la respuesta incluye la relación "hermana de"
    Y la respuesta incluye la relación "debe dinero a"

  @api @FR-008 @T03
  Escenario: Filtrar por categoría y por vigencia
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y estos datos:
      | campo      | valor              |
      | categorías | parentesco;íntima  |
      | vigencia   | Vigente            |
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "rival de" y estos datos:
      | campo      | valor     |
      | categorías | rivalidad |
      | vigencia   | Pasada    |
    Y que existe la relación libre de "PNJ: Varo" hacia "PNJ: Elira" con la etiqueta "primo de" y estos datos:
      | campo      | valor      |
      | categorías | parentesco |
      | vigencia   | Pasada     |
    Cuando consulto las relaciones libres con los filtros:
      | campo     | valor      |
      | categoría | PARENTESCO |
    Entonces la respuesta tiene 2 elementos
    Y la respuesta incluye la relación "hermana de"
    Y la respuesta incluye la relación "primo de"
    Cuando consulto las relaciones libres con los filtros:
      | campo    | valor  |
      | vigencia | Pasada |
    Entonces la respuesta tiene 2 elementos
    Y la respuesta incluye la relación "rival de"
    Y la respuesta incluye la relación "primo de"
    Cuando consulto las relaciones libres con los filtros:
      | campo     | valor      |
      | categoría | parentesco |
      | vigencia  | Pasada     |
    Entonces la respuesta tiene 1 elementos
    Y la respuesta incluye la relación "primo de"
    Cuando consulto las relaciones libres con los filtros:
      | campo    | valor       |
      | vigencia | Sin indicar |
    Entonces la respuesta es una lista vacía

  @api @FR-008 @T03
  Escenario: Una vigencia que no existe se rechaza
    Cuando consulto las relaciones libres con los filtros:
      | campo    | valor  |
      | vigencia | Eterna |
    Entonces la respuesta tiene el estado 400

  # --- Eliminar (FR-014) ---

  @api @FR-014 @T03
  Escenario: Eliminar una relación libre
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Cuando elimino la relación "hermana de"
    Entonces la respuesta tiene el estado 204
    Cuando consulto la relación "hermana de"
    Entonces la respuesta tiene el estado 404
    Cuando consulto las relaciones libres
    Entonces la respuesta es una lista vacía
    Cuando consulto el PNJ "Elira"
    Entonces la respuesta tiene el estado 200

  # --- Sugerencias (FR-015, FR-016) ---

  @api @FR-015 @T03
  Escenario: Se sugieren las etiquetas ya usadas sin rellenar la inversa
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando consulto las etiquetas sugeridas para "HERMANA"
    Entonces la respuesta tiene el estado 200
    Y las etiquetas sugeridas incluyen "hermana de"
    Y la etiqueta sugerida "hermana de" propone la inversa "hermano de"
    Y las etiquetas sugeridas no incluyen "hermano de"
    Cuando consulto las etiquetas sugeridas para "hermano"
    Entonces las etiquetas sugeridas incluyen "hermano de"
    Cuando creo la relación libre de "PNJ: Varo" hacia "PNJ: Elira" con la etiqueta "hermana de"
    Entonces la respuesta tiene el estado 201
    Y el campo "inverseLabel" de la respuesta no existe

  @api @FR-015 @T03
  Escenario: Las sugerencias ignoran los acentos y van de la más usada a la menos
    Dado que existe el PNJ "Mira"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "protege a"
    Y que existe la relación libre de "PNJ: Mira" hacia "PNJ: Varo" con la etiqueta "protege a"
    Y que existe la relación libre de "PNJ: Mira" hacia "PNJ: Elira" con la etiqueta "protegida de"
    Cuando consulto las etiquetas sugeridas para "PROTÉ"
    Entonces las etiquetas sugeridas, en orden, son:
      | protege a    |
      | protegida de |
    Y la etiqueta sugerida "protege a" se ha usado 2 veces

  @api @FR-015 @T03
  Escenario: Una etiqueta sin coincidencias no sugiere nada
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Cuando consulto las etiquetas sugeridas para "rival"
    Entonces la respuesta es una lista vacía

  @api @FR-016 @T03
  Escenario: Se sugieren las categorías
    Cuando consulto las categorías sugeridas
    Entonces la respuesta tiene 12 elementos
    Y las primeras doce categorías sugeridas son las de siempre
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y estos datos:
      | campo      | valor                        |
      | categorías | parentesco;Corsarios;Atlas   |
    Cuando consulto las categorías sugeridas
    Entonces las primeras doce categorías sugeridas son las de siempre
    Y después de las doce, las categorías sugeridas son "Atlas;Corsarios"

  @api @FR-016 @T03
  Escenario: Una categoría sin uso desaparece de las sugerencias
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y estos datos:
      | campo      | valor     |
      | categorías | Corsarios |
    Cuando elimino la relación "hermana de"
    Y consulto las categorías sugeridas
    Entonces la respuesta tiene 12 elementos

  @api @FR-016 @T03
  Escenario: Una categoría escrita igual que otra usa la existente
    Dado que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y estos datos:
      | campo      | valor     |
      | categorías | Corsarios |
    Cuando creo la relación libre de "PNJ: Varo" hacia "PNJ: Elira" con la etiqueta "debe dinero a" y estos datos:
      | campo      | valor     |
      | categorías | CORSÁRIOS |
    Entonces la respuesta tiene el estado 201
    Y la lista "categories" de la respuesta contiene exactamente "Corsarios"
    Cuando consulto las categorías sugeridas
    Entonces después de las doce, las categorías sugeridas son "Corsarios"

  @api @FR-004 @FR-016 @T03
  Escenario: Las categorías repetidas en una misma relación se juntan
    Cuando creo la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y estos datos:
      | campo      | valor                |
      | categorías | Corsarios;corsarios  |
    Entonces la respuesta tiene el estado 201
    Y la lista "categories" de la respuesta contiene exactamente "Corsarios"

  # --- La sugerencia de la ficha (FR-017) ---

  @api @FR-017 @T03
  Escenario: Ignorar la sugerencia guarda la relación libre
    Dado que existe la organización "Gremio de la Marea"
    Cuando creo la relación libre de "PNJ: Elira" hacia "organización: Gremio de la Marea" con la etiqueta "miembro de"
    Entonces la respuesta tiene el estado 201
    Y el campo "label" de la respuesta es "miembro de"
    Cuando consulto los miembros de la organización "Gremio de la Marea"
    Entonces la respuesta es una lista vacía

  # --- Escenarios de interfaz (FR-006 a FR-017) ---

  @ui @FR-006 @FR-007 @FR-010 @T04
  Escenario: La sección Relaciones muestra cada relación con sus marcas
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Entonces la navegación muestra la sección "Relaciones" justo después de "Información"
    Cuando voy a la sección "Relaciones"
    Entonces veo el texto "Aún no hay relaciones"
    Y veo el botón "Nueva relación"
    Cuando existen los PNJs "Elira" y "Varo" y la relación "hermana de" de "Elira" hacia "Varo" con la inversa "hermano de", la categoría "parentesco", la vigencia "Pasada" y la marca de borrador
    Y recargo la página
    Entonces la fila "Elira — hermana de → Varo" muestra "Elira" y "Varo" como enlaces con su tipo
    Y la fila "Elira — hermana de → Varo" muestra la categoría "parentesco" y las marcas "Pasada" y "Borrador"
    Cuando despliego la fila "Elira — hermana de → Varo"
    Entonces veo "Desde Varo: hermano de"
    Y veo los botones "Editar" y "×"

  @ui @FR-007 @FR-010 @T04
  Escenario: La relación futura muestra su marca y el orden respeta la vigencia
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" con las relaciones "rival de" Pasada, "aliada de" Futura y "conoce a" Sin indicar, de "Elira" hacia "Varo"
    Y voy a la sección "Relaciones"
    Entonces las filas están en este orden: "conoce a", "aliada de", "rival de"
    Y la fila "Elira — aliada de → Varo" muestra la marca "Futura"

  @spec-010 @ui @FR-008 @T05
  Escenario: Con el filtro de entidad cada fila muestra la línea completa empezando por ella
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" y la relación "hermana de" de "Elira" hacia "Varo" con la inversa "hermano de"
    Y existe la relación "teme a" de "Varo" hacia "Elira" sin inversa
    Y existe la relación "sirve a" de "Elira" hacia "Varo" sin inversa
    Y voy a la sección "Relaciones"
    Y filtro por la entidad "Elira"
    Entonces veo la fila "Elira — hermana de → Varo"
    Y veo la fila "Varo — teme a → Elira"
    Cuando filtro por la entidad "Varo"
    Entonces veo la fila "Varo — hermano de → Elira"
    Y veo la fila "Elira — sirve a → Varo"
    Y veo la fila "Varo — teme a → Elira"

  @ui @FR-008 @T04
  Escenario: Los filtros dejan los textos de lista vacía
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" y la relación "hermana de" de "Elira" hacia "Varo" con la inversa "hermano de"
    Y voy a la sección "Relaciones"
    Y filtro por la vigencia "Futura"
    Entonces veo el texto "Ninguna relación cumple el filtro"

  @spec-010 @ui @FR-008 @T05
  Escenario: El filtro se conserva al volver atrás
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" y la relación "hermana de" de "Elira" hacia "Varo" con la inversa "hermano de"
    Y voy a la sección "Relaciones"
    Y filtro por la entidad "Varo" y por la categoría "parentesco"
    Entonces la dirección contiene la entidad, la categoría y ningún otro filtro
    Cuando pulso el enlace "Elira" de la fila "Varo — hermano de → Elira"
    Y vuelvo atrás
    Entonces el filtro de entidad sigue siendo "Varo"
    Y el filtro de categoría sigue siendo "parentesco"
    Cuando abro la dirección de la sección con la entidad "Varo" y la vigencia "Pasada"
    Entonces el filtro de entidad es "Varo" y el de vigencia es "Pasada"

  @ui @FR-009 @T04
  Escenario: Nueva relación empieza en la entidad filtrada
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo"
    Y voy a la sección "Relaciones"
    Y filtro por la entidad "Varo"
    Y pulso "Nueva relación"
    Entonces el campo "Desde" del diálogo muestra "Varo"

  @ui @FR-011 @T04
  Escenario: El diálogo pide solo los extremos y la etiqueta
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Entonces el diálogo muestra los campos "Desde", "Etiqueta" y "Hacia" y la parte plegada "Enriquecer"
    Y el diálogo no deja guardar
    Cuando elijo "Elira" en "Desde", escribo "hermana de" en "Etiqueta" y elijo "Varo" en "Hacia"
    Entonces el diálogo deja guardar
    Cuando guardo el diálogo
    Entonces veo la fila "Elira — hermana de → Varo"

  @ui @FR-011 @T04
  Escenario: Los extremos del diálogo admiten los seis tipos de entidad
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen una información, una clase u oficio y un PNJ llamado "Elira"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y abro el selector "Desde"
    Entonces el selector ofrece entidades con la insignia de PNJ, PJ, ubicación, organización, información y clase u oficio

  @ui @FR-012 @T05
  Escenario: Editar abre Enriquecer y permite leer la relación desde el otro extremo
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" y la relación "hermana de" de "Elira" hacia "Varo" con la inversa "hermano de"
    Y existe la relación "teme a" de "Varo" hacia "Elira" sin inversa
    Y voy a la sección "Relaciones"
    Y despliego la fila "Elira — hermana de → Varo" y pulso "Editar"
    Entonces el diálogo muestra la parte "Enriquecer" abierta con la etiqueta inversa "hermano de"
    Y los extremos "Desde" y "Hacia" no se pueden cambiar
    Cuando pulso "Leer desde el otro extremo" y guardo el diálogo
    Entonces veo la fila "Varo — hermano de → Elira"
    Y despliego la fila "Varo — hermano de → Elira" y veo "Desde Elira: hermana de"
    Cuando despliego la fila "Varo — teme a → Elira" y pulso "Editar"
    Entonces el diálogo muestra la parte "Enriquecer" plegada
    Y el diálogo no ofrece "Leer desde el otro extremo"

  @ui @FR-020 @T05
  Escenario: Una etiqueta parecida a otra entre los mismos avisa sin impedir guardar
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" y la relación "hermana de" de "Elira" hacia "Varo" con la inversa "hermano de"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Elira" en "Desde", escribo "Hermana" en "Etiqueta" y elijo "Varo" en "Hacia"
    Entonces veo el aviso "Ya existe «hermana de» entre Elira y Varo"
    Cuando elijo "Varo" en "Desde", escribo "hermano" en "Etiqueta" y elijo "Elira" en "Hacia"
    Entonces veo el aviso "Ya existe «hermano de» entre Varo y Elira"
    Cuando escribo "rival de" en "Etiqueta"
    Entonces no veo ningún aviso de etiqueta parecida
    Cuando escribo "hermano" en "Etiqueta" y guardo el diálogo
    Entonces veo la fila "Varo — hermano → Elira"
    Cuando despliego la fila "Varo — hermano → Elira" y pulso "Editar"
    Entonces veo el aviso "Ya existe «hermano de» entre Varo y Elira"

  @ui @FR-013 @T04
  Escenario: La estrella destaca la relación al momento
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" con las relaciones "conoce a" y "rival de" de "Elira" hacia "Varo"
    Y voy a la sección "Relaciones"
    Y pulso la estrella de la fila "Elira — rival de → Varo"
    Entonces la fila "Elira — rival de → Varo" está la primera y marcada como destacada
    Cuando pulso la estrella de la fila "Elira — rival de → Varo"
    Entonces la fila "Elira — rival de → Varo" ya no está destacada

  @ui @FR-014 @T04
  Escenario: La cruz pide confirmación antes de eliminar
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" y la relación "hermana de" de "Elira" hacia "Varo" con la inversa "hermano de"
    Y voy a la sección "Relaciones"
    Y despliego la fila "Elira — hermana de → Varo" y pulso "×"
    Entonces el diálogo de confirmación muestra "Elira — hermana de → Varo"
    Cuando cancelo el diálogo de confirmación
    Entonces veo la fila "Elira — hermana de → Varo"
    Cuando despliego la fila "Elira — hermana de → Varo" y pulso "×"
    Y confirmo la eliminación
    Entonces veo el texto "Aún no hay relaciones"

  @ui @FR-015 @T04
  Escenario: Elegir una sugerencia rellena solo su campo
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" y la relación "hermana de" de "Elira" hacia "Varo" con la inversa "hermano de"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y escribo "herm" en "Etiqueta"
    Entonces veo la sugerencia "hermana de ↔ hermano de"
    Cuando elijo la sugerencia "hermana de ↔ hermano de"
    Entonces el campo "Etiqueta" vale "hermana de"
    Y la etiqueta inversa de "Enriquecer" sigue vacía

  @ui @FR-016 @T04
  Escenario: El campo de categorías sugiere las doce y acepta cualquier texto
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación" y abro "Enriquecer"
    Y enfoco el campo de categorías
    Entonces veo las doce categorías sugeridas en su orden
    Cuando escribo la categoría "Corsarios" y pulso Intro
    Entonces la categoría "Corsarios" queda añadida como chip

  @spec-010 @ui @FR-017 @T05
  Escenario: Escribir miembro de entre un PNJ y una organización ofrece marcar la categoría básica
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen el PNJ "Elira" y la organización "Gremio"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Elira" en "Desde", escribo "Miembro de" en "Etiqueta" y elijo "Gremio" en "Hacia"
    Entonces veo la sugerencia "También es una relación de ficha: ¿marcar que Elira es miembro de Gremio?"
    Cuando acepto la sugerencia
    Entonces el diálogo sigue abierto, la categoría básica "miembro de" está marcada y no se ha creado nada
    Cuando borro la etiqueta y guardo el diálogo
    Entonces la fila "Elira — miembro de → Gremio" es solo de ficha
    Y la organización "Gremio" tiene a "Elira" como miembro

  @spec-010 @ui @FR-017 @T05
  Escenario: Solo se sugiere la relación de la ficha en el sentido y entre los tipos que admite
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen el PNJ "Elira", la organización "Gremio" y las ubicaciones "Puerto Gris" y "Faro"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Gremio" en "Desde", escribo "miembro de" en "Etiqueta" y elijo "Elira" en "Hacia"
    Entonces no veo ninguna sugerencia de la relación de la ficha
    Cuando elijo "Faro" en "Desde", escribo "dentro de" en "Etiqueta" y elijo "Puerto Gris" en "Hacia"
    Entonces no veo ninguna sugerencia de la relación de la ficha
    Cuando elijo "Elira" en "Desde", escribo "frecuenta" en "Etiqueta" y elijo "Puerto Gris" en "Hacia"
    Entonces veo la sugerencia de la ficha para "frecuenta"

  @spec-010 @ui @FR-017 @T05
  Escenario: Ignorar la sugerencia permite guardar la relación libre
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen el PNJ "Elira" y la organización "Gremio"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Elira" en "Desde", escribo "miembro de" en "Etiqueta" y elijo "Gremio" en "Hacia"
    Y guardo el diálogo sin aceptar la sugerencia
    Entonces veo la fila "Elira — miembro de → Gremio"

  @ui @FR-019 @T04
  Escenario: El diálogo de eliminar una entidad cuenta las relaciones libres
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" con las relaciones "hermana de" y "rival de" de "Elira" hacia "Varo"
    Y abro la ficha del PNJ "Elira" y pulso "Eliminar"
    Entonces el diálogo de eliminar muestra "2 relaciones libres"

  @spec-010 @ui @NFR-006 @T05
  Escenario: La sección se maneja solo con el teclado
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen los PNJs "Elira" y "Varo" y la relación "hermana de" de "Elira" hacia "Varo" con la inversa "hermano de"
    Y voy a la sección "Relaciones"
    Entonces con solo el teclado puedo filtrar, desplegar la fila, destacarla, abrir "Editar" y "×", moverme por las sugerencias del diálogo, aceptar o ignorar la sugerencia de la ficha y marcar y desmarcar la categoría básica
