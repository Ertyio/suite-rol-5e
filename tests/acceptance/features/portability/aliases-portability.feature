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
# En el paquete un alias es [alias]{.alias} y una mención es un enlace cuyo texto es el que muestra; la marca ?own
# no sale de la aplicación (plan 017 §2.1, §2.5). Los ids de los paquetes hechos a mano son fijos.
@spec-017
Característica: Alias y menciones de texto propio en el paquete
  Para llevarme mis alias y mis menciones en el .zip y recuperarlos igual
  Como DM
  Quiero exportar e importar la campaña sin perder lo que marqué ni el texto que escribí

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Exportar e importar (FR-016, FR-017) ---

  @api @FR-016 @FR-017 @T02 @pending
  Escenario: Exportar e importar alias y menciones
    Dado que existe la organización "Gremio de Mercaderes" con la descripción "Los llaman [la Hermandad de la **Sal**]{.alias}"
    Y que existe el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Debe a @[Gremio de Mercaderes] y a @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Y que existe el PNJ "Duque Aldren"
    Y que el elemento de tipo "PNJ" "Duque Aldren" tiene la parte secreta "En secreto es [el Encapuchado]{.alias}"
    Cuando exporto la campaña "La Costa Rota"
    Entonces la sección "Descripción" de "organizaciones/Gremio de Mercaderes.md" contiene "[la Hermandad de la **Sal**]{.alias}"
    Y la sección "Secreto (solo DM)" de "pnjs/Duque Aldren.md" contiene "[el Encapuchado]{.alias}"
    Y el fichero "pnjs/Elira.md" tiene un enlace a "organizaciones/Gremio de Mercaderes.md" con el texto "Gremio de Mercaderes"
    Y el fichero "pnjs/Elira.md" tiene un enlace a "organizaciones/Gremio de Mercaderes.md" con el texto "los Mercaderes"
    Y ningún fichero de texto del paquete contiene "?own"
    Y ningún fichero de texto del paquete contiene "entity:"
    Cuando importo el último paquete exportado
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Debe a @[Gremio de Mercaderes] y a @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Cuando consulto la organización "Gremio de Mercaderes"
    Entonces el campo "description" de la respuesta es "Los llaman [la Hermandad de la **Sal**]{.alias}"
    Cuando busco "hermandad sal"
    Entonces el resultado "Gremio de Mercaderes" tiene el alias "la Hermandad de la Sal"
    Cuando busco "encapuchado"
    Entonces el resultado "Duque Aldren" indica la coincidencia en "secret"

  @api @FR-017 @T02 @pending
  Escenario: Exportar dos veces con alias da lo mismo
    Dado que existe la organización "Gremio de Mercaderes" con la descripción "Los llaman [la Hermandad de la Sal]{.alias}"
    Y que existe el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Debe a @[los Mercaderes](organización: Gremio de Mercaderes)?own"
    Cuando exporto la campaña "La Costa Rota"
    Y pasa un instante
    Y exporto la campaña "La Costa Rota"
    Entonces los dos últimos paquetes exportados tienen los mismos ficheros, en el mismo orden, y los mismos contenidos

  @api @FR-017 @T02 @pending
  Escenario: Importar un enlace con otro texto da una mención de texto propio
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con alias
      ---
      """
    Y que el paquete a importar tiene el fichero "organizaciones/Gremio de Mercaderes.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000001
      tipo: organizacion
      nombre: Gremio de Mercaderes
      ---
      ## Descripción

      Los llaman [la Hermandad de la Sal]{.alias}.
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      ---
      ## Descripción

      Debe a [GREMIO DE MERCADERES](<../organizaciones/Gremio de Mercaderes.md>), a [los Mercaderes](<../organizaciones/Gremio de Mercaderes.md>) y a [la Hermandad de la Sal]{.alias}.
      """
    Cuando compruebo el paquete
    Entonces la respuesta tiene el estado 200
    Y el campo "importable" de la respuesta es "true"
    Y la lista "errors" de la respuesta está vacía
    Y la lista "warnings" de la respuesta está vacía
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "Mundo con alias"
    Y consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Debe a @[Gremio de Mercaderes], a @[los Mercaderes](organización: Gremio de Mercaderes)?own y a [la Hermandad de la Sal]{.alias}."
    Cuando consulto dónde se menciona al elemento de tipo "organización" "Gremio de Mercaderes"
    Entonces la lista de menciones incluye a "Elira" de tipo "PNJ" en "descripción"
    Cuando sugiero menciones para "herm"
    Entonces el resultado "Elira" tiene el alias "la Hermandad de la Sal"

  @api @FR-017 @T02 @pending
  Escenario: Un paquete en formato 1 con un enlace de otro texto también da una mención de texto propio
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 1
      alcance: completa
      nombre: Mundo antiguo
      ---
      """
    Y que el paquete a importar tiene el fichero "ubicaciones/Puerto Gris.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000001
      tipo: ubicacion
      nombre: Puerto Gris
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      ---
      ## Descripción

      Vive en [el puerto](<../ubicaciones/Puerto Gris.md>) y en [Puerto Gris](<../ubicaciones/Puerto Gris.md>).
      """
    Cuando compruebo el paquete
    Entonces el campo "importable" de la respuesta es "true"
    Y la lista "warnings" de la respuesta está vacía
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Cuando paso a la campaña "Mundo antiguo"
    Y consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Vive en @[el puerto](ubicación: Puerto Gris)?own y en @[Puerto Gris]"

  # --- Los documentos del formato (FR-018) ---

  @api @FR-018 @T02 @pending
  Escenario: Los documentos del formato 2 describen el alias y las dos menciones
    Dado que existe el PNJ "Elira"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el fichero "FORMATO.md" contiene "{.alias}"
    Y el fichero "FORMATO.md" contiene "formato: 2"
    Y el fichero "esquema.json" contiene "alias"
    Y el fichero "esquema.json" es un JSON con la clave "$defs"
