# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-013 -> specs/013-portability/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
#
# "el mundo de ejemplo" is described in export.feature. Un paquete se prepara a partir de una exportación (que se
# cambia en memoria) o a mano; los ids de los paquetes hechos a mano son fijos.
@spec-013
Característica: Importar un paquete de campaña
  Para recuperar una campaña, llevarla a otro ordenador o compartirla
  Como DM
  Quiero importar un .zip en el formato de exportación y que se cree una campaña nueva, o nada

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota" con la descripción "Una costa de naufragios y gremios."

  # --- Una campaña nueva con todo (FR-014, FR-015) ---

  @api @FR-014 @T06
  Escenario: Importar crea una campaña nueva con los mismos ids
    Dado que la campaña tiene el mundo de ejemplo
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y estos datos:
      | campo             | valor                   |
      | etiqueta inversa  | hermano de              |
      | categorías        | parentesco;amistad      |
      | vigencia          | Pasada                  |
      | borrador          | sí                      |
      | descripción       | Crecieron en el puerto. |
    Y que la relación "hermana de" está destacada
    Cuando exporto la campaña "La Costa Rota"
    Y importo el último paquete exportado
    Entonces la respuesta tiene el estado 201
    Y el campo "campaign.name" de la respuesta es "La Costa Rota (importada)"
    Y el campo "campaign.id" de la respuesta es un UUID versión 7
    Y la lista "warnings" de la respuesta está vacía
    Cuando consulto la lista de campañas
    Entonces la lista contiene a "La Costa Rota"
    Y la lista contiene a "La Costa Rota (importada)"
    Y la campaña "La Costa Rota (importada)" tiene la descripción "Una costa de naufragios y gremios."
    Y el elemento de tipo "PNJ" "Elira" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "PNJ" "Varo" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "PJ" "Kael" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "PJ" "Lys" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "ubicación" "Puerto Gris" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "ubicación" "Faro Viejo" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "organización" "Gremio de Mercaderes" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "clase u oficio" "Herrero" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "información" "El faro apagado" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "información" "Hay una sirena en la cala." es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y las relaciones libres son las mismas en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y los vínculos fijos tienen los mismos ids en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y la imagen "elira" es la misma en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y la imagen "boceto" es la misma en las campañas "La Costa Rota" y "La Costa Rota (importada)"

  @api @FR-014 @T04
  Escenario: Importar recrea los vínculos, los destacados y los retratos
    Dado que la campaña tiene el mundo de ejemplo
    Y que la pertenencia a "Gremio de Mercaderes" está destacada en el PJ "Kael"
    Y que la actitud del PNJ "Varo" está destacada en el PJ "Kael"
    Cuando exporto la campaña "La Costa Rota"
    Y importo el último paquete exportado
    Y paso a la campaña "La Costa Rota (importada)"
    Y consulto las ubicaciones que frecuenta el PNJ "Elira"
    Entonces la lista de ubicaciones del PNJ incluye "Puerto Gris" con la ruta "Puerto Gris"
    Cuando consulto las organizaciones del PNJ "Elira"
    Entonces la lista de organizaciones incluye a "Gremio de Mercaderes"
    Cuando consulto los miembros de la organización "Gremio de Mercaderes"
    Entonces la lista de miembros incluye al PNJ "Elira"
    Y la lista de miembros incluye al PJ "Kael"
    Cuando consulto las ubicaciones donde opera la organización "Gremio de Mercaderes"
    Entonces la lista de ubicaciones de la organización incluye "Puerto Gris" con la ruta "Puerto Gris"
    Cuando consulto las clases u oficios del PNJ "Elira"
    Entonces la lista contiene a "Herrero"
    Cuando consulto las ubicaciones conocidas del PJ "Kael"
    Entonces la lista de ubicaciones del PJ incluye "Puerto Gris"
    Cuando consulto las actitudes del PNJ "Varo"
    Entonces la lista de actitudes incluye al PJ "Kael" con la actitud "Confía" y la nota "Le debe un favor."
    Y la actitud del PNJ "Varo" está destacada en el PJ "Kael"
    Y la pertenencia a "Gremio de Mercaderes" está destacada en el PJ "Kael"
    Cuando consulto la ubicación "Faro Viejo"
    Entonces la ubicación superior es "Puerto Gris"
    Cuando consulto el PNJ "Elira"
    Entonces el campo "portraitImageId" de la respuesta es la imagen "elira"
    Cuando consulto la información "El faro apagado"
    Entonces la información "El faro apagado" trata de la entidad de tipo "PNJ" "Elira"

  @api @FR-014 @T04
  Escenario: Importar reconstruye los textos, la búsqueda y las menciones
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y importo el último paquete exportado
    Y paso a la campaña "La Costa Rota (importada)"
    Y consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Vive en @[Puerto Gris]."
    Y el campo "motivations" de la respuesta es "Quiere reabrir la forja."
    Y el campo "secret" de la respuesta es "Debe dinero al Gremio."
    Cuando busco "forja"
    Entonces los resultados incluyen a "Elira"
    Cuando consulto dónde se menciona al elemento de tipo "ubicación" "Puerto Gris"
    Entonces la lista de menciones incluye a "Elira" de tipo "PNJ" en "descripción"
    Cuando consulto la información "El faro apagado"
    Entonces el campo "text" de la respuesta es el texto con menciones "El faro se apagó hace tres noches. @[Elira] lo vio."
    Cuando consulto el conocimiento común del elemento de tipo "organización" "Gremio de Mercaderes"
    Entonces el campo "text" de la respuesta es "Comercian con sal y especias."
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de Mercaderes" tiene el texto con menciones "Comercian con sal y especias."

  @api @FR-014 @T04
  Escenario: El nombre de la campaña sale de Campaña.md
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y renombro la campaña "La Costa Rota" como "Copia vieja"
    Y importo el último paquete exportado
    Entonces la respuesta tiene el estado 201
    Y el campo "campaign.name" de la respuesta es "La Costa Rota"
    Y la lista "warnings" de la respuesta está vacía

  @api @FR-015 @T04
  Escenario: Nombre ya usado: (importada), (importada 2)
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y importo el último paquete exportado
    Entonces la respuesta tiene el estado 201
    Y el campo "campaign.name" de la respuesta es "La Costa Rota (importada)"
    Cuando importo el último paquete exportado
    Entonces el campo "campaign.name" de la respuesta es "La Costa Rota (importada 2)"
    Cuando importo el último paquete exportado
    Entonces el campo "campaign.name" de la respuesta es "La Costa Rota (importada 3)"
    Cuando consulto la lista de campañas
    Entonces la respuesta tiene 4 elementos
    Y la campaña "La Costa Rota" tiene la descripción "Una costa de naufragios y gremios."
    Cuando paso a la campaña "La Costa Rota"
    Y consulto la lista de PNJs
    Entonces la lista contiene a "Elira"
    Y la lista contiene a "Varo"

  # --- Comprobar (FR-016) ---

  @api @FR-016 @T04
  Escenario: Comprobar no crea nada
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el paquete a importar tiene el fichero "pnjs/Varo el Joven.md":
      """
      ---
      tipo: pnj
      nombre: Varo el Joven
      miembro_de: [organizaciones/Gremio.md]
      ---
      """
    Y compruebo el paquete
    Entonces la respuesta tiene el estado 200
    Y el campo "importable" de la respuesta es "true"
    Y la lista "errors" de la respuesta está vacía
    Y la lista "warnings" de la respuesta tiene 1 elementos
    Y no existe ninguna campaña que no sea del escenario
    Y no quedan ficheros temporales

  @api @FR-016 @FR-017 @T04
  Escenario: Comprobar con errores los lista y no crea nada
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "estado_narrativo: vivo" por "estado_narrativo: perdida"
    Y compruebo el paquete
    Entonces la respuesta tiene el estado 200
    Y el campo "importable" de la respuesta es "false"
    Y la lista "errors" de la respuesta tiene 1 elementos
    Y entre los errors hay uno de "pnjs/Elira.md" en la línea de "estado_narrativo: perdida" con el mensaje "«estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto"
    Y no existe ninguna campaña que no sea del escenario
    Y no quedan ficheros temporales

  # --- Errores (FR-017, FR-021) ---

  @api @FR-017 @T04
  Escenario: Un fichero que no es .zip
    Cuando importo el fichero "notas.txt" que no es un zip
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y la lista "errors" de la respuesta tiene 1 elementos
    Y no existe ninguna campaña que no sea del escenario
    Y no quedan ficheros temporales

  @api @FR-017 @T04
  Escenario: Un .zip dañado
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y importo el último paquete exportado, truncado a la mitad
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y la lista "errors" de la respuesta tiene 1 elementos
    Y no existe ninguna campaña que no sea del escenario
    Y no quedan ficheros temporales

  @api @FR-017 @T04
  Escenario: Sin Campaña.md
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el paquete a importar no tiene el fichero "Campaña.md"
    Y importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de alguno de los ficheros "Campaña.md"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-017 @T04
  Escenario: Versión más nueva
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que en el fichero "Campaña.md" del paquete a importar cambio "formato: 2" por "formato: 3"
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "estado_narrativo: vivo" por "estado_narrativo: perdida"
    Y importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y la lista "errors" de la respuesta tiene 1 elementos
    Y entre los errors hay uno de "Campaña.md" con el mensaje "Este fichero es de una versión más nueva de la aplicación"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-017 @T04
  Escenario: YAML no válido con su línea
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "tipo: pnj" por "tipo: pnj: otro"
    Y importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "pnjs/Elira.md" en la línea de "tipo: pnj: otro"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-017 @T04
  Esquema del escenario: Un error de YAML se explica solo en español
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "<antes>" por "<después>"
    Y compruebo el paquete
    Entonces el campo "importable" de la respuesta es "false"
    Y entre los errors hay uno de "pnjs/Elira.md" con el mensaje "<mensaje>"

    Ejemplos:
      | antes         | después        | mensaje                                                                          |
      | roles: [      | roles: [[      | la cabecera no es YAML válido: falta cerrar un «[» o una «,» entre sus elementos |
      | nombre: Elira | nombre: 'Elira | la cabecera no es YAML válido: faltan las comillas de cierre                     |

  @api @FR-017 @T04
  Esquema del escenario: Valor no admitido
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "<antes>" por "<después>"
    Y importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "pnjs/Elira.md" en la línea de "<después>" con el mensaje "<mensaje>"
    Y no existe ninguna campaña que no sea del escenario

    Ejemplos:
      | antes                         | después                      | mensaje                                                                                              |
      | estado_narrativo: vivo        | estado_narrativo: perdida    | «estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto                  |
      | relacion_con_la_party: aliado | relacion_con_la_party: lejano | «relacion_con_la_party» no admite «lejano». Valores: desconocido, aliado, acompañante, ex-acompañante, enemigo |

  @api @FR-017 @T04
  Escenario: Falta una clave obligatoria
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "nombre: Elira" por "distintivo: la herrera"
    Y importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "pnjs/Elira.md" que dice "nombre"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-017 @T04
  Escenario: Ids repetidos
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el fichero "pnjs/Varo.md" del paquete a importar lleva el mismo id que "pnjs/Elira.md"
    Y importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de alguno de los ficheros "pnjs/Elira.md;pnjs/Varo.md"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-017 @T04
  Escenario: Nombres repetidos
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el paquete a importar tiene el fichero "pnjs/Otra Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      ---
      """
    Y importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de alguno de los ficheros "pnjs/Elira.md;pnjs/Otra Elira.md"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-017 @T04
  Escenario: El mismo nombre con otro distintivo es válido
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el paquete a importar tiene el fichero "pnjs/Elira (la bruja).md":
      """
      ---
      tipo: pnj
      nombre: Elira
      distintivo: la bruja
      ---
      """
    Y importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía

  @api @FR-017 @T04
  Escenario: Imagen no válida: no es PNG, JPEG ni WebP
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el contenido de "imagenes/elira.png" en el paquete a importar es un PDF
    Y importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de alguno de los ficheros "imagenes/elira.png"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-017 @T04
  Escenario: Imagen no válida: más de 10 MB
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el contenido de "imagenes/elira.png" en el paquete a importar es una imagen PNG de 10 MiB más un byte
    Y importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de alguno de los ficheros "imagenes/elira.png"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-017 @T04
  Esquema del escenario: Ruta fuera del paquete
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el paquete a importar tiene la entrada "<ruta>" con el texto "fuera"
    Y importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de alguno de los ficheros "<ruta>"
    Y no existe ninguna campaña que no sea del escenario
    Y no quedan ficheros temporales

    Ejemplos:
      | ruta                |
      | ../fuera.md         |
      | /absoluta/fuera.md  |
      | pnjs/../../fuera.md |

  @api @FR-021 @T04
  Escenario: Más de 1 GB se rechaza antes de leerlo
    Cuando importo un paquete que declara más de 1 GiB
    Entonces la respuesta tiene el estado 413
    Y el problema es "payload-too-large"
    Y el problema dice "El fichero supera el límite de 1 GB"
    Cuando compruebo un paquete que declara más de 1 GiB
    Entonces la respuesta tiene el estado 413
    Y el problema es "payload-too-large"
    Y no existe ninguna campaña que no sea del escenario
    Y no quedan ficheros temporales

  @api @FR-017 @T04
  Escenario: Con errores no se crea nada y se listan todos
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "estado_narrativo: vivo" por "estado_narrativo: perdida"
    Y que en el fichero "ubicaciones/Puerto Gris.md" del paquete a importar cambio "tipo: ubicacion" por "tipo: ubicacion: otra"
    Y que el contenido de "imagenes/boceto.png" en el paquete a importar es un PDF
    Y que el paquete a importar tiene la entrada "../fuera.md" con el texto "fuera"
    Y importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y la lista "errors" de la respuesta tiene 4 elementos
    Y los errors son de estos ficheros, sin importar el orden:
      | pnjs/Elira.md              |
      | ubicaciones/Puerto Gris.md |
      | imagenes/boceto.png        |
      | ../fuera.md                |
    Y entre los errors hay uno de "pnjs/Elira.md" en la línea de "estado_narrativo: perdida" con el mensaje "«estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto"
    Y entre los errors hay uno de "ubicaciones/Puerto Gris.md" en la línea de "tipo: ubicacion: otra"
    Y no existe ninguna campaña que no sea del escenario
    Y no quedan ficheros temporales

  # --- Lo que se escribe a mano (FR-018) ---

  @api @FR-018 @T04
  Escenario: Un texto editado a mano se aplica
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "Quiere reabrir la forja." por "Quiere cerrar la forja para siempre."
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "estado_narrativo: vivo" por "estado_narrativo: desaparecido"
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "roles: [herrera]" por "roles: [herrera, mentora]"
    Y que en el fichero "pnjs/Varo.md" del paquete a importar cambio "Hermano de Elira." por "Hermano menor de Elira."
    Y que en el fichero "pjs/Kael.md" del paquete a importar cambio "jugador: Marta" por "jugador: Pedro"
    Y importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto el PNJ "Elira"
    Entonces el campo "motivations" de la respuesta es "Quiere cerrar la forja para siempre."
    Y la lista "roles" de la respuesta contiene exactamente "herrera;mentora"
    Cuando consulto la lista de PNJs
    Entonces en la lista, el PNJ "Elira" tiene la relación con la party "Aliado" y el estado narrativo "Desaparecido"
    Cuando consulto el PNJ "Varo"
    Entonces el campo "description" de la respuesta es "Hermano menor de Elira."
    Cuando consulto el PJ "Kael"
    Entonces el campo "player" de la respuesta es "Pedro"

  @api @FR-018 @T04
  Escenario: Un fichero sin id crea una entidad
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el paquete a importar tiene el fichero "pnjs/Varo el Joven.md":
      """
      ---
      tipo: pnj
      nombre: Varo el Joven
      ---
      """
    Y importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto la lista de PNJs
    Entonces la lista contiene a "Varo el Joven"
    Y la lista contiene a "Elira"
    Y el elemento de tipo "PNJ" "Varo el Joven" de la campaña "La Costa Rota (importada)" tiene un id nuevo UUID versión 7

  @api @FR-018 @FR-019 @T04
  Escenario: Un fichero borrado no se importa
    Dado que la campaña tiene el mundo de ejemplo
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el paquete a importar no tiene el fichero "pnjs/Varo.md"
    Y importo el paquete
    Entonces la respuesta tiene el estado 201
    Y entre los warnings hay uno de "pnjs/Elira.md" que dice "pnjs/Varo.md"
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto la lista de PNJs
    Entonces la lista contiene a "Elira"
    Y la lista no contiene a "Varo"
    Cuando consulto las relaciones libres
    Entonces ninguna fila tiene relación libre
    Cuando consulto las actitudes hacia el PJ "Kael"
    Entonces la respuesta es una lista vacía

  @api @FR-018 @T04
  Escenario: Referencias por ruta, ruta relativa o id
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 1
      alcance: completa
      nombre: Mundo escrito a mano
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
    Y que el paquete a importar tiene el fichero "ubicaciones/Faro Viejo.md":
      """
      ---
      tipo: ubicacion
      nombre: Faro Viejo
      dentro_de: 0197a000-0000-7000-8000-000000000001
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      frecuenta: [ubicaciones/Puerto Gris.md]
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Varo.md":
      """
      ---
      tipo: pnj
      nombre: Varo
      frecuenta: [../ubicaciones/Puerto Gris.md]
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Kora.md":
      """
      ---
      tipo: pnj
      nombre: Kora
      frecuenta: [0197a000-0000-7000-8000-000000000001]
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y el campo "campaign.name" de la respuesta es "Mundo escrito a mano"
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "Mundo escrito a mano"
    Y consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la lista incluye al PNJ "Elira" en la ubicación "Puerto Gris"
    Y la lista incluye al PNJ "Varo" en la ubicación "Puerto Gris"
    Y la lista incluye al PNJ "Kora" en la ubicación "Puerto Gris"
    Cuando consulto la ubicación "Faro Viejo"
    Entonces la ubicación superior es "Puerto Gris"

  @api @FR-018 @T04
  Escenario: Un enlace a otro fichero es una mención
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 1
      alcance: completa
      nombre: Mundo con menciones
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
    Y que el paquete a importar tiene el fichero "pnjs/Varo.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000002
      tipo: pnj
      nombre: Varo
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      ---
      ## Descripción

      Vive en [el puerto](<../ubicaciones/Puerto Gris.md>), odia [la web](https://example.com) y a [Varo](entity:0197a000-0000-7000-8000-000000000002).
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "Mundo con menciones"
    Y consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Vive en @[el puerto](ubicación: Puerto Gris)?own, odia [la web](https://example.com) y a @[Varo]."
    Cuando consulto dónde se menciona al elemento de tipo "ubicación" "Puerto Gris"
    Entonces la lista de menciones incluye a "Elira" de tipo "PNJ" en "descripción"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Varo"
    Entonces la lista de menciones incluye a "Elira" de tipo "PNJ" en "descripción"

  # --- Avisos (FR-019) ---

  @api @FR-019 @T04
  Escenario: Referencia a algo ausente: aviso
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el paquete a importar tiene el fichero "pnjs/Varo el Joven.md":
      """
      ---
      tipo: pnj
      nombre: Varo el Joven
      miembro_de: [organizaciones/Gremio.md]
      ---
      """
    Y importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta tiene 1 elementos
    Y entre los warnings hay uno de "pnjs/Varo el Joven.md" en la línea de "miembro_de: [organizaciones/Gremio.md]" con el mensaje "no existe «organizaciones/Gremio.md»; no se crea el vínculo"
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto las organizaciones del PNJ "Varo el Joven"
    Entonces la respuesta es una lista vacía

  @api @FR-019 @T04
  Esquema del escenario: Un retrato, una clase o una ubicación ausentes se dejan fuera con aviso
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el paquete a importar tiene el fichero "pnjs/Varo el Joven.md":
      """
      ---
      tipo: pnj
      nombre: Varo el Joven
      ---
      """
    Y que en la cabecera de "pnjs/Varo el Joven.md" del paquete a importar añado la línea "<línea>"
    Y importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta tiene 1 elementos
    Y entre los warnings hay uno de "pnjs/Varo el Joven.md" en la línea de "<línea>" que dice "<ausente>"
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto el PNJ "Varo el Joven"
    Entonces el campo "portraitImageId" de la respuesta no existe

    Ejemplos:
      | línea                          | ausente               |
      | retrato: imagenes/nada.png     | imagenes/nada.png     |
      | clases: [clases/Nada.md]       | clases/Nada.md        |
      | frecuenta: [ubicaciones/Nada.md] | ubicaciones/Nada.md |

  @api @FR-019 @T04
  Escenario: Una mención a algo ausente queda como texto con su nombre
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "Vive en" por "Vive cerca de @[Faro Perdido](entity:0197a000-0000-7000-8000-0000000000ff) y en"
    Y importo el paquete
    Entonces la respuesta tiene el estado 201
    Y entre los warnings hay uno de "pnjs/Elira.md" en la línea de "Vive cerca de" que dice "Faro Perdido"
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es el texto con menciones "Vive cerca de Faro Perdido y en @[Puerto Gris]."

  @api @FR-019 @T04
  Escenario: Dos imágenes iguales: aviso, se importa una
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 1
      alcance: completa
      nombre: Dos imágenes
      imagenes:
        - id: 0197a000-0000-7000-8000-0000000000a1
          nombre: a
          fichero: imagenes/a.png
        - id: 0197a000-0000-7000-8000-0000000000b1
          nombre: b
          fichero: imagenes/b.png
      ---
      """
    Y que el paquete a importar tiene el fichero "imagenes/a.png" con el contenido de la imagen "elira.png"
    Y que el paquete a importar tiene el fichero "imagenes/b.png" con el contenido de la imagen "elira.png"
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      retrato: imagenes/b.png
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta tiene 1 elementos
    Y entre los warnings hay uno con el mensaje "imagenes/b.png es igual que imagenes/a.png; se importa una vez"
    Cuando paso a la campaña "Dos imágenes"
    Y consulto la galería de imágenes
    Entonces la respuesta tiene 1 elementos
    Cuando consulto el PNJ "Elira"
    Entonces el campo "portraitImageId" de la respuesta es la imagen "a"

  @api @FR-019 @T04
  Escenario: Clave desconocida: aviso
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que en la cabecera de "pnjs/Elira.md" del paquete a importar añado la línea "apodo: la Chispa"
    Y importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta tiene 1 elementos
    Y entre los warnings hay uno de "pnjs/Elira.md" en la línea de "apodo: la Chispa" que dice "apodo"
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto el PNJ "Elira"
    Entonces el campo "name" de la respuesta es "Elira"

  @api @FR-019 @T04
  Escenario: Fichero fuera de sitio: aviso
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que el paquete a importar tiene la entrada "notas/ideas.md" con el texto "Ideas sueltas"
    Y que el paquete a importar tiene la entrada "pnjs/lista.txt" con el texto "Una lista"
    Y que el paquete a importar tiene la entrada "LEEME.md" con el texto "Hola"
    Y importo el paquete
    Entonces la respuesta tiene el estado 201
    Y los warnings son de estos ficheros, sin importar el orden:
      | notas/ideas.md |
      | pnjs/lista.txt |
      | LEEME.md       |

  @api @FR-019 @T04
  Escenario: Alcance parcial se importa
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que en el fichero "Campaña.md" del paquete a importar cambio "alcance: completa" por "alcance: parcial"
    Y importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta tiene 1 elementos
    Y entre los warnings hay uno de "Campaña.md" en la línea de "alcance: parcial" que dice "parcial"
    Y el campo "campaign.name" de la respuesta es "La Costa Rota (importada)"

  @api @FR-019 @T04
  Escenario: La sección Vínculos y la línea del retrato se ignoran sin aviso
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Y que preparo para importar el último paquete exportado
    Y que al final del fichero "pnjs/Elira.md" del paquete a importar añado la línea "- inventado: [Nada](nada.md)"
    Y que en el fichero "pnjs/Elira.md" del paquete a importar cambio "![Retrato](../imagenes/elira.png)" por "![Retrato](../imagenes/otra.png)"
    Y importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto el PNJ "Elira"
    Entonces el campo "portraitImageId" de la respuesta es la imagen "elira"

  # --- Conocimiento común (FR-010, FR-020) ---

  @api @FR-010 @T04
  Escenario: La copia de un origen borrado se conserva
    Dado que la campaña tiene el mundo de ejemplo
    Cuando elimino el elemento de tipo "organización" "Gremio de Mercaderes"
    Entonces la respuesta tiene el estado 204
    Cuando exporto la campaña "La Costa Rota"
    Entonces la cabecera de "pjs/Kael.md" incluye la línea "origen_id:" con el id del elemento de tipo "organización" "Gremio de Mercaderes"
    Y la cabecera de "pjs/Kael.md" no tiene ninguna línea que empiece por "origen: "
    Y la cabecera de "pjs/Kael.md" incluye la línea "nombre_origen: Gremio de Mercaderes"
    Y la subsección "Gremio de Mercaderes" de "pjs/Kael.md" no enlaza a nada y dice "Comercian con sal y especias."
    Cuando importo el último paquete exportado
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Dado que el elemento borrado de tipo "organización" "Gremio de Mercaderes" de la campaña "La Costa Rota" se recuerda también en "La Costa Rota (importada)"
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la respuesta tiene el estado 200
    Y la copia del elemento de tipo "organización" "Gremio de Mercaderes" tiene el texto con menciones "Comercian con sal y especias."
    Y la copia del elemento de tipo "organización" "Gremio de Mercaderes" conserva el nombre "Gremio de Mercaderes" y su fuente ya no existe

  @api @FR-020 @T04
  Escenario: Desactualizado se recalcula al importar
    Dado que la campaña tiene el mundo de ejemplo
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de Mercaderes" es "Ahora también venden armas."
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "clase u oficio" "Herrero"
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de Mercaderes" está desactualizada
    Y la copia del elemento de tipo "clase u oficio" "Herrero" está al día
    Cuando exporto la campaña "La Costa Rota"
    Y importo el último paquete exportado
    Y paso a la campaña "La Costa Rota (importada)"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "organización" "Gremio de Mercaderes" está desactualizada
    Y la copia del elemento de tipo "organización" "Gremio de Mercaderes" tiene el texto con menciones "Comercian con sal y especias."
    Y la copia del elemento de tipo "clase u oficio" "Herrero" está al día

  # --- Ida y vuelta (FR-022) ---

  @api @FR-022 @T04
  Escenario: Importar y reexportar da lo mismo
    Dado que la campaña tiene el mundo de ejemplo
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y estos datos:
      | campo             | valor                   |
      | etiqueta inversa  | hermano de              |
      | categorías        | parentesco;amistad      |
      | vigencia          | Pasada                  |
      | borrador          | sí                      |
      | descripción       | Crecieron en el puerto. |
    Y que la relación "hermana de" está destacada
    Y que la pertenencia a "Gremio de Mercaderes" está destacada en el PJ "Kael"
    Y que la actitud del PNJ "Varo" está destacada en el PJ "Kael"
    Y que existe la ubicación "Cala <Sur>/Este"
    Y que existe el PNJ "Ana/Bo"
    Y que existe el PNJ "Ana:Bo"
    Cuando exporto la campaña "La Costa Rota"
    Y importo el último paquete exportado
    Y exporto la campaña "La Costa Rota (importada)"
    Entonces el primer y el último paquete exportados son iguales salvo que la campaña se llama "La Costa Rota (importada)" y no "La Costa Rota"

  # --- Interfaz (FR-013, FR-016, FR-017, NFR-006) ---

  @ui @FR-013 @FR-016 @T05
  Escenario: Comprobar sin importar
    Dado que la campaña tiene el mundo de ejemplo
    Y que tengo el paquete "La Costa Rota.zip" exportado de la campaña "La Costa Rota"
    Cuando abro la lista de campañas
    Y pulso "Importar campaña"
    Entonces se abre el diálogo "Importar campaña" con "Elegir fichero", "o arrastra un fichero aquí", "Comprobar" e "Importar"
    Y "Comprobar" e "Importar" están desactivados
    Cuando elijo el fichero "La Costa Rota.zip" en "Elegir fichero"
    Entonces el diálogo muestra el nombre "La Costa Rota.zip"
    Y "Comprobar" e "Importar" están activados
    Cuando pulso "Comprobar"
    Entonces veo "El fichero se puede importar"
    Y la lista de campañas sigue teniendo solo "La Costa Rota"

  @ui @FR-016 @T05
  Escenario: Comprobar separa los errores de los avisos
    Dado que la campaña tiene el mundo de ejemplo
    Y que tengo el paquete "Con error y aviso.zip" con "estado_narrativo: perdida" en "pnjs/Elira.md" y el fichero "pnjs/Varo el Joven.md" que pide el vínculo "organizaciones/Gremio.md"
    Cuando abro la lista de campañas
    Y pulso "Importar campaña"
    Y elijo el fichero "Con error y aviso.zip" en "Elegir fichero"
    Y pulso "Comprobar"
    Entonces veo "El fichero no se puede importar"
    Y la lista "Errores" dice "«estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto"
    Y bajo el encabezado "Avisos" la lista "Avisos" dice "pnjs/Varo el Joven.md, línea 4: no existe «organizaciones/Gremio.md»; no se crea el vínculo"

  @ui @FR-013 @FR-014 @FR-015 @T05
  Escenario: Importar abre la campaña nueva
    Dado que la campaña tiene el mundo de ejemplo
    Y que tengo el paquete "La Costa Rota.zip" exportado de la campaña "La Costa Rota"
    Cuando abro la lista de campañas
    Y pulso "Importar campaña"
    Y elijo el fichero "La Costa Rota.zip" en "Elegir fichero"
    Y pulso "Importar"
    Entonces el diálogo muestra "Importando…" y sus acciones están desactivadas
    Y el diálogo se cierra
    Y se abre la campaña "La Costa Rota (importada)"
    Y la lista de campañas tiene "La Costa Rota" y "La Costa Rota (importada)"

  @ui @FR-013 @FR-019 @T05
  Escenario: Avisos tras importar
    Dado que la campaña tiene el mundo de ejemplo
    Y que tengo el paquete "Con aviso.zip" con el fichero "pnjs/Varo el Joven.md" que pide el vínculo "organizaciones/Gremio.md"
    Cuando abro la lista de campañas
    Y pulso "Importar campaña"
    Y elijo el fichero "Con aviso.zip" en "Elegir fichero"
    Y pulso "Importar"
    Entonces se abre la campaña "La Costa Rota (importada)"
    Y se abre el diálogo "Campaña importada con avisos"
    Y el diálogo lista "pnjs/Varo el Joven.md, línea 4: no existe «organizaciones/Gremio.md»; no se crea el vínculo"
    Cuando pulso "Entendido"
    Entonces el diálogo se cierra
    Y la campaña "La Costa Rota (importada)" sigue abierta

  @ui @FR-013 @FR-017 @T05
  Escenario: Un fichero con errores no se importa
    Dado que la campaña tiene el mundo de ejemplo
    Y que tengo el paquete "Con error.zip" con "estado_narrativo: perdida" en "pnjs/Elira.md"
    Cuando abro la lista de campañas
    Y pulso "Importar campaña"
    Y elijo el fichero "Con error.zip" en "Elegir fichero"
    Y pulso "Importar"
    Entonces veo "No se ha importado nada"
    Y el diálogo lista "pnjs/Elira.md, línea" y "«estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto"
    Y la lista de campañas sigue teniendo solo "La Costa Rota"

  @ui @NFR-006 @T05
  Escenario: Exportar e importar solo con el teclado
    Dado que la campaña tiene el mundo de ejemplo
    Y que tengo el paquete "La Costa Rota.zip" exportado de la campaña "La Costa Rota"
    Cuando abro la campaña "La Costa Rota" y llego con Tab al botón "Exportar campaña"
    Y pulso Intro
    Entonces el navegador descarga "La Costa Rota.zip"
    Cuando abro la lista de campañas y llego con Tab al botón "Importar campaña"
    Y pulso Intro
    Entonces se abre el diálogo "Importar campaña" y el foco está dentro de él
    Cuando llego con Tab a "Elegir fichero", pulso Intro y elijo "La Costa Rota.zip"
    Y llego con Tab a "Comprobar" y pulso Intro
    Entonces veo "El fichero se puede importar"
    Cuando llego con Tab a "Importar" y pulso Intro
    Entonces se abre la campaña "La Costa Rota (importada)"
