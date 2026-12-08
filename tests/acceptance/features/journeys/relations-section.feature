# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-010 -> specs/010-relations-section/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-010
Característica: Un viaje por las relaciones de ficha
  Para ver y cambiar en un solo sitio lo que une a dos entidades
  Como DM
  Quiero crear una relación de ficha desde la sección, editar una actitud, encontrarla en la búsqueda y quitarla

  @ui @FR-003 @FR-007 @FR-008 @FR-010 @FR-011 @T05
  Escenario: Crear una relación de ficha, editar una actitud, encontrarla en la búsqueda y quitarla
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y existen el PNJ "Elira", el PJ "Kael" y la organización "Gremio"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Elira" en "Desde" y elijo "Gremio" en "Hacia"
    Y escribo "es maestra del" en "Etiqueta" y marco la categoría básica "miembro de"
    Y guardo el diálogo
    Entonces veo la fila "Elira — es maestra del → Gremio"
    Y la fila "Elira — es maestra del → Gremio" muestra el chip de ficha "miembro de"
    Cuando pulso "Nueva relación"
    Y elijo "Elira" en "Desde" y elijo "Kael" en "Hacia"
    Y marco la categoría básica "actitud hacia"
    Y elijo el valor "Confía" y escribo la nota "Le debe un favor" en el diálogo
    Y guardo el diálogo
    Entonces la fila "Elira — actitud hacia → Kael" muestra el chip de ficha "actitud hacia · Confía"
    Cuando despliego la fila "Elira — actitud hacia → Kael" y pulso "Editar"
    Y elijo el valor "Hostil" en el diálogo y lo guardo
    Entonces la fila "Elira — actitud hacia → Kael" muestra el chip de ficha "actitud hacia · Hostil"
    Cuando busco "miembro de Gremio" en la búsqueda general
    Entonces el resultado "Elira — miembro de → Gremio" muestra la insignia "Relación"
    Cuando abro el resultado "Elira — miembro de → Gremio"
    Entonces la sección está filtrada por las entidades "Elira" y "Gremio"
    Y veo la fila "Elira — es maestra del → Gremio"
    Y no veo la fila "Elira — actitud hacia → Kael"
    Cuando despliego la fila "Elira — es maestra del → Gremio" y pulso "×"
    Y confirmo la eliminación
    Entonces veo la fila "Elira — miembro de → Gremio"
    Cuando despliego la fila "Elira — miembro de → Gremio" y pulso "×"
    Entonces el diálogo de confirmación muestra "Elira — miembro de → Gremio"
    Cuando confirmo la eliminación
    Entonces veo el texto "Ninguna relación cumple el filtro"
    Y la organización "Gremio" no tiene a "Elira" como miembro
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Y busco "hermano de"
    Entonces ninguna relación está entre los resultados
    Cuando busco "miembro de Gremio"
    Entonces ninguna relación está entre los resultados
