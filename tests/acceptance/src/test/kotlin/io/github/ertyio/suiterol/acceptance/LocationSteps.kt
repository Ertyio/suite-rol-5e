// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Steps of `locations.feature` (contracts: plan 004 §2.6). */
class LocationSteps {
    private val pathSeparator = " › "

    @Dado("que existe la ubicación {string}")
    fun locationExists(name: String) = givenEntity(Kind.LOCATION, jsonObject("name" to name))

    @Dado("que existe la ubicación {string} dentro de {string}")
    fun locationExistsInside(
        name: String,
        parent: String,
    ) = givenEntity(Kind.LOCATION, jsonObject("name" to name, "parentId" to world().entityId("location", parent)))

    @Dado("que existe la ubicación {string} con el distintivo {string}")
    fun locationExistsWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = givenEntity(Kind.LOCATION, jsonObject("name" to name, "disambiguator" to disambiguator))

    @Dado("que existe la ubicación {string} con los tipos {string}")
    fun locationExistsWithTypes(
        name: String,
        types: String,
    ) = givenEntity(Kind.LOCATION, jsonObject("name" to name, "types" to splitList(types)))

    @Dado("que existe la ubicación {string} con la descripción {string}")
    fun locationExistsWithDescription(
        name: String,
        description: String,
    ) = givenEntity(Kind.LOCATION, jsonObject("name" to name, "description" to description))

    @Cuando("creo la ubicación {string}")
    fun createLocation(name: String) = createEntity(Kind.LOCATION, jsonObject("name" to name))

    @Cuando("creo la ubicación {string} dentro de {string}")
    fun createLocationInside(
        name: String,
        parent: String,
    ) = createEntity(Kind.LOCATION, jsonObject("name" to name, "parentId" to world().entityId("location", parent)))

    @Cuando("creo la ubicación {string} con el distintivo {string}")
    fun createLocationWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = createEntity(Kind.LOCATION, jsonObject("name" to name, "disambiguator" to disambiguator))

    @Cuando("creo la ubicación {string} con los tipos {string}")
    fun createLocationWithTypes(
        name: String,
        types: String,
    ) = createEntity(Kind.LOCATION, jsonObject("name" to name, "types" to splitList(types)))

    /** [field] is one of name, disambiguator, description or types (one type of that length). */
    @Cuando("intento crear una ubicación con el campo {string} de {int} caracteres")
    fun createLocationWithLongField(
        field: String,
        length: Int,
    ) {
        val text = "x".repeat(length)
        val payload =
            when (field) {
                "types" -> jsonObject("name" to "Puerto Gris", "types" to listOf(text))
                "name" -> jsonObject("name" to text)
                else -> jsonObject("name" to "Puerto Gris", field to text)
            }
        createEntity(Kind.LOCATION, payload)
    }

    /** [types] is `;`-separated and sent untrimmed. */
    @Cuando("completo la ubicación {string} con la descripción {string} y los tipos {string}")
    fun completeLocation(
        key: String,
        description: String,
        types: String,
    ) = patchEntity(Kind.LOCATION, key, jsonObject("description" to description, "types" to splitList(types)))

    @Cuando("cambio la descripción de la ubicación {string} a {string}")
    fun changeLocationDescription(
        key: String,
        description: String,
    ) = patchEntity(Kind.LOCATION, key, jsonObject("description" to description))

    @Cuando("renombro la ubicación {string} como {string}")
    fun renameLocation(
        key: String,
        newName: String,
    ) = patchEntity(Kind.LOCATION, key, jsonObject("name" to newName))

    @Cuando("muevo la ubicación {string} dentro de {string}")
    fun moveLocation(
        key: String,
        parent: String,
    ) = patchEntity(Kind.LOCATION, key, jsonObject("parentId" to world().entityId("location", parent)))

    @Cuando("muevo la ubicación {string} dentro de sí misma")
    fun moveLocationIntoItself(key: String) {
        val id = world().entityId("location", key)
        patchEntity(Kind.LOCATION, key, jsonObject("parentId" to id))
    }

    @Cuando("muevo la ubicación {string} a la raíz")
    fun moveLocationToRoot(key: String) = patchEntity(Kind.LOCATION, key, jsonObject("parentId" to JsonNull))

    @Cuando("consulto el árbol de ubicaciones")
    fun getTree() = world().get(world().campaignPath("locations"))

    @Cuando("consulto la ubicación {string}")
    fun getLocation(key: String) = world().get(world().campaignPath("locations", world().entityId("location", key)))

    @Cuando("consulto una ubicación desconocida")
    fun getUnknownLocation() =
        world().get(
            world().campaignPath(
                "locations",
                java.util.UUID
                    .randomUUID()
                    .toString(),
            ),
        )

    @Cuando("hago una petición {string} a {string} con una ubicación de identificador mal formado")
    fun requestWithMalformedLocationId(
        method: String,
        path: String,
    ) = world().request(
        HttpMethod.parse(method),
        path.replace("{campaignId}", world().campaignId()).replace("{locationId}", "x"),
    )

    @Cuando("consulto los tipos de ubicación que empiezan por {string}")
    fun suggestTypes(prefix: String) =
        world().get(world().campaignPath("location-types") + "?prefix=" + URLEncoder.encode(prefix, Charsets.UTF_8))

    @Entonces("la ruta de la ubicación es {string}")
    fun pathIs(expected: String) {
        val path =
            world()
                .json.jsonObject
                .getValue("path")
                .jsonArray
                .map { ServerWorld.display(it) }
        assertEquals(expected, path.joinToString(pathSeparator))
    }

    @Entonces("las ubicaciones contenidas son {string}")
    fun childrenAre(expected: String) {
        val actual = children().toSet()
        val wanted =
            expected
                .split(";")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        assertEquals(wanted, actual, "contained locations")
    }

    @Entonces("la ubicación no contiene otras ubicaciones")
    fun noChildren() = assertEquals(emptyList(), children())

    @Entonces("la ubicación no tiene ubicación superior")
    fun noParent() {
        val parent = world().json.jsonObject["parentId"]
        assertTrue(parent == null || parent is JsonNull, "parentId should be absent: $parent")
    }

    @Entonces("la ubicación superior es {string}")
    fun parentIs(key: String) {
        val parentId =
            world()
                .json.jsonObject
                .getValue("parentId")
                .jsonPrimitive.content
        assertEquals(world().entityId("location", key), parentId)
    }

    @Entonces("la raíz del árbol de ubicaciones es, en este orden:")
    fun treeRootIs(table: DataTable) {
        val roots = world().json.jsonArray.map { ServerWorld.display(it) }
        assertEquals(table.asList(), roots)
    }

    @Entonces("la ubicación {string} del árbol contiene, en este orden:")
    fun treeNodeContains(
        key: String,
        table: DataTable,
    ) {
        val node = assertNotNull(findNode(world().json.jsonArray, key), "no node '$key' in the tree ${world().body}")
        assertEquals(
            table.asList(),
            node.jsonObject
                .getValue("children")
                .jsonArray
                .map { ServerWorld.display(it) },
        )
    }

    @Entonces("la ubicación {string} no aparece en el árbol")
    fun notInTree(key: String) {
        val node = findNode(world().json.jsonArray, key)
        assertEquals(null, node, "'$key' should not be in ${world().body}")
    }

    private fun children(): List<String> =
        world()
            .json.jsonObject
            .getValue("children")
            .jsonArray
            .map { ServerWorld.display(it) }

    private fun findNode(
        nodes: JsonArray,
        key: String,
    ): JsonElement? =
        nodes.firstNotNullOfOrNull { node ->
            if (ServerWorld.display(node) == key) {
                node
            } else {
                findNode(node.jsonObject.getValue("children").jsonArray, key)
            }
        }
}
