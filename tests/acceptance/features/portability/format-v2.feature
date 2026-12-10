# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-014 -> specs/014-world-concepts/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
#
# Formato 2 = formato 1 + conceptos (carpeta conceptos/), descripción y especializaciones de las clases, y «sobre»
# hacia conceptos y clases. Los ids de los paquetes hechos a mano son fijos.
@spec-014
Característica: El paquete de campaña en formato 2
  Para llevarme conceptos, descripciones de oficios y especializaciones en el .zip y recuperarlos igual
  Como DM
  Quiero exportar e importar la campaña con lo nuevo, y que los paquetes antiguos sigan valiendo

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota" con la descripción "Una costa de naufragios y gremios."

  # --- La versión (FR-021) ---

  @api @FR-021 @T02 @pending
  Escenario: Exportar en formato 2
    Dado que existe el concepto "Lengua de las Mareas"
    Cuando exporto la campaña "La Costa Rota"
    Entonces la cabecera de "Campaña.md" incluye la línea "formato: 2"
    Y el paquete tiene el fichero "FORMATO.md"
    Y el paquete tiene el fichero "esquema.json"
    Y el fichero "FORMATO.md" contiene "formato: 2"
    Y el fichero "FORMATO.md" contiene "tipo: concepto"
    Y el fichero "FORMATO.md" contiene "conceptos/"
    Y el fichero "esquema.json" contiene "concepto"
    Y el fichero "esquema.json" contiene "tipos"
    Y el fichero "esquema.json" es un JSON con la clave "$defs"

  @api @FR-021 @FR-023 @T03 @pending
  Escenario: Los documentos del formato 2 describen las clases
    Dado que existe la clase u oficio "Herrero"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el fichero "FORMATO.md" contiene "especializacion_de"
    Y el fichero "FORMATO.md" contiene "## Descripción"
    Y el fichero "esquema.json" contiene "especializacion_de"

  # --- Conceptos en el paquete (FR-022) ---

  @api @FR-022 @T02 @pending
  Escenario: Conceptos en el paquete
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PJ "Kael"
    Y que existe el concepto "Lengua de las Mareas" con los tipos "idioma; tradición"
    Y que el campo "descripción" del elemento de tipo "concepto" "Lengua de las Mareas" tiene el texto "La hablan los pescadores de @[Puerto Gris]"
    Y que el elemento de tipo "concepto" "Lengua de las Mareas" tiene la parte secreta "Los ahogados la entienden"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros de la costa la usan para cantar las mareas."
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Y que existe la relación libre de "PJ: Kael" hacia "concepto: Lengua de las Mareas" con la etiqueta "habla"
    Y que existe la información "La lengua ya no se habla en la costa"
    Y que la información "La lengua ya no se habla en la costa" está vinculada a la entidad de tipo "concepto" "Lengua de las Mareas"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete tiene el fichero "conceptos/Lengua de las Mareas.md"
    Y la cabecera de "conceptos/Lengua de las Mareas.md" incluye la línea "tipo: concepto"
    Y la cabecera de "conceptos/Lengua de las Mareas.md" incluye la línea "nombre: Lengua de las Mareas"
    Y la cabecera de "conceptos/Lengua de las Mareas.md" incluye la línea "tipos: [idioma, tradición]"
    Y la cabecera de "conceptos/Lengua de las Mareas.md" lleva el id del elemento de tipo "concepto" "Lengua de las Mareas"
    Y la cabecera de "conceptos/Lengua de las Mareas.md" tiene una línea que empieza por "creado: "
    Y la cabecera de "conceptos/Lengua de las Mareas.md" tiene una línea que empieza por "modificado: "
    Y la cabecera de "conceptos/Lengua de las Mareas.md" tiene la clave "conocimiento_comun_modificado"
    Y la cabecera de "conceptos/Lengua de las Mareas.md" no tiene la clave "distintivo"
    Y las secciones de "conceptos/Lengua de las Mareas.md" son, en este orden:
      | Descripción                                |
      | Conocimiento común                         |
      | Secreto (solo DM)                          |
      | Vínculos (generado: se ignora al importar) |
    Y la sección "Descripción" de "conceptos/Lengua de las Mareas.md" contiene "La hablan los pescadores de [Puerto Gris]"
    Y el fichero "conceptos/Lengua de las Mareas.md" tiene un enlace a "ubicaciones/Puerto Gris.md" con el texto "Puerto Gris"
    Y la sección "Conocimiento común" de "conceptos/Lengua de las Mareas.md" es "Los marineros de la costa la usan para cantar las mareas."
    Y la sección "Secreto (solo DM)" de "conceptos/Lengua de las Mareas.md" es "Los ahogados la entienden"
    Y ningún fichero de texto del paquete contiene "entity:"
    Y los vínculos de "conceptos/Lengua de las Mareas.md" incluyen "información" hacia "informacion/La lengua ya no se habla en la costa.md"
    Y los vínculos de "conceptos/Lengua de las Mareas.md" incluyen "menciona" hacia "ubicaciones/Puerto Gris.md"
    Y la cabecera de "pjs/Kael.md" incluye la línea "destino: conceptos/Lengua de las Mareas.md"
    Y la cabecera de "pjs/Kael.md" incluye la línea "origen: conceptos/Lengua de las Mareas.md"
    Y la cabecera de "pjs/Kael.md" incluye la línea "nombre_origen: Lengua de las Mareas"
    Y la subsección "Lengua de las Mareas" de "pjs/Kael.md" enlaza a "conceptos/Lengua de las Mareas.md" y dice "Los marineros de la costa la usan para cantar las mareas."
    Y la cabecera de "informacion/La lengua ya no se habla en la costa.md" tiene en "sobre" una entrada "destino: conceptos/Lengua de las Mareas.md" con su id
    Y los vínculos de "informacion/La lengua ya no se habla en la costa.md" incluyen "sobre" hacia "conceptos/Lengua de las Mareas.md"

  @api @FR-022 @T02 @pending
  Escenario: Dos conceptos homónimos llevan su distintivo y un concepto vacío solo lo básico
    Dado que existe el concepto "Marea" con el distintivo "la corriente"
    Y que existe el concepto "Marea" con el distintivo "el culto"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete tiene el fichero "conceptos/Marea (la corriente).md"
    Y el paquete tiene el fichero "conceptos/Marea (el culto).md"
    Y la cabecera de "conceptos/Marea (el culto).md" incluye la línea "distintivo: el culto"
    Y la cabecera de "conceptos/Marea (el culto).md" no tiene la clave "tipos"
    Y la cabecera de "conceptos/Marea (el culto).md" no tiene la clave "relaciones"
    Y la cabecera de "conceptos/Marea (el culto).md" no tiene la clave "conocimiento_comun_modificado"
    Y las secciones de "conceptos/Marea (el culto).md" son, en este orden:
      | Vínculos (generado: se ignora al importar) |

  @api @FR-022 @T02 @pending
  Escenario: El índice lista los conceptos del mundo después de las clases
    Dado que existe el concepto "Lengua de las Mareas"
    Y que existe el concepto "Cantos de la Costa"
    Y que existe la clase u oficio "Herrero"
    Y que existe la ubicación "Puerto Gris"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el índice de Campaña.md tiene los tipos, en este orden:
      | Ubicaciones        |
      | Clases             |
      | Conceptos del mundo |
    Y bajo "Conceptos del mundo" el índice de Campaña.md lista, en este orden:
      | conceptos/Cantos de la Costa.md   |
      | conceptos/Lengua de las Mareas.md |
    Y bajo "Clases" el índice de Campaña.md lista, en este orden:
      | clases/Herrero.md |

  @api @FR-022 @T02 @pending
  Escenario: Sin conceptos no hay carpeta ni entrada en el índice
    Dado que existe la clase u oficio "Herrero"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete no tiene la carpeta "conceptos"
    Y el índice de Campaña.md tiene los tipos, en este orden:
      | Clases |

  @api @FR-021 @FR-025 @T02 @pending
  Escenario: Exportar dos veces con conceptos da lo mismo
    Dado que existe el concepto "Lengua de las Mareas" con los tipos "idioma; tradición"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros de la costa la usan para cantar las mareas."
    Cuando exporto la campaña "La Costa Rota"
    Y pasa un instante
    Y exporto la campaña "La Costa Rota"
    Entonces los dos últimos paquetes exportados tienen los mismos ficheros, en el mismo orden, y los mismos contenidos

  # --- Formato 1 sigue valiendo (FR-024) ---

  @api @FR-024 @T02 @pending
  Escenario: Un paquete en formato 1 se sigue importando
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 1
      alcance: completa
      nombre: Mundo en formato uno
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
    Y que el paquete a importar tiene el fichero "clases/Herrero.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000002
      tipo: clase
      nombre: Herrero
      ---
      ## Conocimiento común

      Conocen el hierro y el fuego.
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      frecuenta: [ubicaciones/Puerto Gris.md]
      clases: [clases/Herrero.md]
      ---
      """
    Cuando compruebo el paquete
    Entonces la respuesta tiene el estado 200
    Y el campo "importable" de la respuesta es "true"
    Y la lista "errors" de la respuesta está vacía
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y el campo "campaign.name" de la respuesta es "Mundo en formato uno"
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "Mundo en formato uno"
    Y consulto la clase u oficio "Herrero"
    Entonces el campo "description" de la respuesta no existe
    Cuando consulto el conocimiento común del elemento de tipo "clase u oficio" "Herrero"
    Entonces el campo "text" de la respuesta es "Conocen el hierro y el fuego."
    Cuando consulto las clases u oficios del PNJ "Elira"
    Entonces la lista contiene a "Herrero"
    Cuando consulto la lista de conceptos
    Entonces la respuesta es una lista vacía
    Cuando exporto la campaña "Mundo en formato uno"
    Entonces la cabecera de "Campaña.md" incluye la línea "formato: 2"

  @api @FR-024 @T02 @pending
  Escenario: Un formato más nuevo que el 2 se rechaza
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 3
      alcance: completa
      nombre: Mundo del futuro
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "Campaña.md" con el mensaje "Este fichero es de una versión más nueva de la aplicación"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-022 @FR-013 @T02 @pending
  Escenario: Un concepto escrito a mano se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con conceptos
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
    Y que el paquete a importar tiene el fichero "conceptos/Lengua de las Mareas.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000003
      tipo: concepto
      nombre: Lengua de las Mareas
      tipos: [idioma, tradición]
      ---
      ## Descripción

      La hablan los pescadores de [Puerto Gris](<../ubicaciones/Puerto Gris.md>).

      ## Conocimiento común

      Los marineros de la costa la usan para cantar las mareas.

      ## Secreto (solo DM)

      Los ahogados la entienden.
      """
    Y que el paquete a importar tiene el fichero "informacion/Nadie recuerda el origen.md":
      """
      ---
      tipo: informacion
      titulo: Nadie recuerda el origen
      sobre: [conceptos/Lengua de las Mareas.md]
      ---
      Nadie recuerda de dónde viene la lengua.
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "Mundo con conceptos"
    Y consulto el concepto "Lengua de las Mareas"
    Entonces la lista "types" de la respuesta contiene exactamente "idioma; tradición"
    Y el campo "description" de la respuesta es el texto con menciones "La hablan los pescadores de @[Puerto Gris]."
    Y el campo "secret" de la respuesta es "Los ahogados la entienden."
    Cuando consulto el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces el campo "text" de la respuesta es "Los marineros de la costa la usan para cantar las mareas."
    Cuando consulto dónde se menciona al elemento de tipo "ubicación" "Puerto Gris"
    Entonces la lista de menciones incluye a "Lengua de las Mareas" de tipo "concepto" en "descripción"
    Cuando consulto la lista de información
    Entonces en la lista de información, "Nadie recuerda el origen" trata de "Lengua de las Mareas" de tipo "WORLD_CONCEPT"
    Cuando busco "tradicion"
    Entonces los resultados incluyen a "Lengua de las Mareas"

  # --- El límite del bloque en el paquete (FR-024) ---

  @api @FR-024 @T02 @pending
  Esquema del escenario: Un bloque demasiado largo no se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con un bloque largo
      ---
      """
    Y que el paquete a importar tiene el fichero "<carpeta>/<nombre>.md":
      """
      ---
      tipo: <tipo>
      nombre: <nombre>
      ---
      ## Conocimiento común
      """
    Y que al final del fichero "<carpeta>/<nombre>.md" del paquete a importar añado una línea de 20001 veces la letra "k"
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y la lista "errors" de la respuesta tiene 1 elementos
    Y entre los errors hay uno de "<carpeta>/<nombre>.md" con el mensaje "el conocimiento común supera los 20 000 caracteres"
    Y no existe ninguna campaña que no sea del escenario

    Ejemplos:
      | carpeta        | tipo         | nombre               |
      | conceptos      | concepto     | Lengua de las Mareas |
      | clases         | clase        | Herrero              |
      | organizaciones | organizacion | Gremio de la Marea   |
      | ubicaciones    | ubicacion    | Puerto Gris          |

  @api @FR-024 @FR-012 @T02 @pending
  Esquema del escenario: Un bloque de 20 000 caracteres se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con un bloque largo
      ---
      """
    Y que el paquete a importar tiene el fichero "<carpeta>/<nombre>.md":
      """
      ---
      tipo: <tipo>
      nombre: <nombre>
      ---
      ## Conocimiento común
      """
    Y que al final del fichero "<carpeta>/<nombre>.md" del paquete a importar añado una línea de 20000 veces la letra "k"
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "Mundo con un bloque largo"
    Y consulto el conocimiento común del elemento de tipo "<elemento>" "<nombre>"
    Entonces el campo "text" de la respuesta tiene 20000 caracteres

    Ejemplos:
      | carpeta        | tipo         | nombre               | elemento       |
      | conceptos      | concepto     | Lengua de las Mareas | concepto       |
      | clases         | clase        | Herrero              | clase u oficio |
      | organizaciones | organizacion | Gremio de la Marea   | organización   |
      | ubicaciones    | ubicacion    | Puerto Gris          | ubicación      |

  # --- Ida y vuelta con conceptos (FR-025) ---

  @api @FR-025 @T02 @pending
  Escenario: Importar y reexportar con conceptos da lo mismo
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mira"
    Y que existe el concepto "Lengua de las Mareas" con los tipos "idioma; tradición"
    Y que existe el concepto "Marea" con el distintivo "la corriente"
    Y que existe el concepto "Marea" con el distintivo "el culto"
    Y que el campo "descripción" del elemento de tipo "concepto" "Lengua de las Mareas" tiene el texto "La hablan los pescadores de @[Puerto Gris]"
    Y que el elemento de tipo "concepto" "Lengua de las Mareas" tiene la parte secreta "Los ahogados la entienden @[Elira]"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros de la costa la usan para cantar las mareas."
    Y que el PJ "Kael" tiene la copia del conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Y que el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas" es "Los marineros de la costa la usan para cantar las mareas y contar los muertos."
    Y que existe la relación libre de "PJ: Mira" hacia "concepto: Lengua de las Mareas" con la etiqueta "habla"
    Y que existe la información "La lengua ya no se habla en la costa"
    Y que la información "La lengua ya no se habla en la costa" está vinculada a la entidad de tipo "concepto" "Lengua de las Mareas"
    Cuando exporto la campaña "La Costa Rota"
    Y pasa un instante
    Y exporto la campaña "La Costa Rota"
    Entonces los dos últimos paquetes exportados tienen los mismos ficheros, en el mismo orden, y los mismos contenidos
    Cuando importo el último paquete exportado
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Y el elemento de tipo "concepto" "Lengua de las Mareas" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "concepto" "Marea (la corriente)" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "concepto" "Marea (el culto)" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "información" "La lengua ya no se habla en la costa" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y las relaciones libres son las mismas en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la copia del elemento de tipo "concepto" "Lengua de las Mareas" tiene el texto con menciones "Los marineros de la costa la usan para cantar las mareas."
    Y la copia del elemento de tipo "concepto" "Lengua de las Mareas" está desactualizada
    Cuando exporto la campaña "La Costa Rota (importada)"
    Entonces el primer y el último paquete exportados son iguales salvo que la campaña se llama "La Costa Rota (importada)" y no "La Costa Rota"

  # --- Clases con descripción y especializaciones (FR-023) ---

  @api @FR-023 @T03 @pending
  Escenario: Clases con descripción y especializaciones
    Dado que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Grabador"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que existe el concepto "Lengua de las Mareas"
    Y que el elemento de tipo "clase u oficio" "Forjador de ecos" tiene la descripción "Herreros que templan el metal con canciones"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Forjador de ecos" es "Cantan al forjar."
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Grabador"
    Y que existe la información "Los herreros del norte no firman sus piezas"
    Y que la información "Los herreros del norte no firman sus piezas" está vinculada a la entidad de tipo "clase u oficio" "Herrero"
    Y que la información "Los herreros del norte no firman sus piezas" está vinculada a la entidad de tipo "concepto" "Lengua de las Mareas"
    Cuando exporto la campaña "La Costa Rota"
    Entonces las secciones de "clases/Forjador de ecos.md" son, en este orden:
      | Descripción                                |
      | Conocimiento común                         |
      | Vínculos (generado: se ignora al importar) |
    Y la sección "Descripción" de "clases/Forjador de ecos.md" es "Herreros que templan el metal con canciones"
    Y la cabecera de "clases/Forjador de ecos.md" tiene en "especializacion_de" una entrada "destino: clases/Herrero.md" con su id
    Y la cabecera de "clases/Forjador de ecos.md" tiene en "especializacion_de" una entrada "destino: clases/Grabador.md" con su id
    Y la cabecera de "clases/Herrero.md" no tiene la clave "especializacion_de"
    Y la cabecera de "clases/Herrero.md" no cita "clases/Forjador de ecos.md"
    Y los vínculos de "clases/Forjador de ecos.md" incluyen "es especialización de" hacia "clases/Herrero.md"
    Y los vínculos de "clases/Forjador de ecos.md" incluyen "es especialización de" hacia "clases/Grabador.md"
    Y los vínculos de "clases/Herrero.md" incluyen "tiene como especialización" hacia "clases/Forjador de ecos.md"
    Y los vínculos de "clases/Grabador.md" incluyen "tiene como especialización" hacia "clases/Forjador de ecos.md"
    Y la cabecera de "informacion/Los herreros del norte no firman sus piezas.md" tiene en "sobre" una entrada "destino: clases/Herrero.md" con su id
    Y la cabecera de "informacion/Los herreros del norte no firman sus piezas.md" tiene en "sobre" una entrada "destino: conceptos/Lengua de las Mareas.md" con su id
    Y los vínculos de "clases/Herrero.md" incluyen "información" hacia "informacion/Los herreros del norte no firman sus piezas.md"
    Y las secciones de "clases/Herrero.md" son, en este orden:
      | Vínculos (generado: se ignora al importar) |

  @api @FR-023 @FR-024 @T03 @pending
  Escenario: Una especialización escrita a mano se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo de oficios
      ---
      """
    Y que el paquete a importar tiene el fichero "clases/Herrero.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000011
      tipo: clase
      nombre: Herrero
      ---
      ## Descripción

      Trabajan el hierro.
      """
    Y que el paquete a importar tiene el fichero "clases/Grabador.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000013
      tipo: clase
      nombre: Grabador
      ---
      """
    Y que el paquete a importar tiene el fichero "clases/Forjador de ecos.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000012
      tipo: clase
      nombre: Forjador de ecos
      especializacion_de: [clases/Herrero.md, 0197a000-0000-7000-8000-000000000013]
      ---
      ## Descripción

      Herreros que templan el metal con canciones.

      ## Conocimiento común

      Cantan al forjar.
      """
    Y que el paquete a importar tiene el fichero "informacion/Nadie recuerda el origen.md":
      """
      ---
      tipo: informacion
      titulo: Nadie recuerda el origen
      sobre: [clases/Herrero.md]
      ---
      Nadie recuerda de dónde viene el oficio.
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "Mundo de oficios"
    Y consulto las especializaciones de la clase u oficio "Forjador de ecos"
    Entonces los padres de la respuesta son "Herrero;Grabador"
    Cuando consulto las especializaciones de la clase u oficio "Herrero"
    Entonces las especializaciones de la respuesta son "Forjador de ecos"
    Cuando consulto la clase u oficio "Forjador de ecos"
    Entonces el campo "description" de la respuesta es "Herreros que templan el metal con canciones."
    Cuando consulto la lista de información
    Entonces en la lista de información, "Nadie recuerda el origen" trata de "Herrero" de tipo "CHARACTER_CLASS"

  # --- Errores de importación (FR-024) ---

  @api @FR-024 @T03 @pending
  Escenario: Un ciclo en el paquete no se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con un ciclo
      ---
      """
    Y que el paquete a importar tiene el fichero "clases/Forjador de ecos.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000012
      tipo: clase
      nombre: Forjador de ecos
      especializacion_de: [clases/Herrero.md]
      ---
      """
    Y que el paquete a importar tiene el fichero "clases/Herrero.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000011
      tipo: clase
      nombre: Herrero
      especializacion_de: [clases/Forjador de ecos.md]
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y la lista "errors" de la respuesta tiene 1 elementos
    Y entre los errors hay uno de "clases/Herrero.md" en la línea de "especializacion_de" con el mensaje "«especializacion_de» forma un ciclo: Herrero → Forjador de ecos → Herrero"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-024 @T03 @pending
  Escenario: Una clase que es especialización de sí misma no se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con un bucle
      ---
      """
    Y que el paquete a importar tiene el fichero "clases/Herrero.md":
      """
      ---
      tipo: clase
      nombre: Herrero
      especializacion_de: [clases/Herrero.md]
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "clases/Herrero.md" en la línea de "especializacion_de" con el mensaje "«especializacion_de» no puede apuntar a la propia clase"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-024 @T03 @pending
  Escenario: Una especialización hacia algo que no es una clase
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con un destino ajeno
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      ---
      """
    Y que el paquete a importar tiene el fichero "clases/Forjador de ecos.md":
      """
      ---
      tipo: clase
      nombre: Forjador de ecos
      especializacion_de: [pnjs/Elira.md]
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "clases/Forjador de ecos.md" en la línea de "especializacion_de" con el mensaje "«especializacion_de» debe apuntar a una clase"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-024 @T03 @pending
  Escenario: Una información que trata de un tipo que no admite no se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con un sobre ajeno
      ---
      """
    Y que el paquete a importar tiene el fichero "informacion/Otra información.md":
      """
      ---
      tipo: informacion
      titulo: Otra información
      ---
      Un dato cualquiera.
      """
    Y que el paquete a importar tiene el fichero "informacion/Un dato.md":
      """
      ---
      tipo: informacion
      titulo: Un dato
      sobre: [informacion/Otra información.md]
      ---
      Un dato sobre otro dato.
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "informacion/Un dato.md" en la línea de "sobre" que dice "«sobre» no admite"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-024 @T03 @pending
  Escenario: Una especialización hacia un fichero ausente es un aviso
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con una ausencia
      ---
      """
    Y que el paquete a importar tiene el fichero "clases/Forjador de ecos.md":
      """
      ---
      tipo: clase
      nombre: Forjador de ecos
      especializacion_de: [clases/Herrero.md]
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y entre los warnings hay uno de "clases/Forjador de ecos.md" en la línea de "especializacion_de" con el mensaje "no existe «clases/Herrero.md»; no se crea el vínculo"
    Cuando paso a la campaña "Mundo con una ausencia"
    Y consulto las especializaciones de la clase u oficio "Forjador de ecos"
    Entonces los padres de la respuesta son ""

  # --- Ida y vuelta con clases (FR-025) ---

  @api @FR-025 @T03 @pending
  Escenario: Importar y reexportar con especializaciones da lo mismo
    Dado que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Grabador"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que existe el concepto "Lengua de las Mareas"
    Y que el elemento de tipo "clase u oficio" "Forjador de ecos" tiene la descripción "Herreros que templan el metal con canciones"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Herrero" es "Conocen el hierro y el fuego."
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Grabador"
    Y que existe la información "Los herreros del norte no firman sus piezas"
    Y que la información "Los herreros del norte no firman sus piezas" está vinculada a la entidad de tipo "clase u oficio" "Herrero"
    Y que la información "Los herreros del norte no firman sus piezas" está vinculada a la entidad de tipo "concepto" "Lengua de las Mareas"
    Cuando exporto la campaña "La Costa Rota"
    Y pasa un instante
    Y exporto la campaña "La Costa Rota"
    Entonces los dos últimos paquetes exportados tienen los mismos ficheros, en el mismo orden, y los mismos contenidos
    Cuando importo el último paquete exportado
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Y el elemento de tipo "clase u oficio" "Forjador de ecos" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "clase u oficio" "Herrero" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "información" "Los herreros del norte no firman sus piezas" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y los vínculos fijos tienen los mismos ids en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto las especializaciones de la clase u oficio "Forjador de ecos"
    Entonces los padres de la respuesta son "Herrero;Grabador"
    Cuando exporto la campaña "La Costa Rota (importada)"
    Entonces el primer y el último paquete exportados son iguales salvo que la campaña se llama "La Costa Rota (importada)" y no "La Costa Rota"
