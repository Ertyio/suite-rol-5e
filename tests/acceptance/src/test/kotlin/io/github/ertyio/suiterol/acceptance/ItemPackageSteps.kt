// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps of `portability/format-v2-objects.feature` on the entries of `tiene` and `esta_en` (spec 016 FR-021-FR-023):
 * each entry is a block of lines of the header (`- id: …`, `destino: …`, `cantidad: 2.5`, `unidad: kg`), and the
 * quantities of two campaigns are compared through the API.
 */
class ItemPackageSteps {
    private val state get() = world().portability

    /** The entry of the list [key] of the header of [path] that has the line [entryLine] also has [line]. */
    @Entonces("en la cabecera de {string}, la entrada {string} de {string} tiene la línea {string}")
    fun entryHasLine(
        path: String,
        entryLine: String,
        key: String,
        line: String,
    ) {
        val entry = entry(path, entryLine, key)
        assertTrue(line in entry, "the entry '$entryLine' of '$key' in '$path' lacks '$line': $entry")
    }

    @Entonces(
        "en la cabecera de {string}, la entrada {string} de {string} no tiene ninguna línea que empiece por {string}",
    )
    fun entryLacksLine(
        path: String,
        entryLine: String,
        key: String,
        prefix: String,
    ) {
        val entry = entry(path, entryLine, key)
        assertTrue(
            entry.none { it.startsWith(prefix) },
            "the entry '$entryLine' of '$key' in '$path' has '$prefix…': $entry",
        )
    }

    /** The quantity and unit of every holder and location of every object are the same in both campaigns. */
    @Entonces("las cantidades y unidades de Tiene y Está en son las mismas en las campañas {string} y {string}")
    fun sameAmounts(
        first: String,
        second: String,
    ) {
        val lists = listOf(first, second).map { amountsOf(it) }
        assertTrue(lists[0].isNotEmpty(), "the campaign '$first' has no 'Tiene' nor 'Está en'")
        assertEquals(lists[0], lists[1], "quantities of '$first' and '$second'")
    }

    private fun entry(
        path: String,
        entryLine: String,
        key: String,
    ): List<String> {
        val header = Document(String(checkNotNull(lastExport()[path]) { "no file '$path'" }, Charsets.UTF_8)).header
        val start = header.indexOfFirst { it == "$key:" }
        assertTrue(start >= 0, "no list '$key' in the header of '$path': $header")
        val entries = mutableListOf<MutableList<String>>()
        for (raw in header.drop(start + 1).takeWhile { it.startsWith(" ") || it.startsWith("- ") }) {
            val line = raw.trim()
            if (line.startsWith(
                    "- ",
                )
            ) {
                entries += mutableListOf(line.removePrefix("- ").trim())
            } else {
                entries.lastOrNull()?.add(line)
            }
        }
        return assertNotNull(
            entries.firstOrNull { entryLine in it },
            "no entry '$entryLine' in '$key' of '$path': $header",
        )
    }

    private fun lastExport(): PackageEntries = checkNotNull(state.exports.lastOrNull()) { "no package exported yet" }

    /** `item (holders|locations) linkId holder-or-location quantity unit`, sorted, for every object of [campaign]. */
    private fun amountsOf(campaign: String): List<String> {
        val w = world()
        val base = "/api/campaigns/${w.campaignId(campaign)}/items"
        return w.keepingResponse {
            w.get(base)
            val items =
                w.json.jsonArray.map {
                    it.jsonObject
                        .getValue("id")
                        .jsonPrimitive.content
                }
            items
                .flatMap { id ->
                    listOf("holders" to "holder", "locations" to "location").flatMap { (route, end) ->
                        w.get("$base/$id/$route")
                        assertEquals(200, w.status, "reading $route of $id: ${w.body}")
                        w.json.jsonArray.map { row -> describe(id, route, end, row) }
                    }
                }.sorted()
        }
    }

    private fun describe(
        itemId: String,
        route: String,
        end: String,
        row: JsonElement,
    ): String {
        val link = row.jsonObject
        val other =
            link
                .getValue(end)
                .jsonObject
                .getValue("id")
                .jsonPrimitive.content
        return "$itemId $route ${link.text("linkId")} $other ${link.text("quantity")} ${link.text("unit")}"
    }
}
