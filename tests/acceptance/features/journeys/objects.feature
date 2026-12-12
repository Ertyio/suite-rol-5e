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
# The three cases of the DM walkthrough of specs/016-objects/decisions.md, screen by screen. The campaign is
# "La Costa Rota" (Puerto Gris with its sub-location "Almacén del puerto", Elira la herrera, the NPC "Tobías el
# mercader", the PCs Kael and Mira).
@spec-016
Característica: Un viaje por los objetos, Tiene y Está en
  Para seguir la pista de unos lingotes y de una reliquia que cambia de manos sin llevar ninguna cuenta
  Como DM
  Quiero crear objetos desde el inventario y desde las ubicaciones y relacionarlos sin que nada se sume ni se deduzca

  @ui @FR-002 @FR-009 @FR-010 @FR-011 @FR-012 @FR-013 @FR-014 @FR-015 @FR-016 @FR-021 @FR-023 @T05 @pending
  Escenario: Los lingotes de vidriacanto
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y su sububicación "Almacén del puerto", la herrera "Elira" y el PNJ "Tobías el mercader"
    Cuando abro la ficha de "Tobías el mercader"
    Entonces "Inventario" dice "Sin objetos en el inventario."
    Cuando pulso "Añadir al inventario" y escribo "lingotes de vidriacanto"
    Entonces veo la opción "Crear objeto «lingotes de vidriacanto»"
    Cuando elijo "Crear objeto «lingotes de vidriacanto»"
    Entonces se abre el diálogo "Tiene «lingotes de vidriacanto»"
    Cuando escribo "2,5" en "Cantidad" y "kg" en "Unidad" y pulso "Guardar"
    Entonces "Inventario" lista "lingotes de vidriacanto · 2,5 kg"
    Cuando abro la ficha de "Almacén del puerto"
    Entonces "Objetos" dice "No hay objetos en esta ubicación."
    Cuando pulso "Añadir…" bajo "Objetos" y elijo "lingotes de vidriacanto"
    Entonces se abre el diálogo "«lingotes de vidriacanto» está aquí"
    Cuando escribo "120" en "Cantidad" y "kg" en "Unidad" y pulso "Guardar"
    Entonces "Objetos" lista "lingotes de vidriacanto · 120 kg"
    Cuando abro la ficha de "Puerto Gris"
    Entonces "Objetos" dice "No hay objetos en esta ubicación."
    Cuando activo "Incluir las ubicaciones contenidas"
    Entonces "Objetos" lista "lingotes de vidriacanto · 120 kg — en Almacén del puerto"
    Cuando abro la ficha de "lingotes de vidriacanto"
    Entonces "Lo tienen" lista "Tobías el mercader · 2,5 kg"
    Y "Está en" lista "Almacén del puerto · 120 kg"
    Y no veo ningún total de cantidades en la ficha
    Cuando exporto la campaña y la importo como nueva
    Y abro la ficha de "lingotes de vidriacanto" en "La Costa Rota (importada)"
    Entonces "Lo tienen" lista "Tobías el mercader · 2,5 kg"
    Y "Está en" lista "Almacén del puerto · 120 kg"

  @ui @FR-001 @FR-003 @FR-004 @FR-006 @FR-012 @FR-014 @FR-015 @FR-016 @FR-017 @T05 @pending
  Escenario: La Aguja del Alba cambia de manos
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris", la herrera "Elira" que frecuenta "Puerto Gris", y los PJs "Kael" y "Mira"
    Cuando voy a la sección "Objetos"
    Y pulso "Nuevo objeto"
    Y escribo "Aguja del Alba" en "Nombre" y pulso "Crear"
    Entonces se abre la ficha de "Aguja del Alba"
    Cuando enfoco "Tipos" sin escribir nada
    Y elijo "reliquia"
    Entonces la ficha muestra el tipo "reliquia"
    Cuando escribo en "Descripción" "Forjada por @" y elijo "Elira"
    Y pulso "Añadir…" bajo "Lo tienen" y elijo "Elira"
    Entonces se abre el diálogo "Tiene «Aguja del Alba»" con "Cantidad" y "Unidad" vacíos
    Cuando pulso "Guardar"
    Entonces "Lo tienen" lista "Elira · PNJ"
    Cuando abro la ficha de "Elira"
    Entonces "Inventario" lista "Aguja del Alba"
    Y "Ubicaciones que frecuenta" sigue listando solo "Puerto Gris"
    Cuando abro la ficha de "Aguja del Alba"
    Entonces "Está en" no lista nada
    Cuando abro la ficha de "Kael"
    Y abro la pestaña "Inventario"
    Y pulso "Añadir al inventario" y elijo "Aguja del Alba"
    Y pulso "Guardar"
    Entonces "Inventario" lista "Aguja del Alba"
    Cuando abro la ficha de "Elira"
    Y pulso "×" en "Aguja del Alba" del bloque "Inventario"
    Entonces veo "¿Quitar «Aguja del Alba» del inventario de Elira?"
    Cuando confirmo
    Entonces "Inventario" dice "Sin objetos en el inventario."
    Y "Mencionada en" lista "Aguja del Alba · descripción"
    Cuando abro la ficha de "Aguja del Alba"
    Entonces "Lo tienen" lista solo "Kael · PJ"
    Y "Está en" no lista nada

  @ui @FR-005 @FR-006 @FR-013 @FR-018 @FR-021 @T05 @pending
  Escenario: El almacén del puerto
    Dado que abro la campaña "La Costa Rota" con la ubicación "Puerto Gris" y su sububicación "Almacén del puerto", el objeto "lingotes de vidriacanto" en "Almacén del puerto" con cantidad "120" y unidad "kg", el objeto "Aguja del Alba" que tiene Elira, y el PNJ "Elira"
    Cuando voy a la sección "Relaciones"
    Y filtro por la entidad "Almacén del puerto"
    Entonces veo la fila "Almacén del puerto — alberga → lingotes de vidriacanto" con el chip de ficha "alberga · 120 kg"
    Cuando pulso "Nueva relación"
    Y elijo "Aguja del Alba" en "Desde" y elijo "Almacén del puerto" en "Hacia"
    Entonces entre las categorías se ofrece "está en" la primera, como categoría básica
    Cuando marco la categoría básica "está en"
    Entonces veo los campos "Cantidad" y "Unidad"
    Cuando dejo "Cantidad" y "Unidad" vacías y guardo el diálogo sin etiqueta
    Entonces veo la fila "Aguja del Alba — está en → Almacén del puerto"
    Cuando abro la ficha de "Aguja del Alba"
    Entonces "Está en" lista "Almacén del puerto"
    Cuando abro el buscador y escribo "en manos de"
    Entonces veo la relación "Aguja del Alba — en manos de → Elira"
    Y no veo ninguna entidad entre los resultados
