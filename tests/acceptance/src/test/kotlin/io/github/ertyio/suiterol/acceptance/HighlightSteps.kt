// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Steps for the highlighted relations of a PC (contracts: plan 005 §2.5, "Highlights"). */
class HighlightSteps {
    @Dado("que la actitud del PNJ {string} está destacada en el PJ {string}")
    fun givenAttitudeHighlighted(
        npc: String,
        pc: String,
    ) {
        highlightAttitude(npc, pc)
        assertEquals(204, world().status, "setup of the highlight failed: ${world().body}")
    }

    @Dado("que la pertenencia a {string} está destacada en el PJ {string}")
    fun givenMembershipHighlighted(
        organization: String,
        pc: String,
    ) {
        highlightMembership(organization, pc)
        assertEquals(204, world().status, "setup of the highlight failed: ${world().body}")
    }

    @Cuando("destaco la actitud del PNJ {string} en el PJ {string}")
    fun highlightAttitude(
        npc: String,
        pc: String,
    ) = world().put(highlightPath(pc, attitudeLinkId(pc, npc)))

    @Cuando("destaco la pertenencia a {string} en el PJ {string}")
    fun highlightMembership(
        organization: String,
        pc: String,
    ) = world().put(highlightPath(pc, membershipLinkId(pc, organization)))

    @Cuando("quito el destacado de la actitud del PNJ {string} en el PJ {string}")
    fun unhighlightAttitude(
        npc: String,
        pc: String,
    ) = world().delete(highlightPath(pc, attitudeLinkId(pc, npc)))

    @Cuando("quito el destacado de la pertenencia a {string} en el PJ {string}")
    fun unhighlightMembership(
        organization: String,
        pc: String,
    ) = world().delete(highlightPath(pc, membershipLinkId(pc, organization)))

    /** The relation belongs to [otherPc], not to [pc]: it is not one of [pc]'s relations. */
    @Cuando("intento destacar en el PJ {string} la actitud del PNJ {string} hacia el PJ {string}")
    fun highlightForeignAttitude(
        pc: String,
        npc: String,
        otherPc: String,
    ) = world().put(highlightPath(pc, attitudeLinkId(otherPc, npc)))

    @Entonces("la actitud del PNJ {string} está destacada en el PJ {string}")
    fun attitudeIsHighlighted(
        npc: String,
        pc: String,
    ) = assertEquals(true, attitudeEntry(pc, npc).highlighted(), "highlight of the attitude of '$npc'")

    @Entonces("la actitud del PNJ {string} no está destacada en el PJ {string}")
    fun attitudeIsNotHighlighted(
        npc: String,
        pc: String,
    ) = assertEquals(false, attitudeEntry(pc, npc).highlighted(), "highlight of the attitude of '$npc'")

    @Entonces("la pertenencia a {string} está destacada en el PJ {string}")
    fun membershipIsHighlighted(
        organization: String,
        pc: String,
    ) = assertEquals(true, membershipEntry(pc, organization).highlighted(), "highlight of '$organization'")

    @Entonces("la pertenencia a {string} no está destacada en el PJ {string}")
    fun membershipIsNotHighlighted(
        organization: String,
        pc: String,
    ) = assertEquals(false, membershipEntry(pc, organization).highlighted(), "highlight of '$organization'")

    private fun JsonObject.highlighted(): Boolean = getValue("highlighted").jsonPrimitive.content.toBoolean()

    private fun highlightPath(
        pc: String,
        linkId: String,
    ) = world().campaignPath("player-characters", world().entityId("pc", pc), "highlights", linkId)

    private fun attitudeLinkId(
        pc: String,
        npc: String,
    ) = attitudeEntry(pc, npc).getValue("linkId").jsonPrimitive.content

    private fun membershipLinkId(
        pc: String,
        organization: String,
    ) = membershipEntry(pc, organization).getValue("linkId").jsonPrimitive.content

    /** Reads the PC's attitudes (it replaces the last response; the caller's own request comes after). */
    private fun attitudeEntry(
        pc: String,
        npc: String,
    ): JsonObject {
        world().get(world().campaignPath("player-characters", world().entityId("pc", pc), "attitudes"))
        return assertNotNull(
            responseEntries().firstOrNull { ServerWorld.display(it.getValue("npc")) == npc },
            "no attitude of '$npc' towards '$pc': ${world().body}",
        )
    }

    private fun membershipEntry(
        pc: String,
        organization: String,
    ): JsonObject {
        world().get(world().campaignPath("player-characters", world().entityId("pc", pc), "organizations"))
        return assertNotNull(
            responseEntries().firstOrNull { ServerWorld.display(it.getValue("organization")) == organization },
            "no membership of '$pc' in '$organization': ${world().body}",
        )
    }
}
