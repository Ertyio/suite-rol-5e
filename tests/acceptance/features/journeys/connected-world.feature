# language: es
#
# Tags: @spec-004 -> specs/004-campaigns-npcs-locations/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-004
Característica: Un mundo conectado
  Para empezar a preparar mi mundo sin mapas
  Como DM
  Quiero crear ubicaciones y PNJs enlazados y encontrarlos buscando

  @ui @FR-001 @FR-015 @FR-021 @FR-022 @FR-024 @FR-027 @T13
  Escenario: Crear Puerto Gris, crear Elira desde allí y encontrarla buscando
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Entonces veo la barra superior con el nombre de la campaña y el cuadro de búsqueda
    Cuando voy a la sección "Ubicaciones" y creo la ubicación "Puerto Gris"
    Y creo el PNJ "Elira" desde la ficha de "Puerto Gris"
    Entonces la ficha de "Puerto Gris" muestra a "Elira" entre sus PNJs
    Cuando pulso Ctrl+K y escribo "elira"
    Entonces veo el PNJ "Elira" como resultado
    Cuando elijo el resultado "Elira"
    Entonces se abre la ficha de "Elira"
    Y la ficha de "Elira" muestra que frecuenta "Puerto Gris"

  @spec-005 @ui @FR-002 @FR-010 @FR-011 @FR-014 @FR-019 @FR-024 @FR-025 @T07
  Escenario: Registrar a Kael, ver la desconfianza de Elira y encontrar al Gremio de la Marea
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Entonces veo la barra lateral con "PJs", "PNJs", "Ubicaciones" y "Organizaciones", en ese orden
    Cuando voy a la sección "PJs" y creo el PJ "Kael"
    Entonces se abre la ficha de "Kael" en la pestaña "Ficha"
    Cuando voy a la sección "PNJs" y creo el PNJ "Elira"
    Y en el bloque "Actitud hacia los PJs" elijo "Desconfía" para "Kael" y escribo la nota "Le debe dinero"
    Y voy a la sección "Organizaciones" y creo la organización "Gremio de la Marea"
    Y añado a "Elira" como miembro desde la ficha de "Gremio de la Marea"
    Y abro la ficha del PJ "Kael"
    Entonces la pestaña "Destacadas" explica cómo destacar una relación
    Cuando abro la pestaña "PNJs (1)"
    Entonces veo la relación con "Elira" con la actitud "Desconfía"
    Cuando pulso Ctrl+K y escribo "elira gremio"
    Entonces veo el PNJ "Elira" como resultado
    Cuando borro el texto y escribo "marea"
    Entonces veo la organización "Gremio de la Marea" como resultado con el distintivo "Organización"
    Cuando elijo el resultado "Gremio de la Marea"
    Entonces se abre la ficha de "Gremio de la Marea" y muestra a "Elira" entre sus miembros

  @spec-006 @ui @FR-004 @FR-005 @FR-009 @FR-011 @FR-012 @FR-013 @FR-016 @T06
  Escenario: Apuntar el rumor del puerto, vincularlo a Puerto Gris y encontrarlo desde la vista
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y voy a la sección "Ubicaciones" y creo la ubicación "Puerto Gris"
    Y voy a la sección "Información" y pulso "Nueva información"
    Y escribo el texto "Dicen que el faro de Puerto Gris lleva dos noches apagado y nadie sabe por qué"
    Y confirmo la creación
    Entonces se abre la ficha de "Dicen que el faro de Puerto Gris lleva dos noches apagado y…"
    Cuando activo el interruptor "Creencia o rumor"
    Y pulso "Vincular a…" y elijo la ubicación "Puerto Gris"
    Entonces la ficha muestra "Vinculada a" "Puerto Gris" y la marca "Rumor"
    Cuando voy a la sección "Información"
    Y elijo el filtro "Rumor" con el valor "Solo rumores"
    Entonces veo "Dicen que el faro de Puerto Gris lleva dos noches apagado y…" con la insignia "Rumor" y vinculada a "Puerto Gris"
    Cuando pulso Ctrl+K y escribo "faro"
    Entonces veo la información "Dicen que el faro de Puerto Gris lleva dos noches apagado y…" como resultado con la insignia "Rumor"

  @spec-007 @ui @FR-001 @FR-002 @FR-003 @FR-006 @T05 @pending
  Escenario: Mencionar a Elira en el rumor del puerto, abrir su ficha desde la mención y verla en Mencionada en
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y voy a la sección "PNJs" y creo el PNJ "Elira"
    Y voy a la sección "Información" y pulso "Nueva información"
    Y escribo el texto "Dicen que @eli" en la información
    Y elijo la sugerencia "Elira" con el teclado
    Y escribo " vigila el faro" a continuación
    Y confirmo la creación
    Entonces la información muestra "Elira" como mención
    Cuando pulso la mención "Elira"
    Entonces se abre la ficha de "Elira"
    Y la ficha de "Elira" muestra en "Mencionada en" la información "Dicen que Elira vigila el faro"
