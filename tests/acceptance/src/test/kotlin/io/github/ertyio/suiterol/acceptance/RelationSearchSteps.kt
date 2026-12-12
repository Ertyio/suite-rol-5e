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
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps of the relation results of `search.feature` (contracts: plan 010 §2.6, "Search"). A relation result has
 * `type: "RELATION"`, `name` = the label as read from `relation.from`, `draft`, `fragment` and
 * `relation: {from, to, label, freeRelationId?, typed}`. A relation is named in the scenarios by its header as the
 * result reads it: `Elira — hermana de → Varo`.
 */
class RelationSearchSteps {
    @Cuando("busco {string} solo por nombre")
    fun searchByName(text: String) =
        world().get(world().campaignPath("search") + "?q=" + urlEncode(text) + "&match=names")

    @Entonces("los resultados incluyen la relación {string}")
    fun resultsIncludeRelation(header: String) =
        assertNotNull(findRelation(header), "no relation '$header' in ${world().body}")

    @Entonces("los resultados no incluyen la relación {string}")
    fun resultsLackRelation(header: String) =
        assertEquals(null, findRelation(header), "relation '$header' should not be a result: ${world().body}")

    @Entonces("ninguna relación está entre los resultados")
    fun noRelationAmongResults() =
        assertEquals(emptyList(), relationResults().map { header(it) }, "relation results in ${world().body}")

    @Entonces("ningún resultado indica la coincidencia en {string}")
    fun noResultMatchedIn(field: String) {
        val fields = results().mapNotNull { it["matchedField"]?.takeIf { f -> f !is JsonNull }?.jsonPrimitive?.content }
        assertTrue(field !in fields, "a result matched in '$field': ${world().body}")
    }

    /** [kinds] is a `;`-separated list of chips; `ninguna` means the result carries no typed link. */
    @Entonces("la relación {string} de los resultados lleva las relaciones de ficha {string}")
    fun relationCarriesChips(
        header: String,
        kinds: String,
    ) {
        val expected = if (kinds == "ninguna") emptyList() else splitList(kinds).map { typedKind(it.trim()) }.sorted()
        assertEquals(expected, relation(header).typedKinds().sorted(), "typed links of '$header'")
    }

    @Entonces("la relación {string} de los resultados es un borrador")
    fun relationIsDraft(header: String) =
        assertTrue(result(header).getValue("draft").jsonPrimitive.boolean, "'$header' should be a draft")

    @Entonces("la relación {string} de los resultados no es un borrador")
    fun relationIsNotDraft(header: String) =
        assertTrue(!result(header).getValue("draft").jsonPrimitive.boolean, "'$header' should not be a draft")

    @Entonces("el fragmento de la relación {string} resalta {string}")
    fun relationFragmentHighlights(
        header: String,
        text: String,
    ) {
        val parts = result(header).getValue("fragment").jsonArray.map { it.jsonObject }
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

    @Entonces("la relación {string} de los resultados aparece después del resultado {string}")
    fun relationAfterResult(
        header: String,
        key: String,
    ) {
        val all = results()
        val relationIndex = all.indexOfFirst { it.isRelation() && header(it) == header }
        val entityIndex = all.indexOfFirst { !it.isRelation() && ServerWorld.display(it) == key }
        assertTrue(entityIndex in 0 until relationIndex, "order of results: ${all.map { describe(it) }}")
    }

    // --- Helpers ---

    private fun results(): List<JsonObject> =
        world()
            .json.jsonObject
            .getValue("results")
            .jsonArray
            .map { it.jsonObject }

    private fun JsonObject.isRelation(): Boolean = getValue("type").jsonPrimitive.content == "RELATION"

    private fun relationResults(): List<JsonObject> = results().filter { it.isRelation() }

    private fun findRelation(header: String): JsonObject? = relationResults().firstOrNull { header(it) == header }

    private fun result(header: String): JsonObject =
        assertNotNull(findRelation(header), "no relation '$header' in ${world().body}")

    private fun relation(header: String): JsonObject = result(header).getValue("relation").jsonObject

    /** `Elira — hermana de → Varo`, as read from `relation.from`. */
    private fun header(result: JsonObject): String {
        val relation = result.getValue("relation").jsonObject
        val from = ServerWorld.display(relation.getValue("from"))
        val to = ServerWorld.display(relation.getValue("to"))
        return "$from — ${relation.getValue("label").jsonPrimitive.content} → $to"
    }

    private fun describe(result: JsonObject): String =
        if (result.isRelation()) header(result) else ServerWorld.display(result)

    private companion object {
        val TYPED_KINDS =
            mapOf(
                "miembro de" to "MEMBER_OF",
                "frecuenta" to "FREQUENTS",
                "conoce" to "KNOWS",
                "opera en" to "OPERATES_IN",
                "dentro de" to "INSIDE",
                "actitud hacia" to "ATTITUDE_TOWARDS",
                "rol" to "ROLE",
                "es especialización de" to "SPECIALIZES",
                "tiene" to "HOLDS",
                "está en" to "LOCATED_IN",
            )

        fun typedKind(chip: String): String =
            checkNotNull(TYPED_KINDS[chip]) { "unknown typed relation '$chip' (expected ${TYPED_KINDS.keys})" }
    }
}
