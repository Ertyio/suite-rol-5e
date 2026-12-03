# language: es
#
# Tags: @spec-001 -> specs/001-scaffolding/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @T05      -> task that makes it pass
@spec-001
Característica: Información del sistema
  Para saber que la aplicación está en marcha y qué versión se ejecuta
  Como desarrollador de la suite
  Quiero consultar la información del sistema a través de la API

  Antecedentes:
    Dado que el servidor está en marcha

  @api @FR-005 @T05
  Escenario: Consultar la información del sistema
    Cuando consulto la información del sistema
    Entonces la respuesta tiene el estado 200
    Y el nombre de la aplicación es "suite-rol-5e"
    Y la versión es la versión de compilación

  @api @FR-006 @T05
  Escenario: Una ruta desconocida de la API responde con un problema
    Cuando hago una petición GET a "/api/no-existe"
    Entonces la respuesta tiene el estado 404
    Y el tipo de contenido es "application/problem+json"
    Y el cuerpo contiene los campos "type", "title" y "status"
