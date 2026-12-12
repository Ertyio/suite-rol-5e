# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-016 -> specs/016-objects/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
#
# El formato 2 sigue siendo el 2: las claves nuevas (objetos/, tiene, esta_en, cantidad, unidad) son opcionales.
# En el paquete la cantidad se escribe con punto, tal como se guardó (2.50 sigue siendo 2.50). Los ids de los
# paquetes hechos a mano son fijos.
@spec-016
Característica: Objetos, Tiene y Está en en el paquete de campaña
  Para llevarme los objetos y quién los tiene y dónde están, con sus cantidades, y recuperarlos igual
  Como DM
  Quiero exportar e importar la campaña con objetos, y que los paquetes sin objetos sigan valiendo

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota" con la descripción "Una costa de naufragios y gremios."

  # --- El fichero del objeto (FR-021) ---

  @api @FR-021 @T02 @pending
  Escenario: Objetos en el paquete
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el objeto "Aguja del Alba" con los tipos "reliquia; mágico"
    Y que el campo "descripción" del elemento de tipo "objeto" "Aguja del Alba" tiene el texto "La forjó @[Elira]"
    Y que el elemento de tipo "objeto" "Aguja del Alba" tiene la parte secreta "Late cuando hay un traidor"
    Y que existe la relación libre de "PJ: Kael" hacia "objeto: Aguja del Alba" con la etiqueta "la busca"
    Y que existe la información "Nadie sabe dónde se forjó"
    Y que la información "Nadie sabe dónde se forjó" está vinculada a la entidad de tipo "objeto" "Aguja del Alba"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete tiene el fichero "objetos/Aguja del Alba.md"
    Y la cabecera de "objetos/Aguja del Alba.md" incluye la línea "tipo: objeto"
    Y la cabecera de "objetos/Aguja del Alba.md" incluye la línea "nombre: Aguja del Alba"
    Y la cabecera de "objetos/Aguja del Alba.md" incluye la línea "tipos: [reliquia, mágico]"
    Y la cabecera de "objetos/Aguja del Alba.md" lleva el id del elemento de tipo "objeto" "Aguja del Alba"
    Y la cabecera de "objetos/Aguja del Alba.md" tiene una línea que empieza por "creado: "
    Y la cabecera de "objetos/Aguja del Alba.md" tiene una línea que empieza por "modificado: "
    Y la cabecera de "objetos/Aguja del Alba.md" no tiene la clave "distintivo"
    Y la cabecera de "objetos/Aguja del Alba.md" no tiene la clave "esta_en"
    Y la cabecera de "objetos/Aguja del Alba.md" no tiene la clave "conocimiento_comun_modificado"
    Y las secciones de "objetos/Aguja del Alba.md" son, en este orden:
      | Descripción                                |
      | Secreto (solo DM)                          |
      | Vínculos (generado: se ignora al importar) |
    Y la sección "Descripción" de "objetos/Aguja del Alba.md" contiene "La forjó [Elira]"
    Y el fichero "objetos/Aguja del Alba.md" tiene un enlace a "pnjs/Elira.md" con el texto "Elira"
    Y la sección "Secreto (solo DM)" de "objetos/Aguja del Alba.md" es "Late cuando hay un traidor"
    Y ningún fichero de texto del paquete contiene "entity:"
    Y los vínculos de "objetos/Aguja del Alba.md" incluyen "información" hacia "informacion/Nadie sabe dónde se forjó.md"
    Y los vínculos de "objetos/Aguja del Alba.md" incluyen "menciona" hacia "pnjs/Elira.md"
    Y la cabecera de "pjs/Kael.md" incluye la línea "destino: objetos/Aguja del Alba.md"
    Y la cabecera de "informacion/Nadie sabe dónde se forjó.md" tiene en "sobre" una entrada "destino: objetos/Aguja del Alba.md" con su id
    Y los vínculos de "informacion/Nadie sabe dónde se forjó.md" incluyen "sobre" hacia "objetos/Aguja del Alba.md"

  @api @FR-021 @T02 @pending
  Escenario: Dos objetos homónimos llevan su distintivo y un objeto vacío solo lo básico
    Dado que existe el objeto "Llave" con el distintivo "del faro"
    Y que existe el objeto "Llave" con el distintivo "de la cripta"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete tiene el fichero "objetos/Llave (del faro).md"
    Y el paquete tiene el fichero "objetos/Llave (de la cripta).md"
    Y la cabecera de "objetos/Llave (de la cripta).md" incluye la línea "distintivo: de la cripta"
    Y la cabecera de "objetos/Llave (de la cripta).md" no tiene la clave "tipos"
    Y la cabecera de "objetos/Llave (de la cripta).md" no tiene la clave "relaciones"
    Y la cabecera de "objetos/Llave (de la cripta).md" no tiene la clave "esta_en"
    Y las secciones de "objetos/Llave (de la cripta).md" son, en este orden:
      | Vínculos (generado: se ignora al importar) |

  @api @FR-021 @T02 @pending
  Escenario: El índice lista los objetos después de los conceptos del mundo
    Dado que existe el objeto "Aguja del Alba"
    Y que existe el objeto "Cuerno de Bruma"
    Y que existe el concepto "Lengua de las Mareas"
    Y que existe la clase u oficio "Herrero"
    Y que existe la ubicación "Puerto Gris"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el índice de Campaña.md tiene los tipos, en este orden:
      | Ubicaciones         |
      | Clases              |
      | Conceptos del mundo |
      | Objetos             |
    Y bajo "Objetos" el índice de Campaña.md lista, en este orden:
      | objetos/Aguja del Alba.md  |
      | objetos/Cuerno de Bruma.md |

  @api @FR-021 @T02 @pending
  Escenario: Sin objetos no hay carpeta ni entrada en el índice
    Dado que existe el concepto "Lengua de las Mareas"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete no tiene la carpeta "objetos"
    Y el índice de Campaña.md tiene los tipos, en este orden:
      | Conceptos del mundo |

  @api @FR-021 @FR-023 @T03 @pending
  Escenario: Los documentos del formato 2 describen los objetos, Tiene y Está en
    Dado que existe el objeto "Aguja del Alba"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el fichero "FORMATO.md" contiene "formato: 2"
    Y el fichero "FORMATO.md" contiene "tipo: objeto"
    Y el fichero "FORMATO.md" contiene "objetos/"
    Y el fichero "FORMATO.md" contiene "esta_en"
    Y el fichero "FORMATO.md" contiene "tiene"
    Y el fichero "FORMATO.md" contiene "cantidad"
    Y el fichero "FORMATO.md" contiene "unidad"
    Y el fichero "esquema.json" contiene "objeto"
    Y el fichero "esquema.json" contiene "esta_en"
    Y el fichero "esquema.json" contiene "cantidad"
    Y el fichero "esquema.json" es un JSON con la clave "$defs"

  # --- Tiene y Está en en el paquete (FR-021) ---

  @api @FR-021 @T03 @pending
  Escenario: Tiene y Está en con cantidad en el paquete
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el objeto "lingotes de vidriacanto"
    Y que existe el objeto "Aguja del Alba"
    Y que existe la ubicación "Almacén del puerto"
    Y que el PNJ "Elira" tiene el objeto "lingotes de vidriacanto" con la cantidad "2,50" y la unidad "kg"
    Y que el PNJ "Elira" tiene el objeto "Aguja del Alba" con la unidad "un saco"
    Y que el PJ "Kael" tiene el objeto "Aguja del Alba"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Almacén del puerto" con la cantidad "120" y la unidad "kg"
    Y que el objeto "Aguja del Alba" está en la ubicación "Almacén del puerto" con la cantidad "3"
    Cuando exporto la campaña "La Costa Rota"
    Entonces la cabecera de "pnjs/Elira.md" tiene en "tiene" una entrada "destino: objetos/lingotes de vidriacanto.md" con su id
    Y en la cabecera de "pnjs/Elira.md", la entrada "destino: objetos/lingotes de vidriacanto.md" de "tiene" tiene la línea "cantidad: 2.50"
    Y en la cabecera de "pnjs/Elira.md", la entrada "destino: objetos/lingotes de vidriacanto.md" de "tiene" tiene la línea "unidad: kg"
    Y la cabecera de "pnjs/Elira.md" tiene en "tiene" una entrada "destino: objetos/Aguja del Alba.md" con su id
    Y en la cabecera de "pnjs/Elira.md", la entrada "destino: objetos/Aguja del Alba.md" de "tiene" tiene la línea "unidad: un saco"
    Y en la cabecera de "pnjs/Elira.md", la entrada "destino: objetos/Aguja del Alba.md" de "tiene" no tiene ninguna línea que empiece por "cantidad"
    Y la cabecera de "pjs/Kael.md" tiene en "tiene" una entrada "destino: objetos/Aguja del Alba.md" con su id
    Y en la cabecera de "pjs/Kael.md", la entrada "destino: objetos/Aguja del Alba.md" de "tiene" no tiene ninguna línea que empiece por "cantidad"
    Y en la cabecera de "pjs/Kael.md", la entrada "destino: objetos/Aguja del Alba.md" de "tiene" no tiene ninguna línea que empiece por "unidad"
    Y la cabecera de "objetos/lingotes de vidriacanto.md" tiene en "esta_en" una entrada "destino: ubicaciones/Almacén del puerto.md" con su id
    Y en la cabecera de "objetos/lingotes de vidriacanto.md", la entrada "destino: ubicaciones/Almacén del puerto.md" de "esta_en" tiene la línea "cantidad: 120"
    Y en la cabecera de "objetos/lingotes de vidriacanto.md", la entrada "destino: ubicaciones/Almacén del puerto.md" de "esta_en" tiene la línea "unidad: kg"
    Y en la cabecera de "objetos/Aguja del Alba.md", la entrada "destino: ubicaciones/Almacén del puerto.md" de "esta_en" tiene la línea "cantidad: 3"
    Y en la cabecera de "objetos/Aguja del Alba.md", la entrada "destino: ubicaciones/Almacén del puerto.md" de "esta_en" no tiene ninguna línea que empiece por "unidad"
    # Un vínculo se escribe solo en el fichero de su origen
    Y la cabecera de "objetos/lingotes de vidriacanto.md" no tiene la clave "tiene"
    Y la cabecera de "ubicaciones/Almacén del puerto.md" no tiene la clave "tiene"
    Y la cabecera de "ubicaciones/Almacén del puerto.md" no tiene la clave "esta_en"
    Y los vínculos de "pnjs/Elira.md" incluyen "tiene" hacia "objetos/lingotes de vidriacanto.md"
    Y los vínculos de "objetos/lingotes de vidriacanto.md" incluyen "en manos de" hacia "pnjs/Elira.md"
    Y los vínculos de "objetos/lingotes de vidriacanto.md" incluyen "está en" hacia "ubicaciones/Almacén del puerto.md"
    Y los vínculos de "ubicaciones/Almacén del puerto.md" incluyen "alberga" hacia "objetos/lingotes de vidriacanto.md"

  # --- Los paquetes sin objetos siguen valiendo (FR-022) ---

  @api @FR-022 @T02 @pending
  Esquema del escenario: Un paquete sin objetos se sigue importando
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: <formato>
      alcance: completa
      nombre: Mundo sin objetos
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
      frecuenta: [ubicaciones/Puerto Gris.md]
      ---
      """
    Cuando compruebo el paquete
    Entonces la respuesta tiene el estado 200
    Y el campo "importable" de la respuesta es "true"
    Y la lista "errors" de la respuesta está vacía
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "Mundo sin objetos"
    Y consulto la lista de objetos
    Entonces la respuesta es una lista vacía
    Cuando exporto la campaña "Mundo sin objetos"
    Entonces la cabecera de "Campaña.md" incluye la línea "formato: 2"
    Y el paquete no tiene la carpeta "objetos"

    Ejemplos:
      | formato |
      | 1       |
      | 2       |

  @api @FR-021 @FR-022 @T02 @pending
  Escenario: Un objeto escrito a mano se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con objetos
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000002
      tipo: pnj
      nombre: Elira
      ---
      """
    Y que el paquete a importar tiene el fichero "objetos/Aguja del Alba.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000003
      tipo: objeto
      nombre: Aguja del Alba
      tipos: [reliquia, mágico]
      ---
      ## Descripción

      La forjó [Elira](<../pnjs/Elira.md>).

      ## Secreto (solo DM)

      Late cuando hay un traidor.
      """
    Y que el paquete a importar tiene el fichero "informacion/Nadie sabe dónde se forjó.md":
      """
      ---
      tipo: informacion
      titulo: Nadie sabe dónde se forjó
      sobre: [objetos/Aguja del Alba.md]
      ---
      Nadie sabe dónde se forjó la aguja.
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "Mundo con objetos"
    Y consulto el objeto "Aguja del Alba"
    Entonces la lista "types" de la respuesta contiene exactamente "reliquia; mágico"
    Y el campo "description" de la respuesta es el texto con menciones "La forjó @[Elira]."
    Y el campo "secret" de la respuesta es "Late cuando hay un traidor."
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la lista de menciones incluye a "Aguja del Alba" de tipo "objeto" en "descripción"
    Cuando consulto la lista de información
    Entonces en la lista de información, "Nadie sabe dónde se forjó" trata de "Aguja del Alba" de tipo "ITEM"
    Cuando busco "reliquia"
    Entonces los resultados incluyen a "Aguja del Alba"

  @api @FR-021 @FR-022 @T03 @pending
  Escenario: Un Tiene y un Está en escritos a mano se importan con su cantidad
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con cantidades
      ---
      """
    Y que el paquete a importar tiene el fichero "ubicaciones/Almacén del puerto.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000001
      tipo: ubicacion
      nombre: Almacén del puerto
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000002
      tipo: pnj
      nombre: Elira
      tiene:
        - id: 0197a000-0000-7000-8000-000000000011
          destino: objetos/lingotes de vidriacanto.md
          cantidad: 2.50
          unidad: kg
        - destino: objetos/Aguja del Alba.md
          unidad: un saco
      ---
      """
    Y que el paquete a importar tiene el fichero "pjs/Kael.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000004
      tipo: pj
      nombre: Kael
      tiene:
        - destino: objetos/Aguja del Alba.md
      ---
      """
    Y que el paquete a importar tiene el fichero "objetos/lingotes de vidriacanto.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000003
      tipo: objeto
      nombre: lingotes de vidriacanto
      esta_en:
        - id: 0197a000-0000-7000-8000-000000000012
          destino: ubicaciones/Almacén del puerto.md
          cantidad: 123456789012.5
          unidad: kg
      ---
      """
    Y que el paquete a importar tiene el fichero "objetos/Aguja del Alba.md":
      """
      ---
      id: 0197a000-0000-7000-8000-000000000005
      tipo: objeto
      nombre: Aguja del Alba
      esta_en:
        - destino: 0197a000-0000-7000-8000-000000000001
          cantidad: 0.000001
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "Mundo con cantidades"
    Y consulto el inventario del PNJ "Elira"
    Entonces la respuesta tiene 2 elementos
    Y la fila de "lingotes de vidriacanto" tiene la cantidad "2,50" y la unidad "kg"
    Y la fila de "Aguja del Alba" tiene la unidad "un saco" sin cantidad
    Cuando consulto el inventario del PJ "Kael"
    Entonces la fila de "Aguja del Alba" no tiene cantidad ni unidad
    Cuando consulto las ubicaciones del objeto "lingotes de vidriacanto"
    Entonces la fila de "Almacén del puerto" tiene la cantidad "123456789012,5" y la unidad "kg"
    Cuando consulto las ubicaciones del objeto "Aguja del Alba"
    Entonces la fila de "Almacén del puerto" tiene la cantidad "0,000001" sin unidad
    Cuando consulto las relaciones de la sección
    Entonces la relación de ficha "tiene" de la fila de "PNJ: Elira" hacia "objeto: lingotes de vidriacanto" tiene la cantidad "2,50" y la unidad "kg"

  # --- Errores y avisos de importación (FR-022) ---

  @api @FR-022 @T03 @pending
  Esquema del escenario: Una cantidad no válida no se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con una cantidad rota
      ---
      """
    Y que el paquete a importar tiene el fichero "objetos/Aguja del Alba.md":
      """
      ---
      tipo: objeto
      nombre: Aguja del Alba
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      tiene:
        - destino: objetos/Aguja del Alba.md
          cantidad: <cantidad>
          unidad: kg
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "pnjs/Elira.md" que dice "«cantidad» no es una cantidad válida: <cantidad>"
    Y no existe ninguna campaña que no sea del escenario

    Ejemplos:
      | cantidad      |
      | 0             |
      | -1            |
      | dos           |
      | 1234567890123 |
      | 0.1234567     |

  @api @FR-022 @T03 @pending
  Escenario: Una unidad demasiado larga no se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con una unidad rota
      ---
      """
    Y que el paquete a importar tiene el fichero "ubicaciones/Puerto Gris.md":
      """
      ---
      tipo: ubicacion
      nombre: Puerto Gris
      ---
      """
    Y que el paquete a importar tiene el fichero "objetos/Aguja del Alba.md":
      """
      ---
      tipo: objeto
      nombre: Aguja del Alba
      esta_en:
        - destino: ubicaciones/Puerto Gris.md
          unidad: unidad de más de veinte caracteres
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "objetos/Aguja del Alba.md" que dice "«unidad» supera los 20 caracteres"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-022 @T03 @pending
  Escenario: Un Tiene en un fichero que no es PJ ni PNJ no se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con un portador ajeno
      ---
      """
    Y que el paquete a importar tiene el fichero "objetos/Aguja del Alba.md":
      """
      ---
      tipo: objeto
      nombre: Aguja del Alba
      ---
      """
    Y que el paquete a importar tiene el fichero "organizaciones/Gremio de la Marea.md":
      """
      ---
      tipo: organizacion
      nombre: Gremio de la Marea
      tiene:
        - destino: objetos/Aguja del Alba.md
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "organizaciones/Gremio de la Marea.md" en la línea de "tiene" que dice "«tiene» solo puede estar en un PJ o un PNJ"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-022 @T03 @pending
  Escenario: Un Tiene que apunta a algo que no es un objeto no se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con un destino ajeno
      ---
      """
    Y que el paquete a importar tiene el fichero "ubicaciones/Puerto Gris.md":
      """
      ---
      tipo: ubicacion
      nombre: Puerto Gris
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      tiene:
        - destino: ubicaciones/Puerto Gris.md
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "pnjs/Elira.md" en la línea de "tiene" que dice "«tiene» debe apuntar a un objeto"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-022 @T03 @pending
  Escenario: Un Está en que apunta a algo que no es una ubicación no se importa
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con un lugar ajeno
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      ---
      """
    Y que el paquete a importar tiene el fichero "objetos/Aguja del Alba.md":
      """
      ---
      tipo: objeto
      nombre: Aguja del Alba
      esta_en:
        - destino: pnjs/Elira.md
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "objetos/Aguja del Alba.md" en la línea de "esta_en" que dice "«esta_en» debe apuntar a una ubicación"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-022 @T03 @pending
  Escenario: Dos entradas para el mismo par no se importan
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con un vínculo repetido
      ---
      """
    Y que el paquete a importar tiene el fichero "objetos/Aguja del Alba.md":
      """
      ---
      tipo: objeto
      nombre: Aguja del Alba
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      tiene:
        - destino: objetos/Aguja del Alba.md
          cantidad: 1
        - destino: objetos/Aguja del Alba.md
          cantidad: 2
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 400
    Y el problema es "package-rejected"
    Y entre los errors hay uno de "pnjs/Elira.md" que dice "«tiene» repite el vínculo con objetos/Aguja del Alba.md"
    Y no existe ninguna campaña que no sea del escenario

  @api @FR-022 @T03 @pending
  Escenario: Un Tiene hacia un fichero ausente es un aviso
    Dado que preparo para importar un paquete sin ficheros
    Y que el paquete a importar tiene el fichero "Campaña.md":
      """
      ---
      formato: 2
      alcance: completa
      nombre: Mundo con una ausencia
      ---
      """
    Y que el paquete a importar tiene el fichero "pnjs/Elira.md":
      """
      ---
      tipo: pnj
      nombre: Elira
      tiene:
        - destino: objetos/Nada.md
      ---
      """
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y entre los warnings hay uno de "pnjs/Elira.md" en la línea de "tiene" que dice "no existe «objetos/Nada.md»; no se crea el vínculo"
    Cuando paso a la campaña "Mundo con una ausencia"
    Y consulto el inventario del PNJ "Elira"
    Entonces la respuesta es una lista vacía

  # --- Ida y vuelta (FR-023) ---

  @api @FR-023 @T03 @pending
  Escenario: Exportar dos veces con objetos, Tiene y Está en da lo mismo
    Dado que existe el PNJ "Elira"
    Y que existe el objeto "lingotes de vidriacanto" con los tipos "material"
    Y que existe la ubicación "Almacén del puerto"
    Y que el PNJ "Elira" tiene el objeto "lingotes de vidriacanto" con la cantidad "0,000001" y la unidad "kg"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Almacén del puerto" con la cantidad "123456789012,5" y la unidad "kg"
    Cuando exporto la campaña "La Costa Rota"
    Y pasa un instante
    Y exporto la campaña "La Costa Rota"
    Entonces los dos últimos paquetes exportados tienen los mismos ficheros, en el mismo orden, y los mismos contenidos

  @api @FR-023 @T03 @pending
  Escenario: Importar y reexportar con objetos da lo mismo
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Almacén del puerto" dentro de "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el objeto "lingotes de vidriacanto" con los tipos "material; mundano"
    Y que existe el objeto "Aguja del Alba" con los tipos "reliquia"
    Y que existe el objeto "Llave" con el distintivo "del faro"
    Y que existe el objeto "Llave" con el distintivo "de la cripta"
    Y que el campo "descripción" del elemento de tipo "objeto" "Aguja del Alba" tiene el texto "La forjó @[Elira] en @[Puerto Gris]"
    Y que el elemento de tipo "objeto" "Aguja del Alba" tiene la parte secreta "Late cuando hay un traidor"
    Y que el PNJ "Elira" tiene el objeto "lingotes de vidriacanto" con la cantidad "2,50" y la unidad "kg"
    Y que el PNJ "Elira" tiene el objeto "Aguja del Alba"
    Y que el PJ "Kael" tiene el objeto "lingotes de vidriacanto" con la cantidad "0,000001"
    Y que el PJ "Kael" tiene el objeto "Llave (del faro)" con la unidad "un llavero"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Almacén del puerto" con la cantidad "123456789012,5" y la unidad "kg"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Puerto Gris" con la unidad "un saco"
    Y que el objeto "Aguja del Alba" está en la ubicación "Puerto Gris"
    Y que existe la relación libre de "PJ: Kael" hacia "objeto: Aguja del Alba" con la etiqueta "la busca"
    Y que existe la información "Nadie sabe dónde se forjó"
    Y que la información "Nadie sabe dónde se forjó" está vinculada a la entidad de tipo "objeto" "Aguja del Alba"
    Cuando exporto la campaña "La Costa Rota"
    Y pasa un instante
    Y exporto la campaña "La Costa Rota"
    Entonces los dos últimos paquetes exportados tienen los mismos ficheros, en el mismo orden, y los mismos contenidos
    Cuando importo el último paquete exportado
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Y el elemento de tipo "objeto" "lingotes de vidriacanto" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "objeto" "Aguja del Alba" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "objeto" "Llave (del faro)" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "objeto" "Llave (de la cripta)" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y el elemento de tipo "información" "Nadie sabe dónde se forjó" es igual en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y las relaciones libres son las mismas en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y los vínculos fijos tienen los mismos ids en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Y las cantidades y unidades de Tiene y Está en son las mismas en las campañas "La Costa Rota" y "La Costa Rota (importada)"
    Cuando paso a la campaña "La Costa Rota (importada)"
    Y consulto los portadores del objeto "lingotes de vidriacanto"
    Entonces la fila de "Elira" tiene la cantidad "2,50" y la unidad "kg"
    Y la fila de "Kael" tiene la cantidad "0,000001" sin unidad
    Cuando consulto las ubicaciones del objeto "lingotes de vidriacanto"
    Entonces la fila de "Almacén del puerto" tiene la cantidad "123456789012,5" y la unidad "kg"
    Y la fila de "Puerto Gris" tiene la unidad "un saco" sin cantidad
    Cuando exporto la campaña "La Costa Rota (importada)"
    Entonces el primer y el último paquete exportados son iguales salvo que la campaña se llama "La Costa Rota (importada)" y no "La Costa Rota"
