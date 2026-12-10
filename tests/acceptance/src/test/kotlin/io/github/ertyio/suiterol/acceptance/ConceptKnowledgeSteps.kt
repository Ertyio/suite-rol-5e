// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Steps of `concept-knowledge.feature` that the generic knowledge steps do not cover (spec 014 FR-009, FR-012). */
class ConceptKnowledgeSteps {
    /** A block of [length] letters, with no mentions; the limit is 20 000 for every source (FR-012). */
    @Cuando("escribo en el conocimiento común del elemento de tipo {string} {string} un texto de {int} caracteres")
    fun writeLongBlock(
        type: String,
        key: String,
        length: Int,
    ) {
        val w = world()
        w.put(
            w.campaignPath("common-knowledge", "blocks", w.entityId(typeKey(type), key)),
            jsonObject("text" to "k".repeat(length)),
        )
        Thread.sleep(CLOCK_TICK_MS)
    }

    /** The copy of the source (read from `GET .../common-knowledge` of a PC) says its source has this type. */
    @Entonces("la copia del elemento de tipo {string} {string} es de una fuente de tipo {string}")
    fun copySourceType(
        type: String,
        key: String,
        sourceType: String,
    ) {
        val id = world().entityId(typeKey(type), key)
        val copy =
            world()
                .json.jsonObject
                .getValue("copies")
                .jsonArray
                .map { it.jsonObject }
                .firstOrNull {
                    it
                        .getValue("source")
                        .jsonObject
                        .getValue("id")
                        .jsonPrimitive.content == id
                }
        assertEquals(
            Labels.searchType(sourceType),
            assertNotNull(copy, "no copy of '$key' in ${world().body}")
                .getValue("source")
                .jsonObject
                .getValue("type")
                .jsonPrimitive.content,
            "type of the source of the copy of '$key'",
        )
    }

    private companion object {
        const val CLOCK_TICK_MS = 5L
    }
}
