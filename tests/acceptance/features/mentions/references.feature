# language: es
#
# Tags: @spec-007 -> specs/007-mentions-and-deletion/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
@spec-007
Característica: Mencionada en
  Para saber dónde he hablado de algo sin buscarlo
  Como DM
  Quiero ver en la ficha de una entidad los textos que la mencionan

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  @api @FR-006 @T03 @pending
  Escenario: La ficha muestra dónde se la menciona, lo más reciente primero
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "Elira ha vuelto: @[Elira]"
    Y que existe el PNJ "Valther"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Valther" tiene el texto "Rival de @[Elira]"
    Y que existe el PJ "Kael"
    Y que el campo "vínculos" del elemento de tipo "PJ" "Kael" tiene el texto "Le salvó la vida @[Elira]"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 200
    Y la lista de menciones tiene 3 filas
    Y las menciones están en este orden:
      | Kael    |
      | Valther |
      | Aviso   |
    Y la lista de menciones incluye a "Kael" de tipo "PJ" en "vínculos"
    Y la lista de menciones incluye a "Valther" de tipo "PNJ" en "descripción"
    Y la lista de menciones incluye a "Aviso" de tipo "información" en "texto"

  @api @FR-006 @T03 @pending
  Escenario: Editar un texto que menciona lo sube al principio de la lista
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con @[Elira]"
    Y que existe el PNJ "Valther"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Valther" tiene el texto "Rival de @[Elira]"
    Cuando escribo el texto con menciones "Ojo con @[Elira] de noche" en la información "Aviso"
    Y consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces las menciones están en este orden:
      | Aviso   |
      | Valther |

  @api @FR-006 @T03 @pending
  Escenario: Se indica el campo de la ficha que menciona
    Dado que existe el PNJ "Elira"
    Y que existe la organización "Gremio"
    Y que el campo "descripción" del elemento de tipo "organización" "Gremio" tiene el texto "Protege a @[Elira]"
    Y que el campo "parte secreta" del elemento de tipo "organización" "Gremio" tiene el texto "Vigila a @[Elira]"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la lista de menciones tiene 2 filas
    Y la lista de menciones incluye a "Gremio" de tipo "organización" en "descripción"
    Y la lista de menciones incluye a "Gremio" de tipo "organización" en "parte secreta"

  @api @FR-006 @T03 @pending
  Esquema del escenario: Cualquier tipo de entidad puede ser mencionado
    Dado que existe <articulo> <tipo> "<entidad>"
    Y que existe la información con el título "Aviso" y el texto con menciones "Se habla de @[<entidad>]"
    Cuando consulto dónde se menciona al elemento de tipo "<tipo>" "<entidad>"
    Entonces la respuesta tiene el estado 200
    Y la lista de menciones tiene 1 filas
    Y la lista de menciones incluye a "Aviso" de tipo "información" en "texto"

    Ejemplos:
      | articulo | tipo         | entidad     |
      | el       | PNJ          | Elira       |
      | el       | PJ           | Kael        |
      | la       | ubicación    | Puerto Gris |
      | la       | organización | Gremio      |

  @api @FR-006 @T03 @pending
  Escenario: Una información también puede ser mencionada
    Dado que existe la información "Valther vende mapas falsos" con el título "Plan del muelle"
    Y que existe el PNJ "Elira"
    Y que el campo "descripción" del elemento de tipo "PNJ" "Elira" tiene el texto "Sabe del @[Plan del muelle]"
    Cuando consulto dónde se menciona al elemento de tipo "información" "Plan del muelle"
    Entonces la lista de menciones tiene 1 filas
    Y la lista de menciones incluye a "Elira" de tipo "PNJ" en "descripción"

  @api @FR-006 @T03 @pending
  Escenario: Una información vinculada y mencionada aparece una sola vez
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con @[Elira]"
    Y que la información "Aviso" está vinculada a la entidad de tipo "PNJ" "Elira"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la respuesta es una lista vacía
    Cuando consulto la lista de información con los filtros:
      | Entidad | PNJ Elira |
    Entonces la lista de información tiene 1 elementos
    Y la lista de información contiene a "Aviso"

  @api @FR-006 @T03 @pending
  Escenario: Sin menciones la lista está vacía
    Dado que existe el PNJ "Elira"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 200
    Y la respuesta es una lista vacía

  @api @FR-006 @T03 @pending
  Escenario: Preguntar por una entidad desconocida
    Cuando consulto dónde se menciona a una entidad desconocida
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"

  @api @FR-007 @T03 @pending
  Escenario: Vincular desde Mencionada en
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con @[Elira]"
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la lista de menciones incluye a "Aviso" de tipo "información" en "texto"
    Cuando vinculo la información "Aviso" a la entidad de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la lista de menciones no incluye a "Aviso"
    Y la información "Aviso" trata de la entidad de tipo "PNJ" "Elira"

  @api @FR-007 @T03 @pending
  Escenario: Desvincular devuelve la información a Mencionada en mientras siga mencionando
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con @[Elira]"
    Y que la información "Aviso" está vinculada a la entidad de tipo "PNJ" "Elira"
    Cuando desvinculo la información "Aviso" de la entidad de tipo "PNJ" "Elira"
    Y consulto dónde se menciona al elemento de tipo "PNJ" "Elira"
    Entonces la lista de menciones incluye a "Aviso" de tipo "información" en "texto"

  @api @FR-007 @T03 @pending
  Escenario: Vincular no quita la mención del texto
    Dado que existe el PNJ "Elira"
    Y que existe la información con el título "Aviso" y el texto con menciones "Ojo con @[Elira]"
    Cuando vinculo la información "Aviso" a la entidad de tipo "PNJ" "Elira"
    Y consulto la información "Aviso"
    Entonces el campo "text" de la respuesta es el texto con menciones "Ojo con @[Elira]"
