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
# The three cases of the DM walkthrough of specs/014-world-concepts/decisions.md, screen by screen. The campaign is
# "La Costa Rota" (Puerto Gris, Elira la herrera, the PCs Kael and Mira, both active).
@spec-014
Característica: Un viaje por los conceptos del mundo y las especializaciones
  Para registrar la lengua de la costa y los oficios que se derivan unos de otros
  Como DM
  Quiero crear un concepto, repartir su conocimiento común y relacionar oficios sin que nada se herede

  @ui @FR-002 @FR-003 @FR-004 @FR-006 @FR-009 @FR-013 @T04 @pending
  Escenario: La Lengua de las Mareas
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris", el PNJ "Elira" y los PJs activos "Kael" y "Mira"
    Cuando voy a la sección "Conceptos del mundo"
    Entonces veo "Todavía no hay conceptos. Crea el primero."
    Cuando pulso "Nuevo concepto"
    Y escribo "Lengua de las Mareas" en "Nombre" y pulso "Crear"
    Entonces se abre la ficha de "Lengua de las Mareas"
    Cuando enfoco "Tipos" sin escribir nada
    Entonces veo las sugerencias "idioma", "cultura", "pueblo" y las demás de partida, en ese orden
    Cuando elijo "idioma"
    Y escribo "tradición" en "Tipos" y la elijo
    Entonces la ficha muestra los tipos "idioma" y "tradición"
    Cuando escribo en "Descripción" "La hablan los pescadores de @" y elijo "Puerto Gris"
    Y escribo en "Conocimiento común" "Los marineros de la costa la usan para cantar las mareas."
    Y pulso "Actualizar conocimiento común" bajo el bloque
    Y pulso "Los activos" en el diálogo
    Entonces "Kael" y "Mira" quedan marcados
    Cuando pulso "Actualizar" en el diálogo
    Entonces el bloque muestra "Asignado a 2 PJs"
    Cuando abro la ficha de "Kael"
    Entonces al final de "Ficha" veo "Conocimiento común (1)" con la pestaña "Lengua de las Mareas" y la marca "Concepto"
    Cuando abro la ficha de "Puerto Gris"
    Entonces "Mencionada en" lista "Lengua de las Mareas · descripción"
    Cuando en "Información" creo "La lengua ya no se habla en la costa"
    Y pulso "Vincular a…" en esa información, escribo "lengua" y elijo "Lengua de las Mareas · Concepto"
    Y abro la ficha de "Lengua de las Mareas"
    Entonces "Información" lista "La lengua ya no se habla en la costa"

  @ui @FR-005 @FR-009 @FR-011 @T04 @pending
  Escenario: Una relación libre no enseña nada
    Dado que abro la campaña "La Costa Rota" con los PJs activos "Kael" y "Mira" y el concepto "Lengua de las Mareas" con el conocimiento común "Los marineros de la costa la usan para cantar las mareas." copiado a "Kael" y a "Mira"
    Cuando voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Mira" en "Desde", escribo "habla" en "Etiqueta" y elijo "Lengua de las Mareas" en "Hacia"
    Y guardo el diálogo sin elegir categoría
    Entonces veo la fila "Mira — habla → Lengua de las Mareas"
    Cuando abro la ficha de "Mira"
    Entonces su "Conocimiento común" sigue teniendo solo su copia de "Lengua de las Mareas"
    Y no aparece ninguna pestaña nueva ni ninguna oferta de copiar
    Cuando abro la ficha de "Lengua de las Mareas"
    Y cambio el bloque "Conocimiento común" a "Los marineros de la costa la usan para cantar las mareas y contar los muertos."
    Y abro la ficha de "Mira"
    Entonces la pestaña "Lengua de las Mareas" de su "Conocimiento común" conserva "Los marineros de la costa la usan para cantar las mareas." y muestra "Desactualizado"
    Cuando abro la ficha de "Lengua de las Mareas"
    Y despliego el desplegable de "Asignado a 2 PJs"
    Entonces veo a "Kael" y a "Mira", los dos "Desactualizado"

  @ui @FR-015 @FR-016 @FR-017 @FR-018 @FR-019 @T05 @pending
  Escenario: El Forjador de ecos
    Dado que abro la campaña "La Costa Rota" con las clases u oficios "Herrero", "Grabador" y "Forjador de ecos", el PNJ "Elira" con "Herrero" en sus roles, el PJ "Kael" con "Forjador de ecos" en sus roles y el conocimiento común de "Herrero" escrito
    Cuando voy a la sección "Clases y oficios"
    Y abro la ficha de "Forjador de ecos"
    Y escribo en "Descripción" "Herreros que templan el metal con canciones"
    Y pulso "Añadir…" bajo "Es especialización de" y elijo "Herrero"
    Y pulso "Añadir…" bajo "Es especialización de" y elijo "Grabador"
    Entonces "Es especialización de" lista "Herrero" y "Grabador"
    Cuando abro la ficha de "Herrero"
    Entonces "Especializaciones" lista "Forjador de ecos"
    Cuando pulso "Añadir…" bajo "Es especialización de" y escribo "forj"
    Entonces la opción "Forjador de ecos" aparece desactivada con el motivo "Crearía un ciclo: «Forjador de ecos» ya es especialización de «Herrero»"
    Y no se puede elegir
    Cuando voy a la sección "Relaciones" y filtro por la entidad "Herrero"
    Entonces veo la fila "Herrero — tiene como especialización → Forjador de ecos" con el chip de ficha "tiene como especialización"
    Cuando abro la ficha de "Kael"
    Entonces sus roles muestran solo "Forjador de ecos"
    Y el botón "Actualizar conocimiento común" junto a los roles está desactivado, porque "Forjador de ecos" no tiene bloque y nada viene de "Herrero"
