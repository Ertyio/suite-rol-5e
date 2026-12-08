# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-009 -> specs/009-free-relations/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-009
Característica: Un viaje por las relaciones libres
  Para relacionar a dos personajes mientras miro las relaciones de la campaña
  Como DM
  Quiero crear la relación entre Elira y Varo con su inversa, filtrar por Varo y leerla desde él

  @spec-010 @ui @FR-006 @FR-008 @FR-011 @FR-013 @FR-015 @T05
  Escenario: Crear la relación entre Elira y Varo con su inversa, filtrar por Varo y leerla desde él
    Dado que abro la página de inicio
    Cuando creo la campaña "La Costa Rota" desde la lista de campañas
    Y abro la campaña "La Costa Rota"
    Y voy a la sección "PNJs" y creo el PNJ "Elira"
    Y voy a la sección "PNJs" y creo el PNJ "Varo"
    Y voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Elira" en "Desde", escribo "hermana de" en "Etiqueta" y elijo "Varo" en "Hacia"
    Y abro "Enriquecer" y escribo "hermano de" en la etiqueta inversa
    Y guardo el diálogo
    Entonces veo la fila "Elira — hermana de → Varo"
    Cuando filtro por la entidad "Varo"
    Entonces veo la fila "Varo — hermano de → Elira"
    Cuando despliego la fila "Varo — hermano de → Elira"
    Entonces veo "Desde Varo: hermano de"
    Cuando pulso la estrella de la fila "Varo — hermano de → Elira"
    Entonces la fila "Varo — hermano de → Elira" está marcada como destacada
