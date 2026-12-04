// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs

import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.features.npcs.application.DuplicateNpcName
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.Uuid

class CreateNpcAtLocationTest {
    private val world = World()
    private val location = Uuid.generateV7()

    @Test
    fun `creates the NPC and links it to the location in one transaction`() {
        val npc = world.createAtLocation(location, NewNpc("Elira"))
        assertEquals(listOf(npc.id to location), world.linker.links)
        assertEquals(npc, world.repository.find(npc.id))
    }

    @Test
    fun `an invalid or repeated NPC is not linked`() {
        world.add("Elira")
        assertFailsWith<DuplicateNpcName> { world.createAtLocation(location, NewNpc("elira")) }
        assertFailsWith<InvalidFields> { world.createAtLocation(location, NewNpc(" ")) }
        assertEquals(emptyList(), world.linker.links)
    }

    @Test
    fun `a failing link propagates its error`() {
        val failure = IllegalStateException("link failed")
        world.linker.failure = failure
        val thrown = assertFailsWith<IllegalStateException> { world.createAtLocation(location, NewNpc("Elira")) }
        assertEquals(failure, thrown)
        // Undoing the NPC is the job of the transaction; the real rollback is tested over SQLite.
    }
}
