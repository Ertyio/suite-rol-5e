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
# Las campañas generadas (tools/campaign-packages) llevan ids y fechas, así que la ida y vuelta compara cada fichero
# del paquete generado con el de la exportación: los datos de la cabecera y el texto de cada sección, sin la sección de
# vínculos generada ni el índice de Campaña.md. "large" solo se prueba a mano (NFR-004).
@spec-018
Característica: Campañas generadas
  Para medir la aplicación con campañas de miles de entidades sin escribirlas a mano
  Como desarrollador
  Quiero que una campaña generada se importe limpia y se conserve al exportarla e importarla

  Antecedentes:
    Dado que el servidor está en marcha

  @api @FR-013 @FR-015 @T03 @pending
  Esquema del escenario: Una campaña generada se importa sin errores ni avisos
    Dado que genero una campaña con el perfil "<perfil>" y la semilla 42
    Cuando compruebo el paquete
    Entonces la respuesta tiene el estado 200
    Y el campo "importable" de la respuesta es "true"
    Y la lista "errors" de la respuesta está vacía
    Y la lista "warnings" de la respuesta está vacía
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña importada
    Entonces la campaña importada tiene los elementos del paquete generado

    Ejemplos:
      | perfil |
      | small  |
      | medium |

  @api @NFR-003 @T03 @pending
  Escenario: Una campaña generada se conserva al exportarla e importarla
    Dado que genero una campaña con el perfil "small" y la semilla 42
    Cuando importo el paquete
    Entonces la respuesta tiene el estado 201
    Cuando paso a la campaña importada
    Y exporto la campaña actual
    Entonces el último paquete exportado conserva cada entidad del paquete generado
    Cuando importo el último paquete exportado
    Entonces la respuesta tiene el estado 201
    Y la lista "warnings" de la respuesta está vacía
    Cuando paso a la campaña importada
    Y exporto la campaña actual
    Entonces el último paquete exportado conserva cada entidad del paquete generado
