# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-012 -> specs/012-campaign-images/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
#
# The four cases of the DM walkthrough (specs/012-campaign-images/decisions.md).
@spec-012
Característica: Un viaje por los retratos de la campaña
  Para reconocer a mis personajes de un vistazo y reutilizar las imágenes ya subidas
  Como DM
  Quiero poner retratos a Elira, Varo y Kael, compartirlos y limpiar la galería

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @ui @FR-001 @FR-005 @FR-006 @FR-007 @FR-010 @T03 @pending
  Escenario: Elira recibe su retrato
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Entonces la ficha muestra el hueco vacío del retrato junto al nombre
    Cuando pulso el hueco del retrato
    Entonces se abre el diálogo "Retrato de Elira" con "Subir imagen", "o arrastra un fichero aquí" y "Imágenes de la campaña"
    Y "Imágenes de la campaña" está vacía
    Cuando elijo el fichero "elira.webp" en "Subir imagen"
    Entonces el diálogo se cierra
    Y la ficha de "Elira" muestra su retrato
    Cuando abro la lista de "PNJs"
    Entonces la fila "Elira" lleva su retrato pequeño
    Y la fila "Varo" muestra el hueco vacío
    Cuando abro la ficha de "Puerto Gris"
    Entonces "PNJs que la frecuentan" muestra a "Elira" con su retrato pequeño
    Cuando abro la ficha de "Elira"
    Y pulso el retrato
    Entonces el retrato se abre en grande sobre la página con el botón "Cambiar"
    Cuando pulso Esc
    Entonces la vista ampliada se cierra

  @ui @FR-006 @FR-007 @FR-008 @FR-009 @FR-010 @FR-011 @T04 @pending
  Escenario: Varo comparte el retrato de Elira y luego lo pierde
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Varo"
    Y pulso el hueco del retrato
    Entonces "Imágenes de la campaña" muestra "elira"
    Cuando escribo "eli" en "Filtrar por nombre"
    Y pulso la imagen "elira"
    Entonces el diálogo se cierra
    Y la ficha de "Varo" muestra el retrato de la imagen "elira"
    Cuando abro la sección "Imágenes"
    Entonces la imagen "elira" dice "Usada por: Elira, Varo"
    Cuando pulso "Varo" en la imagen "elira"
    Entonces se abre la ficha de "Varo"
    Cuando pulso el retrato
    Y pulso "Cambiar"
    Entonces el diálogo "Retrato de Varo" muestra el retrato actual y el botón "Quitar retrato"
    Cuando pulso "Quitar retrato"
    Entonces la ficha de "Varo" muestra el hueco vacío del retrato
    Cuando abro la ficha de "Elira"
    Entonces la ficha de "Elira" sigue mostrando su retrato
    Cuando abro la sección "Imágenes"
    Entonces la imagen "elira" dice "Usada por: Elira"

  @ui @FR-002 @FR-003 @FR-010 @FR-011 @T04 @pending
  Escenario: El mismo fichero dos veces, y un PDF
    Dado que existe la imagen "elira.webp"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha del PJ "Kael"
    Y pulso el hueco del retrato
    Y elijo el fichero "elira.webp" en "Subir imagen"
    Entonces el diálogo se cierra
    Y bajo el retrato se lee "Esta imagen ya estaba en la campaña"
    Y la ficha del PJ "Kael" muestra el retrato de la imagen "elira"
    Cuando abro la sección "Imágenes"
    Entonces la galería tiene una sola imagen "elira"
    Y la imagen "elira" dice "Usada por: Elira, Kael"
    Cuando elijo el fichero "mapa.pdf" en "Subir imagen"
    Entonces veo "Formato no admitido: usa PNG, JPEG o WebP"
    Y la galería tiene una sola imagen "elira"

  @ui @FR-011 @FR-012 @FR-013 @T04 @pending
  Escenario: Limpio la galería
    Dado que existe la imagen "elira.webp"
    Y que existe la imagen "boceto-taberna.png"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que la imagen "elira" es el retrato del PNJ "Elira"
    Y que la imagen "elira" es el retrato del PJ "Kael"
    Cuando abro la campaña "La Costa Rota"
    Y abro la sección "Imágenes"
    Entonces la imagen "boceto-taberna" dice "Sin usar"
    Cuando abro el menú "Acciones de boceto-taberna" y pulso "Eliminar"
    Y confirmo en el diálogo "¿Eliminar la imagen «boceto-taberna»?"
    Entonces la galería no muestra "boceto-taberna"
    Cuando abro el menú "Acciones de elira" y pulso "Eliminar"
    Entonces el diálogo dice "Es el retrato de: Elira, Kael. Se quedarán sin retrato."
    Cuando confirmo en el diálogo
    Entonces la galería no muestra "elira"
    Cuando abro la ficha de "Elira"
    Entonces la ficha muestra el hueco vacío del retrato
    Cuando abro la ficha del PJ "Kael"
    Entonces la ficha muestra el hueco vacío del retrato
