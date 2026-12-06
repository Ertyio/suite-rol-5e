# language: es
#
# Tags: @spec-006 -> specs/006-information/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-006
Característica: Vista de información
  Para repasar de un vistazo todo lo que he apuntado
  Como DM
  Quiero ver toda la información de la campaña y filtrarla

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-012 @T03
  Escenario: La vista muestra toda la información, la más reciente primero
    Dado que existe el PNJ "Elira"
    Y que existe la información "Valther vende mapas falsos"
    Y que existe la información "El faro lleva dos noches apagado"
    Y que existe la información "El Gremio controla el muelle"
    Y que la información "El faro lleva dos noches apagado" está vinculada a la entidad de tipo "PNJ" "Elira"
    Cuando consulto la lista de información
    Entonces la respuesta tiene el estado 200
    Y la lista de información está en este orden:
      | El faro lleva dos noches apagado |
      | El Gremio controla el muelle     |
      | Valther vende mapas falsos       |
    Y en la lista de información, "El faro lleva dos noches apagado" trata de "Elira"
    Y en la lista de información, "El faro lleva dos noches apagado" trata de "Elira" de tipo "NPC"
    Y en la lista de información, "Valther vende mapas falsos" no trata de nada

  @api @FR-012 @T03
  Escenario: Cualquier cambio sube la información al principio
    Dado que existe la información "Valther vende mapas falsos"
    Y que existe la información "El faro lleva dos noches apagado"
    Y que existe la información "El Gremio controla el muelle"
    Cuando cambio el texto de la información "Valther vende mapas falsos" a "Valther vende mapas auténticos"
    Y consulto la lista de información
    Entonces la lista de información está en este orden:
      | Valther vende mapas auténticos   |
      | El Gremio controla el muelle     |
      | El faro lleva dos noches apagado |
    Cuando marco la información "El faro lleva dos noches apagado" como rumor
    Y consulto la lista de información
    Entonces la lista de información está en este orden:
      | El faro lleva dos noches apagado |
      | Valther vende mapas auténticos   |
      | El Gremio controla el muelle     |

  @api @FR-012 @T03
  Escenario: Una campaña sin información tiene la vista vacía
    Cuando consulto la lista de información
    Entonces la respuesta tiene el estado 200
    Y la respuesta es una lista vacía

  @ui @FR-012 @T06
  Escenario: Abrir una información desde la vista
    Dado que abro la campaña "La Costa Rota" con la información "Valther vende mapas falsos"
    Cuando voy a la sección "Información"
    Y elijo la fila "Valther vende mapas falsos"
    Entonces se abre la ficha de "Valther vende mapas falsos" en el panel lateral

  @api @FR-013 @T03
  Escenario: Filtrar los borradores
    Dado que existe la información "Valther vende mapas falsos"
    Y que existe la información "Valther es un espía"
    Y que la información "Valther es un espía" es un borrador
    Cuando consulto la lista de información con los filtros:
      | Canon | Borrador |
    Entonces la lista de información tiene 1 elementos
    Y la lista de información contiene a "Valther es un espía"
    Cuando consulto la lista de información con los filtros:
      | Canon | Canon |
    Entonces la lista de información tiene 1 elementos
    Y la lista de información contiene a "Valther vende mapas falsos"

  @api @FR-013 @T03
  Escenario: Filtrar los rumores
    Dado que existe la información "El faro está maldito"
    Y que existe la información "El faro tiene cuatro pisos"
    Y que la información "El faro está maldito" es un rumor
    Cuando consulto la lista de información con los filtros:
      | Rumor | Solo rumores |
    Entonces la lista de información tiene 1 elementos
    Y la lista de información contiene a "El faro está maldito"
    Cuando consulto la lista de información con los filtros:
      | Rumor | Sin rumores |
    Entonces la lista de información tiene 1 elementos
    Y la lista de información contiene a "El faro tiene cuatro pisos"

  @api @FR-013 @T03
  Escenario: Filtrar la información sin vincular
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la información "El faro está maldito"
    Y que existe la información "Nadie sabe quién construyó el muelle"
    Y que la información "El faro está maldito" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Cuando consulto la lista de información con los filtros:
      | Vínculos | Sin vincular |
    Entonces la lista de información tiene 1 elementos
    Y la lista de información contiene a "Nadie sabe quién construyó el muelle"
    Cuando consulto la lista de información con los filtros:
      | Vínculos | Vinculadas |
    Entonces la lista de información tiene 1 elementos
    Y la lista de información contiene a "El faro está maldito"

  @api @FR-013 @T03
  Escenario: Filtrar por una entidad
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe la información "El faro está maldito"
    Y que existe la información "Elira vigila el faro"
    Y que existe la información "Nadie sabe quién construyó el muelle"
    Y que la información "El faro está maldito" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Y que la información "Elira vigila el faro" está vinculada a la entidad de tipo "PNJ" "Elira"
    Y que la información "Elira vigila el faro" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Cuando consulto la lista de información con los filtros:
      | Entidad | ubicación Puerto Gris |
    Entonces la lista de información tiene 2 elementos
    Y la lista de información no contiene a "Nadie sabe quién construyó el muelle"
    Cuando consulto la lista de información con los filtros:
      | Entidad | PNJ Elira |
    Entonces la lista de información tiene 1 elementos
    Y la lista de información contiene a "Elira vigila el faro"

  @api @FR-013 @T03
  Escenario: Combinar filtros
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la información "El faro está maldito"
    Y que existe la información "El faro tiene cuatro pisos"
    Y que existe la información "El muelle es nuevo"
    Y que existe la información "El faro guarda un tesoro"
    Y que la información "El faro está maldito" es un rumor
    Y que la información "El faro tiene cuatro pisos" es un rumor
    Y que la información "El muelle es nuevo" es un rumor
    Y que la información "El faro guarda un tesoro" es un borrador
    Y que la información "El faro está maldito" es un borrador
    Y que la información "El faro está maldito" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Y que la información "El faro tiene cuatro pisos" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Y que la información "El faro guarda un tesoro" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Cuando consulto la lista de información con los filtros:
      | Canon    | Borrador     |
      | Rumor    | Solo rumores |
      | Vínculos | Vinculadas   |
    Entonces la lista de información tiene 1 elementos
    Y la lista de información contiene a "El faro está maldito"
    Cuando consulto la lista de información con los filtros:
      | Rumor   | Solo rumores          |
      | Entidad | ubicación Puerto Gris |
    Entonces la lista de información tiene 2 elementos
    Y la lista de información no contiene a "El muelle es nuevo"

  @ui @FR-013 @T06
  Escenario: Ningún resultado ofrece quitar filtros
    Dado que abro la campaña "La Costa Rota" con la información "Valther vende mapas falsos"
    Cuando voy a la sección "Información"
    Y elijo el filtro "Canon" con el valor "Borrador"
    Entonces veo que ninguna información coincide
    Cuando pulso "Quitar filtros"
    Entonces veo "Valther vende mapas falsos" en la lista

  @spec-007 @api @FR-008 @T07 @pending
  Escenario: Filtrar la vista por una entidad muestra solo las vinculadas
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Vinculada" y el texto con menciones "Elira vigila el faro"
    Y que la información "Vinculada" está vinculada a la entidad de tipo "PNJ" "Elira"
    Y que existe la información con el título "Mencionada" y el texto con menciones "Dicen que @[Elira] se fue"
    Y que existe la información con el título "Ambas" y el texto con menciones "@[Elira] sigue aquí"
    Y que la información "Ambas" está vinculada a la entidad de tipo "PNJ" "Elira"
    Y que existe la información "Nada que ver con ella"
    Cuando consulto la lista de información con los filtros:
      | Entidad | PNJ Elira |
    Entonces la respuesta tiene el estado 200
    Y la lista de información tiene 2 elementos
    Y la lista de información contiene a "Vinculada"
    Y la lista de información contiene a "Ambas"
    Y la lista de información no contiene a "Mencionada"
    Y la lista de información no contiene a "Nada que ver con ella"

  @spec-007 @api @FR-008 @T07 @pending
  Escenario: La vista combina la entidad con los demás filtros
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Canon" y el texto con menciones "Elira manda"
    Y que la información "Canon" está vinculada a la entidad de tipo "PNJ" "Elira"
    Y que existe la información con el título "Rumor" y el texto con menciones "Dicen que Elira huyó"
    Y que la información "Rumor" está vinculada a la entidad de tipo "PNJ" "Elira"
    Y que la información "Rumor" es un rumor
    Cuando consulto la lista de información con los filtros:
      | Entidad | PNJ Elira    |
      | Rumor   | Solo rumores |
    Entonces la lista de información tiene 1 elementos
    Y la lista de información contiene a "Rumor"

  @spec-007 @ui @FR-008 @T07 @pending
  Escenario: Elegir una entidad marca Vinculadas
    Dado que abro la campaña "La Costa Rota" con el PNJ "Elira"
    Cuando voy a la sección "Información"
    Y elijo "Elira" en el filtro de entidad
    Entonces el filtro "Vínculos" muestra "Vinculadas" y no se puede cambiar
    Cuando quito la entidad del filtro
    Entonces el filtro "Vínculos" muestra "Vinculadas" y se puede cambiar
