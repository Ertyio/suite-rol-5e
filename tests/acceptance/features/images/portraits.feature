# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: -> specs/012-campaign-images/spec.md
#       @FR-nnn   -> requirement in the spec (@NFR-006: keyboard only)
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-012
Característica: Retratos de PNJs y PJs
  Para reconocer a mis personajes de un vistazo
  Como DM
  Quiero poner, cambiar y quitar el retrato de un PNJ o un PJ con las imágenes de la campaña

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Poner, cambiar y quitar (FR-006, FR-008, FR-009, FR-010) ---

  @api @FR-006 @T01 @pending
  Escenario: Poner un retrato a un PNJ y a un PJ
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Cuando pongo la imagen "elira" como retrato del PNJ "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando pongo la imagen "elira" como retrato del PJ "Kael"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el PNJ "Elira"
    Entonces el campo "portraitImageId" de la respuesta es la imagen "elira"
    Cuando consulto el PJ "Kael"
    Entonces el campo "portraitImageId" de la respuesta es la imagen "elira"

  @api @FR-008 @T01 @pending
  Escenario: Cambiar el retrato por otra imagen
    Dado que existe la imagen "elira.webp"
    Y que existe la imagen "elira-joven.png"
    Y que existe el PNJ "Elira"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Cuando pongo la imagen "elira-joven" como retrato del PNJ "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el PNJ "Elira"
    Entonces el campo "portraitImageId" de la respuesta es la imagen "elira-joven"
    Cuando consulto la galería de imágenes
    Entonces la imagen "elira" de la galería no es usada por nadie
    Y la imagen "elira-joven" de la galería es usada, en este orden, por "Elira (PNJ)"

  @api @FR-009 @FR-010 @T01 @pending
  Escenario: Quitar el retrato de uno no lo quita del otro
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Y que la imagen "elira" es el retrato del PNJ "Varo"
    Cuando quito el retrato del PNJ "Varo"
    Entonces la respuesta tiene el estado 204
    Cuando consulto la lista de PNJs
    Entonces en la lista, "Varo" no lleva retrato
    Y en la lista, "Elira" lleva el retrato de la imagen "elira"
    Cuando consulto la galería de imágenes
    Entonces la imagen "elira" de la galería es usada, en este orden, por "Elira (PNJ)"

  @api @FR-009 @T01 @pending
  Escenario: Quitar un retrato que no existe no es un error
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Cuando quito el retrato del PNJ "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando quito el retrato del PJ "Kael"
    Entonces la respuesta tiene el estado 204

  @api @FR-009 @T01 @pending
  Escenario: Quitar el retrato deja la imagen en la campaña
    Dado que existe la imagen "elira.webp"
    Y que existe el PJ "Kael"
    Y que la imagen "elira" es el retrato del PJ "Kael"
    Cuando quito el retrato del PJ "Kael"
    Y consulto la galería de imágenes
    Entonces la imagen "elira" de la galería no es usada por nadie
    Y la carpeta de imágenes de la campaña tiene 1 ficheros

  # --- Dónde viaja el retrato (FR-005, FR-010) ---

  @api @FR-005 @FR-010 @T01 @pending
  Escenario: La ficha y el listado traen el retrato
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Mara"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Y que la imagen "elira" es el retrato del PJ "Kael"
    Cuando consulto el PNJ "Elira"
    Entonces el campo "portraitImageId" de la respuesta es la imagen "elira"
    Cuando consulto el PNJ "Varo"
    Entonces el campo "portraitImageId" de la respuesta no existe
    Cuando consulto la lista de PNJs
    Entonces en la lista, "Elira" lleva el retrato de la imagen "elira"
    Y en la lista, "Varo" no lleva retrato
    Cuando consulto el PJ "Kael"
    Entonces el campo "portraitImageId" de la respuesta es la imagen "elira"
    Cuando consulto el PJ "Mara"
    Entonces el campo "portraitImageId" de la respuesta no existe
    Cuando consulto la lista de PJs
    Entonces en la lista, "Kael" lleva el retrato de la imagen "elira"
    Y en la lista, "Mara" no lleva retrato

  @api @FR-005 @FR-010 @T01 @pending
  Escenario: Los grupos de las fichas traen el retrato de PNJs y PJs
    Dado que existe la imagen "elira.webp"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la organización "Gremio"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe el PJ "Kael"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Y que la imagen "elira" es el retrato del PJ "Kael"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que el PNJ "Varo" frecuenta la ubicación "Puerto Gris"
    Y que el PJ "Kael" es miembro de la organización "Gremio"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces en la lista, "Elira" lleva el retrato de la imagen "elira"
    Y en la lista, "Varo" no lleva retrato
    Cuando consulto los miembros de la organización "Gremio"
    Entonces en la lista, "Elira" lleva el retrato de la imagen "elira"
    Y en la lista, "Kael" lleva el retrato de la imagen "elira"
    Cuando consulto las actitudes del PNJ "Elira"
    Entonces en la lista, "Kael" lleva el retrato de la imagen "elira"
    Cuando consulto las actitudes hacia el PJ "Kael"
    Entonces en la lista, "Elira" lleva el retrato de la imagen "elira"
    Cuando consulto la entidad del elemento de tipo "PNJ" "Elira" por su id
    Entonces el campo "portraitImageId" de la respuesta es la imagen "elira"
    Cuando consulto la entidad del elemento de tipo "PNJ" "Varo" por su id
    Entonces el campo "portraitImageId" de la respuesta no existe

  @api @FR-005 @FR-010 @T01 @pending
  Escenario: Los PJs de una ubicación traen su retrato
    Dado que existe la imagen "kael.png"
    Y que existe la ubicación "Puerto Gris"
    Y que existe el PJ "Kael"
    Y que la imagen "kael" es el retrato del PJ "Kael"
    Y que el PJ "Kael" frecuenta la ubicación "Puerto Gris"
    Cuando consulto los PJs de la ubicación "Puerto Gris"
    Entonces en la lista, "Kael" lleva el retrato de la imagen "kael"

  # --- Lo que no se acepta (FR-015) ---

  @api @FR-015 @T01 @pending
  Escenario: Una imagen de otra campaña no se puede usar
    Dado que existe la campaña "Otra Campaña"
    Y que existe la imagen "intrusa.png"
    Y que paso a la campaña "La Costa Rota"
    Y que existe el PNJ "Elira"
    Cuando pongo la imagen "intrusa" de la campaña "Otra Campaña" como retrato del PNJ "Elira"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando consulto el PNJ "Elira"
    Entonces el campo "portraitImageId" de la respuesta no existe

  @api @FR-015 @T01 @pending
  Escenario: Una imagen desconocida o una entidad desconocida dan 404
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Cuando pongo una imagen desconocida como retrato del PNJ "Elira"
    Entonces la respuesta tiene el estado 404
    Cuando pongo una imagen desconocida como retrato del PJ "Kael"
    Entonces la respuesta tiene el estado 404
    Cuando pongo la imagen "elira" como retrato de un PNJ desconocido
    Entonces la respuesta tiene el estado 404
    Cuando quito el retrato de un PNJ desconocido
    Entonces la respuesta tiene el estado 404

  @api @FR-006 @T01 @pending
  Escenario: Un identificador de imagen mal formado no se acepta
    Dado que existe el PNJ "Elira"
    Cuando pongo el identificador "no-es-un-uuid" como retrato del PNJ "Elira"
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"

  # --- Ciclo de vida (FR-014) ---

  @api @FR-014 @T01 @pending
  Escenario: Borrar un PNJ no borra su retrato de la galería
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto la galería de imágenes
    Entonces la respuesta tiene 1 elementos
    Y la imagen "elira" de la galería no es usada por nadie
    Y la carpeta de imágenes de la campaña tiene 1 ficheros

  @api @FR-014 @T01 @pending
  Escenario: Borrar un PJ no borra su retrato de la galería
    Dado que existe la imagen "kael.png"
    Y que existe el PJ "Kael"
    Y que existe el PNJ "Elira"
    Y que la imagen "kael" es el retrato del PJ "Kael"
    Y que la imagen "kael" es el retrato del PNJ "Elira"
    Cuando elimino el elemento de tipo "PJ" "Kael"
    Entonces la respuesta tiene el estado 204
    Cuando consulto la galería de imágenes
    Entonces la imagen "kael" de la galería es usada, en este orden, por "Elira (PNJ)"

  # --- En la ficha, el listado y los grupos (FR-005, FR-006, FR-007, FR-008) ---

  @ui @FR-005 @FR-010 @T03 @pending
  Escenario: El retrato en la ficha, el listado y los grupos
    Dado que existe la imagen "elira.webp"
    Y que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Y que la imagen "elira" es el retrato del PJ "Kael"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que el PJ "Kael" frecuenta la ubicación "Puerto Gris"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Entonces el retrato de la ficha mide 96 px de lado y está junto al nombre
    Cuando abro la lista de "PNJs"
    Entonces la fila "Elira" lleva su retrato de 28 px antes del nombre
    Cuando abro la lista de "PJs"
    Entonces la fila "Kael" lleva su retrato de 28 px antes del nombre
    Cuando abro la ficha de "Puerto Gris"
    Entonces en "PNJs que la frecuentan" la fila "Elira" lleva su retrato de 20 px antes del nombre
    Y en "PJs que la conocen" la fila "Kael" lleva su retrato de 20 px antes del nombre

  @ui @FR-005 @T03 @pending
  Escenario: Una imagen que no es cuadrada se ve centrada y recortada
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Entonces el retrato de la ficha se recorta centrado en un cuadrado, sin deformarse

  @ui @FR-005 @T03 @pending
  Escenario: Sin retrato se ve el hueco, también en PNJs
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la ubicación "Puerto Gris"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Entonces la ficha muestra el hueco vacío del retrato
    Cuando abro la lista de "PNJs"
    Entonces la fila "Elira" muestra el hueco vacío antes del nombre
    Cuando abro la ficha del PJ "Kael"
    Entonces la ficha muestra el hueco vacío del retrato
    Cuando abro la ficha de "Puerto Gris"
    Entonces en "PNJs que la frecuentan" la fila "Elira" muestra el hueco vacío antes del nombre

  @ui @FR-006 @T03 @pending
  Escenario: Elegir un retrato de las imágenes de la campaña
    Dado que existe la imagen "elira.webp"
    Y que existe la imagen "boceto-taberna.png"
    Y que existe el PNJ "Varo"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Varo"
    Y pulso el hueco del retrato
    Entonces se abre el diálogo "Retrato de Varo" con "Subir imagen", "o arrastra un fichero aquí" y "Imágenes de la campaña"
    Y "Imágenes de la campaña" muestra "boceto-taberna" y "elira", en ese orden
    Y el diálogo tiene el campo "Filtrar por nombre"
    Cuando pulso la imagen "elira"
    Entonces el diálogo se cierra
    Y la ficha de "Varo" muestra el retrato de la imagen "elira"

  @ui @FR-006 @T03 @pending
  Escenario: Filtrar por nombre ignora mayúsculas y tildes
    Dado que existe la imagen "cafe.png"
    Y renombro la imagen "cafe" como "Café del Puerto"
    Y que existe la imagen "elira.webp"
    Y que existe el PNJ "Varo"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Varo"
    Y pulso el hueco del retrato
    Y escribo "CAFE" en "Filtrar por nombre"
    Entonces "Imágenes de la campaña" muestra "Café del Puerto" y no muestra "elira"
    Cuando escribo "ÉLI" en "Filtrar por nombre"
    Entonces "Imágenes de la campaña" muestra "elira" y no muestra "Café del Puerto"

  @ui @FR-008 @FR-009 @T03 @pending
  Escenario: Con retrato, el diálogo ofrece Quitar retrato
    Dado que existe la imagen "elira.webp"
    Y que existe la imagen "boceto-taberna.png"
    Y que existe el PNJ "Elira"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Y pulso el retrato
    Y pulso "Cambiar"
    Entonces el diálogo "Retrato de Elira" muestra el retrato actual y el botón "Quitar retrato"
    Cuando pulso la imagen "boceto-taberna"
    Entonces la ficha de "Elira" muestra el retrato de la imagen "boceto-taberna"
    Cuando pulso el retrato
    Y pulso "Cambiar"
    Y pulso "Quitar retrato"
    Entonces el diálogo se cierra
    Y la ficha muestra el hueco vacío del retrato
    Y la imagen "boceto-taberna" sigue en "Imágenes de la campaña"

  @ui @FR-007 @T03 @pending
  Esquema del escenario: Ver el retrato en grande y cerrarlo con Esc
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Y pulso el retrato
    Entonces el retrato se abre en grande sobre la página, con el nombre "Elira" y los botones "Cambiar" y "Cerrar"
    Y el retrato ampliado no supera su propio tamaño ni el de la ventana
    Cuando <cierre>
    Entonces la vista ampliada se cierra y la ficha sigue abierta

    Ejemplos:
      | cierre                              |
      | pulso Esc                           |
      | pulso "Cerrar"                      |
      | pulso fuera de la imagen            |

  # Forms seeded from server data: closing while a save is pending and reopening (the portrait dialog).
  @ui @FR-006 @FR-008 @FR-010 @T03 @pending
  Escenario: Cerrar el diálogo mientras se guarda el retrato y volver a abrirlo
    Dado que existe la imagen "elira.webp"
    Y que existe la imagen "boceto-taberna.png"
    Y que existe el PNJ "Varo"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Varo"
    Y el guardado del retrato tarda
    Y pulso el hueco del retrato
    Y pulso la imagen "elira"
    Y vuelvo a pulsar el retrato de "Varo" antes de que termine el guardado
    Entonces la ficha de "Varo" muestra el retrato de la imagen "elira"
    Cuando pulso "Cambiar"
    Entonces el diálogo "Retrato de Varo" muestra el retrato actual de la imagen "elira" y el botón "Quitar retrato"
    Cuando pulso la imagen "boceto-taberna"
    Entonces la petición de guardado lleva la imagen "boceto-taberna" y no la de "elira"
    Y la ficha de "Varo" muestra el retrato de la imagen "boceto-taberna"

  @ui @FR-006 @FR-007 @NFR-006 @T03 @pending
  Escenario: Poner y ver un retrato solo con el teclado
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira" con el teclado
    Entonces con Tab llego al botón "Poner retrato de Elira" y pulso Enter
    Y se abre el diálogo "Retrato de Elira"
    Cuando con Tab llego a la imagen "elira" y pulso Enter
    Entonces el diálogo se cierra
    Y con Tab llego al botón "Ver retrato de Elira" y pulso Enter
    Y el retrato se abre en grande
    Cuando pulso Esc
    Entonces la vista ampliada se cierra
