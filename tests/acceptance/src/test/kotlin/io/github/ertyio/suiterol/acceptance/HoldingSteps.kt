// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Steps of `items/holds-and-located-in.feature` (contracts: plan 016 §2.4, "Routes"). "Tiene" is a link from a PC
 * or an NPC to an object (`PUT/DELETE /items/{itemId}/holders/{holderId}`, inventories under the holder); "Está en"
 * is a link from an object to a location (`PUT/DELETE /items/{itemId}/locations/{locationId}`, the objects of a
 * location under `/locations/{locationId}/items`). The body of a `PUT` is `{quantity?, unit?}`: the quantity is
 * text with a point; the scenarios write it as the game master does, with a comma ("2,5"), and the steps convert it.
 */
class HoldingSteps {
    // --- "Tiene": write ---

    @Dado("que el {word} {string} tiene el objeto {string}")
    fun givenHolds(
        holder: String,
        holderKey: String,
        item: String,
    ) {
        putHolding(holder, holderKey, item, null, null)
        assertEquals(204, world().status, "setup of the 'Tiene' failed: ${world().body}")
    }

    @Dado("que el {word} {string} tiene el objeto {string} con la cantidad {string} y la unidad {string}")
    fun givenHoldsWithQuantityAndUnit(
        holder: String,
        holderKey: String,
        item: String,
        quantity: String,
        unit: String,
    ) {
        putHolding(holder, holderKey, item, quantity, unit)
        assertEquals(204, world().status, "setup of the 'Tiene' failed: ${world().body}")
    }

    @Dado("que el {word} {string} tiene el objeto {string} con la cantidad {string}")
    fun givenHoldsWithQuantity(
        holder: String,
        holderKey: String,
        item: String,
        quantity: String,
    ) {
        putHolding(holder, holderKey, item, quantity, null)
        assertEquals(204, world().status, "setup of the 'Tiene' failed: ${world().body}")
    }

    @Dado("que el {word} {string} tiene el objeto {string} con la unidad {string}")
    fun givenHoldsWithUnit(
        holder: String,
        holderKey: String,
        item: String,
        unit: String,
    ) {
        putHolding(holder, holderKey, item, null, unit)
        assertEquals(204, world().status, "setup of the 'Tiene' failed: ${world().body}")
    }

    @Cuando("indico que el {word} {string} tiene el objeto {string}")
    fun holds(
        holder: String,
        holderKey: String,
        item: String,
    ) = putHolding(holder, holderKey, item, null, null)

    @Cuando("indico que el {word} {string} tiene el objeto {string} con la cantidad {string}")
    fun holdsWithQuantity(
        holder: String,
        holderKey: String,
        item: String,
        quantity: String,
    ) = putHolding(holder, holderKey, item, quantity, null)

    @Cuando("indico que el {word} {string} tiene el objeto {string} con la unidad {string}")
    fun holdsWithUnit(
        holder: String,
        holderKey: String,
        item: String,
        unit: String,
    ) = putHolding(holder, holderKey, item, null, unit)

    @Cuando("indico que el {word} {string} tiene el objeto {string} con la cantidad {string} y la unidad {string}")
    fun holdsWithQuantityAndUnit(
        holder: String,
        holderKey: String,
        item: String,
        quantity: String,
        unit: String,
    ) = putHolding(holder, holderKey, item, quantity, unit)

    @Cuando("indico que el {word} {string} tiene el objeto {string} con una unidad de {int} caracteres")
    fun holdsWithLongUnit(
        holder: String,
        holderKey: String,
        item: String,
        length: Int,
    ) = putHolding(holder, holderKey, item, null, "u".repeat(length))

    @Cuando("quito el objeto {string} al {word} {string}")
    fun removeHolding(
        item: String,
        holder: String,
        holderKey: String,
    ) = world().delete(holderPath(item, holder, holderKey))

    /** A holder that is neither a PC nor an NPC answers `404` (plan 016 §10). */
    @Cuando("indico que la organización {string} tiene el objeto {string}")
    fun organizationHolds(
        organization: String,
        item: String,
    ) = world().put(
        world().campaignPath(
            "items",
            world().entityId("item", item),
            "holders",
            world().entityId("organization", organization),
        ),
        jsonObject(),
    )

    @Cuando("indico que un PNJ desconocido tiene el objeto {string}")
    fun unknownHolderHolds(item: String) =
        world().put(
            world().campaignPath("items", world().entityId("item", item), "holders", randomId()),
            jsonObject(),
        )

    @Cuando("indico que el PNJ {string} tiene un objeto desconocido")
    fun holdsUnknownItem(npc: String) =
        world().put(
            world().campaignPath("items", randomId(), "holders", world().entityId("npc", npc)),
            jsonObject(),
        )

    // --- "Tiene": read ---

    @Cuando("consulto el inventario del {word} {string}")
    fun inventoryOf(
        holder: String,
        key: String,
    ) {
        val kind = Kind.ofSpanish(holder)
        world().get(world().campaignPath(kind.path, world().entityId(kind.key, key), "items"))
    }

    @Cuando("consulto los portadores del objeto {string}")
    fun holdersOf(item: String) = world().get(world().campaignPath("items", world().entityId("item", item), "holders"))

    // --- "Está en": write and read ---

    @Dado("que el objeto {string} está en la ubicación {string}")
    fun givenLocated(
        item: String,
        location: String,
    ) {
        putLocation(item, location, null, null)
        assertEquals(204, world().status, "setup of the 'Está en' failed: ${world().body}")
    }

    @Dado("que el objeto {string} está en la ubicación {string} con la cantidad {string} y la unidad {string}")
    fun givenLocatedWithQuantityAndUnit(
        item: String,
        location: String,
        quantity: String,
        unit: String,
    ) {
        putLocation(item, location, quantity, unit)
        assertEquals(204, world().status, "setup of the 'Está en' failed: ${world().body}")
    }

    @Dado("que el objeto {string} está en la ubicación {string} con la cantidad {string}")
    fun givenLocatedWithQuantity(
        item: String,
        location: String,
        quantity: String,
    ) {
        putLocation(item, location, quantity, null)
        assertEquals(204, world().status, "setup of the 'Está en' failed: ${world().body}")
    }

    @Dado("que el objeto {string} está en la ubicación {string} con la unidad {string}")
    fun givenLocatedWithUnit(
        item: String,
        location: String,
        unit: String,
    ) {
        putLocation(item, location, null, unit)
        assertEquals(204, world().status, "setup of the 'Está en' failed: ${world().body}")
    }

    @Cuando("indico que el objeto {string} está en la ubicación {string}")
    fun located(
        item: String,
        location: String,
    ) = putLocation(item, location, null, null)

    @Cuando("indico que el objeto {string} está en la ubicación {string} con la cantidad {string}")
    fun locatedWithQuantity(
        item: String,
        location: String,
        quantity: String,
    ) = putLocation(item, location, quantity, null)

    @Cuando("indico que el objeto {string} está en la ubicación {string} con la unidad {string}")
    fun locatedWithUnit(
        item: String,
        location: String,
        unit: String,
    ) = putLocation(item, location, null, unit)

    @Cuando("indico que el objeto {string} está en la ubicación {string} con la cantidad {string} y la unidad {string}")
    fun locatedWithQuantityAndUnit(
        item: String,
        location: String,
        quantity: String,
        unit: String,
    ) = putLocation(item, location, quantity, unit)

    @Cuando("indico que el objeto {string} está en una ubicación desconocida")
    fun locatedUnknown(item: String) =
        world().put(
            world().campaignPath("items", world().entityId("item", item), "locations", randomId()),
            jsonObject(),
        )

    @Cuando("quito la ubicación {string} al objeto {string}")
    fun removeLocation(
        location: String,
        item: String,
    ) = world().delete(locationPath(item, location))

    @Cuando("consulto las ubicaciones del objeto {string}")
    fun locationsOf(item: String) =
        world().get(world().campaignPath("items", world().entityId("item", item), "locations"))

    @Cuando("consulto los objetos de la ubicación {string}")
    fun itemsOfLocation(location: String) = world().get(itemsOfLocationPath(location) + "false")

    @Cuando("consulto los objetos de la ubicación {string} incluyendo las contenidas")
    fun itemsOfLocationWithContained(location: String) = world().get(itemsOfLocationPath(location) + "true")

    // --- Rows of the lists ---

    /** The rows are listed by the name of their object, holder or location, in this order. */
    @Entonces("los nombres de las filas, en este orden, son:")
    fun rowNamesInOrder(table: DataTable) =
        assertEquals(table.asList(), rows().map { name(it) }, "row order of ${world().body}")

    @Entonces("la fila de {string} tiene la cantidad {string} y la unidad {string}")
    fun rowHasQuantityAndUnit(
        key: String,
        quantity: String,
        unit: String,
    ) = checkAmount(row(key), key, apiQuantity(quantity), unit)

    @Entonces("la fila de {string} tiene la cantidad {string} sin unidad")
    fun rowHasQuantityOnly(
        key: String,
        quantity: String,
    ) = checkAmount(row(key), key, apiQuantity(quantity), null)

    @Entonces("la fila de {string} tiene la unidad {string} sin cantidad")
    fun rowHasUnitOnly(
        key: String,
        unit: String,
    ) = checkAmount(row(key), key, null, unit)

    @Entonces("la fila de {string} no tiene cantidad ni unidad")
    fun rowHasNoAmount(key: String) = checkAmount(row(key), key, null, null)

    @Entonces("la fila de {string} en la ubicación {string} tiene la cantidad {string} y la unidad {string}")
    fun rowAtLocationHasQuantityAndUnit(
        key: String,
        location: String,
        quantity: String,
        unit: String,
    ) = checkAmount(row(key, location), "$key en $location", apiQuantity(quantity), unit)

    @Entonces("no hay fila de {string}")
    fun noRow(key: String) = assertNull(rows().firstOrNull { name(it) == key }, "row '$key' in ${world().body}")

    @Entonces("hay {int} filas de {string}")
    fun rowsOf(
        count: Int,
        key: String,
    ) = assertEquals(count, rows().count { name(it) == key }, "rows of '$key' in ${world().body}")

    /** [type] is `PNJ` or `PJ`: the badge of the holder in the group "Lo tienen". */
    @Entonces("la fila de {string} es de tipo {string}")
    fun rowHasType(
        key: String,
        type: String,
    ) = assertEquals(
        Labels.searchType(type),
        row(key)
            .getValue("holder")
            .jsonObject
            .getValue("type")
            .jsonPrimitive.content,
        "type of the holder '$key'",
    )

    @Entonces("la fila de {string} tiene la ruta {string}")
    fun rowHasPath(
        key: String,
        path: String,
    ) = assertEquals(path, pathText(row(key).getValue("path")), "path of '$key'")

    @Entonces("la fila de {string} en la ubicación {string} tiene la ruta relativa {string}")
    fun rowAtLocationHasRelativePath(
        key: String,
        location: String,
        path: String,
    ) = assertEquals(path, pathText(row(key, location).getValue("relativePath")), "relative path of '$key'")

    @Entonces("la fila de {string} en la ubicación {string} no tiene ruta relativa")
    fun rowAtLocationHasNoRelativePath(
        key: String,
        location: String,
    ) = assertEquals(
        emptyList(),
        row(key, location)["relativePath"]
            ?.takeIf { it !is JsonNull }
            ?.jsonArray
            ?.toList()
            .orEmpty(),
        "relative path of '$key'",
    )

    /** A problem that rejects a field names it, whatever its code (NFR-003). */
    @Entonces("el problema nombra el campo {string}")
    fun problemNamesField(field: String) {
        val errors =
            world()
                .json.jsonObject
                .getValue("errors")
                .jsonArray
                .map {
                    it.jsonObject
                        .getValue("field")
                        .jsonPrimitive.content
                }
        assertTrue(errors.any { it == field }, "no error for the field '$field' in $errors")
    }

    // --- Typed rows of the "Relaciones" section ---

    @Entonces(
        "la relación de ficha {string} de la fila de {string} hacia {string} " +
            "tiene la cantidad {string} y la unidad {string}",
    )
    fun typedHasAmount(
        kind: String,
        source: String,
        target: String,
        quantity: String,
        unit: String,
    ) = checkAmount(typedLink(kind, source, target), "$source -> $target", apiQuantity(quantity), unit)

    @Entonces("la relación de ficha {string} de la fila de {string} hacia {string} no tiene cantidad ni unidad")
    fun typedHasNoAmount(
        kind: String,
        source: String,
        target: String,
    ) = checkAmount(typedLink(kind, source, target), "$source -> $target", null, null)

    // --- Helpers ---

    private fun putHolding(
        holder: String,
        holderKey: String,
        item: String,
        quantity: String?,
        unit: String?,
    ) = world().put(holderPath(item, holder, holderKey), amountBody(quantity, unit))

    private fun putLocation(
        item: String,
        location: String,
        quantity: String?,
        unit: String?,
    ) = world().put(locationPath(item, location), amountBody(quantity, unit))

    private fun amountBody(
        quantity: String?,
        unit: String?,
    ): JsonObject = jsonObject("quantity" to quantity?.let { apiQuantity(it) }, "unit" to unit)

    private fun holderPath(
        item: String,
        holder: String,
        holderKey: String,
    ): String {
        val kind = Kind.ofSpanish(holder)
        return world().campaignPath(
            "items",
            world().entityId("item", item),
            "holders",
            world().entityId(kind.key, holderKey),
        )
    }

    private fun locationPath(
        item: String,
        location: String,
    ) = world().campaignPath(
        "items",
        world().entityId("item", item),
        "locations",
        world().entityId("location", location),
    )

    private fun itemsOfLocationPath(location: String) =
        world().campaignPath("locations", world().entityId("location", location), "items") + "?includeContained="

    private fun rows(): List<JsonObject> {
        val json = world().json
        assertTrue(json is JsonArray, "expected a list, got: ${world().body}")
        return json.jsonArray.map { it.jsonObject }
    }

    /** The name a row is listed by: its object, holder or location (the first end the row carries). */
    private fun name(row: JsonObject): String =
        listOf("item", "holder", "location")
            .firstNotNullOf { field -> row[field]?.takeIf { it !is JsonNull }?.let { ServerWorld.display(it) } }

    private fun row(
        key: String,
        location: String? = null,
    ): JsonObject =
        assertNotNull(
            rows().firstOrNull {
                name(it) == key &&
                    (location == null || ServerWorld.display(it.getValue("location")) == location)
            },
            "no row '$key' in ${world().body}",
        )

    private fun checkAmount(
        row: JsonObject,
        key: String,
        quantity: String?,
        unit: String?,
    ) {
        assertEquals(quantity, row.text("quantity"), "quantity of '$key' in $row")
        assertEquals(unit, row.text("unit"), "unit of '$key' in $row")
    }

    private fun typedLink(
        kind: String,
        source: String,
        target: String,
    ): JsonObject {
        val api = TYPED_KINDS.getValue(kind)
        val (sourceId, targetId) = entityEnd(source) to entityEnd(target)
        val links =
            world()
                .json.jsonArray
                .map { it.jsonObject }
                .filter { it.endId("source") == sourceId && it.endId("target") == targetId }
                .flatMap { it.getValue("typed").jsonArray.map { link -> link.jsonObject } }
        return assertNotNull(
            links.firstOrNull { it.text("kind") == api },
            "no '$kind' link from '$source' to '$target' in ${world().body}",
        )
    }

    private companion object {
        val TYPED_KINDS = mapOf("tiene" to "HOLDS", "está en" to "LOCATED_IN")
    }
}

/** A quantity as the game master writes it ("2,5") -> the API's text with a point ("2.5"), digit by digit. */
internal fun apiQuantity(text: String): String = text.replace(',', '.')
