# SPDX-License-Identifier: AGPL-3.0-or-later
# language: es
#
# Tags: @spec-016 -> specs/016-objects/spec.md
#       @FR-nnn   -> requirement in the spec
#       @api      -> run by Cucumber-JVM against the REST API
#       @ui       -> run by Playwright on the production build (web/e2e), excluded from Cucumber-JVM
#       @Tnn      -> task that makes it pass
#       @pending  -> written but not implemented yet; the @Tnn task removes it when the scenario passes
#
# Cantidades como las escribe el DM (con coma); los pasos las convierten al texto con punto de la API.
@spec-016
Característica: Tiene y Está en
  Para saber quién tiene un objeto y dónde está, y cuánto hay, sin que nada se sume ni se deduzca
  Como DM
  Quiero vincular un objeto con un PJ o PNJ y con una ubicación, con cantidad y unidad opcionales propias de cada vínculo

  Antecedentes:
    Dado que el servidor está en marcha
    Y que existe la campaña "La Costa Rota"

  # --- Cantidad y unidad (FR-009, FR-010) ---

  @api @FR-009 @T03 @pending
  Escenario: Cantidad decimal y unidad
    Dado que existe el PNJ "Tobías el mercader"
    Y que existe el objeto "lingotes de vidriacanto"
    Cuando indico que el PNJ "Tobías el mercader" tiene el objeto "lingotes de vidriacanto" con la cantidad "2,5" y la unidad " kg "
    Entonces la respuesta tiene el estado 204
    Cuando consulto el inventario del PNJ "Tobías el mercader"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "lingotes de vidriacanto" tiene la cantidad "2,5" y la unidad "kg"
    Cuando consulto los portadores del objeto "lingotes de vidriacanto"
    Entonces la fila de "Tobías el mercader" tiene la cantidad "2,5" y la unidad "kg"

  @api @FR-009 @T03 @pending
  Esquema del escenario: La cantidad se conserva dígito a dígito
    Dado que existe el PNJ "Tobías el mercader"
    Y que existe el objeto "lingotes de vidriacanto"
    Y que existe la ubicación "Puerto Gris"
    Cuando indico que el PNJ "Tobías el mercader" tiene el objeto "lingotes de vidriacanto" con la cantidad "<cantidad>" y la unidad "kg"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el inventario del PNJ "Tobías el mercader"
    Entonces la fila de "lingotes de vidriacanto" tiene la cantidad "<cantidad>" y la unidad "kg"
    Cuando indico que el objeto "lingotes de vidriacanto" está en la ubicación "Puerto Gris" con la cantidad "<cantidad>" y la unidad "kg"
    Y consulto las ubicaciones del objeto "lingotes de vidriacanto"
    Entonces la fila de "Puerto Gris" tiene la cantidad "<cantidad>" y la unidad "kg"

    Ejemplos:
      | cantidad       |
      | 3              |
      | 2,5            |
      | 2,50           |
      | 0,000001       |
      | 123456789012,5 |

  @api @FR-009 @T03 @pending
  Escenario: Unidad sin cantidad
    Dado que existe el PNJ "Tobías el mercader"
    Y que existe el objeto "mercancía"
    Cuando indico que el PNJ "Tobías el mercader" tiene el objeto "mercancía" con la unidad "un saco"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el inventario del PNJ "Tobías el mercader"
    Entonces la fila de "mercancía" tiene la unidad "un saco" sin cantidad

  @api @FR-009 @T03 @pending
  Escenario: Cantidad sin unidad
    Dado que existe el PNJ "Tobías el mercader"
    Y que existe el objeto "mercancía"
    Cuando indico que el PNJ "Tobías el mercader" tiene el objeto "mercancía" con la cantidad "3"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el inventario del PNJ "Tobías el mercader"
    Entonces la fila de "mercancía" tiene la cantidad "3" sin unidad

  @api @FR-009 @T03 @pending
  Esquema del escenario: Cantidad no válida se rechaza
    Dado que existe el PNJ "Tobías el mercader"
    Y que existe el objeto "lingotes de vidriacanto"
    Y que el PNJ "Tobías el mercader" tiene el objeto "lingotes de vidriacanto" con la cantidad "2,5" y la unidad "kg"
    Cuando indico que el PNJ "Tobías el mercader" tiene el objeto "lingotes de vidriacanto" con la cantidad "<cantidad>" y la unidad "kg"
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema nombra el campo "quantity"
    Cuando consulto el inventario del PNJ "Tobías el mercader"
    Entonces la fila de "lingotes de vidriacanto" tiene la cantidad "2,5" y la unidad "kg"

    Ejemplos:
      | cantidad      |
      | 0             |
      | 0,0           |
      | -1            |
      | dos           |
      | 1234567890123 |
      | 0,1234567     |

  @api @FR-009 @T03 @pending
  Escenario: Una cantidad no válida no crea el vínculo
    Dado que existe el objeto "lingotes de vidriacanto"
    Y que existe el PJ "Kael"
    Y que existe la ubicación "Puerto Gris"
    Cuando indico que el PJ "Kael" tiene el objeto "lingotes de vidriacanto" con la cantidad "-1"
    Entonces la respuesta tiene el estado 400
    Y el problema nombra el campo "quantity"
    Cuando indico que el objeto "lingotes de vidriacanto" está en la ubicación "Puerto Gris" con la cantidad "0"
    Entonces la respuesta tiene el estado 400
    Y el problema nombra el campo "quantity"
    Cuando consulto el inventario del PJ "Kael"
    Entonces la respuesta es una lista vacía
    Cuando consulto las ubicaciones del objeto "lingotes de vidriacanto"
    Entonces la respuesta es una lista vacía

  @api @FR-009 @T03 @pending
  Escenario: Unidad demasiado larga se rechaza
    Dado que existe el PNJ "Tobías el mercader"
    Y que existe el objeto "lingotes de vidriacanto"
    Cuando indico que el PNJ "Tobías el mercader" tiene el objeto "lingotes de vidriacanto" con una unidad de 21 caracteres
    Entonces la respuesta tiene el estado 400
    Y el problema es "validation-failed"
    Y el problema indica el campo "unit" como "too-long"
    Cuando consulto el inventario del PNJ "Tobías el mercader"
    Entonces la respuesta es una lista vacía
    Cuando indico que el PNJ "Tobías el mercader" tiene el objeto "lingotes de vidriacanto" con una unidad de 20 caracteres
    Entonces la respuesta tiene el estado 204

  @ui @FR-009 @FR-010 @T05 @pending
  Escenario: La cantidad se escribe con coma
    Dado que abro la campaña "La Costa Rota" con el PNJ "Tobías el mercader" y el objeto "lingotes de vidriacanto"
    Cuando abro la ficha de "Tobías el mercader"
    Y pulso "Añadir al inventario" y elijo "lingotes de vidriacanto"
    Entonces veo el diálogo "Tiene «lingotes de vidriacanto»" con los campos "Cantidad" y "Unidad"
    Cuando escribo "2.5" en "Cantidad" y pulso "Guardar"
    Entonces veo bajo "Cantidad" el mensaje "Escribe un número mayor que cero, con coma para los decimales (hasta 12 cifras y 6 decimales)."
    Y el diálogo sigue abierto
    Cuando escribo "0" en "Cantidad" y pulso "Guardar"
    Entonces veo bajo "Cantidad" el mensaje "Escribe un número mayor que cero, con coma para los decimales (hasta 12 cifras y 6 decimales)."
    Cuando escribo "2,50" en "Cantidad"
    Y escribo "un cargamento muy pero que muy largo" en "Unidad" y pulso "Guardar"
    Entonces veo bajo "Unidad" el mensaje "Hasta 20 caracteres."
    Cuando escribo "kg" en "Unidad" y pulso "Guardar"
    Entonces el inventario lista "lingotes de vidriacanto · 2,50 kg"
    Cuando recargo la página
    Entonces el inventario lista "lingotes de vidriacanto · 2,50 kg"

  @ui @FR-010 @T05 @pending
  Esquema del escenario: El texto de una cantidad y una unidad
    Dado que abro la campaña "La Costa Rota" con el PNJ "Tobías el mercader" y el objeto "mercancía"
    Cuando abro la ficha de "Tobías el mercader"
    Y pulso "Añadir al inventario" y elijo "mercancía"
    Y escribo "<cantidad>" en "Cantidad" y "<unidad>" en "Unidad" y pulso "Guardar"
    Entonces el inventario lista "<texto>"

    Ejemplos:
      | cantidad | unidad  | texto                |
      | 2,5      | kg      | mercancía · 2,5 kg   |
      | 3        |         | mercancía · 3        |
      |          | un saco | mercancía · un saco  |
      |          |         | mercancía            |

  # --- Nada se suma (FR-011) ---

  @api @FR-009 @FR-011 @T03 @pending
  Escenario: Dos cantidades del mismo objeto no se suman
    Dado que existe el objeto "lingotes de vidriacanto"
    Y que existe el PNJ "Tobías el mercader"
    Y que existe el PNJ "Elira"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Almacén del puerto" dentro de "Puerto Gris"
    Y que el PNJ "Tobías el mercader" tiene el objeto "lingotes de vidriacanto" con la cantidad "2,5" y la unidad "kg"
    Y que el PNJ "Elira" tiene el objeto "lingotes de vidriacanto" con la cantidad "3" y la unidad "kg"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Puerto Gris" con la cantidad "10" y la unidad "kg"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Almacén del puerto" con la cantidad "120" y la unidad "kg"
    Cuando consulto los portadores del objeto "lingotes de vidriacanto"
    Entonces la respuesta tiene 2 elementos
    Y la fila de "Tobías el mercader" tiene la cantidad "2,5" y la unidad "kg"
    Y la fila de "Elira" tiene la cantidad "3" y la unidad "kg"
    Y la respuesta no tiene ningún total
    Cuando consulto las ubicaciones del objeto "lingotes de vidriacanto"
    Entonces la respuesta tiene 2 elementos
    Y la fila de "Puerto Gris" tiene la cantidad "10" y la unidad "kg"
    Y la fila de "Almacén del puerto" tiene la cantidad "120" y la unidad "kg"
    Y la respuesta no tiene ningún total
    Cuando consulto los objetos de la ubicación "Puerto Gris" incluyendo las contenidas
    Entonces la respuesta tiene 2 elementos
    Y la fila de "lingotes de vidriacanto" en la ubicación "Puerto Gris" tiene la cantidad "10" y la unidad "kg"
    Y la fila de "lingotes de vidriacanto" en la ubicación "Almacén del puerto" tiene la cantidad "120" y la unidad "kg"
    Y la respuesta no tiene ningún total

  # --- "Tiene" e Inventario (FR-012, FR-014, FR-015) ---

  @api @FR-012 @T03 @pending
  Escenario: Un PNJ tiene un objeto
    Dado que existe el PNJ "Elira"
    Y que existe el objeto "Aguja del Alba"
    Cuando indico que el PNJ "Elira" tiene el objeto "Aguja del Alba"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el inventario del PNJ "Elira"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Aguja del Alba" no tiene cantidad ni unidad
    Cuando consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Elira" es de tipo "PNJ"

  @api @FR-012 @T03 @pending
  Escenario: Un PJ tiene un objeto
    Dado que existe el PJ "Kael"
    Y que existe el objeto "Aguja del Alba"
    Cuando indico que el PJ "Kael" tiene el objeto "Aguja del Alba"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el inventario del PJ "Kael"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Aguja del Alba" no tiene cantidad ni unidad
    Cuando consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Kael" es de tipo "PJ"

  @api @FR-012 @T03 @pending
  Escenario: Varios portadores a la vez
    Dado que existe el objeto "Aguja del Alba"
    Y que existe el PNJ "Elira"
    Y que existe el PNJ "Álvaro"
    Y que existe el PJ "Kael"
    Y que existe el PJ "Beatriz"
    Y que el PNJ "Elira" tiene el objeto "Aguja del Alba" con la cantidad "1" y la unidad "pieza"
    Y que el PJ "Kael" tiene el objeto "Aguja del Alba"
    Y que el PNJ "Álvaro" tiene el objeto "Aguja del Alba" con la unidad "un saco"
    Y que el PJ "Beatriz" tiene el objeto "Aguja del Alba"
    Cuando consulto los portadores del objeto "Aguja del Alba"
    Entonces los nombres de las filas, en este orden, son:
      | Álvaro  |
      | Beatriz |
      | Elira   |
      | Kael    |
    Y la fila de "Álvaro" es de tipo "PNJ"
    Y la fila de "Beatriz" es de tipo "PJ"
    Y la fila de "Elira" tiene la cantidad "1" y la unidad "pieza"
    Y la fila de "Kael" no tiene cantidad ni unidad

  @api @FR-014 @T03 @pending
  Escenario: El inventario va por el nombre del objeto
    Dado que existe el PNJ "Tobías el mercader"
    Y que existe el PJ "Kael"
    Y que existe el objeto "Zafiro de Hielo"
    Y que existe el objeto "ámbar antiguo"
    Y que existe el objeto "Llave" con el distintivo "del faro"
    Y que existe el objeto "Llave" con el distintivo "de la cripta"
    Y que el PNJ "Tobías el mercader" tiene el objeto "Zafiro de Hielo"
    Y que el PNJ "Tobías el mercader" tiene el objeto "Llave (del faro)"
    Y que el PNJ "Tobías el mercader" tiene el objeto "ámbar antiguo"
    Y que el PNJ "Tobías el mercader" tiene el objeto "Llave (de la cripta)"
    Y que el PJ "Kael" tiene el objeto "Zafiro de Hielo"
    Y que el PJ "Kael" tiene el objeto "ámbar antiguo"
    Cuando consulto el inventario del PNJ "Tobías el mercader"
    Entonces los nombres de las filas, en este orden, son:
      | ámbar antiguo        |
      | Llave (de la cripta) |
      | Llave (del faro)     |
      | Zafiro de Hielo      |
    Cuando consulto el inventario del PJ "Kael"
    Entonces los nombres de las filas, en este orden, son:
      | ámbar antiguo   |
      | Zafiro de Hielo |

  @api @FR-012 @T03 @pending
  Escenario: Un par admite un solo Tiene
    Dado que existe el PNJ "Elira"
    Y que existe el objeto "Aguja del Alba"
    Y que el PNJ "Elira" tiene el objeto "Aguja del Alba" con la cantidad "2,5" y la unidad "kg"
    Cuando indico que el PNJ "Elira" tiene el objeto "Aguja del Alba" con la cantidad "4" y la unidad "piezas"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el inventario del PNJ "Elira"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Aguja del Alba" tiene la cantidad "4" y la unidad "piezas"
    Cuando indico que el PNJ "Elira" tiene el objeto "Aguja del Alba"
    Y consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Elira" no tiene cantidad ni unidad

  @api @FR-012 @T03 @pending
  Escenario: Quitar un Tiene conserva el objeto
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el objeto "Aguja del Alba"
    Y que el PNJ "Elira" tiene el objeto "Aguja del Alba"
    Y que el PJ "Kael" tiene el objeto "Aguja del Alba"
    Cuando quito el objeto "Aguja del Alba" al PNJ "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto el inventario del PNJ "Elira"
    Entonces la respuesta es una lista vacía
    Cuando consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Kael" es de tipo "PJ"
    Cuando consulto el objeto "Aguja del Alba"
    Entonces la respuesta tiene el estado 200

  @api @FR-012 @T03 @pending
  Escenario: Una organización no puede tener un objeto
    Dado que existe la organización "Gremio de la Marea"
    Y que existe el PNJ "Elira"
    Y que existe el objeto "Aguja del Alba"
    Cuando indico que la organización "Gremio de la Marea" tiene el objeto "Aguja del Alba"
    Entonces la respuesta tiene el estado 404
    Y el problema es "not-found"
    Cuando indico que un PNJ desconocido tiene el objeto "Aguja del Alba"
    Entonces la respuesta tiene el estado 404
    Cuando indico que el PNJ "Elira" tiene un objeto desconocido
    Entonces la respuesta tiene el estado 404
    Cuando consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta es una lista vacía

  @ui @FR-014 @T05 @pending
  Escenario: El inventario del PJ
    Dado que abro la campaña "La Costa Rota" con el PJ "Kael", el PNJ "Elira" y el objeto "Aguja del Alba" que tiene Kael, con cantidad "2,5" y unidad "kg"
    Cuando abro la ficha de "Kael"
    Entonces la ficha muestra la pestaña "Inventario" justo después de "Ubicaciones conocidas"
    Cuando abro la pestaña "Inventario"
    Entonces el inventario lista "Aguja del Alba · 2,5 kg"
    Y veo "Añadir al inventario"
    Cuando abro la ficha de "Elira"
    Entonces la ficha del PNJ muestra el bloque "Inventario" justo después de "Organizaciones"
    Y veo "Sin objetos en el inventario."
    Y el bloque "Inventario" del PNJ ofrece las mismas acciones, el mismo título y los mismos textos que la pestaña "Inventario" del PJ

  @ui @FR-015 @T05 @pending
  Escenario: Añadir al inventario un objeto nuevo abre el diálogo
    Dado que abro la campaña "La Costa Rota" con el PNJ "Tobías el mercader" y el objeto "Aguja del Alba"
    Cuando abro la ficha de "Tobías el mercader"
    Y pulso "Añadir al inventario" y escribo "lingotes de vidriacanto"
    Entonces veo la opción "Crear objeto «lingotes de vidriacanto»"
    Cuando elijo "Crear objeto «lingotes de vidriacanto»"
    Entonces veo el diálogo "Tiene «lingotes de vidriacanto»" con los campos "Cantidad" y "Unidad" vacíos
    Cuando pulso "Cancelar"
    Entonces el inventario no lista "lingotes de vidriacanto"
    Y existe el objeto "lingotes de vidriacanto"
    Cuando pulso "Añadir al inventario" y escribo "aguja"
    Entonces veo la opción "Aguja del Alba"
    Y no veo la opción "Crear objeto «aguja»"
    Cuando pulso "Añadir al inventario" y elijo "lingotes de vidriacanto"
    Y escribo "2,5" en "Cantidad" y "kg" en "Unidad" y pulso "Guardar"
    Entonces el inventario lista "lingotes de vidriacanto · 2,5 kg"
    Cuando pulso "Añadir al inventario" y escribo "lingotes"
    Entonces no veo la opción "lingotes de vidriacanto"

  @ui @FR-015 @T05 @pending
  Escenario: Quitar del inventario conserva el objeto
    Dado que abro la campaña "La Costa Rota" con el PNJ "Elira" que tiene el objeto "Lingotes de vidriacanto"
    Cuando abro la ficha de "Elira"
    Y pulso "×" en "Lingotes de vidriacanto" del bloque "Inventario"
    Entonces veo "¿Quitar «Lingotes de vidriacanto» del inventario de Elira?"
    Cuando cancelo
    Entonces el inventario lista "Lingotes de vidriacanto"
    Cuando pulso "×" en "Lingotes de vidriacanto" del bloque "Inventario" y confirmo
    Entonces el inventario no lista "Lingotes de vidriacanto"
    Y veo "Sin objetos en el inventario."
    Y existe el objeto "Lingotes de vidriacanto"

  @ui @FR-015 @T05 @pending
  Esquema del escenario: Cerrar el diálogo con un guardado pendiente y volver a abrirlo muestra lo guardado
    Dado que abro la campaña "La Costa Rota" con el PNJ "Elira" que tiene el objeto "Lingotes de vidriacanto" con cantidad "2,5" y unidad "kg"
    Cuando abro la ficha de "Elira"
    Y pulso "Editar" en "Lingotes de vidriacanto" del bloque "Inventario"
    Y escribo "<primero>" en "Cantidad" y pulso "Guardar" y cierro el diálogo sin esperar al guardado
    Y vuelvo a pulsar "Editar" en "Lingotes de vidriacanto" del bloque "Inventario"
    Entonces "Cantidad" muestra "<primero>"
    Cuando escribo "<segundo>" en "Unidad" sin tocar nada más y pulso "Guardar"
    Entonces el guardado envía la cantidad "<primeroApi>" y la unidad "<segundo>"
    Y el inventario lista "Lingotes de vidriacanto · <primero> <segundo>"

    Ejemplos:
      | primero | primeroApi | segundo |
      | 4       | 4          | piezas  |
      | 0,75    | 0.75       | barras  |

  @ui @FR-015 @NFR-005 @T05 @pending
  Escenario: El inventario se maneja con el teclado
    Dado que abro la campaña "La Costa Rota" con el PNJ "Tobías el mercader" y el objeto "Aguja del Alba"
    Cuando abro la ficha de "Tobías el mercader"
    Y llego con el tabulador a "Añadir al inventario" y pulso Intro
    Y escribo "aguja" y elijo con las flechas y Intro "Aguja del Alba"
    Entonces el foco está en "Cantidad" del diálogo "Tiene «Aguja del Alba»"
    Cuando escribo "3" y paso con el tabulador a "Unidad" y escribo "piezas"
    Y llego con el tabulador a "Guardar" y pulso Intro
    Entonces el inventario lista "Aguja del Alba · 3 piezas"
    Cuando llego con el tabulador a "Editar" de "Aguja del Alba" y pulso Intro
    Entonces el diálogo "Tiene «Aguja del Alba»" muestra "3" en "Cantidad" y "piezas" en "Unidad"
    Cuando pulso Escape
    Entonces el foco vuelve a "Editar" de "Aguja del Alba"

  # --- "Está en" (FR-013) ---

  @api @FR-013 @T03 @pending
  Escenario: Un objeto está en dos ubicaciones
    Dado que existe el objeto "lingotes de vidriacanto"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro"
    Cuando indico que el objeto "lingotes de vidriacanto" está en la ubicación "Puerto Gris" con la cantidad "120" y la unidad "kg"
    Entonces la respuesta tiene el estado 204
    Cuando indico que el objeto "lingotes de vidriacanto" está en la ubicación "Faro" con la cantidad "2,5" y la unidad "kg"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las ubicaciones del objeto "lingotes de vidriacanto"
    Entonces los nombres de las filas, en este orden, son:
      | Faro        |
      | Puerto Gris |
    Y la fila de "Puerto Gris" tiene la cantidad "120" y la unidad "kg"
    Y la fila de "Faro" tiene la cantidad "2,5" y la unidad "kg"
    Cuando consulto los objetos de la ubicación "Faro"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "lingotes de vidriacanto" en la ubicación "Faro" tiene la cantidad "2,5" y la unidad "kg"

  @api @FR-013 @T03 @pending
  Escenario: Un par admite un solo Está en y se puede quitar
    Dado que existe el objeto "lingotes de vidriacanto"
    Y que existe la ubicación "Puerto Gris"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Puerto Gris" con la cantidad "120" y la unidad "kg"
    Cuando indico que el objeto "lingotes de vidriacanto" está en la ubicación "Puerto Gris" con la cantidad "100" y la unidad "kg"
    Y consulto las ubicaciones del objeto "lingotes de vidriacanto"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Puerto Gris" tiene la cantidad "100" y la unidad "kg"
    Cuando quito la ubicación "Puerto Gris" al objeto "lingotes de vidriacanto"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las ubicaciones del objeto "lingotes de vidriacanto"
    Entonces la respuesta es una lista vacía
    Cuando consulto el objeto "lingotes de vidriacanto"
    Entonces la respuesta tiene el estado 200
    Cuando indico que el objeto "lingotes de vidriacanto" está en una ubicación desconocida
    Entonces la respuesta tiene el estado 404

  @api @FR-013 @T03 @pending
  Escenario: La ubicación lista los objetos de sus sububicaciones con la ruta
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Almacén del puerto" dentro de "Puerto Gris"
    Y que existe la ubicación "Sótano" dentro de "Almacén del puerto"
    Y que existe la ubicación "Faro"
    Y que existe el objeto "lingotes de vidriacanto"
    Y que existe el objeto "Cuerno de Bruma"
    Y que existe el objeto "Mapa del Faro"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Almacén del puerto" con la cantidad "120" y la unidad "kg"
    Y que el objeto "Cuerno de Bruma" está en la ubicación "Puerto Gris"
    Y que el objeto "Mapa del Faro" está en la ubicación "Faro"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Sótano" con la cantidad "3" y la unidad "cajas"
    Cuando consulto los objetos de la ubicación "Puerto Gris"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Cuerno de Bruma" no tiene cantidad ni unidad
    Cuando consulto los objetos de la ubicación "Puerto Gris" incluyendo las contenidas
    Entonces la respuesta tiene 4 elementos
    Y la fila de "lingotes de vidriacanto" en la ubicación "Almacén del puerto" tiene la cantidad "120" y la unidad "kg"
    Y la fila de "lingotes de vidriacanto" en la ubicación "Almacén del puerto" tiene la ruta relativa "Almacén del puerto"
    Y la fila de "lingotes de vidriacanto" en la ubicación "Sótano" tiene la cantidad "3" y la unidad "cajas"
    Y la fila de "lingotes de vidriacanto" en la ubicación "Sótano" tiene la ruta relativa "Almacén del puerto › Sótano"
    Y no hay fila de "Mapa del Faro"
    Cuando consulto los objetos de la ubicación "Faro" incluyendo las contenidas
    Entonces la respuesta tiene 1 elementos
    Cuando consulto los objetos de la ubicación "Sótano"
    Entonces la respuesta tiene 1 elementos

  @ui @FR-013 @FR-016 @T05 @pending
  Escenario: Añadir un objeto desde la ubicación
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris", su sububicación "Almacén del puerto" y el objeto "Aguja del Alba"
    Cuando abro la ficha de "Almacén del puerto"
    Entonces el grupo "Objetos" de la ubicación va justo después de "PNJs que la frecuentan"
    Y veo "No hay objetos en esta ubicación."
    Cuando pulso "Añadir…" bajo "Objetos" y escribo "cuerno de bruma"
    Entonces veo la opción "Crear objeto «cuerno de bruma»"
    Cuando elijo "Crear objeto «cuerno de bruma»"
    Entonces veo el diálogo "«cuerno de bruma» está aquí" con los campos "Cantidad" y "Unidad" vacíos
    Cuando escribo "3" en "Cantidad" y pulso "Guardar"
    Entonces el grupo "Objetos" lista "cuerno de bruma · 3"
    Cuando pulso "Añadir…" bajo "Objetos" y elijo "Aguja del Alba"
    Y pulso "Guardar"
    Entonces el grupo "Objetos" lista "Aguja del Alba"
    Cuando pulso "Editar" en "cuerno de bruma" del grupo "Objetos"
    Entonces veo el diálogo "«cuerno de bruma» está aquí" con "3" en "Cantidad"
    Cuando pulso "Cancelar"
    Y abro la ficha de "Puerto Gris"
    Entonces el grupo "Objetos" no lista "cuerno de bruma"
    Cuando activo "Incluir las ubicaciones contenidas"
    Entonces el grupo "Objetos" lista "cuerno de bruma · 3 — en Almacén del puerto"
    Y el grupo "Objetos" lista "Aguja del Alba — en Almacén del puerto"

  # --- Holding implies nothing else (FR-017) ---

  @api @FR-017 @T03 @pending
  Escenario: Tener un objeto no le da ubicación
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el objeto "Aguja del Alba"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro"
    Cuando indico que el PNJ "Elira" tiene el objeto "Aguja del Alba"
    Y indico que el PJ "Kael" tiene el objeto "Aguja del Alba"
    Y consulto las ubicaciones del objeto "Aguja del Alba"
    Entonces la respuesta es una lista vacía
    Cuando indico que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Y indico que el PJ "Kael" frecuenta la ubicación "Faro"
    Y consulto las ubicaciones del objeto "Aguja del Alba"
    Entonces la respuesta es una lista vacía
    Cuando consulto los objetos de la ubicación "Puerto Gris" incluyendo las contenidas
    Entonces la respuesta es una lista vacía
    Cuando consulto los objetos de la ubicación "Faro"
    Entonces la respuesta es una lista vacía

  @api @FR-017 @T03 @pending
  Escenario: Estar en una ubicación no le da portador
    Dado que existe el PNJ "Elira"
    Y que existe el objeto "Aguja del Alba"
    Y que existe la ubicación "Puerto Gris"
    Y que el PNJ "Elira" frecuenta la ubicación "Puerto Gris"
    Cuando indico que el objeto "Aguja del Alba" está en la ubicación "Puerto Gris"
    Y consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta es una lista vacía
    Cuando consulto el inventario del PNJ "Elira"
    Entonces la respuesta es una lista vacía

  @api @FR-017 @T03 @pending
  Escenario: Eliminar al portador no mueve el objeto
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el objeto "Aguja del Alba"
    Y que existe la ubicación "Puerto Gris"
    Y que el PNJ "Elira" tiene el objeto "Aguja del Alba" con la cantidad "1" y la unidad "pieza"
    Y que el PJ "Kael" tiene el objeto "Aguja del Alba"
    Y que el objeto "Aguja del Alba" está en la ubicación "Puerto Gris" con la cantidad "2" y la unidad "piezas"
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las ubicaciones del objeto "Aguja del Alba"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Puerto Gris" tiene la cantidad "2" y la unidad "piezas"
    Cuando elimino el elemento de tipo "PJ" "Kael"
    Entonces la respuesta tiene el estado 204
    Cuando consulto las ubicaciones del objeto "Aguja del Alba"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Puerto Gris" tiene la cantidad "2" y la unidad "piezas"
    Cuando consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta es una lista vacía

  # --- "Relaciones" (FR-018) ---

  @api @FR-018 @T03 @pending
  Escenario: La sección Relaciones lista Tiene y Está en con su cantidad
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el objeto "lingotes de vidriacanto"
    Y que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Almacén del puerto" dentro de "Puerto Gris"
    Y que el PNJ "Elira" tiene el objeto "lingotes de vidriacanto" con la cantidad "2,5" y la unidad "kg"
    Y que el PJ "Kael" tiene el objeto "lingotes de vidriacanto"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Almacén del puerto" con la cantidad "120" y la unidad "kg"
    Cuando consulto las relaciones de la sección
    Entonces la respuesta tiene 4 filas
    Y hay una fila de "PNJ: Elira" hacia "objeto: lingotes de vidriacanto" solo con la relación de ficha "tiene"
    Y la relación de ficha "tiene" de la fila de "PNJ: Elira" hacia "objeto: lingotes de vidriacanto" tiene la cantidad "2,5" y la unidad "kg"
    Y hay una fila de "PJ: Kael" hacia "objeto: lingotes de vidriacanto" solo con la relación de ficha "tiene"
    Y la relación de ficha "tiene" de la fila de "PJ: Kael" hacia "objeto: lingotes de vidriacanto" no tiene cantidad ni unidad
    Y hay una fila de "objeto: lingotes de vidriacanto" hacia "ubicación: Almacén del puerto" solo con la relación de ficha "está en"
    Y la relación de ficha "está en" de la fila de "objeto: lingotes de vidriacanto" hacia "ubicación: Almacén del puerto" tiene la cantidad "120" y la unidad "kg"
    Y hay una fila de "ubicación: Almacén del puerto" hacia "ubicación: Puerto Gris" solo con la relación de ficha "dentro de"
    Cuando consulto las relaciones de la sección con los filtros:
      | campo             | valor |
      | relación de ficha | tiene |
    Entonces la respuesta tiene 2 filas
    Y ninguna fila tiene relación libre
    Cuando consulto las relaciones de la sección con los filtros:
      | campo             | valor   |
      | relación de ficha | está en |
    Entonces las filas están en este orden:
      | lingotes de vidriacanto — está en → Almacén del puerto |
    Cuando consulto las relaciones de la sección con los filtros:
      | campo   | valor                            |
      | entidad | ubicación: Almacén del puerto    |
    Entonces la respuesta tiene 2 filas

  @api @FR-018 @T03 @pending
  Esquema del escenario: Buscar por cada lectura de Tiene y Está en
    Dado que existe el PNJ "Elira"
    Y que existe el objeto "Aguja del Alba"
    Y que existe la ubicación "Puerto Gris"
    Y que el PNJ "Elira" tiene el objeto "Aguja del Alba" con la cantidad "1" y la unidad "pieza"
    Y que el objeto "Aguja del Alba" está en la ubicación "Puerto Gris"
    Cuando busco "<texto>"
    Entonces los resultados incluyen la relación "<relación>"
    Y la relación "<relación>" de los resultados lleva las relaciones de ficha "<chip>"

    Ejemplos:
      | texto                | relación                                  | chip    |
      | tiene Aguja          | Elira — tiene → Aguja del Alba            | tiene   |
      | en manos de Elira    | Aguja del Alba — en manos de → Elira      | tiene   |
      | está en Puerto       | Aguja del Alba — está en → Puerto Gris    | está en |
      | alberga Aguja        | Puerto Gris — alberga → Aguja del Alba    | está en |

  @api @FR-018 @T03 @pending
  Escenario: Buscar por en manos de no encuentra el nombre solo
    Dado que existe el PNJ "Elira"
    Y que existe el PNJ "Varo"
    Y que existe el objeto "Aguja del Alba"
    Y que el PNJ "Elira" tiene el objeto "Aguja del Alba"
    Cuando busco "en manos de"
    Entonces los resultados incluyen la relación "Aguja del Alba — en manos de → Elira"
    Y los resultados no incluyen a "Varo"
    Cuando busco "Aguja del Alba Elira"
    Entonces ninguna relación está entre los resultados

  @api @FR-018 @T03 @pending
  Escenario: Tiene y Está en no dan conocimiento a ningún PJ
    Dado que existe el PJ "Kael"
    Y que existe el objeto "Aguja del Alba"
    Y que existe la ubicación "Puerto Gris"
    Y que el conocimiento común del elemento de tipo "ubicación" "Puerto Gris" es "Hay niebla casi siempre"
    Cuando indico que el PJ "Kael" tiene el objeto "Aguja del Alba"
    Y indico que el objeto "Aguja del Alba" está en la ubicación "Puerto Gris"
    Y consulto el conocimiento común del PJ "Kael"
    Entonces la respuesta tiene el estado 200
    Y la lista "copies" de la respuesta está vacía

  @ui @FR-018 @T05 @pending
  Escenario: Categoría básica tiene pide cantidad y unidad
    Dado que abro la campaña "La Costa Rota" con el PNJ "Elira" y el objeto "Aguja del Alba"
    Cuando voy a la sección "Relaciones"
    Y pulso "Nueva relación"
    Y elijo "Elira" en "Desde" y elijo "Aguja del Alba" en "Hacia"
    Entonces entre las categorías se ofrece "tiene" como categoría básica
    Y no se ofrece "está en"
    Cuando marco la categoría básica "tiene"
    Entonces veo los campos "Cantidad" y "Unidad"
    Cuando escribo "2,5" en "Cantidad" y "kg" en "Unidad" y guardo el diálogo sin etiqueta
    Entonces la fila "Elira — tiene → Aguja del Alba" muestra el chip de ficha "tiene · 2,5 kg"
    Cuando despliego la fila "Elira — tiene → Aguja del Alba" y pulso "Editar"
    Entonces la categoría básica "tiene" está marcada y "Cantidad" muestra "2,5" y "Unidad" muestra "kg"
    Cuando abro la ficha de "Aguja del Alba"
    Entonces el grupo "Lo tienen" lista "Elira · PNJ · 2,5 kg"

  # --- Eliminar al portador o la ubicación (FR-019) ---

  @api @FR-019 @T03 @pending
  Escenario: Eliminar un PNJ quita su Tiene y cuenta en el resumen
    Dado que existe el PNJ "Elira"
    Y que existe el PJ "Kael"
    Y que existe el objeto "Aguja del Alba"
    Y que existe el objeto "lingotes de vidriacanto"
    Y que el PNJ "Elira" tiene el objeto "Aguja del Alba"
    Y que el PNJ "Elira" tiene el objeto "lingotes de vidriacanto" con la cantidad "2,5" y la unidad "kg"
    Y que el PJ "Kael" tiene el objeto "Aguja del Alba"
    Cuando consulto el impacto de eliminar el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 200
    Y el campo "links.items" de la respuesta es el número 2
    Cuando elimino el elemento de tipo "PNJ" "Elira"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Kael" es de tipo "PJ"
    Cuando consulto los portadores del objeto "lingotes de vidriacanto"
    Entonces la respuesta es una lista vacía
    Cuando consulto la lista de objetos
    Entonces la respuesta tiene 2 elementos

  @api @FR-019 @T03 @pending
  Escenario: Eliminar un PJ quita su Tiene y cuenta en el resumen
    Dado que existe el PJ "Kael"
    Y que existe el objeto "Aguja del Alba"
    Y que el PJ "Kael" tiene el objeto "Aguja del Alba" con la cantidad "1" y la unidad "pieza"
    Cuando consulto el impacto de eliminar el elemento de tipo "PJ" "Kael"
    Entonces el campo "links.items" de la respuesta es el número 1
    Cuando elimino el elemento de tipo "PJ" "Kael"
    Entonces la respuesta tiene el estado 204
    Cuando consulto los portadores del objeto "Aguja del Alba"
    Entonces la respuesta es una lista vacía
    Cuando consulto el objeto "Aguja del Alba"
    Entonces la respuesta tiene el estado 200

  @api @FR-019 @T03 @pending
  Escenario: Eliminar una ubicación quita sus Está en
    Dado que existe la ubicación "Puerto Gris"
    Y que existe la ubicación "Faro"
    Y que existe el objeto "lingotes de vidriacanto"
    Y que existe el objeto "Aguja del Alba"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Puerto Gris" con la cantidad "120" y la unidad "kg"
    Y que el objeto "lingotes de vidriacanto" está en la ubicación "Faro" con la cantidad "3" y la unidad "kg"
    Y que el objeto "Aguja del Alba" está en la ubicación "Puerto Gris"
    Cuando consulto el impacto de eliminar el elemento de tipo "ubicación" "Puerto Gris"
    Entonces la respuesta tiene el estado 200
    Y el campo "links.items" de la respuesta es el número 2
    Cuando elimino la ubicación "Puerto Gris" sin indicar qué hacer con las contenidas
    Entonces la respuesta tiene el estado 204
    Cuando consulto las ubicaciones del objeto "lingotes de vidriacanto"
    Entonces la respuesta tiene 1 elementos
    Y la fila de "Faro" tiene la cantidad "3" y la unidad "kg"
    Cuando consulto las ubicaciones del objeto "Aguja del Alba"
    Entonces la respuesta es una lista vacía
    Cuando consulto la lista de objetos
    Entonces la respuesta tiene 2 elementos
