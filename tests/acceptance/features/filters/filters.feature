# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-017 -> specs/017-aliases-and-filters/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
#
# Los valores del filtro salen de GET classification-values?type= y el filtro de la lista y de la búsqueda es el
# parámetro repetible value (plan 017 §2.7). "Tipo" son los tipos libres de ubicaciones, organizaciones, conceptos y
# objetos; "Rol" son los roles de PNJs y PJs más los nombres de sus clases u oficios.
@spec-017
Característica: Filtros por tipo y por rol
  Para encontrar algo en una campaña grande
  Como DM
  Quiero filtrar las listas y la búsqueda por los tipos y roles que ya escribí

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Tipo (FR-019, FR-025, FR-026) ---

  @api @FR-019 @FR-025 @T03 @pending
  Escenario: Los tipos de organización y cuántas tienen
    Dado que existe la organización "Iglesia del Faro" con los tipos "Religión"
    Y que existe la organización "Templo de la Marea" con los tipos "religión; culto"
    Y que existe la organización "Gremio de Mercaderes" con los tipos "gremio"
    Y que existe la organización "Sin tipo"
    Cuando consulto los valores del filtro de los elementos de tipo "organización"
    Entonces la respuesta tiene el estado 200
    Y el filtro clasifica por "Tipo"
    Y los valores del filtro son, en este orden:
      | culto (1)   |
      | gremio (1)  |
      | Religión (2) |

  @api @FR-019 @T03 @pending
  Escenario: Filtrar organizaciones por uno o varios tipos
    Dado que existe la organización "Iglesia del Faro" con los tipos "Religión"
    Y que existe la organización "Templo de la Marea" con los tipos "religión; culto"
    Y que existe la organización "Gremio de Mercaderes" con los tipos "gremio"
    Y que existe la organización "Sin tipo"
    Cuando consulto la lista de elementos de tipo "organización" filtrada por los valores "religión"
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene 2 elementos
    Y la lista contiene a "Iglesia del Faro"
    Y la lista contiene a "Templo de la Marea"
    Cuando consulto la lista de elementos de tipo "organización" filtrada por los valores "religión; gremio"
    Entonces la respuesta tiene 3 elementos
    Y la lista no contiene a "Sin tipo"

  @api @FR-025 @T03 @pending
  Escenario: Los valores se comparan sin mayúsculas ni tildes
    Dado que existe la organización "Iglesia del Faro" con los tipos "Religión"
    Y que existe la organización "Templo de la Marea" con los tipos "religion"
    Cuando consulto los valores del filtro de los elementos de tipo "organización"
    Entonces los valores del filtro son, en este orden:
      | Religión (2) |
    Cuando consulto la lista de elementos de tipo "organización" filtrada por los valores "RELIGIÓN"
    Entonces la respuesta tiene 2 elementos

  @api @FR-019 @T03 @pending
  Escenario: Los tipos de ubicaciones, conceptos y objetos
    Dado que existe la ubicación "Puerto Gris" con los tipos "puerto; ciudad"
    Y que existe el concepto "Lengua de las Mareas" con los tipos "idioma"
    Y que existe el objeto "Espada Rota" con los tipos "arma; reliquia"
    Cuando consulto los valores del filtro de los elementos de tipo "ubicación"
    Entonces los valores del filtro son, en este orden:
      | ciudad (1) |
      | puerto (1) |
    Cuando consulto los valores del filtro de los elementos de tipo "concepto"
    Entonces los valores del filtro son, en este orden:
      | idioma (1) |
    Cuando consulto los valores del filtro de los elementos de tipo "objeto"
    Entonces los valores del filtro son, en este orden:
      | arma (1)     |
      | reliquia (1) |

  # --- Rol (FR-020, FR-021, FR-026) ---

  @api @FR-020 @FR-021 @FR-026 @T03 @pending
  Escenario: Filtrar PNJs por rol sin especializaciones
    Dado que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la clase u oficio "Herrero"
    Y que existe el PNJ "Brann" con los roles "herrero"
    Y que existe el PNJ "Maese Orin"
    Y que el PNJ "Maese Orin" tiene la clase u oficio "Forjador de ecos"
    Y que existe el PNJ "Varo" con los roles "Posadero"
    Cuando consulto los valores del filtro de los elementos de tipo "PNJ"
    Entonces el filtro clasifica por "Rol"
    Y los valores del filtro son, en este orden:
      | Forjador de ecos (1) |
      | Herrero (2)          |
      | Posadero (1)         |
    Cuando consulto la lista de elementos de tipo "PNJ" filtrada por los valores "Herrero"
    Entonces la respuesta tiene 2 elementos
    Y la lista contiene a "Elira"
    Y la lista contiene a "Brann"
    Y la lista no contiene a "Maese Orin"
    Cuando consulto el PNJ "Brann"
    Entonces la lista "roles" de la respuesta contiene exactamente "herrero"
    Cuando consulto las clases u oficios del PNJ "Elira"
    Entonces la lista contiene a "Herrero"

  @api @FR-020 @T03 @pending
  Escenario: El filtro de rol se combina con los filtros del PNJ
    Dado que existe el PNJ "Elira" con los roles "Herrero"
    Y que existe el PNJ "Brann" con los roles "Herrero"
    Y que el PNJ "Elira" tiene la relación con la party "Aliado"
    Y que el PNJ "Brann" tiene la relación con la party "Enemigo"
    Cuando filtro los PNJs por relación con la party "Aliado" y los valores "Herrero"
    Entonces la respuesta tiene 1 elementos
    Y la lista contiene a "Elira"

  @api @FR-020 @T03 @pending
  Escenario: Los roles de los PJs
    Dado que existe la clase u oficio "Explorador"
    Y que existe el PJ "Kael" con los roles "Guía"
    Y que existe el PJ "Mira"
    Y que el PJ "Mira" tiene la clase u oficio "Explorador"
    Cuando consulto los valores del filtro de los elementos de tipo "PJ"
    Entonces el filtro clasifica por "Rol"
    Y los valores del filtro son, en este orden:
      | Explorador (1) |
      | Guía (1)       |
    Cuando consulto la lista de elementos de tipo "PJ" filtrada por los valores "explorador"
    Entonces la respuesta tiene 1 elementos
    Y la lista contiene a "Mira"

  # --- En la búsqueda (FR-024) ---

  @api @FR-024 @T03 @pending
  Escenario: Buscar solo entre los PNJs con un rol
    Dado que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la clase u oficio "Herrero"
    Y que existe el PNJ "Duque Aldren"
    Y que el PNJ "Duque Aldren" tiene la clase u oficio "Forjador de ecos"
    Y que existe el PNJ "Edda"
    Y que existe la organización "Escuela de Eco" con los tipos "Herrero"
    Cuando busco "e" entre los elementos de tipo "PNJ" con los valores "Herrero"
    Entonces la respuesta tiene el estado 200
    Y hay 1 resultados
    Y los resultados incluyen a "Elira"

  @api @FR-024 @T03 @pending
  Escenario: Buscar solo entre las organizaciones de un tipo
    Dado que existe la organización "Templo de la Marea" con los tipos "religión"
    Y que existe la organización "Templo del Sol" con los tipos "culto"
    Cuando busco "templo" entre los elementos de tipo "organización" con los valores "religión"
    Entonces hay 1 resultados
    Y los resultados incluyen a "Templo de la Marea"

  # --- En pantalla (FR-019, FR-020, FR-022, FR-023, FR-024) ---

  @ui @FR-019 @FR-023 @FR-025 @T05 @pending
  Escenario: Filtrar organizaciones por tipo
    Dado que abro la campaña "La Costa Rota" con las organizaciones:
      | nombre               | tipos             |
      | Iglesia del Faro     | Religión          |
      | Templo de la Marea   | religión; culto   |
      | Gremio de Mercaderes | gremio            |
    Cuando abro la sección "Organizaciones"
    Y abro el filtro "Tipo"
    Y escribo "rel" en el filtro
    Entonces el filtro muestra "Religión (2)" y no muestra "gremio (1)"
    Cuando elijo "Religión (2)" en el filtro
    Entonces la lista muestra "Iglesia del Faro" y "Templo de la Marea"
    Y la lista no muestra "Gremio de Mercaderes"
    Cuando salgo de la sección y vuelvo a "Organizaciones"
    Entonces el filtro "Tipo" está vacío
    Y la lista muestra "Gremio de Mercaderes"

  @ui @FR-020 @FR-021 @FR-023 @T05 @pending
  Escenario: Filtrar PNJs por rol en la lista
    Dado que abro la campaña "La Costa Rota" con la clase u oficio "Herrero"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la clase u oficio "Herrero"
    Y que existe el PNJ "Duque Aldren"
    Y que el PNJ "Duque Aldren" tiene la clase u oficio "Forjador de ecos"
    Cuando abro la sección "PNJs"
    Y abro el filtro "Rol"
    Entonces el filtro muestra "Herrero (1)"
    Cuando elijo "Herrero (1)" en el filtro
    Entonces la lista muestra "Elira"
    Y la lista no muestra "Duque Aldren"

  @ui @FR-023 @T05 @pending
  Escenario: Si nada pasa el filtro se puede quitar
    Dado que abro la campaña "La Costa Rota" con el PNJ "Elira" con los roles "Herrero"
    Y que el PNJ "Elira" tiene la relación con la party "Aliado"
    Cuando abro la sección "PNJs"
    Y elijo "Enemigo" en el filtro "Relación con la party"
    Y abro el filtro "Rol"
    Y elijo "Herrero (1)" en el filtro
    Entonces veo "Nada con ese filtro."
    Cuando pulso "Quitar filtros"
    Entonces la lista muestra "Elira"

  @ui @FR-022 @T05 @pending
  Escenario: Filtrar ubicaciones muestra la ruta
    Dado que abro la campaña "La Costa Rota" con las ubicaciones:
      | nombre        | dentro de     | tipos  |
      | La Costa Rota |               | región |
      | Puerto Gris   | La Costa Rota | puerto |
      | Faro Viejo    | Puerto Gris   | faro   |
    Cuando abro la sección "Ubicaciones"
    Y abro el filtro "Tipo"
    Y elijo "puerto (1)" en el filtro
    Entonces la lista muestra "Puerto Gris" con la ruta "La Costa Rota › Puerto Gris"
    Y la lista no muestra el árbol
    Cuando quito el filtro "Tipo"
    Entonces la lista muestra el árbol de ubicaciones

  @ui @FR-024 @T05 @pending
  Escenario: Buscar con tipo de entidad y rol
    Dado que abro la campaña "La Costa Rota" con la clase u oficio "Herrero"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la clase u oficio "Herrero"
    Y que existe el PNJ "Duque Aldren"
    Y que el PNJ "Duque Aldren" tiene la clase u oficio "Forjador de ecos"
    Y que existe el PNJ "Edda"
    Cuando abro la búsqueda
    Y elijo el tipo de entidad "PNJ"
    Entonces veo el control "Rol" de la búsqueda
    Cuando elijo "Herrero (1)" en el control "Rol"
    Y escribo "e" en la búsqueda
    Entonces los resultados son "Elira"
    Cuando elijo el tipo de entidad "Todos"
    Entonces no veo el control "Rol" de la búsqueda
    Y los resultados incluyen "Edda"
