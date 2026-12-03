# language: es
#
# Tags: @spec-000 -> specs/000-<slug>/spec.md
#       @US-000   -> docs/discussion/stories/US-000-<slug>.md
#       @FR-001   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API (tests/acceptance)
#       UI journeys are Playwright specs (web/e2e) that cite the scenario they cover (TD-16)
#       @T01      -> task that makes it pass (can be removed once done)
# Keywords and step text in Spanish; step definitions (code) in English.
@spec-000 @US-000
Característica: <nombre de la capacidad>
  Para <beneficio>
  Como <persona>
  Quiero <capacidad>

  Antecedentes:
    Dado <precondición común>

  @api @FR-001
  Escenario: <camino feliz, un comportamiento por escenario>
    Dado <contexto>
    Cuando <una única acción>
    Entonces <resultado observable>

  @api @FR-001
  Esquema del escenario: <regla con varios ejemplos>
    Dado <contexto con "<entrada>">
    Cuando <acción>
    Entonces <resultado "<esperado>">

    Ejemplos:
      | entrada | esperado |
      |         |          |
