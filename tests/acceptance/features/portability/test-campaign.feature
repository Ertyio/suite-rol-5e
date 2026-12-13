# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-018 -> specs/018-test-campaigns/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
#
# La campaña se empaqueta desde tools/campaign-packages/la-costa-rota/ y se importa en un servidor propio de cada
# escenario; no se crea antes otra campaña con su nombre, o la importada se llamaría "(importada)". Los casos son los
# 14 de la tabla de FR-007; los dos @ui son el recorrido de specs/018-test-campaigns/decisions.md.
@spec-018
Característica: La campaña de pruebas La Costa Rota
  Para probar la aplicación con una campaña del tamaño y la coherencia de una real
  Como DM
  Quiero importar La Costa Rota y encontrar en ella los 14 casos que la aplicación debe resolver

  Antecedentes:
    Dado que el servidor está en marcha

  @api @FR-008 @FR-009 @T05
  Escenario: La campaña de pruebas se importa sin errores ni avisos
    Dado que preparo para importar la campaña de pruebas
    Cuando compruebo el paquete
    Entonces la respuesta tiene el estado 200
    Y el campo "importable" de la respuesta es "true"
    Y la lista "errors" de la respuesta está vacía
    Y la lista "warnings" de la respuesta está vacía
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y el campo "campaign.name" de la respuesta es "La Costa Rota"
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña "La Costa Rota"
    Entonces la campaña tiene 100 elementos de tipo "PNJ"
    Y la campaña tiene 60 elementos de tipo "ubicación"
    Y la campaña tiene 20 elementos de tipo "organización"
    Y la campaña tiene 100 elementos de tipo "información"
    Y la campaña tiene 45 elementos de tipo "concepto"
    Y la campaña tiene 55 elementos de tipo "objeto"
    Y la campaña tiene 40 elementos de tipo "clase u oficio"
    Y la campaña tiene 5 elementos de tipo "PJ"

  @api @FR-007 @T05
  Escenario: Caso 1: una región y una nación con el mismo nombre
    Dado que la campaña de pruebas está importada
    Cuando busco "Veyra" filtrando por los tipos "ubicación"
    Entonces el resultado "Veyra" es de tipo "LOCATION"
    Y entre los resultados hay 1 entidades llamadas "Veyra"
    Cuando busco "Veyra" filtrando por los tipos "organización"
    Entonces el resultado "Veyra" es de tipo "ORGANIZATION"
    Y entre los resultados hay 1 entidades llamadas "Veyra"
    Cuando busco "Veyra"
    Entonces entre los resultados hay 2 entidades llamadas "Veyra"

  @api @FR-007 @T05
  Escenario: Caso 2: una religión tiene miembros y una tradición no
    Dado que la campaña de pruebas está importada
    Cuando consulto los miembros de la organización "Orden del Segundo Faro"
    Entonces la lista de miembros incluye al PNJ "Halbrec Dorne"
    Y la lista de miembros incluye al PNJ "Pia Lorrenz"
    Y la lista de miembros incluye al PJ "Iriel Dosan"
    Cuando consulto la organización "Orden del Segundo Faro"
    Entonces la lista "types" de la respuesta contiene exactamente "religión"
    Cuando consulto el concepto "La Vigilia de las Mareas"
    Entonces la lista "types" de la respuesta contiene exactamente "tradición"
    Cuando intento añadir al PJ "Iriel Dosan" como miembro del concepto "La Vigilia de las Mareas"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando consulto las organizaciones del PJ "Iriel Dosan"
    Entonces la lista de organizaciones incluye a "Orden del Segundo Faro"
    Y la lista de organizaciones no incluye a "La Vigilia de las Mareas"

  @api @FR-005 @FR-007 @T05
  Escenario: Caso 3: los dioses se encuentran por su rol
    Dado que la campaña de pruebas está importada
    Cuando consulto la lista de elementos de tipo "PNJ" filtrada por los valores "divinidad"
    Entonces la respuesta tiene 6 elementos
    Y la lista contiene a "Sehren"
    Y la lista contiene a "Orun"
    Y la lista contiene a "Maelis"
    Y la lista contiene a "Tharn"
    Y la lista contiene a "Ilvara"
    Y la lista contiene a "Belco"
    Cuando consulto las relaciones libres con los filtros:
      | campo        | valor                                |
      | entidad      | PNJ: Sehren                          |
      | otra entidad | organización: Orden del Segundo Faro |
    Entonces la respuesta tiene 1 elementos
    Y la relación "divinidad de" de "PNJ: Sehren" hacia "organización: Orden del Segundo Faro" tiene la etiqueta inversa "venera a"
    Y la relación "divinidad de" de "PNJ: Sehren" hacia "organización: Orden del Segundo Faro" tiene las categorías "ideológica o religiosa"
    Y la relación "divinidad de" de "PNJ: Sehren" hacia "organización: Orden del Segundo Faro" tiene la vigencia "Vigente"

  @api @FR-007 @T05
  Escenario: Caso 4: el material y sus piezas, con cantidades que no se suman
    Dado que la campaña de pruebas está importada
    Cuando consulto el concepto "Vidrialba"
    Entonces la lista "types" de la respuesta contiene exactamente "material"
    Cuando consulto los portadores del objeto "Lingotes de vidrialba"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Corvin Ledrán" tiene la cantidad "2.5" y la unidad "kg"
    Cuando consulto las ubicaciones del objeto "Lingotes de vidrialba"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Almacén Ledrán" tiene la cantidad "120" y la unidad "kg"
    Y la respuesta no tiene ningún total

  @api @FR-007 @T05
  Escenario: Caso 5: la reliquia disputada y el rumor que no cambia nada
    Dado que la campaña de pruebas está importada
    Cuando consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Yvaine Torsk" no tiene cantidad ni unidad
    Cuando consulto las relaciones libres con los filtros:
      | campo   | valor                  |
      | entidad | objeto: Aguja del Alba |
    Entonces la relación "tiene pistas sobre" de "PNJ: Tesa Quillon" hacia "objeto: Aguja del Alba" tiene las categorías "pista"
    Y la relación "tiene pistas sobre" de "PNJ: Ormund Beck" hacia "objeto: Aguja del Alba" tiene las categorías "pista"
    Y la relación "reclama como reliquia" de "organización: Orden del Segundo Faro" hacia "objeto: Aguja del Alba" tiene la etiqueta inversa "reclamada por"
    Y la relación "reclama como reliquia" de "organización: Orden del Segundo Faro" hacia "objeto: Aguja del Alba" tiene las categorías "conflicto"
    Y la relación "reclama como reliquia" de "organización: Orden del Segundo Faro" hacia "objeto: Aguja del Alba" está destacada
    Y la relación "reclama para el archivo" de "organización: Veyra" hacia "objeto: Aguja del Alba" tiene la etiqueta inversa "reclamada por"
    Y la relación "reclama para el archivo" de "organización: Veyra" hacia "objeto: Aguja del Alba" tiene las categorías "conflicto"
    Y la relación "codicia" de "organización: Casa Ledrán" hacia "objeto: Aguja del Alba" tiene la etiqueta inversa "codiciada por"
    Y la relación "codicia" de "organización: Casa Ledrán" hacia "objeto: Aguja del Alba" tiene las categorías "interés"
    Y la relación "quiere estudiar" de "organización: Veladores de Hitos" hacia "objeto: Aguja del Alba" tiene las categorías "interés"
    Y la relación "quiere estudiar" de "organización: Veladores de Hitos" hacia "objeto: Aguja del Alba" es un borrador
    Cuando consulto la lista de información
    Entonces en la lista de información, "La Aguja en el fondo del mar" tiene "rumor" igual a "true"
    Y en la lista de información, "La Aguja en el bastón" tiene "rumor" igual a "false"
    Y la información "La Aguja en el fondo del mar" trata de la entidad de tipo "objeto" "Aguja del Alba"
    Y la información "La Aguja en el bastón" trata de la entidad de tipo "PNJ" "Yvaine Torsk"
    Y la información "La Aguja en el bastón" trata de la entidad de tipo "objeto" "Aguja del Alba"
    Cuando consulto las relaciones libres con los filtros:
      | campo   | valor                                      |
      | entidad | información: La Aguja en el fondo del mar |
    Entonces la respuesta tiene 0 elementos
    Cuando consulto las ubicaciones del objeto "Aguja del Alba"
    Entonces la respuesta tiene 0 elementos

  @api @FR-007 @T05
  Escenario: Caso 6: un oficio combinado no copia el conocimiento de sus padres
    Dado que la campaña de pruebas está importada
    Cuando consulto las especializaciones de la clase u oficio "Forjador de linternas"
    Entonces los padres de la respuesta son "Herrero;Grabador"
    Cuando consulto el conocimiento común del elemento de tipo "clase u oficio" "Herrero"
    Entonces el campo "text" de la respuesta existe
    Cuando consulto el conocimiento común del elemento de tipo "clase u oficio" "Grabador"
    Entonces el campo "text" de la respuesta existe
    Cuando consulto el conocimiento común del elemento de tipo "clase u oficio" "Forjador de linternas"
    Entonces el campo "text" de la respuesta no existe

  @api @FR-007 @T05
  Escenario: Caso 7: un lugar que se mueve conserva sus vínculos y menciones
    Dado que la campaña de pruebas está importada
    Cuando consulto la ubicación "Santuario de Ennuvar"
    Entonces la ubicación superior es "La Costa Rota"
    Cuando muevo la ubicación "Santuario de Ennuvar" dentro de "Marca de Salbrenna"
    Entonces la respuesta tiene el estado 200
    Cuando consulto la ubicación "Santuario de Ennuvar"
    Entonces la ubicación superior es "Marca de Salbrenna"
    Cuando consulto los PNJs de la ubicación "Santuario de Ennuvar"
    Entonces la lista incluye al PNJ "Halbrec Dorne" en la ubicación "Santuario de Ennuvar"
    Y la lista incluye al PNJ "Pia Lorrenz" en la ubicación "Santuario de Ennuvar"
    Cuando consulto las ubicaciones conocidas del PJ "Iriel Dosan"
    Entonces la lista de ubicaciones del PJ incluye "Santuario de Ennuvar"
    Cuando consulto las organizaciones de la ubicación "Santuario de Ennuvar"
    Entonces la lista de organizaciones incluye a "Orden del Segundo Faro"
    Y la información "Tres registros, tres lugares" trata de la entidad de tipo "ubicación" "Santuario de Ennuvar"
    Cuando consulto dónde se menciona al elemento de tipo "ubicación" "Santuario de Ennuvar"
    Entonces la lista de menciones incluye a "Iriel Dosan" de tipo "PJ" en "vínculos"
    Y la lista de menciones incluye a "Ysolt Verrane" de tipo "PNJ" en "descripción"
    Cuando consulto las relaciones libres con los filtros:
      | campo   | valor                             |
      | entidad | ubicación: Santuario de Ennuvar |
    Entonces la relación "duda de la ubicación de" de "PNJ: Ysolt Verrane" hacia "ubicación: Santuario de Ennuvar" tiene las categorías "historia"

  @api @FR-007 @T05
  Escenario: Caso 8: los alias encuentran a la Compañía y la negrita no es un alias
    Dado que la campaña de pruebas está importada
    Cuando busco "Tintados"
    Entonces el resultado "Compañía Cartográfica de Puerto Gris" tiene el alias "los Tintados"
    # Solo "Tintados" prueba el alias: "la Compañía" también está en el nombre de la entidad.
    Cuando busco "la Compañía"
    Entonces los resultados incluyen a "Compañía Cartográfica de Puerto Gris"
    Cuando consulto la organización "Compañía Cartográfica de Puerto Gris"
    Entonces el campo "description" de la respuesta contiene "[la Compañía]{.alias}"
    Y el campo "description" de la respuesta contiene "[los Tintados]{.alias}"
    Y el campo "description" de la respuesta contiene "**Casa Ledrán**"
    Cuando busco "Casa Ledrán"
    Entonces el resultado "Casa Ledrán" es de tipo "ORGANIZATION"
    Y el resultado "Casa Ledrán" no tiene alias
    Y ningún resultado tiene el alias "Casa Ledrán"

  @api @FR-007 @T05
  Escenario: Caso 9: tres entidades con el mismo nombre y una mención que lleva a la suya
    Dado que la campaña de pruebas está importada
    Cuando busco "Maren"
    Entonces el resultado "Maren (herrera)" es de tipo "NPC"
    Y el resultado "Maren (barquera)" es de tipo "NPC"
    Y el resultado "Maren" es de tipo "LOCATION"
    Y la información "No confundir a las Maren" trata de la entidad de tipo "PNJ" "Maren (herrera)"
    Y la información "No confundir a las Maren" trata de la entidad de tipo "PNJ" "Maren (barquera)"
    Y la información "No confundir a las Maren" trata de la entidad de tipo "ubicación" "Maren"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Maren (herrera)"
    Entonces la lista de menciones incluye a "Barrio de los Herreros" de tipo "ubicación" en "descripción"
    Y la lista de menciones no incluye a "El Puerto"
    Y la lista de menciones no incluye a "La Aguja en el fondo del mar"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Maren (barquera)"
    Entonces la lista de menciones incluye a "El Puerto" de tipo "ubicación" en "descripción"
    Y la lista de menciones no incluye a "Barrio de los Herreros"
    Y la lista de menciones no incluye a "La Aguja en el fondo del mar"
    Cuando consulto dónde se menciona al elemento de tipo "ubicación" "Maren"
    Entonces la lista de menciones incluye a "La Aguja en el fondo del mar" de tipo "información" en "texto"
    Y la lista de menciones no incluye a "Barrio de los Herreros"
    Y la lista de menciones no incluye a "El Puerto"

  @api @FR-007 @T05
  Escenario: Caso 10: información sobre cada tipo y sobre varios a la vez, sin crear relaciones
    Dado que la campaña de pruebas está importada
    Entonces la información "La Aguja en el bastón" trata de la entidad de tipo "PNJ" "Yvaine Torsk"
    Y la información "La Aguja en el bastón" trata de la entidad de tipo "objeto" "Aguja del Alba"
    Y la información "El cuaderno de la madre" trata de la entidad de tipo "PJ" "Taleth Orrin"
    Y la información "El cuaderno de la madre" trata de la entidad de tipo "objeto" "Cuaderno de rutas de los Orrin"
    Y la información "Metal que guarda la luz" trata de alguna entidad de tipo "clase u oficio"
    Y la información "El año cero" trata de la entidad de tipo "concepto" "El Desvanecimiento"
    Y la información "El año cero" trata de la entidad de tipo "concepto" "Calendario de mareas"
    Y la información "El préstamo de la Casa" trata de la entidad de tipo "organización" "Casa Ledrán"
    Y la información "El préstamo de la Casa" trata de la entidad de tipo "organización" "Veyra"
    Y la información "El préstamo de la Casa" trata de la entidad de tipo "ubicación" "Torvane"
    Y la información "El préstamo de la Casa" trata de la entidad de tipo "PNJ" "Dren Ashvell"
    Cuando consulto las relaciones libres con los filtros:
      | campo        | valor                       |
      | entidad      | PNJ: Dren Ashvell           |
      | otra entidad | organización: Casa Ledrán   |
    Entonces la respuesta tiene 0 elementos

  @api @FR-007 @T05
  Escenario: Caso 11: la copia del conocimiento de la lengua está desactualizada y conserva su texto
    Dado que la campaña de pruebas está importada
    Cuando consulto el conocimiento común del PJ "Taleth Orrin"
    Entonces la copia del elemento de tipo "concepto" "Lengua de las Mareas" está desactualizada
    Y la copia del elemento de tipo "concepto" "Lengua de las Mareas" tiene el texto con menciones "Los saludos terminan siempre con una pregunta."
    Y la copia del elemento de tipo "clase u oficio" "Cartógrafo" está al día
    Cuando consulto el conocimiento común del elemento de tipo "concepto" "Lengua de las Mareas"
    Entonces el campo "text" de la respuesta es "Los saludos terminan siempre con una pregunta. Nadie se despide: se calla hasta la próxima marea."

  @api @FR-007 @T05
  Escenario: Caso 12: cada atributo de una relación libre se conserva
    Dado que la campaña de pruebas está importada
    Cuando consulto las relaciones libres con los filtros:
      | campo   | valor                                |
      | entidad | organización: Orden del Segundo Faro |
    Entonces la relación "es rama de" de "organización: Veladores de Hitos" hacia "organización: Orden del Segundo Faro" tiene la etiqueta inversa "tiene como rama"
    Y la relación "es rama de" de "organización: Veladores de Hitos" hacia "organización: Orden del Segundo Faro" tiene las categorías "jerárquica"
    Y la relación "es rama de" de "organización: Veladores de Hitos" hacia "organización: Orden del Segundo Faro" tiene la vigencia "Vigente"
    Y la relación "obispo de" de "PNJ: Halbrec Dorne" hacia "organización: Orden del Segundo Faro" tiene la etiqueta inversa "tiene como obispo a"
    Y la relación "obispo de" de "PNJ: Halbrec Dorne" hacia "organización: Orden del Segundo Faro" tiene las categorías "cargo"
    Y la relación "obispo de" de "PNJ: Halbrec Dorne" hacia "organización: Orden del Segundo Faro" tiene la vigencia "Vigente"
    Y la relación "obispo de" de "PNJ: Halbrec Dorne" hacia "organización: Orden del Segundo Faro" está destacada
    Cuando consulto las relaciones libres con los filtros:
      | campo   | valor                   |
      | entidad | organización: Veyra     |
    Entonces la relación "es aliada de" de "organización: Veyra" hacia "organización: Concejo de Salbrenna" tiene la etiqueta inversa "es aliado de"
    Y la relación "es aliada de" de "organización: Veyra" hacia "organización: Concejo de Salbrenna" tiene las categorías "política"
    Y la relación "es aliada de" de "organización: Veyra" hacia "organización: Concejo de Salbrenna" tiene la vigencia "Vigente"
    Y la relación "es hostil a" de "organización: Liga de la Costa" hacia "organización: Veyra" no tiene etiqueta inversa
    Y la relación "es hostil a" de "organización: Liga de la Costa" hacia "organización: Veyra" tiene las categorías "política;enemistad"
    Y la relación "es hostil a" de "organización: Liga de la Costa" hacia "organización: Veyra" tiene la vigencia "Vigente"
    Y la relación "fue vasallo de" de "organización: Concejo de Salbrenna" hacia "organización: Veyra" tiene la etiqueta inversa "fue señora de"
    Y la relación "fue vasallo de" de "organización: Concejo de Salbrenna" hacia "organización: Veyra" tiene las categorías "política"
    Y la relación "fue vasallo de" de "organización: Concejo de Salbrenna" hacia "organización: Veyra" tiene la vigencia "Pasada"
    Cuando consulto las relaciones libres con los filtros:
      | campo   | valor                                                |
      | entidad | organización: Compañía Cartográfica de Puerto Gris |
    Entonces la relación "se enfrentará a" de "organización: Veladores de Hitos" hacia "organización: Compañía Cartográfica de Puerto Gris" no tiene etiqueta inversa
    Y la relación "se enfrentará a" de "organización: Veladores de Hitos" hacia "organización: Compañía Cartográfica de Puerto Gris" tiene las categorías "enemistad"
    Y la relación "se enfrentará a" de "organización: Veladores de Hitos" hacia "organización: Compañía Cartográfica de Puerto Gris" tiene la vigencia "Futura"
    Y la relación "se enfrentará a" de "organización: Veladores de Hitos" hacia "organización: Compañía Cartográfica de Puerto Gris" es un borrador

  @api @FR-007 @T05
  Escenario: Caso 13: un ciclo de oficios se rechaza y no se pierde nada
    Dado que la campaña de pruebas está importada
    Cuando indico que la clase u oficio "Herrero" es especialización de "Forjador de linternas"
    Entonces la respuesta tiene el estado 409
    Y el problema es "specialization-cycle"
    Cuando consulto las especializaciones de la clase u oficio "Forjador de linternas"
    Entonces los padres de la respuesta son "Herrero;Grabador"

  @api @FR-007 @T05
  Escenario: Caso 14: quien tiene la Aguja frecuenta lugares, pero la Aguja no tiene lugar
    Dado que la campaña de pruebas está importada
    Cuando consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Yvaine Torsk" no tiene cantidad ni unidad
    Cuando consulto los PNJs de la ubicación "Puerto Gris"
    Entonces la lista incluye al PNJ "Yvaine Torsk" en la ubicación "Puerto Gris"
    Cuando consulto los PNJs de la ubicación "Hallescu"
    Entonces la lista incluye al PNJ "Yvaine Torsk" en la ubicación "Hallescu"
    Cuando consulto los PNJs de la ubicación "Ostrelle"
    Entonces la lista incluye al PNJ "Yvaine Torsk" en la ubicación "Ostrelle"
    Cuando consulto las ubicaciones del objeto "Aguja del Alba"
    Entonces la respuesta tiene 0 elementos
    Cuando consulto los objetos de la ubicación "Puerto Gris"
    Entonces no hay fila de "Aguja del Alba"
    Cuando consulto los objetos de la ubicación "Hallescu"
    Entonces no hay fila de "Aguja del Alba"
    Cuando consulto los objetos de la ubicación "Ostrelle"
    Entonces no hay fila de "Aguja del Alba"

  # --- El recorrido del DM (decisions.md, "DM walkthrough") ---

  @ui @FR-007 @T05
  Escenario: De la Aguja del Alba a su mundo
    Dado que la campaña de pruebas está importada
    Cuando busco "Aguja" y abro la ficha de "Aguja del Alba"
    Entonces la ficha muestra que la tiene "Yvaine Torsk" y no muestra ninguna ubicación
    Y en sus relaciones aparece la "Orden del Segundo Faro", que la reclama
    Cuando abro la "Orden del Segundo Faro"
    Y abro el concepto "Doctrina de la Segunda Luz"
    Entonces en su bloque "Información" aparece "La luz que no responde"
    Cuando pulso "atrás"
    Entonces se muestra la ficha de la "Orden del Segundo Faro"
    Cuando pulso "atrás"
    Entonces se muestra la ficha de "Aguja del Alba"

  @ui @FR-007 @T05
  Escenario: Alias, negrita y homónimos
    Dado que la campaña de pruebas está importada
    Cuando busco "Tintados"
    Entonces encuentro la "Compañía Cartográfica de Puerto Gris" por su alias "los Tintados"
    Cuando abro su ficha
    Entonces en la descripción "los Tintados" es un alias y "Casa Ledrán" es negrita sin alias
    Cuando busco "Maren"
    Entonces veo dos PNJs, distinguidos por "herrera" y "barquera", y el islote "Maren"
    Cuando abro la información "No confundir a las Maren"
    Entonces cada una de las tres menciones abre su propia ficha
