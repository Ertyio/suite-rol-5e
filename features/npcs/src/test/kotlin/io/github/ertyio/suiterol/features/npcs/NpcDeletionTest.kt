// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs

import io.github.ertyio.suiterol.features.npcs.application.DeleteNpc
import io.github.ertyio.suiterol.features.npcs.application.NpcDeletionImpact
import io.github.ertyio.suiterol.features.npcs.application.NpcDeletionLinks
import io.github.ertyio.suiterol.features.npcs.application.NpcDocumentRemover
import io.github.ertyio.suiterol.features.npcs.application.NpcLinkTies
import io.github.ertyio.suiterol.features.npcs.application.NpcNotFound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.Uuid

private class RecordingDeletionLinks : NpcDeletionLinks {
    val removed = mutableListOf<Uuid>()
    var ties = NpcLinkTies(1, 2, 3, 0, 4, 0, 5)

    override fun ties(entityId: Uuid): NpcLinkTies = ties

    override fun removeAll(entityId: Uuid) {
        removed += entityId
    }
}

class NpcDeletionTest {
    private val world = World()
    private val links = RecordingDeletionLinks()
    private val removedDocuments = mutableListOf<Uuid>()
    private val delete =
        DeleteNpc(world.repository, links, NpcDocumentRemover { removedDocuments += it }, world.transactions)
    private val impact = NpcDeletionImpact(world.repository, links)

    @Test
    fun `deleting removes the row, its links and its search document in one transaction`() {
        val id = world.add("Elira")
        val before = world.transactions.runs
        delete(id)
        assertEquals(emptyMap(), world.repository.rows)
        assertEquals(listOf(id), links.removed)
        assertEquals(listOf(id), removedDocuments)
        assertEquals(before + 1, world.transactions.runs)
    }

    @Test
    fun `deleting an unknown or already deleted NPC fails and changes nothing`() {
        val id = world.add("Elira")
        delete(id)
        assertFailsWith<NpcNotFound> { delete(id) }
        assertFailsWith<NpcNotFound> { delete(Uuid.random()) }
        assertEquals(listOf(id), links.removed)
    }

    @Test
    fun `the impact gives the name and the counts of the links and changes nothing`() {
        val id = world.add("Elira")
        val result = impact(id)
        assertEquals("Elira", result.name)
        assertEquals(links.ties, result.ties)
        assertEquals(emptyList(), links.removed)
        assertEquals(setOf(id), world.repository.rows.keys)
        assertFailsWith<NpcNotFound> { impact(Uuid.random()) }
    }
}
