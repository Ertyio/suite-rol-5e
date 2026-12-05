# language: es
#
# Tags: @spec-006 -> specs/006-information/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-006
Característica: Textos largos con formato
  Para dar formato a lo que escribo sin perder lo que ya tenía
  Como DM
  Quiero que los textos se guarden como Markdown y que nunca se ejecute nada de ellos

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-014 @T03 @pending
  Escenario: El formato se guarda como Markdown
    Cuando creo la información con el título "Los mapas de Valther" y el texto:
      """
      ## Mapas

      - **Falsos** los del muelle
      - *Auténticos* los del faro

      Más en [el gremio](https://example.org/gremio)
      """
    Entonces la respuesta tiene el estado 201
    Cuando consulto la información "Los mapas de Valther"
    Entonces el campo "text" de la respuesta es el texto:
      """
      ## Mapas

      - **Falsos** los del muelle
      - *Auténticos* los del faro

      Más en [el gremio](https://example.org/gremio)
      """

  @api @FR-015 @T03 @pending
  Escenario: Un texto antiguo conserva sus saltos de línea
    Dado que existe el PNJ "Elira" con la descripción:
      """
      Contrabandista de Puerto Gris.
      Debe dinero al Gremio.
      Desconfía de los extraños.
      """
    Cuando consulto el PNJ "Elira"
    Entonces el campo "description" de la respuesta es el texto:
      """
      Contrabandista de Puerto Gris.
      Debe dinero al Gremio.
      Desconfía de los extraños.
      """

  @api @FR-015 @NFR-007 @T03 @pending
  Escenario: El HTML de un texto se guarda tal cual, como texto
    Cuando creo la información con el título "Aviso del muelle" y el texto:
      """
      Cuidado con <script>alert('x')</script> y con [esto](javascript:alert(1))
      """
    Entonces la respuesta tiene el estado 201
    Cuando consulto la información "Aviso del muelle"
    Entonces el campo "text" de la respuesta es el texto:
      """
      Cuidado con <script>alert('x')</script> y con [esto](javascript:alert(1))
      """

  @ui @FR-014 @T05 @pending
  Escenario: Dar formato con la barra
    Dado que abro la campaña "La Costa Rota" con el PNJ "Elira"
    Cuando abro la ficha de "Elira"
    Y escribo "Contrabandista" en la descripción y la pongo en negrita con la barra
    Entonces la descripción muestra "Contrabandista" en negrita
    Cuando recargo la ficha de "Elira"
    Entonces la descripción sigue mostrando "Contrabandista" en negrita

  @ui @FR-014 @T05 @pending
  Escenario: Dar formato con atajos de Markdown
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris"
    Cuando abro la ficha de "Puerto Gris"
    Y escribo "## Faro" y una línea nueva y "- Cuatro pisos" en la descripción
    Entonces la descripción muestra el título "Faro" y una lista con "Cuatro pisos"

  @ui @FR-015 @NFR-007 @T05 @pending
  Escenario: Un enlace javascript: no se sigue
    Dado que abro la campaña "La Costa Rota" con el PNJ "Elira" cuya descripción es "Mira [esto](javascript:alert(1)) y <script>alert(2)</script>"
    Cuando abro la ficha de "Elira"
    Entonces la descripción muestra "esto" como texto, sin enlace
    Y la descripción muestra "<script>alert(2)</script>" como texto
    Y no se ejecuta ningún código
