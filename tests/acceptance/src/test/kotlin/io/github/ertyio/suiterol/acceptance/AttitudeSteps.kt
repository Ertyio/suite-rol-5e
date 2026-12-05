// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonObject
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Steps of `attitudes.feature` (contracts: plan 005 §2.5, "Attitudes"). */
class AttitudeSteps {
    @Dado("que el PNJ {string} tiene la actitud {string} hacia el PJ {string}")
    fun givenAttitude(
        npc: String,
        attitude: String,
        pc: String,
    ) {
        putAttitude(npc, attitude, pc, null)
        assertEquals(200, world().status, "setup of the attitude failed: ${world().body}")
    }

    @Dado("que el PNJ {string} tiene la actitud {string} hacia el PJ {string} con la nota {string}")
    fun givenAttitudeWithNote(
        npc: String,
        attitude: String,
        pc: String,
        note: String,
    ) {
        putAttitude(npc, attitude, pc, note)
        assertEquals(200, world().status, "setup of the attitude failed: ${world().body}")
    }

    @Cuando("indico que el PNJ {string} tiene la actitud {string} hacia el PJ {string}")
    fun setAttitudeOf(
        npc: String,
        attitude: String,
        pc: String,
    ) = putAttitude(npc, attitude, pc, null)

    @Cuando("indico que el PNJ {string} tiene la actitud {string} hacia el PJ {string} con la nota {string}")
    fun setAttitudeWithNote(
        npc: String,
        attitude: String,
        pc: String,
        note: String,
    ) = putAttitude(npc, attitude, pc, note)

    @Cuando("indico una nota {string} del PNJ {string} hacia el PJ {string} sin actitud")
    fun setNoteWithoutAttitude(
        note: String,
        npc: String,
        pc: String,
    ) = world().put(attitudePath(npc, pc), jsonObject("note" to note))

    @Cuando(
        "indico que el PNJ {string} tiene la actitud {string} hacia el PJ {string} " +
            "con una nota de {int} caracteres",
    )
    fun setAttitudeWithLongNote(
        npc: String,
        attitude: String,
        pc: String,
        length: Int,
    ) = putAttitude(npc, attitude, pc, "n".repeat(length))

    @Cuando("indico que el PNJ {string} tiene la actitud {string} hacia un PJ desconocido")
    fun setAttitudeTowardsUnknownPc(
        npc: String,
        attitude: String,
    ) = world().put(
        world().campaignPath("npcs", world().entityId("npc", npc), "attitudes", randomId()),
        jsonObject("value" to Labels.attitude(attitude)),
    )

    @Cuando("dejo sin indicar la actitud del PNJ {string} hacia el PJ {string}")
    fun clearAttitude(
        npc: String,
        pc: String,
    ) = world().delete(attitudePath(npc, pc))

    @Cuando("consulto las actitudes del PNJ {string}")
    fun getNpcAttitudes(npc: String) =
        world().get(
            world().campaignPath("npcs", world().entityId("npc", npc), "attitudes"),
        )

    @Cuando("consulto las actitudes hacia el PJ {string}")
    fun getPcAttitudes(pc: String) =
        world().get(
            world().campaignPath("player-characters", world().entityId("pc", pc), "attitudes"),
        )

    @Entonces("la lista de actitudes incluye al PJ {string} con la actitud {string}")
    fun npcSideHas(
        pc: String,
        attitude: String,
    ) = assertEquals(Labels.attitude(attitude), entry("pc", pc).text("value"))

    @Entonces("la lista de actitudes incluye al PJ {string} con la actitud {string} y la nota {string}")
    fun npcSideHasWithNote(
        pc: String,
        attitude: String,
        note: String,
    ) {
        val found = entry("pc", pc)
        assertEquals(Labels.attitude(attitude), found.text("value"))
        assertEquals(note, found.text("note"))
    }

    @Entonces("la lista de actitudes incluye al PJ {string} con la actitud {string} y sin nota")
    fun npcSideHasWithoutNote(
        pc: String,
        attitude: String,
    ) {
        val found = entry("pc", pc)
        assertEquals(Labels.attitude(attitude), found.text("value"))
        assertEquals(null, found.text("note"), "note of ${world().body}")
    }

    @Entonces("la lista de actitudes no incluye al PJ {string}")
    fun npcSideLacks(pc: String) {
        val listed = responseEntries().map { ServerWorld.display(it.getValue("pc")) }
        assertFalse(pc in listed, "'$pc' should not be listed in $listed")
    }

    @Entonces("el PJ {string} de la lista de actitudes figura como inactivo")
    fun npcSideInactive(pc: String) =
        assertEquals("true", entry("pc", pc).getValue("pc").let { (it as JsonObject).getValue("inactive").toString() })

    @Entonces("el PJ {string} de la lista de actitudes no figura como inactivo")
    fun npcSideActive(pc: String) {
        val inactive = (entry("pc", pc).getValue("pc") as JsonObject)["inactive"]?.toString()
        assertTrue(inactive == null || inactive == "false", "'$pc' should not be inactive: ${world().body}")
    }

    @Entonces("la lista de actitudes incluye al PNJ {string} con la actitud {string}")
    fun pcSideHas(
        npc: String,
        attitude: String,
    ) = assertEquals(Labels.attitude(attitude), entry("npc", npc).text("value"))

    @Entonces("la lista de actitudes incluye al PNJ {string} con la actitud {string} y la nota {string}")
    fun pcSideHasWithNote(
        npc: String,
        attitude: String,
        note: String,
    ) {
        val found = entry("npc", npc)
        assertEquals(Labels.attitude(attitude), found.text("value"))
        assertEquals(note, found.text("note"))
    }

    @Entonces("la lista de actitudes no incluye al PNJ {string}")
    fun pcSideLacks(npc: String) {
        val listed = responseEntries().map { ServerWorld.display(it.getValue("npc")) }
        assertFalse(npc in listed, "'$npc' should not be listed in $listed")
    }

    @Entonces("los PNJs de la lista de actitudes están en este orden:")
    fun pcSideOrder(table: DataTable) {
        val listed = responseEntries().map { ServerWorld.display(it.getValue("npc")) }
        assertEquals(table.asList(), listed, "order of the attitudes")
    }

    private fun putAttitude(
        npc: String,
        attitude: String,
        pc: String,
        note: String?,
    ) = world().put(attitudePath(npc, pc), jsonObject("value" to Labels.attitude(attitude), "note" to note))

    private fun attitudePath(
        npc: String,
        pc: String,
    ) = world().campaignPath("npcs", world().entityId("npc", npc), "attitudes", world().entityId("pc", pc))

    private fun entry(
        field: String,
        key: String,
    ): JsonObject =
        assertNotNull(
            responseEntries().firstOrNull { ServerWorld.display(it.getValue(field)) == key },
            "no '$key' in ${world().body}",
        )
}
