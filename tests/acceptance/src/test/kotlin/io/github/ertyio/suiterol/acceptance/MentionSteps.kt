// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps of `mentions.feature`, `references.feature` and the mention scenarios of the search and view features
 * (contracts: plan 007 §2.6). A mention is written in a step as a placeholder (see [resolveMentions]) and sent as
 * the stored token `@[Name](entity:<uuid>)`.
 */
class MentionSteps {
    @Dado("que el campo {string} del elemento de tipo {string} {string} tiene el texto {string}")
    fun givenFieldText(
        field: String,
        type: String,
        key: String,
        text: String,
    ) {
        writeField(field, type, key, text)
        assertEquals(200, world().status, "setup of the text failed: ${world().body}")
    }

    @Cuando("escribo en el campo {string} del elemento de tipo {string} {string} el texto {string}")
    fun writeField(
        field: String,
        type: String,
        key: String,
        text: String,
    ) {
        patchEntity(Kind.ofSpanish(type), key, jsonObject(fieldName(field) to resolveMentions(text)))
        tick()
    }

    @Dado("que existe la información con el título {string} y el texto con menciones {string}")
    fun givenTitledInformation(
        title: String,
        text: String,
    ) {
        createInformation(jsonObject("title" to title, "text" to resolveMentions(text)))
        assertEquals(201, world().status, "setup of the information failed: ${world().body}")
    }

    @Dado("que existe la información con el texto con menciones {string}")
    fun givenInformation(text: String) {
        createInformation(jsonObject("text" to resolveMentions(text)))
        assertEquals(201, world().status, "setup of the information failed: ${world().body}")
    }

    @Cuando("creo la información con el título {string} y el texto con menciones {string}")
    fun createTitledInformation(
        title: String,
        text: String,
    ) = createInformation(jsonObject("title" to title, "text" to resolveMentions(text)))

    @Cuando("creo la información con el texto con menciones {string}")
    fun createUntitledInformation(text: String) = createInformation(jsonObject("text" to resolveMentions(text)))

    @Cuando("escribo el texto con menciones {string} en la información {string}")
    fun writeInformationText(
        text: String,
        key: String,
    ) {
        val w = world()
        w.patch(
            w.campaignPath("information", w.entityId(INFORMATION_KEY, key)),
            jsonObject("text" to resolveMentions(text)),
        )
        if (w.status == 200) {
            w.forget(INFORMATION_KEY, key)
            rememberInformation(w.json.jsonObject)
        }
        tick()
    }

    @Cuando("renombro el elemento de tipo {string} {string} como {string}")
    fun rename(
        type: String,
        key: String,
        name: String,
    ) = patchEntity(Kind.ofSpanish(type), key, jsonObject("name" to name))

    @Cuando("sugiero menciones para {string}")
    fun suggest(text: String) = world().get(suggestionPath(text))

    @Cuando("sugiero menciones para {string} sin incluir a la entidad de tipo {string} {string}")
    fun suggestExcluding(
        text: String,
        type: String,
        key: String,
    ) = world().get(suggestionPath(text) + "&exclude=" + world().entityId(typeKey(type), key))

    @Cuando("consulto dónde se menciona al elemento de tipo {string} {string}")
    fun mentionedIn(
        type: String,
        key: String,
    ) = world().get(world().campaignPath("entities", world().entityId(typeKey(type), key), "mentioned-in"))

    @Cuando("consulto la entidad del elemento de tipo {string} {string} por su id")
    fun entityById(
        type: String,
        key: String,
    ) = world().get(world().campaignPath("entities", world().entityId(typeKey(type), key)))

    @Cuando("consulto una entidad desconocida por su id")
    fun unknownEntityById() = world().get(world().campaignPath("entities", randomId()))

    @Cuando("consulto dónde se menciona a una entidad desconocida")
    fun mentionedInUnknown() = world().get(world().campaignPath("entities", randomId(), "mentioned-in"))

    @Entonces("el campo {string} de la respuesta es el texto con menciones {string}")
    fun fieldIsMentionText(
        field: String,
        expected: String,
    ) = assertEquals(
        resolveMentions(expected),
        world()
            .json.jsonObject
            .getValue(field)
            .jsonPrimitive.content,
        "field '$field'",
    )

    @Entonces("el campo {string} de la respuesta no contiene {string}")
    fun fieldLacks(
        field: String,
        text: String,
    ) {
        val value =
            world()
                .json.jsonObject
                .getValue(field)
                .jsonPrimitive.content
        assertFalse(text in value, "field '$field' ('$value') should not contain '$text'")
    }

    @Entonces("el fragmento del resultado {string} contiene {string}")
    fun fragmentContains(
        key: String,
        text: String,
    ) {
        val fragment = fragmentOf(key)
        assertTrue(text in fragment, "fragment '$fragment' should contain '$text'")
    }

    @Entonces("la lista de menciones tiene {int} filas")
    fun rowCount(count: Int) = assertEquals(count, rows().size, "rows of ${world().body}")

    /**
     * [type] is the label of the scenarios (PNJ...), [field] one of descripción, parte secreta, vínculos, texto. A
     * sheet that mentions the entity in two fields has two rows, so the row is looked up by name and field.
     */
    @Entonces("la lista de menciones incluye a {string} de tipo {string} en {string}")
    fun rowIncluded(
        key: String,
        type: String,
        field: String,
    ) {
        val named = rows().filter { ServerWorld.display(it.getValue("source")) == key }
        assertTrue(named.isNotEmpty(), "no row '$key' in ${world().body}")
        val row =
            assertNotNull(
                named.firstOrNull {
                    it
                        .getValue("field")
                        .jsonPrimitive.content
                        .lowercase() == fieldName(field)
                },
                "no row '$key' for the field '$field' in ${world().body}",
            )
        assertEquals(
            Labels.searchType(type),
            row
                .getValue("source")
                .jsonObject
                .getValue("type")
                .jsonPrimitive.content,
        )
    }

    @Entonces("la lista de menciones no incluye a {string}")
    fun rowLacks(key: String) = assertEquals(null, find(key), "'$key' should not be a row: ${world().body}")

    @Entonces("las menciones están en este orden:")
    fun rowOrder(table: DataTable) =
        assertEquals(table.asList(), rows().map { ServerWorld.display(it.getValue("source")) }, "order of the rows")

    private fun createInformation(payload: JsonObject) {
        val w = world()
        w.post(w.campaignPath("information"), payload)
        if (w.status == 201) rememberInformation(w.json.jsonObject)
        tick()
    }

    private fun rememberInformation(item: JsonObject) {
        val ref =
            buildJsonObject {
                put("id", item.getValue("id"))
                put("name", item.getValue("displayName"))
            }
        world().remember(INFORMATION_KEY, ref)
    }

    private fun suggestionPath(text: String) =
        world().campaignPath("search") + "?q=" + urlEncode(text) + "&match=names&limit=8"

    private fun fieldName(label: String): String =
        when (label) {
            "descripción" -> "description"
            "parte secreta" -> "secret"
            "vínculos" -> "bonds"
            "texto" -> "text"
            else -> error("unknown text field '$label' (expected descripción, parte secreta, vínculos or texto)")
        }

    private fun rows(): List<JsonObject> {
        val json = world().json
        assertTrue(json is JsonArray, "expected a list of mentions, got: ${world().body}")
        return json.map { it.jsonObject }
    }

    private fun find(key: String): JsonObject? =
        rows().firstOrNull { ServerWorld.display(it.getValue("source")) == key }

    private fun fragmentOf(key: String): String {
        val results =
            world()
                .json.jsonObject
                .getValue("results")
                .jsonArray
                .map { it.jsonObject }
        val result = assertNotNull(results.firstOrNull { ServerWorld.display(it) == key }, "no result '$key'")
        return assertNotNull(result["fragment"], "result '$key' has no fragment")
            .jsonArray
            .joinToString("") {
                it.jsonObject
                    .getValue("text")
                    .jsonPrimitive.content
            }
    }

    /** Two changes in the same millisecond would have the same `updatedAt`, and the order is by it. */
    private fun tick() = Thread.sleep(CLOCK_TICK_MS)

    private companion object {
        const val CLOCK_TICK_MS = 5L
    }
}
