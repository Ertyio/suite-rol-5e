# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-011 -> specs/011-contextual-navigation/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
#
# The four cases of the DM walkthrough (specs/011-contextual-navigation/decisions.md).
@spec-011
Característica: Un viaje por la navegación contextual
  Para llegar desde una ficha a todo lo que la rodea y volver sin perder el sitio
  Como DM
  Quiero recorrer Puerto Gris, Elira, Varo y Kael por sus enlaces y volver con Atrás

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @ui @FR-001 @FR-002 @FR-003 @FR-009 @FR-010 @FR-014 @FR-015 @T04 @pending
  Escenario: Desde Puerto Gris llego a Elira y vuelvo
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Y que existen los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás"
    Y que los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás" frecuentan la ubicación "Puerto Gris"
    Y que existe el PJ "Kael"
    Y que el PJ "Kael" frecuenta la ubicación "Puerto Gris"
    Y que existe la organización "Gremio"
    Y que la organización "Gremio" opera en la ubicación "Puerto Gris"
    Y que existe la relación libre de "ubicación: Puerto Gris" hacia "ubicación: Faro" con la etiqueta "rival de"
    Y que existe la información "Rumores del puerto"
    Y que la información "Rumores del puerto" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Cuando abro la campaña "La Costa Rota" en una ventana de 600 píxeles de alto
    Y abro la ficha de "Puerto Gris"
    Entonces "Contiene" muestra "Faro"
    Y "PNJs que la frecuentan" muestra "Ansel", "Brunilda", "Cora", "Dora" y "Edgar", en ese orden
    Y "PNJs que la frecuentan" tiene el botón "Ver todos (7)"
    Y "PJs que la conocen" muestra "Kael"
    Y "Organizaciones que operan" muestra "Gremio"
    Y "Relaciones" muestra "rival de → Faro"
    Y "Información" muestra "Rumores del puerto"
    Y cada grupo lleva junto a su título el icono de su tipo
    Cuando paso el ratón por el icono del grupo "PNJs que la frecuentan"
    Entonces veo la ayuda "Relación del mundo"
    Cuando paso el ratón por el icono del grupo "Relaciones"
    Entonces veo la ayuda "Relación libre"
    Cuando paso el ratón por el icono del grupo "Información"
    Entonces veo la ayuda "Referencia"
    Cuando pulso "Ver todos (7)" en "PNJs que la frecuentan"
    Y bajo la página hasta ver a "Elira" en "PNJs que la frecuentan"
    Y anoto la posición de la página
    Y pulso "Elira" en "PNJs que la frecuentan"
    Entonces se abre la ficha de "Elira"
    Y la ficha de "Elira" muestra sus propios grupos, entre ellos "Ubicaciones que frecuenta" con "Puerto Gris"
    Cuando pulso "←" en la cabecera
    Entonces se abre la ficha de "Puerto Gris"
    Y "PNJs que la frecuentan" muestra los 7 PNJs y el botón "Ver menos"
    Y la página está en la posición anotada
    Cuando pulso "→" en la cabecera
    Entonces se abre la ficha de "Elira"

  @ui @FR-005 @FR-007 @FR-008 @FR-009 @T03 @pending
  Escenario: Las relaciones de Elira
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio"
    Y que existe la relación libre de "PNJ: Elira" hacia "PJ: Kael" con la etiqueta "rival de" y estos datos:
      | campo    | valor  |
      | vigencia | Pasada |
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "maestra de"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Y que la relación "hermana de" está destacada
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Entonces el grupo "Relaciones" muestra estas filas, en este orden:
      | ★ hermana de → Varo        |
      | maestra de → Gremio        |
      | rival de → Kael · Pasada   |
    Y el grupo "Relaciones" tiene el enlace "Gestionar en Relaciones"
    Cuando pulso "Varo" en "Relaciones"
    Entonces se abre la ficha de "Varo"
    Y el grupo "Relaciones" muestra estas filas, en este orden:
      | ★ hermano de → Elira |
    Cuando pulso "Atrás" en la cabecera
    Entonces se abre la ficha de "Elira"
    Cuando pulso "Gestionar en Relaciones"
    Entonces se abre la sección "Relaciones" filtrada por "Elira"
    Cuando abro la ficha del PJ "Kael" en la pestaña "Relaciones (1)"
    Entonces la pestaña muestra estas filas, en este orden:
      | Elira → rival de · Pasada |
    Cuando abro la pestaña "Destacadas"
    Entonces "Destacadas" no lista ninguna relación libre

  @ui @FR-010 @FR-011 @T03 @pending
  Escenario: Varo y Kael pasan a frecuentar Puerto Gris
    Dado que existe la ubicación "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe el PJ "Kael"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Puerto Gris"
    Y pulso "Añadir…" en "PNJs que la frecuentan"
    Y escribo "Va" en el selector
    Entonces el selector ofrece "Varo (PNJ)"
    Cuando elijo "Varo (PNJ)"
    Entonces "PNJs que la frecuentan" muestra "Elira" y "Varo"
    Cuando pulso "Añadir…" en "PNJs que la frecuentan"
    Y elijo "Kael (PJ)"
    Entonces "PJs que la conocen" muestra "Kael"
    Y la fila "Kael" de "PJs que la conocen" no tiene el botón de conocimiento común
    Cuando abro la ficha de "Varo"
    Entonces "Ubicaciones que frecuenta" muestra "Puerto Gris"
    Cuando abro la ficha del PJ "Kael" en la pestaña "Ubicaciones conocidas (1)"
    Entonces la pestaña muestra "Puerto Gris"
    Cuando abro la ficha de "Puerto Gris"
    Y pulso "×" en la fila "Varo" de "PNJs que la frecuentan"
    Entonces veo la confirmación "¿Quitar a Varo de Puerto Gris?" con los botones "Quitar" y "Cancelar"
    Cuando pulso "Quitar"
    Entonces "PNJs que la frecuentan" muestra "Elira" y no muestra a "Varo"
    Y "PJs que la conocen" sigue mostrando "Kael"

  @ui @FR-004 @FR-006 @T03 @pending
  Escenario: Faro no tiene relaciones todavía
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Faro"
    Entonces "PNJs que la frecuentan" es una sola línea con los botones "Añadir…" y "Crear PNJ aquí"
    Y la ficha no muestra el grupo "Mencionada en"
    Y "Relaciones" es una sola línea con el botón "Añadir en Relaciones"
    Cuando pulso "Añadir en Relaciones"
    Entonces se abre la sección "Relaciones" filtrada por "Faro"
    Y el diálogo "Nueva relación" está abierto con "Desde" puesto a "Faro"
