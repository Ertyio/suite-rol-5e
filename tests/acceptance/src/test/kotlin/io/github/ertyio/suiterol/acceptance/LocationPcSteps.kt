// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps of the PCs who know a location, `locations.feature` (contracts: plan 011 §2.2):
 * `GET /locations/{id}/player-characters?includeContained=` answers `[{pc, location, relativePath}]`, one entry per
 * known location, as the NPCs of a location do.
 */
class LocationPcSteps {
    private val pathSeparator = " › "

    @Cuando("consulto los PJs de la ubicación {string}")
    fun getPcsOfLocation(location: String) = world().get(pcsOfLocationPath(location) + "?includeContained=false")

    @Cuando("consulto los PJs de la ubicación {string} incluyendo las contenidas")
    fun getPcsOfLocationWithContained(location: String) =
        world().get(pcsOfLocationPath(location) + "?includeContained=true")

    @Entonces("la lista incluye al PJ {string} en la ubicación {string}")
    fun listHasPcAt(
        pc: String,
        location: String,
    ) = assertTrue(entries().any { matches(it, pc, location) }, "no '$pc' at '$location' in ${world().body}")

    @Entonces("la lista incluye al PJ {string} en la ubicación {string} con la ruta relativa {string}")
    fun listHasPcAtWithPath(
        pc: String,
        location: String,
        relativePath: String,
    ) {
        val entry = entries().firstOrNull { matches(it, pc, location) }
        assertNotNull(entry, "no entry for '$pc' at '$location' in ${world().body}")
        val actual = entry.getValue("relativePath").jsonArray.joinToString(pathSeparator) { ServerWorld.display(it) }
        assertEquals(relativePath, actual, "relative path of '$pc' at '$location'")
    }

    @Entonces("la lista no incluye al PJ {string}")
    fun listLacksPc(pc: String) {
        val listed = entries().map { ServerWorld.display(it.getValue("pc")) }
        assertTrue(pc !in listed, "'$pc' should not be listed in $listed")
    }

    /** Rows are written `<PJ> — <ubicación>`, in the order of the answer. */
    @Entonces("los PJs de la lista están, en este orden:")
    fun pcsInOrder(table: DataTable) {
        val actual =
            entries().map {
                ServerWorld.display(it.getValue("pc")) + " — " +
                    ServerWorld.display(it.getValue("location"))
            }
        assertEquals(table.asList(), actual, "PCs of the location, in order")
    }

    @Entonces("el PJ {string} figura como inactivo en la lista de la ubicación")
    fun pcListedInactive(pc: String) {
        val entry = entries().firstOrNull { ServerWorld.display(it.getValue("pc")) == pc }
        assertNotNull(entry, "no PC '$pc' in ${world().body}")
        val active =
            entry
                .getValue("pc")
                .jsonObject
                .getValue("active")
                .jsonPrimitive.content
        assertEquals("false", active, "'$pc' should be inactive in ${world().body}")
    }

    private fun pcsOfLocationPath(location: String): String =
        world().campaignPath("locations", world().entityId("location", location), "player-characters")

    private fun entries(): List<JsonObject> = (world().json as JsonArray).map { it.jsonObject }

    private fun matches(
        entry: JsonObject,
        pc: String,
        location: String,
    ) = ServerWorld.display(entry.getValue("pc")) == pc && ServerWorld.display(entry.getValue("location")) == location
}
