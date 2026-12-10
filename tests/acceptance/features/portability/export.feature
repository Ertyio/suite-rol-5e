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
# "el mundo de ejemplo" (ExampleWorldSteps.kt) builds, in the campaña "La Costa Rota":
#   ubicaciones "Puerto Gris" (tipo puerto, descripción, secreto) y "Faro Viejo" dentro de ella;
#   organización "Gremio de Mercaderes" (tipo gremio, descripción, secreto) que opera en Puerto Gris, con el
#   conocimiento común "Comercian con sal y especias." copiado al PJ "Kael"; clase "Herrero" con el conocimiento
#   común "Conocen el hierro y el fuego."; PNJs "Elira" (rol herrera, aliada, viva, retrato "elira", frecuenta
#   Puerto Gris, miembro del Gremio, clase Herrero, descripción con una mención de Puerto Gris, motivaciones y
#   secreto) y "Varo" (actitud Confía hacia Kael, con nota); PJs "Kael" (jugador Marta, conoce Puerto Gris, miembro
#   del Gremio) y "Lys" (inactiva); información "El faro apagado" (rumor, trata de Elira y la menciona) y una
#   borrador sin título; imágenes "elira" (retrato) y "boceto" (sin usar).
# Las relaciones libres y los destacados los añade cada escenario con los pasos de las specs 005 y 009.
@spec-013
Característica: Exportar una campaña a Markdown
  Para que mis datos sean míos y poder leerlos en cualquier editor
  Como DM
  Quiero descargar la campaña entera como un .zip de ficheros Markdown con sus imágenes

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota" con la descripción "Una costa de naufragios y gremios."

  # --- Qué se exporta (FR-001, FR-002) ---

  @api @FR-001 @FR-002 @T04
  Escenario: La exportación trae toda la campaña
    Dado que la campaña tiene el mundo de ejemplo
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Cuando exporto la campaña "La Costa Rota"
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene el tipo de contenido "application/zip"
    Y la descarga se llama "La Costa Rota.zip"
    Y el paquete tiene exactamente estos ficheros:
      | Campaña.md                                |
      | FORMATO.md                                |
      | esquema.json                              |
      | pjs/Kael.md                               |
      | pjs/Lys.md                                |
      | pnjs/Elira.md                             |
      | pnjs/Varo.md                              |
      | ubicaciones/Puerto Gris.md                |
      | ubicaciones/Faro Viejo.md                 |
      | organizaciones/Gremio de Mercaderes.md    |
      | informacion/El faro apagado.md            |
      | informacion/Hay una sirena en la cala.md  |
      | clases/Herrero.md                         |
      | imagenes/elira.png                        |
      | imagenes/boceto.png                       |

  @api @FR-001 @FR-004 @T04
  Esquema del escenario: La descarga se llama como la campaña, con un nombre de fichero válido
    Cuando creo la campaña "<campaña>"
    Y exporto la campaña "<campaña>"
    Entonces la respuesta tiene el estado 200
    Y la descarga se llama "<fichero>"

    Ejemplos:
      | campaña             | fichero               |
      | Ñandú del Mar       | Ñandú del Mar.zip     |
      | Costa/Rota: acto 1  | Costa-Rota- acto 1.zip |
      | Sal*y\|Mar<Gris>    | Sal-y-Mar-Gris-.zip   |

  @api @FR-001 @T04
  Escenario: Exportar una campaña desconocida
    Cuando hago una petición "GET" a "/api/campaigns/{campaignId}/export" con una campaña desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-001 @FR-012 @T04
  Escenario: Las imágenes se exportan con sus bytes originales, usadas o no
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces el fichero "imagenes/elira.png" del paquete tiene los mismos bytes que el fichero subido "elira.png"
    Y el fichero "imagenes/boceto.png" del paquete tiene los mismos bytes que el fichero subido "boceto.png"

  @api @FR-002 @T04
  Escenario: Una carpeta sin nada no se incluye
    Dado que existe el PNJ "Elira"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete tiene los ficheros:
      | Campaña.md    |
      | FORMATO.md    |
      | esquema.json  |
      | pnjs/Elira.md |
    Y el paquete no tiene la carpeta "pjs"
    Y el paquete no tiene la carpeta "ubicaciones"
    Y el paquete no tiene la carpeta "organizaciones"
    Y el paquete no tiene la carpeta "informacion"
    Y el paquete no tiene la carpeta "clases"
    Y el paquete no tiene la carpeta "imagenes"

  # --- Campaña.md (FR-003) ---

  @api @FR-003 @T04
  Escenario: Campaña.md lleva formato, alcance, imágenes e índice
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces la cabecera de "Campaña.md" incluye la línea "formato: 2"
    Y la cabecera de "Campaña.md" incluye la línea "alcance: completa"
    Y la cabecera de "Campaña.md" incluye la línea "nombre: La Costa Rota"
    Y la cabecera de "Campaña.md" tiene la clave "imagenes"
    Y la cabecera de "Campaña.md" incluye la línea "nombre: elira"
    Y la cabecera de "Campaña.md" incluye la línea "fichero: imagenes/elira.png"
    Y la cabecera de "Campaña.md" incluye la línea "nombre: boceto"
    Y la cabecera de "Campaña.md" incluye la línea "fichero: imagenes/boceto.png"
    Y la cabecera de "Campaña.md" tiene una línea que empieza por "subida: "
    Y la sección "Descripción" de "Campaña.md" es "Una costa de naufragios y gremios."
    Y el índice de Campaña.md tiene los tipos, en este orden:
      | PJs            |
      | PNJs           |
      | Ubicaciones    |
      | Organizaciones |
      | Información    |
      | Clases         |
    Y bajo "PNJs" el índice de Campaña.md lista, en este orden:
      | pnjs/Elira.md |
      | pnjs/Varo.md  |
    Y bajo "Ubicaciones" el índice de Campaña.md lista, en este orden:
      | ubicaciones/Faro Viejo.md  |
      | ubicaciones/Puerto Gris.md |
    Y bajo "Clases" el índice de Campaña.md lista, en este orden:
      | clases/Herrero.md |

  # --- Nombres de fichero (FR-004) ---

  @api @FR-004 @T04
  Esquema del escenario: Cada fichero lleva el nombre de su entidad
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete tiene el fichero "<fichero>"

    Ejemplos:
      | fichero                                |
      | pjs/Kael.md                            |
      | pnjs/Elira.md                          |
      | ubicaciones/Puerto Gris.md             |
      | organizaciones/Gremio de Mercaderes.md |
      | informacion/El faro apagado.md         |
      | clases/Herrero.md                      |
      | imagenes/elira.png                     |

  @api @FR-004 @T04
  Escenario: Dos homónimos llevan su distintivo
    Dado que existe el PNJ "Elira" con el distintivo "la herrera"
    Y que existe el PNJ "Elira" con el distintivo "la bruja"
    Y que existe el PJ "Elira"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete tiene el fichero "pnjs/Elira (la herrera).md"
    Y el paquete tiene el fichero "pnjs/Elira (la bruja).md"
    Y el paquete no tiene el fichero "pnjs/Elira.md"
    Y el paquete tiene el fichero "pjs/Elira.md"
    Y la cabecera de "pnjs/Elira (la herrera).md" incluye la línea "distintivo: la herrera"

  @api @FR-003 @FR-007 @T04
  Escenario: El índice y los vínculos nombran a los homónimos con su distintivo
    Dado que existe el PNJ "Elira" con el distintivo "la herrera"
    Y que existe el PNJ "Elira" con el distintivo "la bruja"
    Y que existe la relación libre de "PNJ: Elira (la herrera)" hacia "PNJ: Elira (la bruja)" con la etiqueta "rival de" y la etiqueta inversa "rival de"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el fichero "Campaña.md" tiene la línea "- [Elira (la bruja)](<pnjs/Elira (la bruja).md>)"
    Y el fichero "Campaña.md" tiene la línea "- [Elira (la herrera)](<pnjs/Elira (la herrera).md>)"
    Y el fichero "pnjs/Elira (la herrera).md" tiene la línea "- rival de: [Elira (la bruja)](<Elira (la bruja).md>)"
    Y el fichero "pnjs/Elira (la bruja).md" tiene la línea "- rival de: [Elira (la herrera)](<Elira (la herrera).md>)"

  @api @FR-004 @T04
  Escenario: Un nombre que sigue repetido recibe un número, por orden de id
    Dado que existe el PNJ "Ana/Bo"
    Y pasa un instante
    Y que existe el PNJ "Ana:Bo"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete tiene el fichero "pnjs/Ana-Bo.md"
    Y el paquete tiene el fichero "pnjs/Ana-Bo (2).md"
    Y la cabecera de "pnjs/Ana-Bo.md" incluye la línea "nombre: Ana/Bo"
    Y la cabecera de "pnjs/Ana-Bo (2).md" incluye la línea "nombre: Ana:Bo"

  @api @FR-004 @T04
  Esquema del escenario: Los caracteres no válidos se sustituyen por un guion
    Dado que existe la ubicación "<nombre>"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete tiene el fichero "ubicaciones/<fichero>"

    Ejemplos:
      | nombre             | fichero               |
      | Cala <Sur>/Este    | Cala -Sur--Este.md    |
      | Paso: Hueso        | Paso- Hueso.md        |
      | ¿Quién?            | ¿Quién-.md            |
      | Cueva*Honda\|Fría  | Cueva-Honda-Fría.md   |
      | Norte\\Sur         | Norte-Sur.md          |
      | .Isla Perdida.     | Isla Perdida.md       |
      | ...                | sin nombre.md         |

  @api @FR-004 @T04
  Escenario: Un nombre largo se corta a 100 caracteres
    Cuando intento crear un elemento de tipo "PNJ" con un nombre de 120 caracteres
    Y exporto la campaña "La Costa Rota"
    Entonces el paquete tiene en la carpeta "pnjs" un fichero de 100 veces la letra "n" y la extensión .md

  @api @FR-004 @T04
  Escenario: El nombre de una imagen sigue las mismas reglas
    Dado que la campaña tiene el mundo de ejemplo
    Cuando renombro la imagen "boceto" como "mapa/norte"
    Y exporto la campaña "La Costa Rota"
    Entonces el paquete tiene el fichero "imagenes/mapa-norte.png"
    Y el paquete no tiene el fichero "imagenes/boceto.png"

  @api @FR-004 @T04
  Esquema del escenario: Una información sin título se llama como sus primeras palabras
    Dado que existe la información "<texto>"
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete tiene el fichero "informacion/<fichero>"

    Ejemplos:
      | texto                                                                          | fichero                                                         |
      | Hay una sirena en la cala.                                                     | Hay una sirena en la cala.md                                    |
      | El faro se apagó hace tres noches y nadie sabe por qué, ni siquiera el farero. | El faro se apagó hace tres noches y nadie sabe por qué, ni.md |

  # --- Cabecera, secciones y secretos (FR-005, FR-006, FR-008) ---

  @api @FR-005 @FR-006 @T04
  Esquema del escenario: Cabecera con claves en español
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces la cabecera de "<fichero>" incluye la línea "<línea>"

    Ejemplos:
      | fichero                                  | línea                                                    |
      | pnjs/Elira.md                            | tipo: pnj                                                |
      | pnjs/Elira.md                            | nombre: Elira                                            |
      | pnjs/Elira.md                            | roles: [herrera]                                         |
      | pnjs/Elira.md                            | relacion_con_la_party: aliado                            |
      | pnjs/Elira.md                            | estado_narrativo: vivo                                   |
      | pnjs/Elira.md                            | retrato: imagenes/elira.png                              |
      | pjs/Kael.md                              | tipo: pj                                                 |
      | pjs/Kael.md                              | nombre: Kael                                             |
      | pjs/Kael.md                              | jugador: Marta                                           |
      | pjs/Kael.md                              | roles: [pícaro]                                          |
      | pjs/Kael.md                              | activo: true                                             |
      | pjs/Lys.md                               | activo: false                                            |
      | ubicaciones/Puerto Gris.md               | tipo: ubicacion                                          |
      | ubicaciones/Puerto Gris.md               | tipos: [puerto]                                          |
      | ubicaciones/Faro Viejo.md                | dentro_de: ubicaciones/Puerto Gris.md                    |
      | organizaciones/Gremio de Mercaderes.md   | tipo: organizacion                                       |
      | organizaciones/Gremio de Mercaderes.md   | tipos: [gremio]                                          |
      | informacion/El faro apagado.md           | tipo: informacion                                        |
      | informacion/El faro apagado.md           | titulo: El faro apagado                                  |
      | informacion/El faro apagado.md           | rumor: true                                              |
      | informacion/Hay una sirena en la cala.md | borrador: true                                           |
      | clases/Herrero.md                        | tipo: clase                                              |
      | clases/Herrero.md                        | nombre: Herrero                                          |

  @api @FR-005 @T04
  Escenario: Cada fichero lleva su id y sus fechas
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces la cabecera de "pnjs/Elira.md" lleva el id del elemento de tipo "PNJ" "Elira"
    Y la cabecera de "pjs/Kael.md" lleva el id del elemento de tipo "PJ" "Kael"
    Y la cabecera de "ubicaciones/Puerto Gris.md" lleva el id del elemento de tipo "ubicación" "Puerto Gris"
    Y la cabecera de "organizaciones/Gremio de Mercaderes.md" lleva el id del elemento de tipo "organización" "Gremio de Mercaderes"
    Y la cabecera de "clases/Herrero.md" lleva el id del elemento de tipo "clase u oficio" "Herrero"
    Y la cabecera de "informacion/El faro apagado.md" lleva el id del elemento de tipo "información" "El faro apagado"
    Y la clave "creado" de la cabecera de "pnjs/Elira.md" es una fecha ISO 8601 en UTC
    Y la clave "modificado" de la cabecera de "pnjs/Elira.md" es una fecha ISO 8601 en UTC

  @api @FR-005 @T04
  Esquema del escenario: Los valores enumerados son las etiquetas de la interfaz en minúsculas
    Dado que existe el PNJ "Elira"
    Y que el PNJ "Elira" tiene la relación con la party "<relación>"
    Y que el PNJ "Elira" tiene el estado narrativo "<estado>"
    Cuando exporto la campaña "La Costa Rota"
    Entonces la cabecera de "pnjs/Elira.md" incluye la línea "relacion_con_la_party: <relación valor>"
    Y la cabecera de "pnjs/Elira.md" incluye la línea "estado_narrativo: <estado valor>"

    Ejemplos:
      | relación       | relación valor | estado        | estado valor  |
      | Desconocido    | desconocido    | Vivo          | vivo          |
      | Aliado         | aliado         | Herido        | herido        |
      | Acompañante    | acompañante    | Desaparecido  | desaparecido  |
      | Ex-acompañante | ex-acompañante | Muerto        | muerto        |
      | Enemigo        | enemigo        | Vivo          | vivo          |

  @api @FR-005 @FR-007 @T04
  Esquema del escenario: La actitud se escribe con la etiqueta de la interfaz en minúsculas
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que el PNJ "Elira" tiene la actitud "<actitud>" hacia el PJ "Kael"
    Cuando exporto la campaña "La Costa Rota"
    Entonces la cabecera de "pnjs/Elira.md" incluye la línea "actitud: <valor>"

    Ejemplos:
      | actitud   | valor     |
      | Confía    | confía    |
      | Neutral   | neutral   |
      | Desconfía | desconfía |
      | Hostil    | hostil    |

  @api @FR-005 @T04
  Escenario: Un campo sin valor se deja fuera
    Dado que existe el PNJ "Varo"
    Cuando exporto la campaña "La Costa Rota"
    Entonces la cabecera de "pnjs/Varo.md" tiene la clave "nombre"
    Y la cabecera de "pnjs/Varo.md" no tiene la clave "distintivo"
    Y la cabecera de "pnjs/Varo.md" no tiene la clave "roles"
    Y la cabecera de "pnjs/Varo.md" no tiene la clave "relacion_con_la_party"
    Y la cabecera de "pnjs/Varo.md" no tiene la clave "estado_narrativo"
    Y la cabecera de "pnjs/Varo.md" no tiene la clave "retrato"
    Y la cabecera de "pnjs/Varo.md" no tiene la clave "frecuenta"

  @api @FR-006 @T04
  Escenario: Los textos van en secciones, en el orden de la ficha
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces las secciones de "pnjs/Elira.md" son, en este orden:
      | Descripción                                    |
      | Motivaciones                                   |
      | Secreto (solo DM)                              |
      | Vínculos (generado: se ignora al importar)     |
    Y la sección "Motivaciones" de "pnjs/Elira.md" es "Quiere reabrir la forja."
    Y la sección "Descripción" de "pnjs/Elira.md" contiene "Vive en"
    Y las secciones de "pjs/Kael.md" son, en este orden:
      | Descripción corta                              |
      | Vínculos                                       |
      | Lo que sabe                                    |
      | Vínculos (generado: se ignora al importar)     |
    Y la sección "Descripción corta" de "pjs/Kael.md" es "Un pícaro del puerto."
    Y la sección "Vínculos" de "pjs/Kael.md" es "Le debe la vida a Varo."
    Y las secciones de "ubicaciones/Puerto Gris.md" son, en este orden:
      | Descripción                                    |
      | Secreto (solo DM)                              |
      | Vínculos (generado: se ignora al importar)     |
    Y el texto de "informacion/Hay una sirena en la cala.md" antes de las secciones es "Hay una sirena en la cala."

  @api @FR-006 @T04
  Escenario: Con retrato, el cuerpo empieza por la imagen
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces el texto de "pnjs/Elira.md" antes de las secciones es "![Retrato](../imagenes/elira.png)"

  @api @FR-006 @T04
  Escenario: Una línea igual a un encabezado se escapa
    Dado que la campaña tiene el mundo de ejemplo
    Y que la descripción del PNJ "Varo" es:
      """
      Vi esto escrito:
      ## Motivaciones
      \## Secreto (solo DM)
      y nada más.
      """
    Cuando exporto la campaña "La Costa Rota"
    Entonces el fichero "pnjs/Varo.md" tiene la línea "\## Motivaciones"
    Y el fichero "pnjs/Varo.md" tiene la línea "\\## Secreto (solo DM)"
    Y las secciones de "pnjs/Varo.md" son, en este orden:
      | Descripción                                    |
      | Vínculos (generado: se ignora al importar)     |

  @api @FR-008 @T04
  Escenario: El secreto va en su propia sección, después de los otros textos
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces la sección "Secreto (solo DM)" de "pnjs/Elira.md" es "Debe dinero al Gremio."
    Y la sección "Secreto (solo DM)" de "ubicaciones/Puerto Gris.md" es "El faro oculta un alijo."
    Y la sección "Secreto (solo DM)" de "organizaciones/Gremio de Mercaderes.md" es "Paga a la guardia."
    Y las secciones de "organizaciones/Gremio de Mercaderes.md" son, en este orden:
      | Descripción                                    |
      | Conocimiento común                             |
      | Secreto (solo DM)                              |
      | Vínculos (generado: se ignora al importar)     |
    Y el fichero "pnjs/Elira.md" no contiene "Paga a la guardia."
    Y la cabecera de "pnjs/Elira.md" no cita "Debe dinero al Gremio."

  # --- Vínculos y menciones (FR-007, FR-009) ---

  @api @FR-007 @T06
  Escenario: Cada vínculo se escribe una vez, en la cabecera de su origen
    Dado que la campaña tiene el mundo de ejemplo
    Y que la pertenencia a "Gremio de Mercaderes" está destacada en el PJ "Kael"
    Y que la actitud del PNJ "Varo" está destacada en el PJ "Kael"
    Cuando exporto la campaña "La Costa Rota"
    Entonces la cabecera de "pnjs/Elira.md" tiene en "frecuenta" una entrada "destino: ubicaciones/Puerto Gris.md" con su id
    Y la cabecera de "pnjs/Elira.md" tiene en "miembro_de" una entrada "destino: organizaciones/Gremio de Mercaderes.md" con su id
    Y la cabecera de "pnjs/Elira.md" tiene en "clases" una entrada "destino: clases/Herrero.md" con su id
    Y la cabecera de "ubicaciones/Puerto Gris.md" no cita "pnjs/Elira.md"
    Y la cabecera de "ubicaciones/Puerto Gris.md" no cita "ubicaciones/Faro Viejo.md"
    Y la cabecera de "organizaciones/Gremio de Mercaderes.md" no cita "pnjs/Elira.md"
    Y la cabecera de "organizaciones/Gremio de Mercaderes.md" tiene en "opera_en" una entrada "destino: ubicaciones/Puerto Gris.md" con su id
    Y la cabecera de "clases/Herrero.md" no cita "pnjs/Elira.md"
    Y la cabecera de "pjs/Kael.md" tiene en "conoce" una entrada "destino: ubicaciones/Puerto Gris.md" con su id
    Y la cabecera de "pjs/Kael.md" tiene en "miembro_de" una entrada "destino: organizaciones/Gremio de Mercaderes.md" con su id
    Y la cabecera de "pnjs/Varo.md" tiene en "actitudes" una entrada "pj: pjs/Kael.md" con su id
    Y la cabecera de "informacion/El faro apagado.md" tiene en "sobre" una entrada "destino: pnjs/Elira.md" con su id
    Y la cabecera de "pjs/Kael.md" incluye la línea "destino: organizaciones/Gremio de Mercaderes.md"
    Y la cabecera de "pjs/Kael.md" incluye la línea "destacada_por: [pjs/Kael.md]"
    Y la cabecera de "pnjs/Varo.md" incluye la línea "pj: pjs/Kael.md"
    Y la cabecera de "pnjs/Varo.md" incluye la línea "actitud: confía"
    Y la cabecera de "pnjs/Varo.md" incluye la línea "nota: Le debe un favor."
    Y la cabecera de "pnjs/Varo.md" incluye la línea "destacada_por: [pjs/Kael.md]"
    Y la cabecera de "pjs/Kael.md" no cita "pnjs/Varo.md"

  @api @FR-007 @T04
  Escenario: Una relación libre se escribe una vez, con todos sus datos, en la entidad de origen
    Dado que la campaña tiene el mundo de ejemplo
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y estos datos:
      | campo             | valor                   |
      | etiqueta inversa  | hermano de              |
      | categorías        | parentesco;amistad      |
      | vigencia          | Pasada                  |
      | borrador          | sí                      |
      | descripción       | Crecieron en el puerto. |
    Y que la relación "hermana de" está destacada
    Y que existe la relación libre de "PJ: Kael" hacia "PJ: Lys" con la etiqueta "compañera de"
    Cuando exporto la campaña "La Costa Rota"
    Entonces la cabecera de "pnjs/Elira.md" tiene la clave "relaciones"
    Y la cabecera de "pnjs/Elira.md" incluye la línea "destino: pnjs/Varo.md"
    Y la cabecera de "pnjs/Elira.md" incluye la línea "etiqueta: hermana de"
    Y la cabecera de "pnjs/Elira.md" incluye la línea "etiqueta_inversa: hermano de"
    Y la cabecera de "pnjs/Elira.md" incluye la línea "categorias: [parentesco, amistad]"
    Y la cabecera de "pnjs/Elira.md" incluye la línea "vigencia: pasada"
    Y la cabecera de "pnjs/Elira.md" incluye la línea "borrador: true"
    Y la cabecera de "pnjs/Elira.md" incluye la línea "destacada: true"
    Y la cabecera de "pnjs/Elira.md" incluye la línea "descripcion: Crecieron en el puerto."
    Y la cabecera de "pnjs/Elira.md" tiene una línea que empieza por "creado: "
    Y la cabecera de "pnjs/Elira.md" tiene una línea que empieza por "modificado: "
    Y la cabecera de "pnjs/Varo.md" no tiene la clave "relaciones"
    Y la cabecera de "pjs/Kael.md" incluye la línea "etiqueta: compañera de"
    Y la cabecera de "pjs/Kael.md" no incluye la línea "vigencia: sin_indicar"
    Y la cabecera de "pjs/Kael.md" no incluye la línea "borrador: false"
    Y la cabecera de "pjs/Kael.md" no incluye la línea "destacada: false"

  @api @FR-007 @T04
  Esquema del escenario: La sección Vínculos lista cada vínculo en los dos sentidos
    Dado que la campaña tiene el mundo de ejemplo
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Cuando exporto la campaña "La Costa Rota"
    Entonces los vínculos de "<fichero>" incluyen "<lectura>" hacia "<destino>"

    Ejemplos:
      | fichero                                | lectura           | destino                                |
      | pnjs/Elira.md                          | frecuenta         | ubicaciones/Puerto Gris.md             |
      | pnjs/Elira.md                          | miembro de        | organizaciones/Gremio de Mercaderes.md |
      | pnjs/Elira.md                          | clase             | clases/Herrero.md                      |
      | pnjs/Elira.md                          | hermana de        | pnjs/Varo.md                           |
      | pnjs/Elira.md                          | información       | informacion/El faro apagado.md         |
      | pnjs/Elira.md                          | menciona          | ubicaciones/Puerto Gris.md             |
      | pnjs/Elira.md                          | la mencionan      | informacion/El faro apagado.md         |
      | pnjs/Varo.md                           | hermano de        | pnjs/Elira.md                          |
      | pnjs/Varo.md                           | actitud hacia     | pjs/Kael.md                            |
      | pjs/Kael.md                            | actitud de        | pnjs/Varo.md                           |
      | pjs/Kael.md                            | conoce            | ubicaciones/Puerto Gris.md             |
      | pjs/Kael.md                            | miembro de        | organizaciones/Gremio de Mercaderes.md |
      | ubicaciones/Puerto Gris.md             | la frecuentan     | pnjs/Elira.md                          |
      | ubicaciones/Puerto Gris.md             | la conocen        | pjs/Kael.md                            |
      | ubicaciones/Puerto Gris.md             | operan aquí       | organizaciones/Gremio de Mercaderes.md |
      | ubicaciones/Puerto Gris.md             | contiene          | ubicaciones/Faro Viejo.md              |
      | ubicaciones/Puerto Gris.md             | la mencionan      | pnjs/Elira.md                          |
      | ubicaciones/Faro Viejo.md              | dentro de         | ubicaciones/Puerto Gris.md             |
      | organizaciones/Gremio de Mercaderes.md | miembros          | pnjs/Elira.md                          |
      | organizaciones/Gremio de Mercaderes.md | miembros          | pjs/Kael.md                            |
      | organizaciones/Gremio de Mercaderes.md | opera en          | ubicaciones/Puerto Gris.md             |
      | clases/Herrero.md                      | la tienen         | pnjs/Elira.md                          |
      | informacion/El faro apagado.md         | sobre             | pnjs/Elira.md                          |
      | informacion/El faro apagado.md         | menciona          | pnjs/Elira.md                          |

  @api @FR-007 @T04
  Escenario: Una relación sin etiqueta inversa se lee en su destino como en la aplicación
    Dado que la campaña tiene el mundo de ejemplo
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Cuando exporto la campaña "La Costa Rota"
    Entonces los vínculos de "pnjs/Elira.md" incluyen "hermana de" hacia "pnjs/Varo.md"
    Y el fichero "pnjs/Varo.md" tiene la línea "- [Elira](Elira.md) → hermana de"
    Y los vínculos de "pnjs/Varo.md" no incluyen "hermana de" hacia "pnjs/Elira.md"

  @api @FR-009 @T04
  Escenario: Las menciones son enlaces relativos con el nombre actual de la entidad
    Dado que la campaña tiene el mundo de ejemplo
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de Mercaderes" es "Los dirige @[Elira]."
    Cuando renombro la ubicación "Puerto Gris" como "Puerto Plata"
    Y exporto la campaña "La Costa Rota"
    Entonces el fichero "pnjs/Elira.md" tiene un enlace a "ubicaciones/Puerto Plata.md" con el texto "Puerto Plata"
    Y el fichero "informacion/El faro apagado.md" tiene un enlace a "pnjs/Elira.md" con el texto "Elira"
    Y el fichero "organizaciones/Gremio de Mercaderes.md" tiene un enlace a "pnjs/Elira.md" con el texto "Elira"
    Y ningún fichero de texto del paquete contiene "entity:"
    Y ningún fichero de texto del paquete contiene "@["

  # --- Conocimiento común (FR-010, FR-020) ---

  @api @FR-010 @T04
  Escenario: Bloques y copias de conocimiento común
    Dado que la campaña tiene el mundo de ejemplo
    Y que el conocimiento común del elemento de tipo "ubicación" "Puerto Gris" es "Todos conocen el faro."
    Cuando exporto la campaña "La Costa Rota"
    Entonces la sección "Conocimiento común" de "organizaciones/Gremio de Mercaderes.md" es "Comercian con sal y especias."
    Y la sección "Conocimiento común" de "clases/Herrero.md" es "Conocen el hierro y el fuego."
    Y la sección "Conocimiento común" de "ubicaciones/Puerto Gris.md" es "Todos conocen el faro."
    Y la cabecera de "organizaciones/Gremio de Mercaderes.md" tiene la clave "conocimiento_comun_modificado"
    Y la cabecera de "clases/Herrero.md" tiene la clave "conocimiento_comun_modificado"
    Y la cabecera de "pjs/Kael.md" tiene la clave "sabe"
    Y la cabecera de "pjs/Kael.md" incluye la línea "origen: organizaciones/Gremio de Mercaderes.md"
    Y la cabecera de "pjs/Kael.md" incluye la línea "nombre_origen: Gremio de Mercaderes"
    Y la cabecera de "pjs/Kael.md" tiene una línea que empieza por "copiado: "
    Y la subsección "Gremio de Mercaderes" de "pjs/Kael.md" enlaza a "organizaciones/Gremio de Mercaderes.md" y dice "Comercian con sal y especias."
    Y las secciones de "pjs/Lys.md" son, en este orden:
      | Vínculos (generado: se ignora al importar) |

  @api @FR-010 @T04
  Escenario: Si la copia está desactualizada, no se escribe
    Dado que la campaña tiene el mundo de ejemplo
    Y que el conocimiento común del elemento de tipo "organización" "Gremio de Mercaderes" es "Ahora también venden armas."
    Cuando exporto la campaña "La Costa Rota"
    Entonces la sección "Conocimiento común" de "organizaciones/Gremio de Mercaderes.md" es "Ahora también venden armas."
    Y la subsección "Gremio de Mercaderes" de "pjs/Kael.md" enlaza a "organizaciones/Gremio de Mercaderes.md" y dice "Comercian con sal y especias."
    Y ningún fichero de texto del paquete contiene "esactualizad"
    Y ningún fichero de texto del paquete contiene "outdated"

  # --- Determinismo y documentos del formato (FR-011, FR-012) ---

  @api @FR-011 @T04
  Escenario: Exportar dos veces da lo mismo
    Dado que la campaña tiene el mundo de ejemplo
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Cuando exporto la campaña "La Costa Rota"
    Y pasa un instante
    Y exporto la campaña "La Costa Rota"
    Entonces los dos últimos paquetes exportados tienen los mismos ficheros, en el mismo orden, y los mismos contenidos

  @api @FR-012 @T04
  Escenario: El paquete lleva FORMATO.md y esquema.json
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces el paquete tiene el fichero "FORMATO.md"
    Y el paquete tiene el fichero "esquema.json"
    Y el fichero "esquema.json" es un JSON con la clave "$schema"
    Y el fichero "esquema.json" es un JSON con la clave "$defs"

  @api @FR-012 @T04
  Esquema del escenario: FORMATO.md describe la estructura del paquete
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces el fichero "FORMATO.md" contiene "<texto>"

    Ejemplos:
      | texto                                         |
      | Campaña.md                                    |
      | pjs/                                          |
      | pnjs/                                         |
      | ubicaciones/                                  |
      | organizaciones/                               |
      | informacion/                                  |
      | clases/                                       |
      | imagenes/                                     |
      | ## Secreto (solo DM)                          |
      | ## Conocimiento común                         |
      | ## Lo que sabe                                |
      | ## Vínculos (generado: se ignora al importar) |
      | relacion_con_la_party                         |
      | estado_narrativo                              |
      | dentro_de                                     |
      | conocimiento_comun_modificado                 |
      | etiqueta_inversa                              |
      | destacada_por                                 |
      | nombre_origen                                 |

  @api @FR-012 @T04
  Esquema del escenario: esquema.json describe las claves de la cabecera
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces el fichero "esquema.json" contiene "<clave>"

    Ejemplos:
      | clave                         |
      | formato                       |
      | alcance                       |
      | relacion_con_la_party         |
      | estado_narrativo              |
      | dentro_de                     |
      | conocimiento_comun_modificado |
      | etiqueta_inversa              |
      | destacada_por                 |
      | nombre_origen                 |
      | actitudes                     |
      | opera_en                      |
      | borrador                      |
      | rumor                         |

  @api @FR-012 @T04
  Esquema del escenario: FORMATO.md trae un ejemplo de cada tipo
    Dado que la campaña tiene el mundo de ejemplo
    Cuando exporto la campaña "La Costa Rota"
    Entonces el fichero "FORMATO.md" contiene "tipo: <tipo>"

    Ejemplos:
      | tipo         |
      | pj           |
      | pnj          |
      | ubicacion    |
      | organizacion |
      | informacion  |
      | clase        |

  @api @FR-012 @T04
  Escenario: Los documentos del formato son los mismos en todas las exportaciones
    Dado que la campaña tiene el mundo de ejemplo
    Y que existe la campaña "Otra campaña"
    Cuando exporto la campaña "La Costa Rota"
    Y exporto la campaña "Otra campaña"
    Entonces "FORMATO.md" es el mismo en el primer y en el último paquete exportados
    Y "esquema.json" es el mismo en el primer y en el último paquete exportados

  # --- Interfaz (FR-001) ---

  @ui @FR-001 @T05
  Escenario: Exportar campaña descarga un .zip
    Dado que la campaña tiene el mundo de ejemplo
    Cuando abro la campaña "La Costa Rota"
    Entonces la cabecera de la campaña tiene el botón "Exportar campaña"
    Cuando pulso "Exportar campaña"
    Entonces el botón "Exportar campaña" aparece ocupado y desactivado mientras se prepara el fichero
    Y el navegador descarga "La Costa Rota.zip"
    Y el .zip descargado tiene "Campaña.md" y la carpeta "pnjs"
