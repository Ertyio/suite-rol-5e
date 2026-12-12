// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps of `aliases/aliases.feature` (contracts: plan 017 §2.3). An alias is written in a text as
 * `[<alias>]{.alias}` (plan §2.1) with the steps that already write texts; here only the search results are read:
 * a public alias hit has `alias` set and `matchedField` null, a secret one has `alias` set and `matchedField` =
 * `secret`.
 */
class AliasSteps {
    @Entonces("el resultado {string} tiene el alias {string}")
    fun resultHasAlias(
        key: String,
        alias: String,
    ) = assertEquals(alias, aliasOf(key), "alias of result '$key' in ${world().body}")

    @Entonces("el resultado {string} no tiene alias")
    fun resultHasNoAlias(key: String) = assertEquals(null, aliasOf(key), "alias of result '$key' in ${world().body}")

    private fun aliasOf(key: String): String? {
        val results =
            world()
                .json.jsonObject
                .getValue("results")
                .jsonArray
                .map { it.jsonObject }
        val result: JsonObject =
            assertNotNull(results.firstOrNull { ServerWorld.display(it) == key }, "no result '$key'")
        val alias = result["alias"]
        return if (alias == null || alias is JsonNull) null else alias.jsonPrimitive.content
    }

    @Entonces("el resultado {string} solo aparece una vez")
    fun resultOnce(key: String) {
        val names =
            world()
                .json.jsonObject
                .getValue("results")
                .jsonArray
                .map { ServerWorld.display(it) }
        assertEquals(1, names.count { it == key }, "occurrences of '$key' in $names")
        assertTrue(key in names)
    }
}
