// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Steps of `frequents.feature` (contracts: plan 004 §2.6). */
class FrequentsSteps {
    private val pathSeparator = " › "

    @Dado("que el PNJ {string} frecuenta la ubicación {string}")
    fun npcFrequentsGiven(
        npc: String,
        location: String,
    ) {
        addFrequents(npc, location)
        assertEquals(204, world().status, "setup of the frequents link failed: ${world().body}")
    }

    @Cuando("indico que el PNJ {string} frecuenta la ubicación {string}")
    fun npcFrequents(
        npc: String,
        location: String,
    ) = addFrequents(npc, location)

    @Cuando("quito la ubicación {string} al PNJ {string}")
    fun removeFrequents(
        location: String,
        npc: String,
    ) = world().delete(frequentsPath(npc, location))

    @Cuando("indico que un PNJ desconocido frecuenta la ubicación {string}")
    fun unknownNpcFrequents(location: String) {
        val locationId = world().entityId("location", location)
        world().put(world().campaignPath("npcs", randomId(), "frequented-locations", locationId))
    }

    @Cuando("indico que el PNJ {string} frecuenta una ubicación desconocida")
    fun npcFrequentsUnknown(npc: String) {
        val npcId = world().entityId("npc", npc)
        world().put(world().campaignPath("npcs", npcId, "frequented-locations", randomId()))
    }

    @Cuando("consulto las ubicaciones que frecuenta el PNJ {string}")
    fun getFrequented(npc: String) {
        val npcId = world().entityId("npc", npc)
        world().get(world().campaignPath("npcs", npcId, "frequented-locations"))
    }

    @Cuando("consulto los PNJs de la ubicación {string}")
    fun getNpcsOfLocation(location: String) = world().get(npcsOfLocationPath(location) + "?includeContained=false")

    @Cuando("consulto los PNJs de la ubicación {string} incluyendo las contenidas")
    fun getNpcsOfLocationWithContained(location: String) {
        world().get(npcsOfLocationPath(location) + "?includeContained=true")
    }

    @Cuando("creo el PNJ {string} desde la ubicación {string}")
    fun createNpcFromLocation(
        npc: String,
        location: String,
    ) = createEntity(Kind.NPC, jsonObject("name" to npc), npcsOfLocationPath(location))

    @Cuando("creo el PNJ {string} con el distintivo {string} desde la ubicación {string}")
    fun createNpcWithDisambiguatorFromLocation(
        npc: String,
        disambiguator: String,
        location: String,
    ) = createEntity(
        Kind.NPC,
        jsonObject("name" to npc, "disambiguator" to disambiguator),
        npcsOfLocationPath(location),
    )

    @Cuando("creo un PNJ sin nombre desde la ubicación {string}")
    fun createNamelessNpcFromLocation(location: String) {
        createEntity(Kind.NPC, jsonObject("name" to " "), npcsOfLocationPath(location))
    }

    @Cuando("creo el PNJ {string} desde una ubicación desconocida")
    fun createNpcFromUnknownLocation(npc: String) =
        createEntity(Kind.NPC, jsonObject("name" to npc), world().campaignPath("locations", randomId(), "npcs"))

    @Entonces("la lista incluye al PNJ {string} en la ubicación {string}")
    fun listHasNpcAt(
        npc: String,
        location: String,
    ) = assertTrue(entries().any { matches(it, npc, location) }, "no '$npc' at '$location' in ${world().body}")

    @Entonces("la lista incluye al PNJ {string} en la ubicación {string} con la ruta relativa {string}")
    fun listHasNpcAtWithPath(
        npc: String,
        location: String,
        relativePath: String,
    ) {
        val entry = entries().firstOrNull { matches(it, npc, location) }
        assertTrue(entry != null, "no entry for '$npc' at '$location' in ${world().body}")
        val actual = entry.getValue("relativePath").jsonArray.joinToString(pathSeparator) { ServerWorld.display(it) }
        assertEquals(relativePath, actual, "relative path of '$npc' at '$location'")
    }

    @Entonces("la lista no incluye al PNJ {string}")
    fun listLacksNpc(npc: String) {
        val listed = entries().map { ServerWorld.display(it.getValue("npc")) }
        assertTrue(npc !in listed, "'$npc' should not be listed in $listed")
    }

    @Entonces("la lista de ubicaciones del PNJ incluye {string} con la ruta {string}")
    fun frequentedHasLocation(
        location: String,
        path: String,
    ) {
        val entry = entries().firstOrNull { ServerWorld.display(it.getValue("location")) == location }
        assertTrue(entry != null, "no location '$location' in ${world().body}")
        assertEquals(path, entry.getValue("path").jsonArray.joinToString(pathSeparator) { ServerWorld.display(it) })
    }

    @Entonces("la lista de ubicaciones del PNJ no incluye {string}")
    fun frequentedLacksLocation(location: String) {
        val listed = entries().map { ServerWorld.display(it.getValue("location")) }
        assertTrue(location !in listed, "'$location' should not be listed in $listed")
    }

    private fun addFrequents(
        npc: String,
        location: String,
    ) = world().put(frequentsPath(npc, location))

    private fun frequentsPath(
        npc: String,
        location: String,
    ): String {
        val npcId = world().entityId("npc", npc)
        return world().campaignPath("npcs", npcId, "frequented-locations", world().entityId("location", location))
    }

    private fun npcsOfLocationPath(location: String): String {
        val locationId = world().entityId("location", location)
        return world().campaignPath("locations", locationId, "npcs")
    }

    private fun randomId() =
        java.util.UUID
            .randomUUID()
            .toString()

    private fun entries(): List<JsonObject> = (world().json as JsonArray).map { it.jsonObject }

    private fun matches(
        entry: JsonObject,
        npc: String,
        location: String,
    ) = entry["npc"]?.let { ServerWorld.display(it) } == npc &&
        ServerWorld.display(entry.getValue("location")) == location
}
