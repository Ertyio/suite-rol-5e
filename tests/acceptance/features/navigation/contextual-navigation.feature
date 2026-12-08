# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-011 -> specs/011-contextual-navigation/spec.md
#       @FR-nnn   -> requirement in the spec (@NFR-005: keyboard only)
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-011
Característica: Navegación contextual
  Para llegar desde una ficha a todo lo que la rodea y volver sin perder el sitio
  Como DM
  Quiero que cada ficha agrupe sus elementos relacionados por tipo de vínculo y que Atrás me devuelva a donde estaba

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Las relaciones libres, leídas desde una entidad (FR-005) ---

  @api @FR-005 @T01
  Escenario: Las relaciones libres de una entidad, leídas desde ella
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la relación libre de "PNJ: Elira" hacia "PJ: Kael" con la etiqueta "rival de" y estos datos:
      | campo    | valor  |
      | vigencia | Pasada |
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "aliada de" y estos datos:
      | campo    | valor  |
      | vigencia | Futura |
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "maestra de"
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "mentora de"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Y que la relación "hermana de" está destacada
    Y que existe la relación libre de "PNJ: Varo" hacia "organización: Gremio" con la etiqueta "socio de"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo   | valor      |
      | entidad | PNJ: Elira |
      | clase   | Libres     |
    Entonces la respuesta tiene el estado 200
    Y la respuesta tiene 5 filas
    Y todas las filas tienen relación libre
    Y las relaciones de la lista están en este orden:
      | hermana de |
      | mentora de |
      | maestra de |
      | aliada de  |
      | rival de   |
    Y la vigencia de la relación "rival de" de la respuesta es "Pasada"
    Y la vigencia de la relación "aliada de" de la respuesta es "Futura"
    Y la respuesta no incluye la relación "socio de"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo   | valor      |
      | entidad | PNJ: Varo  |
      | clase   | Libres     |
    Entonces la respuesta tiene 2 filas
    Y la relación "hermana de" de la respuesta va de "PNJ: Elira" hacia "PNJ: Varo"
    Y la relación "hermana de" de la respuesta tiene la etiqueta inversa "hermano de"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo   | valor      |
      | entidad | PJ: Kael   |
      | clase   | Libres     |
    Entonces la respuesta tiene 1 filas
    Y la relación "rival de" de la respuesta va de "PNJ: Elira" hacia "PJ: Kael"
    Y la relación "rival de" de la respuesta no tiene etiqueta inversa
    Cuando consulto las relaciones de la sección con los filtros:
      | campo   | valor            |
      | entidad | ubicación: Puerto Gris |
      | clase   | Libres           |
    Entonces la respuesta es una lista vacía

  # --- Grupos: tipo, recorte y vacíos (FR-001 a FR-004) ---

  @ui @FR-001 @FR-002 @FR-010 @T03
  Escenario: Cada grupo indica su tipo de vínculo
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio"
    Y que existe la información "Rumores del puerto"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que el PJ "Kael" frecuenta la ubicación "Puerto Gris"
    Y que la organización "Gremio" opera en la ubicación "Puerto Gris"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que el PJ "Kael" es miembro de la organización "Gremio"
    Y que el PNJ "Elira" tiene la actitud "Confía" hacia el PJ "Kael"
    Y que existe la relación libre de "ubicación: Puerto Gris" hacia "ubicación: Faro" con la etiqueta "rival de"
    Y que existe la relación libre de "PNJ: Elira" hacia "PJ: Kael" con la etiqueta "maestra de"
    Y que la información "Rumores del puerto" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Y que la información "Rumores del puerto" está vinculada a la entidad de tipo "PNJ" "Elira"
    Y que la información "Rumores del puerto" está vinculada a la entidad de tipo "PJ" "Kael"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Puerto Gris"
    Entonces la ficha muestra los grupos, en este orden, cada uno con el icono de su tipo:
      | grupo                     | tipo               |
      | Contiene                  | Relación del mundo |
      | PNJs que la frecuentan    | Relación del mundo |
      | PJs que la conocen        | Relación del mundo |
      | Organizaciones que operan aquí | Relación del mundo |
      | Relaciones                | Relación libre     |
      | Información               | Referencia         |
    Cuando paso el ratón por el icono del grupo "Relaciones"
    Entonces veo la ayuda "Relación libre"
    Cuando abro la ficha de "Elira"
    Entonces la ficha muestra los grupos, en este orden, cada uno con el icono de su tipo:
      | grupo                     | tipo               |
      | Ubicaciones que frecuenta | Relación del mundo |
      | Organizaciones            | Relación del mundo |
      | Actitud hacia los PJs     | Relación del mundo |
      | Relaciones                | Relación libre     |
      | Información               | Referencia         |
    Cuando abro la ficha del PJ "Kael"
    Entonces las pestañas llevan el icono de su tipo:
      | pestaña                   | tipo               |
      | PNJs (1)                  | Relación del mundo |
      | Relaciones (1)            | Relación libre     |
      | Organizaciones (1)        | Relación del mundo |
      | Ubicaciones conocidas (1) | Relación del mundo |
      | Información (1)           | Referencia         |
      | Mencionada en (0)         | Referencia         |
    Y las pestañas "Destacadas" y "Ficha" no llevan icono

  @ui @FR-001 @T03
  Escenario: Roles y Dentro de no llevan icono
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Y que existe el PJ "Kael" con los roles "mercenario"
    Y que el conocimiento común del elemento de tipo "ubicación" "Puerto Gris" es "Todos saben que el faro lleva años apagado"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha del PJ "Kael" en la pestaña "Ficha"
    Entonces el campo "Roles" no lleva icono de tipo de vínculo
    Cuando abro la ficha de "Faro"
    Entonces el campo "Dentro de" no lleva icono de tipo de vínculo
    Cuando abro la ficha de "Puerto Gris"
    Entonces el bloque "Conocimiento común" no lleva icono de tipo de vínculo

  @ui @FR-003 @T03
  Escenario: Un grupo largo muestra los cinco primeros
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Astillero" dentro de "Puerto Gris"
    Y que existe la ubicación "Bodega" dentro de "Puerto Gris"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Y que existe la ubicación "Mercado" dentro de "Puerto Gris"
    Y que existe la ubicación "Muelle" dentro de "Puerto Gris"
    Y que existen los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás"
    Y que los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás" frecuentan la ubicación "Puerto Gris"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Puerto Gris"
    Entonces "PNJs que la frecuentan" muestra "Ansel", "Brunilda", "Cora", "Dora" y "Edgar", en ese orden
    Y "PNJs que la frecuentan" tiene el botón "Ver todos (7)"
    Y "PNJs que la frecuentan" no muestra a "Elira" ni a "Tomás"
    Y "Contiene" muestra las 5 ubicaciones y no tiene el botón "Ver todos"
    Cuando pulso "Ver todos (7)" en "PNJs que la frecuentan"
    Entonces "PNJs que la frecuentan" muestra "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás", en ese orden
    Y "PNJs que la frecuentan" tiene el botón "Ver menos" y no tiene "Ver todos (7)"
    Cuando pulso "Ver menos" en "PNJs que la frecuentan"
    Entonces "PNJs que la frecuentan" muestra otra vez solo "Ansel", "Brunilda", "Cora", "Dora" y "Edgar"
    Y "PNJs que la frecuentan" tiene el botón "Ver todos (7)"

  @ui @FR-003 @T03
  Escenario: Las pestañas del PJ no se recortan
    Dado que existe el PJ "Kael"
    Y que existen los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás"
    Y que los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás" tienen la actitud "Confía" hacia el PJ "Kael"
    Y que la actitud del PNJ "Ansel" está destacada en el PJ "Kael"
    Y que la actitud del PNJ "Brunilda" está destacada en el PJ "Kael"
    Y que la actitud del PNJ "Cora" está destacada en el PJ "Kael"
    Y que la actitud del PNJ "Dora" está destacada en el PJ "Kael"
    Y que existe la relación libre de "PJ: Kael" hacia "PNJ: Ansel" con la etiqueta "hermano de"
    Y que existe la relación libre de "PJ: Kael" hacia "PNJ: Brunilda" con la etiqueta "primo de"
    Y que existe la relación libre de "PJ: Kael" hacia "PNJ: Cora" con la etiqueta "socio de"
    Y que existe la relación libre de "PJ: Kael" hacia "PNJ: Dora" con la etiqueta "vecino de"
    Y que existe la relación libre de "PJ: Kael" hacia "PNJ: Edgar" con la etiqueta "mentor de"
    Y que existe la relación libre de "PJ: Kael" hacia "PNJ: Elira" con la etiqueta "deudor de"
    Y que la relación "hermano de" está destacada
    Y que la relación "primo de" está destacada
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha del PJ "Kael" en la pestaña "PNJs (7)"
    Entonces la pestaña muestra las 7 relaciones y no tiene el botón "Ver todos"
    Cuando abro la pestaña "Relaciones (6)"
    Entonces la pestaña muestra las 6 relaciones y no tiene el botón "Ver todos"
    Cuando abro la pestaña "Destacadas"
    Entonces la pestaña muestra 6 relaciones destacadas y no tiene el botón "Ver todos"

  @ui @FR-004 @T03
  Escenario: Un grupo de solo lectura vacío no se muestra
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe el PJ "Kael"
    Y que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Carpintero"
    Y que el PJ "Kael" tiene la clase u oficio "Carpintero"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con @[Varo] de noche"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Entonces la ficha no muestra el grupo "Mencionada en"
    Cuando abro la ficha de "Varo"
    Entonces la ficha muestra el grupo "Mencionada en" con "Aviso"
    Cuando abro la ficha de "Herrero"
    Entonces la ficha no muestra el grupo "La tienen"
    Cuando abro la ficha de "Carpintero"
    Entonces la ficha muestra el grupo "La tienen" con "Kael"

  @ui @FR-004 @T03
  Escenario: Un grupo editable vacío queda en una línea
    Dado que existe la ubicación "Faro"
    Y que existe el PJ "Mira"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Faro"
    Entonces "PNJs que la frecuentan" es una sola línea con su título y los botones "Añadir…" y "Crear PNJ aquí"
    Y "PNJs que la frecuentan" no muestra ningún texto de grupo vacío
    Y "Relaciones" es una sola línea con su título y el botón "Añadir en Relaciones"
    Cuando abro la ficha del PJ "Mira"
    Entonces veo las pestañas "Destacadas", "Ficha", "PNJs (0)", "Relaciones (0)", "Organizaciones (0)", "Ubicaciones conocidas (0)", "Información (0)" y "Mencionada en (0)", en ese orden
    Cuando abro la pestaña "Relaciones (0)"
    Entonces la pestaña solo muestra el botón "Añadir en Relaciones"

  # --- El grupo Relaciones (FR-005 a FR-008) ---

  @ui @FR-005 @T03
  Escenario: La fila se lee desde la ficha
    Dado que existen los PNJs "Elira" y "Varo"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio"
    Y que existe la ubicación "Faro"
    Y que el PNJ "Elira" es miembro de la organización "Gremio"
    Y que existe la relación libre de "PNJ: Elira" hacia "PJ: Kael" con la etiqueta "rival de" y estos datos:
      | campo       | valor                        |
      | vigencia    | Pasada                       |
      | categorías  | rivalidad                    |
      | descripción | Se enfrentaron en el torneo  |
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "aliada de" y estos datos:
      | campo    | valor  |
      | vigencia | Futura |
    Y que existe la relación libre de "PNJ: Elira" hacia "ubicación: Faro" con la etiqueta "amiga de" y estos datos:
      | campo    | valor |
      | borrador | sí    |
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "maestra de"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de" y la etiqueta inversa "hermano de"
    Y que la relación "hermana de" está destacada
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Entonces el grupo "Relaciones" muestra estas filas, en este orden:
      | ★ hermana de → Varo           |
      | maestra de → Gremio           |
      | amiga de → Faro · Borrador    |
      | aliada de → Gremio · Futura   |
      | rival de → Kael · Pasada      |
    Y el grupo "Relaciones" no muestra la categoría "rivalidad" ni la descripción "Se enfrentaron en el torneo"
    Y el grupo "Relaciones" no tiene botón de estrella ni chips de ficha como "miembro de"
    Y el grupo "Relaciones" tiene el enlace "Gestionar en Relaciones"
    Cuando abro la ficha de "Varo"
    Entonces el grupo "Relaciones" muestra estas filas, en este orden:
      | ★ hermano de → Elira |
    Cuando abro la ficha del PJ "Kael" en la pestaña "Relaciones (1)"
    Entonces la pestaña muestra estas filas, en este orden:
      | Elira → rival de · Pasada |

  @ui @FR-005 @T03
  Escenario: Las destacadas van primero en la ficha
    Dado que existen los PNJs "Elira" y "Varo"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio"
    Y que existe la ubicación "Faro"
    Y que existe la relación libre de "PNJ: Elira" hacia "ubicación: Faro" con la etiqueta "maestra de" y estos datos:
      | campo    | valor  |
      | vigencia | Pasada |
    Y que existe la relación libre de "PNJ: Elira" hacia "organización: Gremio" con la etiqueta "aliada de" y estos datos:
      | campo    | valor  |
      | vigencia | Futura |
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Y que existe la relación libre de "PNJ: Elira" hacia "PJ: Kael" con la etiqueta "rival de" y estos datos:
      | campo    | valor  |
      | vigencia | Pasada |
    Y que la relación "rival de" está destacada
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Entonces el grupo "Relaciones" muestra estas filas, en este orden:
      | ★ rival de → Kael · Pasada  |
      | hermana de → Varo           |
      | aliada de → Gremio · Futura |
      | maestra de → Faro · Pasada  |

  @ui @FR-005 @T03
  Escenario: Gestionar en Relaciones filtra la sección
    Dado que existen los PNJs "Elira" y "Varo"
    Y que existe la organización "Gremio"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Y que existe la relación libre de "PNJ: Varo" hacia "organización: Gremio" con la etiqueta "socio de"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Y pulso "Gestionar en Relaciones"
    Entonces se abre la sección "Relaciones" filtrada por "Elira"
    Y veo la fila "Elira — hermana de → Varo"
    Y no veo la fila "Varo — socio de → Gremio"

  @ui @FR-006 @T03
  Escenario: Añadir en Relaciones abre el diálogo con Desde puesto
    Dado que existe el PJ "Mira"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha del PJ "Mira" en la pestaña "Relaciones (0)"
    Y pulso "Añadir en Relaciones"
    Entonces se abre la sección "Relaciones" filtrada por "Mira"
    Y el diálogo "Nueva relación" está abierto con "Desde" puesto a "Mira"
    Cuando cierro el diálogo sin guardar
    Entonces la sección "Relaciones" sigue filtrada por "Mira"
    Y el diálogo "Nueva relación" está cerrado
    Cuando recargo la página
    Entonces la sección "Relaciones" sigue filtrada por "Mira"
    Y el diálogo "Nueva relación" está cerrado

  @ui @FR-007 @T03
  Escenario: La pestaña Relaciones del PJ
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Y que existe la relación libre de "PNJ: Elira" hacia "PJ: Kael" con la etiqueta "rival de" y estos datos:
      | campo    | valor  |
      | vigencia | Pasada |
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha del PJ "Kael"
    Entonces veo las pestañas "Destacadas", "Ficha", "PNJs (1)", "Relaciones (1)", "Organizaciones (0)", "Ubicaciones conocidas (0)", "Información (0)" y "Mencionada en (0)", en ese orden
    Cuando abro la pestaña "Relaciones (1)"
    Entonces la pestaña muestra estas filas, en este orden:
      | Elira → rival de · Pasada |
    Y la pestaña tiene el enlace "Gestionar en Relaciones"
    Cuando pulso "Gestionar en Relaciones"
    Entonces se abre la sección "Relaciones" filtrada por "Kael"

  @ui @FR-008 @T03
  Escenario: Una relación libre destacada sale en Destacadas del PJ
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la organización "Gremio"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael"
    Y que el PJ "Kael" es miembro de la organización "Gremio"
    Y que la actitud del PNJ "Elira" está destacada en el PJ "Kael"
    Y que la pertenencia a "Gremio" está destacada en el PJ "Kael"
    Y que existe la relación libre de "PJ: Kael" hacia "PNJ: Elira" con la etiqueta "primo de"
    Y que existe la relación libre de "PNJ: Elira" hacia "PJ: Kael" con la etiqueta "rival de" y estos datos:
      | campo    | valor  |
      | vigencia | Pasada |
    Y que la relación "rival de" está destacada
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha del PJ "Kael" en la pestaña "Destacadas"
    Entonces "Destacadas" lista, en este orden, la actitud de "Elira", la pertenencia a "Gremio" y la relación "★ Elira → rival de · Pasada"
    Y "Destacadas" no lista la relación "primo de"
    Y la relación destacada "Elira → rival de · Pasada" no tiene botón de estrella ni de edición

  # --- Los enlaces y los gaps de ambos lados (FR-009, FR-012) ---

  @ui @FR-009 @T03
  Escenario: Pulsar un relacionado abre su ficha
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro" dentro de "Puerto Gris"
    Y que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe la información "Rumores del puerto"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y que el PJ "Kael" frecuenta la ubicación "Puerto Gris"
    Y que existe la relación libre de "ubicación: Puerto Gris" hacia "ubicación: Faro" con la etiqueta "rival de"
    Y que la información "Rumores del puerto" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Puerto Gris"
    Y pulso "Elira" en "PNJs que la frecuentan"
    Entonces se abre la ficha de "Elira"
    Y "Ubicaciones que frecuenta" muestra "Puerto Gris"
    Cuando pulso "Puerto Gris" en "Ubicaciones que frecuenta"
    Y pulso "Kael" en "PJs que la conocen"
    Entonces se abre la ficha de "Kael"
    Y la pestaña "Ubicaciones conocidas (1)" muestra "Puerto Gris"
    Cuando abro la ficha de "Puerto Gris"
    Y pulso "Faro" en "Relaciones"
    Entonces se abre la ficha de "Faro"
    Y "Relaciones" muestra "Puerto Gris → rival de"
    Cuando abro la ficha de "Puerto Gris"
    Y pulso "Rumores del puerto" en "Información"
    Entonces se abre la ficha de "Rumores del puerto"
    Y "Vinculada a" muestra "Puerto Gris"

  @ui @FR-012 @T03
  Escenario: La información muestra dónde se menciona
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la información "Rumores del puerto"
    Y que existe la información "Plan del muelle"
    Y que la información "Rumores del puerto" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Y que existe la información con el título "Aviso del muelle" y el texto con menciones "Revisa @[Rumores del puerto] antes de zarpar"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Rumores del puerto"
    Entonces la ficha muestra los grupos "Vinculada a" y "Mencionada en", en ese orden
    Y "Vinculada a" muestra "Puerto Gris"
    Y "Mencionada en" muestra "Aviso del muelle" con el icono "Referencia"
    Cuando pulso "Aviso del muelle" en "Mencionada en"
    Entonces se abre la ficha de "Aviso del muelle"
    Cuando abro la ficha de "Plan del muelle"
    Entonces la ficha no muestra el grupo "Mencionada en"

  # --- Historia y estado (FR-013 a FR-015) ---

  @ui @FR-013 @FR-015 @T04
  Escenario: Atrás conserva la pestaña del PJ
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael" con la nota "Le debe dinero"
    Y que existe la relación libre de "PNJ: Elira" hacia "PJ: Kael" con la etiqueta "rival de"
    Cuando abro la campaña "La Costa Rota"
    Y voy a la sección "PJs"
    Y abro la ficha del PJ "Kael"
    Y abro la pestaña "PNJs (1)"
    Y despliego la fila de "Elira"
    Entonces veo la nota "Le debe dinero"
    Y la dirección de la página lleva la pestaña "npcs"
    Cuando abro la pestaña "Relaciones (1)"
    Y pulso el enlace "Elira" en la pestaña
    Entonces se abre la ficha de "Elira"
    Cuando pulso "Atrás" en la cabecera
    Entonces se abre la ficha de "Kael" en la pestaña "Relaciones (1)"
    Cuando abro la pestaña "PNJs (1)"
    Entonces la fila de "Elira" sigue desplegada y veo la nota "Le debe dinero"
    Cuando pulso "Atrás" en la cabecera
    Entonces veo la lista de PJs

  @ui @FR-015 @T04
  Escenario: Atrás conserva Ver todos y la posición
    Dado que existe la ubicación "Puerto Gris"
    Y que existen los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás"
    Y que los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás" frecuentan la ubicación "Puerto Gris"
    Y que existe la información "Rumores del puerto"
    Y que la información "Rumores del puerto" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Cuando abro la campaña "La Costa Rota" en una ventana de 600 píxeles de alto
    Y abro la ficha de "Puerto Gris"
    Y pulso "Ver todos (7)" en "PNJs que la frecuentan"
    Y bajo la página hasta ver "Rumores del puerto"
    Y anoto la posición de la página
    Y pulso "Elira" en "PNJs que la frecuentan"
    Entonces se abre la ficha de "Elira"
    Cuando pulso "Atrás" en la cabecera
    Entonces "PNJs que la frecuentan" muestra los 7 PNJs y el botón "Ver menos"
    Y la página está en la posición anotada
    Cuando pulso "Adelante" en la cabecera
    Y pulso "Atrás" en la cabecera
    Entonces "PNJs que la frecuentan" muestra los 7 PNJs y el botón "Ver menos"
    Y la página está en la posición anotada

  @ui @FR-015 @T04
  Escenario: Atrás conserva los filtros de la sección Relaciones
    Dado que existen los PNJs "Elira" y "Varo"
    Y que existe la organización "Gremio"
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"
    Y que existe la relación libre de "PNJ: Varo" hacia "organización: Gremio" con la etiqueta "socio de"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Elira"
    Y pulso "Gestionar en Relaciones"
    Entonces se abre la sección "Relaciones" filtrada por "Elira"
    Cuando pulso "Varo" en la fila "Elira — hermana de → Varo"
    Entonces se abre la ficha de "Varo"
    Cuando pulso "Atrás" en la cabecera
    Entonces la sección "Relaciones" sigue filtrada por "Elira"
    Y veo la fila "Elira — hermana de → Varo"
    Y no veo la fila "Varo — socio de → Gremio"

  @ui @FR-014 @T04
  Escenario: Los botones de la cabecera
    Dado que existen los PNJs "Elira" y "Varo"
    Cuando abro directamente la página de la campaña "La Costa Rota"
    Entonces en la cabecera "Atrás" está desactivado y "Adelante" está desactivado
    Cuando voy a la sección "PJs"
    Y voy a la sección "PNJs"
    Y abro la ficha de "Elira"
    Entonces en la cabecera "Atrás" está activado y "Adelante" está desactivado
    Cuando pulso "Atrás" en la cabecera
    Entonces veo la lista de PNJs
    Y en la cabecera "Atrás" está activado y "Adelante" está activado
    Cuando pulso "Adelante" en la cabecera
    Entonces se abre la ficha de "Elira"
    Cuando vuelvo atrás y adelante con los botones del navegador
    Entonces se abre la ficha de "Elira"
    Cuando vuelvo atrás con el botón del navegador
    Entonces veo la lista de PNJs
    Cuando pulso "Atrás" en la cabecera
    Entonces veo la lista de PJs
    Cuando pulso "Atrás" en la cabecera
    Entonces se abre la página de la campaña
    Y en la cabecera "Atrás" está desactivado y "Adelante" está activado
    Cuando voy a la sección "PNJs" y abro la ficha de "Varo"
    Entonces en la cabecera "Atrás" está activado y "Adelante" está desactivado

  @ui @FR-015 @T04
  Escenario: Una ficha abierta desde un enlace empieza arriba
    Dado que existe la ubicación "Puerto Gris"
    Y que existen los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás"
    Y que los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás" frecuentan la ubicación "Puerto Gris"
    Y que el PNJ "Elira" tiene la actitud "Desconfía" hacia el PJ "Kael" con la nota "Le debe dinero"
    Y que existe el PJ "Kael"
    Y que existe la información "Rumores del puerto"
    Y que la información "Rumores del puerto" está vinculada a la entidad de tipo "ubicación" "Puerto Gris"
    Cuando abro la campaña "La Costa Rota" en una ventana de 600 píxeles de alto
    Y abro la ficha de "Puerto Gris"
    Y pulso "Ver todos (7)" en "PNJs que la frecuentan"
    Y bajo la página hasta ver "Rumores del puerto"
    Y pulso "Elira" en "PNJs que la frecuentan"
    Entonces se abre la ficha de "Elira" con la página arriba del todo
    Cuando pulso "Kael" en "Actitud hacia los PJs"
    Y abro la pestaña "PNJs (1)"
    Y despliego la fila de "Elira"
    Y pulso "Abrir la ficha de Elira"
    Y pulso "Puerto Gris" en "Ubicaciones que frecuenta"
    Entonces se abre la ficha de "Puerto Gris" con la página arriba del todo
    Y "PNJs que la frecuentan" muestra solo "Ansel", "Brunilda", "Cora", "Dora" y "Edgar" y tiene el botón "Ver todos (7)"
    Cuando pulso "Ansel" en "PNJs que la frecuentan"
    Y voy a la sección "PJs"
    Y abro la ficha del PJ "Kael"
    Y abro la pestaña "PNJs (1)"
    Entonces la fila de "Elira" está plegada

  # --- Solo con el teclado (NFR-005) ---

  @ui @NFR-005 @FR-003 @FR-011 @T03
  Escenario: Las fichas se manejan solo con el teclado
    Dado que existe la ubicación "Puerto Gris"
    Y que existen los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira", "Tomás" y "Varo"
    Y que los PNJs "Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira" y "Tomás" frecuentan la ubicación "Puerto Gris"
    Y que existe el PJ "Kael"
    Y que existe la relación libre de "PNJ: Elira" hacia "PJ: Kael" con la etiqueta "rival de"
    Cuando abro la campaña "La Costa Rota"
    Y abro la ficha de "Puerto Gris"
    Entonces el icono del grupo "PNJs que la frecuentan" tiene el nombre accesible "Relación del mundo"
    Y el icono del grupo "Relaciones" tiene el nombre accesible "Relación libre"
    Cuando llevo el foco con el teclado al icono del grupo "PNJs que la frecuentan"
    Entonces veo la ayuda "Relación del mundo"
    Cuando llevo el foco con el teclado a "Ver todos (7)" y pulso Enter
    Entonces "PNJs que la frecuentan" muestra los 7 PNJs y el botón "Ver menos"
    Cuando llevo el foco con el teclado a "Añadir…" y pulso Enter
    Y escribo "Va" y bajo con la flecha y pulso Enter para elegir "Varo (PNJ)"
    Entonces "PNJs que la frecuentan" muestra a "Varo"
    Cuando llevo el foco con el teclado a "Kael (PJ)" desde "Añadir…" y pulso Enter para elegirlo
    Entonces "PJs que la conocen" muestra a "Kael"
    Cuando llevo el foco con el teclado al "×" de la fila "Varo" y pulso Enter
    Entonces veo la confirmación "¿Quitar a Varo de Puerto Gris?" con los botones "Quitar" y "Cancelar"
    Cuando llevo el foco con el teclado a "Quitar" y pulso Enter
    Entonces "PNJs que la frecuentan" no muestra a "Varo"
    Cuando llevo el foco con el teclado a "Elira" en "PNJs que la frecuentan" y pulso Enter
    Entonces se abre la ficha de "Elira"
    Cuando llevo el foco con el teclado a "Gestionar en Relaciones" y pulso Enter
    Entonces se abre la sección "Relaciones" filtrada por "Elira"
    Cuando abro con el teclado la ficha del PJ "Kael"
    Y llevo el foco con el teclado a la primera pestaña
    Y muevo el foco con las flechas hasta la pestaña "Relaciones (1)" y pulso Enter
    Entonces la pestaña "Relaciones (1)" tiene la descripción accesible "Relación libre"
    Y la pestaña muestra estas filas, en este orden:
      | Elira → rival de |

  @ui @NFR-005 @FR-014 @T04
  Escenario: Los botones de la cabecera se manejan con el teclado
    Dado que existen los PNJs "Elira" y "Varo"
    Cuando abro directamente la página de la campaña "La Costa Rota"
    Y voy a la sección "PNJs"
    Y abro la ficha de "Elira"
    Y llevo el foco con el teclado a "Atrás" y pulso Enter
    Entonces veo la lista de PNJs
    Y "Atrás" tiene el nombre accesible "Atrás" y "Adelante" tiene el nombre accesible "Adelante"
    Cuando llevo el foco con el teclado a "Adelante" y pulso Enter
    Entonces se abre la ficha de "Elira"
    Cuando vuelvo atrás con el botón del navegador
    Entonces veo la lista de PNJs
    Cuando voy adelante con el botón del navegador
    Entonces se abre la ficha de "Elira"
