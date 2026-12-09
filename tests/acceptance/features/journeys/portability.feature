# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-013 -> specs/013-portability/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
#
# The three cases of the DM walkthrough (specs/013-portability/decisions.md). "el mundo de ejemplo" is described in
# features/portability/export.feature: it has Elira with her portrait, her secret and the mention of Puerto Gris,
# and Kael with the knowledge of the Gremio de Mercaderes.
@spec-013
Característica: Un viaje por la copia de seguridad de una campaña
  Para que mis datos sean míos, recuperarlos en otro ordenador y corregirlos a mano
  Como DM
  Quiero exportar La Costa Rota, restaurarla y reimportarla después de editar los ficheros

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota" con la descripción "Una costa de naufragios y gremios."
    Y que la campaña tiene el mundo de ejemplo
    Y que existe la relación libre de "PNJ: Elira" hacia "PNJ: Varo" con la etiqueta "hermana de"

  @ui @FR-001 @FR-002 @FR-003 @FR-006 @FR-007 @FR-008 @FR-009 @FR-010 @T05 @pending
  Escenario: Copia de seguridad de La Costa Rota
    Cuando abro la campaña "La Costa Rota"
    Y pulso "Exportar campaña" en su cabecera
    Entonces el navegador descarga "La Costa Rota.zip"
    Cuando descomprimo el .zip y abro "Campaña.md" en un editor de Markdown
    Entonces veo la descripción de la campaña "Una costa de naufragios y gremios."
    Y veo, bajo "PJs", "PNJs", "Ubicaciones"…, un enlace a cada fichero
    Cuando sigo el enlace "Elira" a "pnjs/Elira.md"
    Entonces el fichero muestra su retrato "![Retrato](../imagenes/elira.png)"
    Y su cabecera tiene "tipo: pnj", "nombre: Elira" y, en "frecuenta", una entrada con su id y "destino: ubicaciones/Puerto Gris.md"
    Y la cabecera tiene el id de Elira
    Y "## Descripción" tiene el enlace "Puerto Gris" a "ubicaciones/Puerto Gris.md"
    Cuando sigo ese enlace
    Entonces se abre "ubicaciones/Puerto Gris.md"
    Cuando vuelvo a "pnjs/Elira.md"
    Entonces tiene la sección "## Secreto (solo DM)" con "Debe dinero al Gremio."
    Y termina con la sección "## Vínculos (generado: se ignora al importar)"
    Cuando abro "pjs/Kael.md"
    Entonces "## Lo que sabe" tiene la subsección "Gremio de Mercaderes" con el texto "Comercian con sal y especias."

  @ui @FR-013 @FR-014 @FR-015 @FR-020 @T05 @pending
  Escenario: La restauro en otro ordenador
    Dado que tengo el paquete "La Costa Rota.zip" exportado de la campaña "La Costa Rota"
    Cuando abro la lista de campañas
    Y pulso "Importar campaña"
    Y elijo el fichero "La Costa Rota.zip" en "Elegir fichero"
    Y pulso "Importar"
    Entonces el diálogo muestra "Importando…"
    Y el diálogo se cierra
    Y se abre la campaña "La Costa Rota (importada)"
    Cuando abro la ficha de "Elira"
    Entonces la ficha muestra su retrato
    Y la descripción tiene la mención de "Puerto Gris"
    Y la ficha muestra la relación "hermana de" con "Varo"
    Cuando abro la ficha del PJ "Kael"
    Entonces el conocimiento "Gremio de Mercaderes" aparece con el texto "Comercian con sal y especias." y no está desactualizado
    Cuando abro la lista de campañas
    Entonces "La Costa Rota" sigue en la lista sin cambios

  @ui @FR-013 @FR-016 @FR-017 @FR-018 @FR-019 @T05 @pending
  Escenario: La edito a mano y me equivoco
    Dado que tengo la carpeta descomprimida de "La Costa Rota.zip"
    Y que en "pnjs/Elira.md" cambio la sección "## Descripción" por "Ahora vive en el faro."
    Y que en "pnjs/Elira.md" cambio "estado_narrativo: vivo" por "estado_narrativo: perdida"
    Y que añado "pnjs/Varo el Joven.md" sin id, con "tipo: pnj", "nombre: Varo el Joven" y "miembro_de: [organizaciones/Gremio.md]"
    Y que comprimo la carpeta como "Editada.zip"
    Cuando abro la lista de campañas
    Y pulso "Importar campaña"
    Y elijo el fichero "Editada.zip" en "Elegir fichero"
    Y pulso "Comprobar"
    Entonces el diálogo lista "pnjs/Elira.md, línea" y "«estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto"
    Cuando cambio "estado_narrativo: perdida" por "estado_narrativo: desaparecido" y vuelvo a comprimir
    Y elijo el fichero "Editada.zip" en "Elegir fichero"
    Y pulso "Comprobar"
    Entonces veo "El fichero se puede importar"
    Y el diálogo lista "pnjs/Varo el Joven.md, línea 4: no existe «organizaciones/Gremio.md»; no se crea el vínculo"
    Cuando pulso "Importar"
    Entonces se abre la campaña "La Costa Rota (importada)"
    Y se abre el diálogo "Campaña importada con avisos"
    Y el diálogo lista "pnjs/Varo el Joven.md, línea 4: no existe «organizaciones/Gremio.md»; no se crea el vínculo"
    Cuando pulso "Entendido"
    Entonces el diálogo se cierra
    Cuando abro la ficha de "Elira"
    Entonces la descripción es "Ahora vive en el faro."
    Y el estado narrativo es "Desaparecido"
    Cuando abro la lista de "PNJs"
    Entonces la lista tiene "Varo el Joven"
    Cuando abro la ficha de "Varo el Joven"
    Entonces la ficha no muestra ninguna organización
