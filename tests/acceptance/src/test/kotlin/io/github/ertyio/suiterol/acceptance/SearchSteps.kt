// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Steps of `search.feature` (contracts: plan 004 §2.6, `GET search?q=`). */
class SearchSteps {
    @Cuando("busco {string}")
    fun search(text: String) {
        val query = URLEncoder.encode(text, Charsets.UTF_8)
        world().get(world().campaignPath("search") + "?q=" + query)
    }

    @Entonces("el primer resultado es {string}")
    fun firstResultIs(key: String) {
        val first = results().first()
        assertEquals(key, ServerWorld.display(first), "first result of ${world().body}")
    }

    @Entonces("el último resultado es {string}")
    fun lastResultIs(key: String) {
        assertEquals(key, ServerWorld.display(results().last()), "last result of ${world().body}")
    }

    @Entonces("los resultados incluyen a {string}")
    fun resultsInclude(key: String) = assertNotNull(find(key), "no result '$key' in ${world().body}")

    @Entonces("los resultados no incluyen a {string}")
    fun resultsLack(key: String) = assertEquals(null, find(key), "'$key' should not be a result: ${world().body}")

    @Entonces("hay {int} resultados")
    fun resultCount(count: Int) = assertEquals(count, results().size, "number of results")

    @Entonces("el resultado {string} es de tipo {string}")
    fun resultType(
        key: String,
        type: String,
    ) = assertEquals(type, result(key).getValue("type").jsonPrimitive.content)

    @Entonces("el resultado {string} aparece antes que {string}")
    fun resultBefore(
        first: String,
        second: String,
    ) {
        val keys = results().map { ServerWorld.display(it) }
        assertTrue(keys.indexOf(first) in 0 until keys.indexOf(second), "order of results: $keys")
    }

    @Entonces("el resultado {string} indica la coincidencia en {string}")
    fun resultMatchedField(
        key: String,
        field: String,
    ) = assertEquals(field, result(key)["matchedField"]?.jsonPrimitive?.content)

    @Entonces("el resultado {string} no indica campo de coincidencia")
    fun resultWithoutField(key: String) {
        val field = result(key)["matchedField"]
        assertTrue(field == null || field is JsonNull, "result '$key' should be a name match, has field $field")
    }

    @Entonces("el resultado {string} es aproximado")
    fun resultApproximate(key: String) =
        assertTrue(result(key).getValue("approximate").jsonPrimitive.boolean, "result '$key' should be approximate")

    @Entonces("el resultado {string} no es aproximado")
    fun resultExact(key: String) {
        val approximate = result(key).getValue("approximate").jsonPrimitive.boolean
        assertTrue(!approximate, "result '$key' should be exact")
    }

    /** Some part of the fragment is highlighted and contains [text] (ignoring case). */
    @Entonces("el fragmento del resultado {string} resalta {string}")
    fun fragmentHighlights(
        key: String,
        text: String,
    ) {
        val fragment = assertNotNull(result(key)["fragment"], "result '$key' has no fragment")
        val parts = fragment.jsonArray.map { it.jsonObject }
        val found =
            parts.any {
                it.getValue("highlighted").jsonPrimitive.boolean &&
                    it
                        .getValue("text")
                        .jsonPrimitive.content
                        .contains(text, ignoreCase = true)
            }
        assertTrue(found, "no highlighted '$text' in $parts")
    }

    private fun results(): List<JsonObject> =
        world()
            .json.jsonObject
            .getValue("results")
            .jsonArray
            .map { it.jsonObject }

    private fun find(key: String): JsonObject? = results().firstOrNull { ServerWorld.display(it) == key }

    private fun result(key: String): JsonObject = assertNotNull(find(key), "no result '$key' in ${world().body}")
}
