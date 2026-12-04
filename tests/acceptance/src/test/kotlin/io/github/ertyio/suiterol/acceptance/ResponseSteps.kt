// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Generic assertions over the last response: problems, fields, lists. */
class ResponseSteps {
    private val problemPrefix = "urn:suite-rol-5e:problem:"

    @Entonces("el problema es {string}")
    fun problemIs(slug: String) {
        val type = objectBody().getValue("type").jsonPrimitive.content
        assertEquals(problemPrefix + slug, type, "problem type; body: ${world().body}")
        val contentType =
            world()
                .response
                ?.headers
                ?.get("Content-Type")
                .orEmpty()
        assertTrue(contentType.startsWith("application/problem+json"), "content type was '$contentType'")
    }

    /** The problem's `errors` has [field] (or an indexed or nested child of it, such as `roles[0]`) with [code]. */
    @Entonces("el problema indica el campo {string} como {string}")
    fun problemFlagsField(
        field: String,
        code: String,
    ) {
        val errors = objectBody().getValue("errors").jsonArray.map { it.jsonObject }
        val found =
            errors.any {
                val name = it.getValue("field").jsonPrimitive.content
                (name == field || name.startsWith("$field[") || name.startsWith("$field.")) &&
                    it.getValue("code").jsonPrimitive.content == code
            }
        assertTrue(found, "no error for field '$field' with code '$code' in $errors")
    }

    @Entonces("el problema lista como coincidencia a {string}")
    fun problemListsMatch(key: String) {
        val matches = objectBody().getValue("matches").jsonArray.map { ServerWorld.display(it) }
        assertTrue(key in matches, "matches $matches lack '$key'")
    }

    @Entonces("el campo {string} de la respuesta es {string}")
    fun fieldIs(
        path: String,
        expected: String,
    ) = assertEquals(expected, primitiveAt(path), "field '$path'; body: ${world().body}")

    @Entonces("el campo {string} de la respuesta es el número {int}")
    fun fieldIsNumber(
        path: String,
        expected: Int,
    ) = assertEquals(expected, primitiveAt(path).toInt(), "field '$path'; body: ${world().body}")

    @Entonces("el campo {string} de la respuesta no existe")
    fun fieldIsAbsent(path: String) {
        val value = elementAt(path)
        assertTrue(value == null || value is JsonNull, "field '$path' should be absent but is $value")
    }

    @Entonces("el campo {string} de la respuesta es un UUID versión 7")
    fun fieldIsUuidV7(path: String) {
        val value = primitiveAt(path)
        val uuid = java.util.UUID.fromString(value)
        assertEquals(7, uuid.version(), "'$value' is not a version 7 UUID")
    }

    @Entonces("el campo {string} de la respuesta es posterior al campo {string}")
    fun fieldIsLater(
        later: String,
        earlier: String,
    ) {
        val a = Instant.parse(primitiveAt(later))
        val b = Instant.parse(primitiveAt(earlier))
        assertTrue(a.isAfter(b), "$later ($a) is not after $earlier ($b)")
    }

    @Entonces("la lista {string} de la respuesta está vacía")
    fun listIsEmpty(path: String) = assertEquals(emptyList(), listAt(path), "list '$path'")

    @Entonces("la lista {string} de la respuesta tiene {int} elementos")
    fun listHasSize(
        path: String,
        size: Int,
    ) = assertEquals(size, listAt(path).size, "list '$path'; body: ${world().body}")

    /** [expected] is a `;`-separated list compared as a set (order is not part of the contract). */
    @Entonces("la lista {string} de la respuesta contiene exactamente {string}")
    fun listHasExactly(
        path: String,
        expected: String,
    ) {
        val actual = listAt(path).map { it.jsonPrimitive.content }.toSet()
        val wanted =
            expected
                .split(";")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        assertEquals(wanted, actual, "list '$path'")
    }

    @Entonces("la respuesta es una lista vacía")
    fun responseIsEmptyList() = assertEquals(emptyList(), rootList(), "body: ${world().body}")

    @Entonces("la respuesta tiene {int} elementos")
    fun responseHasSize(size: Int) = assertEquals(size, rootList().size, "body: ${world().body}")

    /** The response is a list of strings (suggestions); [expected] is `;`-separated and compared as a set. */
    @Entonces("los elementos de la respuesta, sin importar el orden, son {string}")
    fun stringsAre(expected: String) {
        val wanted = expected.split(";").map { it.trim() }.filter { it.isNotEmpty() }
        val actual = rootList().map { it.jsonPrimitive.content }
        assertEquals(wanted.toSet(), actual.toSet(), "suggestions")
        assertEquals(wanted.size, actual.size, "suggestions must not repeat: $actual")
    }

    @Entonces("la lista contiene a {string}")
    fun listContains(key: String) {
        val names = rootList().map { ServerWorld.display(it) }
        assertTrue(key in names, "list $names lacks '$key'")
    }

    @Entonces("la lista no contiene a {string}")
    fun listLacks(key: String) {
        val names = rootList().map { ServerWorld.display(it) }
        assertFalse(key in names, "list $names should not contain '$key'")
    }

    @Entonces("los elementos de la lista están en este orden:")
    fun listIsInOrder(table: DataTable) {
        val names = rootList().map { ServerWorld.display(it) }
        assertEquals(table.asList(), names, "list order")
    }

    private fun objectBody(): JsonObject = world().json.jsonObject

    private fun rootList(): JsonArray = world().json.jsonArray

    /** Navigates a dotted path such as `contents.npcs` through objects. */
    private fun elementAt(path: String): JsonElement? {
        var current: JsonElement? = world().json
        for (part in path.split(".")) {
            current = (current as? JsonObject)?.get(part)
        }
        return current
    }

    private fun primitiveAt(path: String): String {
        val element = assertNotNull(elementAt(path), "no field '$path' in ${world().body}")
        return element.jsonPrimitive.content
    }

    private fun listAt(path: String): JsonArray {
        val element = assertNotNull(elementAt(path), "no list '$path' in ${world().body}")
        return element.jsonArray
    }
}
