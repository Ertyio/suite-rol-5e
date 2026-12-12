// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals

/**
 * Steps of `filters/filters.feature` (contracts: plan 017 §2.7): `GET classification-values?type=` and the
 * repeatable `value` parameter of the lists and of the search.
 */
class FilterSteps {
    /** [type] is the Spanish type word of the scenarios (organización, PNJ...). */
    @Cuando("consulto los valores del filtro de los elementos de tipo {string}")
    fun getValues(type: String) =
        world().get(world().campaignPath("classification-values") + "?type=" + Labels.searchType(type))

    @Entonces("el filtro clasifica por {string}")
    fun kindIs(label: String) {
        val kind = mapOf("Tipo" to "TYPE", "Rol" to "ROLE").getValue(label)
        assertEquals(
            kind,
            world()
                .json.jsonObject
                .getValue("kind")
                .jsonPrimitive.content,
            "kind in ${world().body}",
        )
    }

    /** Each row is `<value> (<count>)`, in the order of the response. */
    @Entonces("los valores del filtro son, en este orden:")
    fun valuesAre(table: DataTable) {
        val actual =
            world()
                .json.jsonObject
                .getValue("values")
                .jsonArray
                .map {
                    val value = it.jsonObject
                    value.getValue("value").jsonPrimitive.content + " (" +
                        value.getValue("count").jsonPrimitive.content + ")"
                }
        assertEquals(table.asList(), actual, "values of ${world().body}")
    }

    /** [values] is `;`-separated; each one is sent as a repeated `value` parameter. */
    @Cuando("consulto la lista de elementos de tipo {string} filtrada por los valores {string}")
    fun listFiltered(
        type: String,
        values: String,
    ) = world().get(world().campaignPath(Kind.ofSpanish(type).path) + valueQuery(values, "?"))

    @Cuando("filtro los PNJs por relación con la party {string} y los valores {string}")
    fun filterNpcsByStanceAndValues(
        stance: String,
        values: String,
    ) {
        val partyStance = checkNotNull(Labels.filter(stance, Labels::partyStance)) { "use a real stance" }
        world().get(world().campaignPath("npcs") + "?partyStance=$partyStance" + valueQuery(values, "&"))
    }

    /** The search restricted to one entity type and to the entities that have any of [values]. */
    @Cuando("busco {string} entre los elementos de tipo {string} con los valores {string}")
    fun searchWithValues(
        text: String,
        type: String,
        values: String,
    ) = world().get(
        world().campaignPath("search") + "?q=" + urlEncode(text) + "&type=" + Labels.searchType(type) +
            valueQuery(values, "&"),
    )

    private fun valueQuery(
        values: String,
        first: String,
    ): String {
        val pieces = splitList(values).map { "value=" + urlEncode(it.trim()) }
        return if (pieces.isEmpty()) "" else first + pieces.joinToString("&")
    }
}
