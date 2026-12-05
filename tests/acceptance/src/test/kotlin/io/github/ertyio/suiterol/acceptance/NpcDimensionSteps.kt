// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonNull
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Steps of `npc-dimensions.feature` (contracts: plan 005 §2.5, "Npc (changed)"). */
class NpcDimensionSteps {
    @Dado("que el PNJ {string} tiene la relación con la party {string}")
    fun givenPartyStance(
        npc: String,
        stance: String,
    ) {
        setPartyStance(npc, stance)
        assertEquals(200, world().status, "setup of the party stance failed: ${world().body}")
    }

    @Dado("que el PNJ {string} tiene el estado narrativo {string}")
    fun givenNarrativeStatus(
        npc: String,
        status: String,
    ) {
        setNarrativeStatus(npc, status)
        assertEquals(200, world().status, "setup of the narrative status failed: ${world().body}")
    }

    @Cuando("indico que el PNJ {string} tiene la relación con la party {string}")
    fun setPartyStance(
        npc: String,
        stance: String,
    ) = patchEntity(Kind.NPC, npc, jsonObject("partyStance" to Labels.partyStance(stance)))

    @Cuando("indico que el PNJ {string} tiene el estado narrativo {string}")
    fun setNarrativeStatus(
        npc: String,
        status: String,
    ) = patchEntity(Kind.NPC, npc, jsonObject("narrativeStatus" to Labels.narrativeStatus(status)))

    @Cuando("dejo sin indicar la relación con la party del PNJ {string}")
    fun clearPartyStance(npc: String) = patchEntity(Kind.NPC, npc, jsonObject("partyStance" to JsonNull))

    @Cuando("dejo sin indicar el estado narrativo del PNJ {string}")
    fun clearNarrativeStatus(npc: String) = patchEntity(Kind.NPC, npc, jsonObject("narrativeStatus" to JsonNull))

    /** A filter label is "Todos" (no filter), "Sin indicar" or a value of the dimension. */
    @Cuando("filtro los PNJs por relación con la party {string} y estado narrativo {string}")
    fun filterNpcs(
        stance: String,
        status: String,
    ) {
        val query =
            listOfNotNull(
                Labels.filter(stance, Labels::partyStance)?.let { "partyStance=$it" },
                Labels.filter(status, Labels::narrativeStatus)?.let { "narrativeStatus=$it" },
            ).joinToString("&")
        world().get(world().campaignPath("npcs") + if (query.isEmpty()) "" else "?$query")
    }

    @Cuando("filtro los PNJs por relación con la party {string}")
    fun filterByStance(stance: String) = filterNpcs(stance, "Todos")

    @Cuando("filtro los PNJs por estado narrativo {string}")
    fun filterByStatus(status: String) = filterNpcs("Todos", status)

    /** "Sin indicar" means the list entry carries no value. */
    @Entonces("en la lista, el PNJ {string} tiene la relación con la party {string} y el estado narrativo {string}")
    fun listEntryHas(
        npc: String,
        stance: String,
        status: String,
    ) {
        val entry = assertNotNull(responseEntries().firstOrNull { ServerWorld.display(it) == npc }, world().body)
        assertEquals(expected(stance, Labels::partyStance), entry.text("partyStance"), "party stance of '$npc'")
        assertEquals(expected(status, Labels::narrativeStatus), entry.text("narrativeStatus"), "status of '$npc'")
    }

    private fun expected(
        label: String,
        translate: (String) -> String,
    ): String? = if (label == Labels.UNSET) null else translate(label)
}
