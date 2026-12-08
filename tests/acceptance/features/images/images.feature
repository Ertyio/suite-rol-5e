# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: -> specs/012-campaign-images/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-012
Característica: Las imágenes de la campaña
  Para reutilizar una imagen sin subirla otra vez
  Como DM
  Quiero subir imágenes a la campaña, verlas en la galería, renombrarlas y borrarlas

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Subir (FR-001, FR-004) ---

  @api @FR-001 @T01 @pending
  Esquema del escenario: Subir una imagen PNG, JPEG o WebP
    Cuando subo el fichero "<fichero>"
    Entonces la respuesta tiene el estado 201
    Y el campo "existing" de la respuesta es "false"
    Y el campo "image.id" de la respuesta es un UUID versión 7
    Y el campo "image.name" de la respuesta es "elira"
    Y el campo "image.format" de la respuesta es "<formato>"
    Y el campo "image.sizeBytes" de la respuesta es el tamaño del fichero "<fichero>"
    Y el campo "image.uploadedAt" de la respuesta es una fecha
    Y la lista "image.usedBy" de la respuesta está vacía
    Cuando consulto el contenido de la imagen "elira"
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene el tipo de contenido "<tipo>"
    Y la respuesta tiene la cabecera "X-Content-Type-Options" con el valor "nosniff"
    Y el contenido de la respuesta es el del fichero "<fichero>"
    Y la carpeta de imágenes de la campaña tiene 1 ficheros

    Ejemplos:
      | fichero    | formato | tipo       |
      | elira.png  | PNG     | image/png  |
      | elira.jpg  | JPEG    | image/jpeg |
      | elira.webp | WEBP    | image/webp |

  @api @FR-001 @T01 @pending
  Escenario: El formato se decide por el contenido y no por el nombre
    Cuando subo el fichero "foto.dat" que en realidad es un PNG
    Entonces la respuesta tiene el estado 201
    Y el campo "image.format" de la respuesta es "PNG"
    Y el campo "image.name" de la respuesta es "foto"

  @api @FR-004 @T01 @pending
  Esquema del escenario: El nombre sale del fichero
    Cuando subo el fichero "<fichero>"
    Entonces la respuesta tiene el estado 201
    Y el campo "image.name" de la respuesta es "<nombre>"

    Ejemplos:
      | fichero             | nombre        |
      | elira-retrato.png   | elira-retrato |
      | mapa.final.v2.jpg   | mapa.final.v2 |
      | torre vieja  .png   | torre vieja   |

  @api @FR-004 @T01 @pending
  Escenario: El nombre se corta a 120 caracteres
    Cuando subo un fichero PNG con un nombre de 130 caracteres sin la extensión
    Entonces la respuesta tiene el estado 201
    Y el campo "image.name" de la respuesta tiene 120 caracteres

  @api @FR-004 @T01 @pending
  Esquema del escenario: Un fichero sin nombre útil se llama Imagen
    Cuando subo el fichero "<fichero>"
    Entonces la respuesta tiene el estado 201
    Y el campo "image.name" de la respuesta es "Imagen"

    Ejemplos:
      | fichero |
      | .png    |
      | .jpg    |
      | .webp   |

  @api @FR-004 @T01 @pending
  Escenario: Dos imágenes pueden llamarse igual
    Cuando subo el fichero "torre.png"
    Y subo el fichero "torre.jpg"
    Entonces la respuesta tiene el estado 201
    Cuando consulto la galería de imágenes
    Entonces la galería tiene 2 imágenes llamadas "torre"

  # --- Rechazos (FR-002) ---

  @api @FR-002 @T01 @pending
  Esquema del escenario: Un fichero que no es imagen se rechaza aunque se llame .png
    Cuando subo el fichero "<fichero>" que en realidad es un PDF
    Entonces la respuesta tiene el estado 415
    Y el problema es "unsupported-media-type"
    Cuando consulto la galería de imágenes
    Entonces la respuesta es una lista vacía
    Y la carpeta de imágenes de la campaña tiene 0 ficheros

    Ejemplos:
      | fichero   |
      | falso.png |
      | mapa.pdf  |
      | foto.jpg  |
      | foto.webp |

  @api @FR-002 @T01 @pending
  Escenario: Una imagen de más de 10 MB se rechaza
    Cuando subo el fichero "enorme.png" de 10 MiB más un byte
    Entonces la respuesta tiene el estado 413
    Y el problema es "payload-too-large"
    Cuando consulto la galería de imágenes
    Entonces la respuesta es una lista vacía
    Y la carpeta de imágenes de la campaña tiene 0 ficheros

  @ui @FR-002 @FR-006 @T03 @pending
  Escenario: El error de formato se muestra en el diálogo
    Dado que existe el PNJ "Elira"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Y pulso el hueco del retrato
    Y elijo el fichero "mapa.pdf" en "Subir imagen"
    Entonces el diálogo "Retrato de Elira" sigue abierto
    Y el diálogo dice "Formato no admitido: usa PNG, JPEG o WebP"
    Y la ficha de "Elira" sigue sin retrato

  # --- Ficheros idénticos (FR-003) ---

  @api @FR-003 @T01 @pending
  Escenario: Subir dos veces el mismo fichero no lo duplica
    Dado que existe la imagen "elira.webp"
    Y renombro la imagen "elira" como "Retrato de Elira"
    Cuando subo el fichero "copia.webp" con el contenido de "elira.webp"
    Entonces la respuesta tiene el estado 200
    Y el campo "existing" de la respuesta es "true"
    Y el campo "image.id" de la respuesta es el identificador de la imagen "Retrato de Elira"
    Y el campo "image.name" de la respuesta es "Retrato de Elira"
    Cuando consulto la galería de imágenes
    Entonces la respuesta tiene 1 elementos
    Y la carpeta de imágenes de la campaña tiene 1 ficheros

  @api @FR-003 @T01 @pending
  Escenario: La misma imagen en otro formato es otra imagen
    Cuando subo el fichero "elira.png"
    Y subo el fichero "elira.jpg"
    Entonces la respuesta tiene el estado 201
    Cuando consulto la galería de imágenes
    Entonces la respuesta tiene 2 elementos

  @ui @FR-003 @T03 @pending
  Escenario: Esta imagen ya estaba en la campaña
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Y que existe el PNJ "Varo"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Varo"
    Y pulso el hueco del retrato
    Y elijo el fichero "elira.webp" en "Subir imagen"
    Entonces el diálogo se cierra
    Y la ficha de "Varo" muestra el retrato de la imagen "elira"
    Y bajo el retrato se lee "Esta imagen ya estaba en la campaña"

  @ui @FR-003 @FR-011 @T04 @pending
  Escenario: Esta imagen ya estaba en la campaña, subida desde la galería
    Dado que existe la imagen "elira.webp"
    Cuando abro la campaña "La Costa Rota"
    Y abro la sección "Imágenes"
    Y elijo el fichero "elira.webp" en "Subir imagen"
    Entonces bajo "Subir imagen" se lee "Esta imagen ya estaba en la campaña"
    Y la galería sigue teniendo una sola imagen "elira"

  # --- La galería (FR-010, FR-011) ---

  @api @FR-010 @FR-011 @T01 @pending
  Escenario: La galería dice quién usa cada imagen
    Dado que existe la imagen "elira.webp"
    Y que existe la imagen "boceto-taberna.png"
    Y que existe el PNJ "Varo"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Ágata"
    Y que existe el PJ "Kael"
    Y que la imagen "elira" es el retrato del PNJ "Varo"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Y que la imagen "elira" es el retrato del PNJ "Ágata"
    Y que la imagen "elira" es el retrato del PJ "Kael"
    Cuando consulto la galería de imágenes
    Entonces la respuesta tiene el estado 200
    Y la imagen "elira" de la galería es usada, en este orden, por "Ágata (PNJ);Elira (PNJ);Kael (PJ);Varo (PNJ)"
    Y la imagen "boceto-taberna" de la galería no es usada por nadie
    Y la imagen "elira" de la galería tiene el formato "WEBP"

  @api @FR-011 @T01 @pending
  Escenario: La galería lista primero las imágenes más nuevas
    Dado que existe la imagen "primera.png"
    Y que existe la imagen "segunda.jpg"
    Y que existe la imagen "tercera.webp"
    Cuando consulto la galería de imágenes
    Entonces los elementos de la lista están en este orden:
      | tercera |
      | segunda |
      | primera |

  @ui @FR-011 @T04 @pending
  Escenario: Una galería vacía
    Cuando abro la campaña "La Costa Rota"
    Entonces la navegación de la campaña muestra "Imágenes" después de "Relaciones"
    Cuando abro la sección "Imágenes"
    Entonces la sección tiene su propia dirección
    Y veo "Subir imagen"
    Y bajo "Subir imagen" se lee "Aún no hay imágenes en la campaña"

  @ui @FR-011 @T04 @pending
  Escenario: Subir varias imágenes a la vez desde la galería
    Cuando abro la campaña "La Costa Rota"
    Y abro la sección "Imágenes"
    Y suelto en el área "o arrastra un fichero aquí" los ficheros "uno.png", "dos.jpg" y "mapa.pdf"
    Entonces la galería muestra "uno" y "dos"
    Y la galería no muestra "mapa"
    Y veo el nombre "mapa.pdf" junto a "Formato no admitido: usa PNG, JPEG o WebP"

  @ui @FR-011 @T04 @pending
  Escenario: Ver una imagen de la galería en grande
    Dado que existe la imagen "elira.webp"
    Cuando abro la campaña "La Costa Rota"
    Y abro la sección "Imágenes"
    Y pulso la miniatura de "elira"
    Entonces la imagen "elira" se abre en grande sobre la página con el botón "Cerrar"
    Y la vista ampliada no tiene el botón "Cambiar"
    Cuando pulso Esc
    Entonces la vista ampliada se cierra

  # --- Renombrar (FR-012) ---

  @api @FR-012 @T01 @pending
  Escenario: Renombrar una imagen
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Cuando renombro la imagen "elira" como "Retrato de Elira"
    Entonces la respuesta tiene el estado 200
    Y el campo "name" de la respuesta es "Retrato de Elira"
    Cuando consulto la galería de imágenes
    Entonces la imagen "Retrato de Elira" de la galería es usada, en este orden, por "Elira (PNJ)"

  @api @FR-012 @T01 @pending
  Escenario: El nombre nuevo se recorta
    Dado que existe la imagen "elira.webp"
    Cuando renombro la imagen "elira" como "Retrato final" rodeado de espacios
    Entonces la respuesta tiene el estado 200
    Y el campo "name" de la respuesta es "Retrato final"

  @api @FR-012 @T01 @pending
  Esquema del escenario: Un nombre vacío no se acepta
    Dado que existe la imagen "elira.webp"
    Cuando <acción>
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "required"
    Cuando consulto la galería de imágenes
    Entonces los elementos de la lista están en este orden:
      | elira |

    Ejemplos:
      | acción                                                              |
      | renombro la imagen "elira" como ""                                  |
      | intento renombrar la imagen "elira" con un nombre de 3 espacios     |

  @api @FR-012 @T01 @pending
  Escenario: Un nombre de más de 120 caracteres no se acepta
    Dado que existe la imagen "elira.webp"
    Cuando intento renombrar la imagen "elira" con un nombre de 121 caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "name" como "too-long"

  @ui @FR-012 @T04 @pending
  Escenario: Renombrar en el sitio: Enter guarda y Esc cancela
    Dado que existe la imagen "elira.webp"
    Cuando abro la campaña "La Costa Rota"
    Y abro la sección "Imágenes"
    Y abro el menú "Acciones de elira" y pulso "Renombrar"
    Entonces el nombre de "elira" se edita en el sitio
    Cuando escribo "Retrato de Elira" y pulso Enter
    Entonces la galería muestra "Retrato de Elira"
    Cuando abro el menú "Acciones de Retrato de Elira" y pulso "Renombrar"
    Y escribo "otro nombre" y pulso Esc
    Entonces la galería muestra "Retrato de Elira" y no muestra "otro nombre"
    Cuando abro el menú "Acciones de Retrato de Elira" y pulso "Renombrar"
    Y borro el nombre y salgo del campo
    Entonces el campo sigue abierto y dice "Este campo es obligatorio."
    Cuando escribo "Elira vieja" y salgo del campo
    Entonces la galería muestra "Elira vieja"

  # Forms seeded from server data: closing while a save is pending and reopening (the rename field).
  @ui @FR-012 @T04 @pending
  Escenario: Renombrar con el guardado pendiente y volver a abrir el campo
    Dado que existe la imagen "elira.webp"
    Cuando abro la campaña "La Costa Rota"
    Y abro la sección "Imágenes"
    Y el guardado del nombre de una imagen tarda
    Y abro el menú "Acciones de elira" y pulso "Renombrar"
    Y escribo "Retrato de Elira" y salgo del campo
    Y abro de nuevo el menú de la imagen y pulso "Renombrar"
    Entonces el campo muestra "Retrato de Elira"
    Cuando escribo "Elira final" y salgo del campo
    Entonces la petición de guardado lleva el nombre "Elira final" y no "elira"
    Y la galería muestra "Elira final"

  # --- Eliminar (FR-013) ---

  @api @FR-013 @T01 @pending
  Escenario: Eliminar una imagen sin usar
    Dado que existe la imagen "boceto-taberna.png"
    Cuando elimino la imagen "boceto-taberna"
    Entonces la respuesta tiene el estado 204
    Cuando consulto la galería de imágenes
    Entonces la respuesta es una lista vacía
    Y la carpeta de imágenes de la campaña tiene 0 ficheros

  @api @FR-013 @T01 @pending
  Escenario: Eliminar una imagen en uso deja sin retrato a quien la usaba
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Y que la imagen "elira" es el retrato del PJ "Kael"
    Cuando elimino la imagen "elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el PNJ "Elira"
    Entonces el campo "portraitImageId" de la respuesta no existe
    Cuando consulto el PJ "Kael"
    Entonces el campo "portraitImageId" de la respuesta no existe
    Cuando consulto la lista de PNJs
    Entonces en la lista, "Elira" no lleva retrato
    Cuando consulto el contenido de la imagen "elira"
    Entonces la respuesta tiene el estado 404
    Y la carpeta de imágenes de la campaña tiene 0 ficheros

  @api @FR-013 @T01 @pending
  Escenario: Eliminar una imagen no toca los retratos de otras
    Dado que existe la imagen "elira.webp"
    Y que existe la imagen "varo.png"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Y que la imagen "varo" es el retrato del PNJ "Varo"
    Cuando elimino la imagen "elira"
    Y consulto la lista de PNJs
    Entonces en la lista, "Elira" no lleva retrato
    Y en la lista, "Varo" lleva el retrato de la imagen "varo"

  @api @FR-013 @FR-015 @T01 @pending
  Escenario: Una imagen desconocida da 404
    Cuando consulto el contenido de una imagen desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando elimino una imagen desconocida
    Entonces la respuesta tiene el estado 404

  @ui @FR-013 @T04 @pending
  Escenario: El diálogo nombra a quien la usa
    Dado que existe la imagen "elira.webp"
    Y que existe la imagen "boceto-taberna.png"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Y que la imagen "elira" es el retrato del PJ "Kael"
    Cuando abro la campaña "La Costa Rota"
    Y abro la sección "Imágenes"
    Y abro el menú "Acciones de boceto-taberna" y pulso "Eliminar"
    Entonces veo la confirmación "¿Eliminar la imagen «boceto-taberna»?" con los botones "Eliminar" y "Cancelar"
    Cuando pulso "Cancelar"
    Entonces la galería sigue mostrando "boceto-taberna"
    Cuando abro el menú "Acciones de elira" y pulso "Eliminar"
    Entonces veo la confirmación "¿Eliminar la imagen «elira»?" con el texto "Es el retrato de: Elira, Kael. Se quedarán sin retrato."
    Cuando pulso "Cancelar"
    Entonces la galería sigue mostrando "elira"

  @ui @FR-011 @FR-012 @FR-013 @T04 @pending
  Escenario: Gestionar la galería solo con el teclado
    Dado que existe la imagen "elira.webp"
    Cuando abro la campaña "La Costa Rota"
    Y abro la sección "Imágenes" con el teclado
    Entonces con Tab llego a "Subir imagen" y a "Filtrar por nombre"
    Cuando con Tab llego a la miniatura de "elira" y pulso Enter
    Entonces la vista ampliada se abre y Esc la cierra
    Cuando con Tab llego a "Acciones de elira" y pulso Enter
    Y elijo "Renombrar" con las flechas y Enter
    Y escribo "Retrato" y pulso Enter
    Entonces la galería muestra "Retrato"
    Cuando con Tab llego a "Acciones de Retrato" y pulso Enter
    Y elijo "Eliminar" con las flechas y Enter
    Y pulso Tab hasta "Eliminar" y Enter
    Entonces la galería no muestra "Retrato"

  # --- Lo que una imagen no es (FR-016) y los límites de la campaña (FR-015) ---

  @api @FR-016 @T01 @pending
  Escenario: Una imagen no aparece en la búsqueda ni en el selector de entidades
    Dado que existe la imagen "elira.png"
    Cuando busco "elira"
    Entonces la respuesta tiene el estado 200
    Y hay 0 resultados
    Cuando sugiero menciones para "elira"
    Entonces hay 0 resultados
    Cuando consulto la entidad de la imagen "elira" por su id
    Entonces la respuesta tiene el estado 404

  @api @FR-015 @T01 @pending
  Escenario: Una imagen no se lee por otra campaña
    Dado que existe la imagen "elira.webp"
    Y que existe la campaña "Otra Campaña"
    Cuando consulto el contenido de la imagen "elira" de la campaña "La Costa Rota" desde la campaña actual
    Entonces la respuesta tiene el estado 404
    Cuando elimino la imagen "elira" de la campaña "La Costa Rota" desde la campaña actual
    Entonces la respuesta tiene el estado 404
    Cuando consulto la galería de imágenes
    Entonces la respuesta es una lista vacía
    Cuando paso a la campaña "La Costa Rota"
    Y consulto el contenido de la imagen "elira"
    Entonces la respuesta tiene el estado 200

  @api @FR-015 @T01 @pending
  Escenario: Eliminar la campaña elimina sus imágenes
    Dado que existe la imagen "elira.webp"
    Cuando elimino la campaña "La Costa Rota" confirmando "La Costa Rota"
    Entonces la respuesta tiene el estado 204
    Y no existe la carpeta de la campaña "La Costa Rota"
