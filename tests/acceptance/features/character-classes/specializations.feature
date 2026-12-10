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
# "A es especialización de B" es un vínculo de A (la especialización) hacia B (la clase más general).
@spec-014
Característica: Descripción y especializaciones de clases y oficios
  Para distinguir un oficio de sus variantes sin que ninguna herede nada de la otra
  Como DM
  Quiero describir una clase u oficio y decir de cuáles es especialización, sin ciclos

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- La descripción (FR-015) ---

  @api @FR-015 @T03 @pending
  Escenario: Descripción de una clase u oficio
    Dado que existe la clase u oficio "Herrero"
    Y que existe la ubicación "Puerto Gris"
    Cuando consulto la clase u oficio "Herrero"
    Entonces el campo "description" de la respuesta no existe
    Y el campo "secret" de la respuesta no existe
    Y el campo "disambiguator" de la respuesta no existe
    Cuando escribo en el campo "descripción" del elemento de tipo "clase u oficio" "Herrero" el texto "Trabajan el hierro en @[Puerto Gris]"
    Entonces la respuesta tiene el estado 200
    Y el campo "description" de la respuesta es el texto con menciones "Trabajan el hierro en @[Puerto Gris]"
    Y el campo "name" de la respuesta es "Herrero"
    Cuando consulto dónde se menciona al elemento de tipo "ubicación" "Puerto Gris"
    Entonces la lista de menciones tiene 1 filas
    Y la lista de menciones incluye a "Herrero" de tipo "clase u oficio" en "descripción"
    Cuando renombro el elemento de tipo "clase u oficio" "Herrero" como "Herrero de Marea"
    Entonces la respuesta tiene el estado 200
    Y el campo "description" de la respuesta es el texto con menciones "Trabajan el hierro en @[Puerto Gris]"
    Cuando indico una descripción de 10000 caracteres en el elemento de tipo "clase u oficio" "Herrero de Marea"
    Entonces la respuesta tiene el estado 200
    Cuando indico una descripción de 10001 caracteres en el elemento de tipo "clase u oficio" "Herrero de Marea"
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "description" como "too-long"

  @api @FR-015 @T03 @pending
  Escenario: Copiar el bloque no copia la descripción
    Dado que existe la clase u oficio "Herrero"
    Y que existe el PJ "Kael"
    Y que el elemento de tipo "clase u oficio" "Herrero" tiene la descripción "Herreros que templan el metal con canciones"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Herrero" es "Conocen el hierro y el fuego."
    Cuando actualizo el conocimiento común del elemento de tipo "clase u oficio" "Herrero" para los PJs "Kael"
    Entonces la respuesta tiene el estado 200
    Cuando consulto el conocimiento común del PJ "Kael"
    Entonces la lista "copies" de la respuesta tiene 1 elementos
    Y la copia del elemento de tipo "clase u oficio" "Herrero" tiene el texto con menciones "Conocen el hierro y el fuego."
    Y la respuesta no contiene el texto "templan el metal"
    Cuando consulto el conocimiento común del elemento de tipo "clase u oficio" "Herrero"
    Entonces el campo "text" de la respuesta es "Conocen el hierro y el fuego."

  @api @FR-015 @T03 @pending
  Escenario: Buscar una clase por su descripción
    Dado que existe la clase u oficio "Herrero"
    Y que el elemento de tipo "clase u oficio" "Herrero" tiene la descripción "Herreros que templan el metal con canciones"
    Cuando busco "canciones"
    Entonces los resultados incluyen a "Herrero"
    Y el resultado "Herrero" es de tipo "CHARACTER_CLASS"
    Y el resultado "Herrero" indica la coincidencia en "description"
    Y el fragmento del resultado "Herrero" resalta "canciones"
    Cuando busco "canciones" filtrando por los tipos "clase u oficio"
    Entonces los resultados incluyen a "Herrero"

  @ui @FR-015 @T05 @pending
  Escenario: Cerrar la ficha de la clase con un guardado pendiente y volver a abrirla muestra lo guardado
    Dado que abro la campaña "La Costa Rota" con la clase u oficio "Herrero"
    Cuando abro la ficha de "Herrero"
    Y escribo "Templan el metal con canciones" en "Descripción" y cierro la ficha sin esperar al guardado
    Y vuelvo a abrir la ficha de "Herrero"
    Entonces "Descripción" muestra "Templan el metal con canciones"
    Cuando escribo "Templan el metal con fuego" en "Descripción" sin tocar nada más
    Entonces el guardado envía solo "Templan el metal con fuego" para "Descripción"
    Y el nombre "Herrero" no se vuelve a enviar
    Y "Descripción" muestra "Templan el metal con fuego"

  # --- Es especialización de (FR-016) ---

  @api @FR-016 @T03 @pending
  Escenario: Una especialización con dos padres
    Dado que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Grabador"
    Y que existe la clase u oficio "Forjador de ecos"
    Cuando indico que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Entonces la respuesta tiene el estado 204
    Cuando indico que la clase u oficio "Forjador de ecos" es especialización de "Grabador"
    Entonces la respuesta tiene el estado 204
    Cuando indico que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las especializaciones de la clase u oficio "Forjador de ecos"
    Entonces la respuesta tiene el estado 200
    Y la lista "parents" de la respuesta tiene 2 elementos
    Y los padres de la respuesta son "Herrero;Grabador"
    Y las especializaciones de la respuesta son ""
    Y los ascendientes de la respuesta son "Herrero;Grabador"
    Y los descendientes de la respuesta son ""
    Cuando consulto las especializaciones de la clase u oficio "Herrero"
    Entonces los padres de la respuesta son ""
    Y las especializaciones de la respuesta son "Forjador de ecos"
    Y los ascendientes de la respuesta son ""
    Y los descendientes de la respuesta son "Forjador de ecos"
    Cuando consulto las especializaciones de la clase u oficio "Grabador"
    Entonces las especializaciones de la respuesta son "Forjador de ecos"
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 2 filas

  @api @FR-016 @T03 @pending
  Escenario: Las especializaciones de una clase van por orden alfabético sin distinguir mayúsculas ni tildes
    Dado que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Pulidor"
    Y que existe la clase u oficio "forjador de ecos"
    Y que existe la clase u oficio "Ácido grabador"
    Y que la clase u oficio "Pulidor" es especialización de "Herrero"
    Y que la clase u oficio "forjador de ecos" es especialización de "Herrero"
    Y que la clase u oficio "Ácido grabador" es especialización de "Herrero"
    Cuando consulto las especializaciones de la clase u oficio "Herrero"
    Entonces las especializaciones de la respuesta, en este orden, son:
      | Ácido grabador   |
      | forjador de ecos |
      | Pulidor          |

  @api @FR-016 @T03 @pending
  Escenario: Quitar una especialización
    Dado que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Grabador"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Grabador"
    Cuando quito la especialización de la clase u oficio "Forjador de ecos" respecto de "Herrero"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las especializaciones de la clase u oficio "Forjador de ecos"
    Entonces los padres de la respuesta son "Grabador"
    Cuando consulto las especializaciones de la clase u oficio "Herrero"
    Entonces las especializaciones de la respuesta son ""
    Cuando quito la especialización de la clase u oficio "Forjador de ecos" respecto de "Herrero"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando consulto la lista de clases y oficios
    Entonces la respuesta tiene 3 elementos

  @api @FR-016 @T03 @pending
  Escenario: Una especialización exige dos clases
    Dado que existe la clase u oficio "Forjador de ecos"
    Y que existe el PNJ "Elira"
    Cuando indico que la clase u oficio "Forjador de ecos" es especialización de una clase desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando indico que la clase u oficio "Forjador de ecos" es especialización del PNJ "Elira"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando consulto las especializaciones de la clase u oficio "Forjador de ecos"
    Entonces los padres de la respuesta son ""

  @ui @FR-016 @T05 @pending
  Escenario: Crear un oficio desde Es especialización de
    Dado que abro la campaña "La Costa Rota" con la clase u oficio "Herrero"
    Cuando abro la ficha de "Herrero"
    Entonces la ficha muestra los grupos "La tienen", "Es especialización de" y "Especializaciones", en ese orden
    Cuando pulso "Añadir…" en el grupo "Especializaciones"
    Y escribo "Forjador de ecos" en el selector
    Entonces veo la opción "Crear clase u oficio «Forjador de ecos»"
    Cuando elijo "Crear clase u oficio «Forjador de ecos»"
    Entonces el grupo "Especializaciones" lista "Forjador de ecos"
    Cuando abro la ficha de "Forjador de ecos"
    Entonces el grupo "Es especialización de" lista "Herrero"
    Y el grupo "Especializaciones" no lista nada

  @ui @FR-016 @T05 @pending
  Escenario: Quitar una especialización pide confirmación
    Dado que abro la campaña "La Costa Rota" con las clases u oficios "Herrero" y "Forjador de ecos" y "Forjador de ecos" es especialización de "Herrero"
    Cuando abro la ficha de "Herrero"
    Y pulso "×" en "Forjador de ecos" del grupo "Especializaciones"
    Entonces veo una confirmación que nombra la especialización de "Forjador de ecos" respecto de "Herrero"
    Cuando cancelo la confirmación
    Entonces el grupo "Especializaciones" lista "Forjador de ecos"
    Cuando pulso "×" en "Forjador de ecos" del grupo "Especializaciones"
    Y confirmo la eliminación del vínculo
    Entonces el grupo "Especializaciones" no lista nada
    Cuando abro la ficha de "Forjador de ecos"
    Entonces el grupo "Es especialización de" no lista nada

  # --- Sin ciclos (FR-017) ---

  @api @FR-017 @T03 @pending
  Escenario: No es especialización de sí misma
    Dado que existe la clase u oficio "Herrero"
    Cuando indico que la clase u oficio "Herrero" es especialización de sí misma
    Entonces la respuesta tiene el estado 409
    Y el problema es "specialization-cycle"
    Y el problema nombra el ciclo "Herrero → Herrero"
    Cuando consulto las especializaciones de la clase u oficio "Herrero"
    Entonces los padres de la respuesta son ""
    Y las especializaciones de la respuesta son ""

  @api @FR-017 @T03 @pending
  Escenario: Un ciclo directo se rechaza
    Dado que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que existe la clase u oficio "Grabador"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Grabador"
    Cuando indico que la clase u oficio "Herrero" es especialización de "Forjador de ecos"
    Entonces la respuesta tiene el estado 409
    Y el problema es "specialization-cycle"
    Y el problema nombra el ciclo "Herrero → Forjador de ecos → Herrero"
    Cuando consulto las especializaciones de la clase u oficio "Herrero"
    Entonces los padres de la respuesta son ""
    Y las especializaciones de la respuesta son "Forjador de ecos"
    Cuando consulto las especializaciones de la clase u oficio "Forjador de ecos"
    Entonces los padres de la respuesta son "Herrero;Grabador"

  @api @FR-017 @T03 @pending
  Escenario: Un ciclo indirecto se rechaza
    Dado que existe la clase u oficio "Metalúrgico"
    Y que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que la clase u oficio "Herrero" es especialización de "Metalúrgico"
    Cuando indico que la clase u oficio "Metalúrgico" es especialización de "Forjador de ecos"
    Entonces la respuesta tiene el estado 409
    Y el problema es "specialization-cycle"
    Y el problema nombra el ciclo "Metalúrgico → Forjador de ecos → Herrero → Metalúrgico"
    Cuando consulto las especializaciones de la clase u oficio "Metalúrgico"
    Entonces los padres de la respuesta son ""
    Y los ascendientes de la respuesta son ""
    Y los descendientes de la respuesta son "Herrero;Forjador de ecos"
    Cuando consulto las especializaciones de la clase u oficio "Forjador de ecos"
    Entonces los ascendientes de la respuesta son "Herrero;Metalúrgico"

  @api @FR-017 @T03 @pending
  Escenario: Dos caminos hasta la misma clase no son un ciclo
    Dado que existe la clase u oficio "Artesano"
    Y que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Grabador"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que la clase u oficio "Herrero" es especialización de "Artesano"
    Y que la clase u oficio "Grabador" es especialización de "Artesano"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Cuando indico que la clase u oficio "Forjador de ecos" es especialización de "Grabador"
    Entonces la respuesta tiene el estado 204
    Cuando indico que la clase u oficio "Forjador de ecos" es especialización de "Artesano"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las especializaciones de la clase u oficio "Forjador de ecos"
    Entonces los padres de la respuesta son "Herrero;Grabador;Artesano"
    Y los ascendientes de la respuesta son "Herrero;Grabador;Artesano"

  @ui @FR-017 @T05 @pending
  Escenario: El selector desactiva lo que crearía un ciclo
    Dado que abro la campaña "La Costa Rota" con las clases u oficios "Herrero" y "Forjador de ecos" y "Forjador de ecos" es especialización de "Herrero"
    Cuando abro la ficha de "Herrero"
    Y pulso "Añadir…" en el grupo "Es especialización de"
    Y escribo "forj" en el selector
    Entonces la opción "Forjador de ecos" aparece desactivada
    Y la opción "Forjador de ecos" explica "Crearía un ciclo: «Forjador de ecos» ya es especialización de «Herrero»"
    Y no se puede elegir "Forjador de ecos"
    Y el selector no ofrece "Herrero"

  @ui @FR-018 @T05 @pending
  Escenario: Categoría básica es especialización de
    Dado que abro la campaña "La Costa Rota" con las clases u oficios "Herrero", "Forjador de ecos" y "Grabador" y "Forjador de ecos" es especialización de "Herrero"
    Cuando voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Forjador de ecos" en "Desde" y elijo "Grabador" en "Hacia"
    Entonces la categoría básica "es especialización de" está entre las ofrecidas
    Cuando elijo "Herrero" en "Hacia"
    Entonces la categoría básica "es especialización de" no se ofrece
    Cuando elijo "Herrero" en "Desde" y elijo "Forjador de ecos" en "Hacia"
    Entonces la categoría básica "es especialización de" no se ofrece
    Cuando elijo "Grabador" en "Desde" y elijo "Forjador de ecos" en "Hacia"
    Entonces la categoría básica "es especialización de" está entre las ofrecidas
    Cuando elijo la categoría básica "es especialización de" y guardo el diálogo
    Entonces veo la fila "Grabador — es especialización de → Forjador de ecos" con el chip de ficha "es especialización de"

  # --- La sección Relaciones (FR-018) ---

  @api @FR-018 @T03 @pending
  Escenario: La sección Relaciones lista las especializaciones
    Dado que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Grabador"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Grabador"
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 2 filas
    Y hay una fila de "clase u oficio: Forjador de ecos" hacia "clase u oficio: Herrero" solo con la relación de ficha "es especialización de"
    Y hay una fila de "clase u oficio: Forjador de ecos" hacia "clase u oficio: Grabador" solo con la relación de ficha "es especialización de"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo             | valor                  |
      | relación de ficha | es especialización de  |
    Entonces la respuesta tiene 2 filas
    Cuando consulto las relaciones de la sección con los filtros:
      | campo             | valor                  |
      | relación de ficha | rol                    |
    Entonces la respuesta tiene 0 filas
    Cuando consulto las relaciones de la sección con los filtros:
      | campo   | valor                    |
      | entidad | clase u oficio: Herrero  |
    Entonces la respuesta tiene 1 filas
    Y hay una fila de "clase u oficio: Forjador de ecos" hacia "clase u oficio: Herrero" solo con la relación de ficha "es especialización de"

  @api @FR-018 @T03 @pending
  Escenario: Buscar una especialización
    Dado que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Cuando busco "es especialización de Herrero"
    Entonces los resultados incluyen la relación "Forjador de ecos — es especialización de → Herrero"
    Y la relación "Forjador de ecos — es especialización de → Herrero" de los resultados lleva las relaciones de ficha "es especialización de"
    Cuando busco "tiene como especialización"
    Entonces los resultados incluyen la relación "Herrero — tiene como especialización → Forjador de ecos"
    Y los resultados no incluyen la relación "Forjador de ecos — es especialización de → Herrero"
    Y los resultados no incluyen a "Herrero"
    Y los resultados no incluyen a "Forjador de ecos"
    Cuando quito la especialización de la clase u oficio "Forjador de ecos" respecto de "Herrero"
    Y busco "tiene como especialización"
    Entonces ninguna relación está entre los resultados

  # --- Nada se hereda (FR-019) ---

  @api @FR-019 @T03 @pending
  Escenario: Un PJ con una especialización no recibe nada del oficio general
    Dado que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que existe el PJ "Kael"
    Y que existe el PNJ "Elira"
    Y que el elemento de tipo "clase u oficio" "Herrero" tiene la descripción "Herreros del puerto"
    Y que el conocimiento común del elemento de tipo "clase u oficio" "Herrero" es "Conocen el hierro y el fuego."
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que el PJ "Kael" tiene la clase u oficio "Forjador de ecos"
    Y que el PNJ "Elira" tiene la clase u oficio "Herrero"
    Cuando actualizo las clases del PJ "Kael"
    Entonces la respuesta tiene el estado 200
    Y la lista "copies" de la respuesta está vacía
    Y la fuente del elemento de tipo "clase u oficio" "Herrero" no figura
    Cuando consulto las clases u oficios del PJ "Kael"
    Entonces la respuesta tiene 1 elementos
    Y los elementos de la lista están en este orden:
      | Forjador de ecos |
    Cuando consulto quién tiene la clase u oficio "Herrero"
    Entonces los elementos de la lista están en este orden:
      | Elira |
    Cuando consulto quién tiene la clase u oficio "Forjador de ecos"
    Entonces los elementos de la lista están en este orden:
      | Kael |
    Cuando consulto la clase u oficio "Forjador de ecos"
    Entonces el campo "description" de la respuesta no existe
    Cuando consulto el conocimiento común del elemento de tipo "clase u oficio" "Forjador de ecos"
    Entonces el campo "text" de la respuesta no existe

  # --- Eliminar (FR-020) ---

  @api @FR-020 @T03 @pending
  Escenario: Eliminar una clase quita sus especializaciones
    Dado que existe la clase u oficio "Artesano"
    Y que existe la clase u oficio "Herrero"
    Y que existe la clase u oficio "Forjador de ecos"
    Y que existe la clase u oficio "Grabador"
    Y que la clase u oficio "Herrero" es especialización de "Artesano"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Herrero"
    Y que la clase u oficio "Forjador de ecos" es especialización de "Grabador"
    Cuando consulto el impacto de eliminar el elemento de tipo "clase u oficio" "Herrero"
    Entonces la respuesta tiene el estado 200
    Y el campo "links.specializations" de la respuesta es el número 2
    Cuando elimino el elemento de tipo "clase u oficio" "Herrero"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las especializaciones de la clase u oficio "Forjador de ecos"
    Entonces los padres de la respuesta son "Grabador"
    Y los ascendientes de la respuesta son "Grabador"
    Cuando consulto las especializaciones de la clase u oficio "Artesano"
    Entonces las especializaciones de la respuesta son ""
    Cuando consulto la lista de clases y oficios
    Entonces la lista contiene a "Artesano"
    Y la lista contiene a "Forjador de ecos"
    Y la lista contiene a "Grabador"
    Y la respuesta tiene 3 elementos
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 1 filas

  # --- Teclado (NFR-005) ---

  @ui @NFR-005 @FR-003 @FR-016 @FR-017 @T05 @pending
  Escenario: Conceptos y especializaciones solo con el teclado
    Dado que abro la campaña "La Costa Rota" con las clases u oficios "Herrero" y "Forjador de ecos" y "Forjador de ecos" es especialización de "Herrero"
    Cuando uso solo el teclado para ir a la sección "Conceptos del mundo"
    Y pulso Intro en "Nuevo concepto"
    Y escribo "Lengua de las Mareas" en el campo enfocado y pulso Intro
    Entonces se abre la ficha de "Lengua de las Mareas"
    Cuando llego con el tabulador a "Tipos" y pulso la flecha abajo
    Entonces se anuncian las sugerencias y la primera es "idioma"
    Cuando pulso Intro
    Entonces la ficha muestra el tipo "idioma"
    Cuando quito el tipo "idioma" con el teclado
    Entonces la ficha no muestra ningún tipo
    Cuando uso solo el teclado para abrir la ficha de "Herrero"
    Y llego con el tabulador a "Añadir…" del grupo "Es especialización de" y pulso Intro
    Y escribo "forj" en el selector
    Entonces la opción "Forjador de ecos" está desactivada y se anuncia "Crearía un ciclo: «Forjador de ecos» ya es especialización de «Herrero»"
    Y no se puede elegir "Forjador de ecos" con el teclado
    Cuando pulso Escape
    Y llego con el tabulador a "×" de "Forjador de ecos" en el grupo "Especializaciones" y pulso Intro
    Entonces la confirmación recibe el foco
    Cuando pulso Escape
    Entonces el grupo "Especializaciones" lista "Forjador de ecos"
