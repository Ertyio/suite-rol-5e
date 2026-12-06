// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations

import io.github.ertyio.suiterol.features.locations.application.ContainedChoiceRequired
import io.github.ertyio.suiterol.features.locations.application.ContainedMode
import io.github.ertyio.suiterol.features.locations.application.DeleteLocation
import io.github.ertyio.suiterol.features.locations.application.LocationDeletionImpact
import io.github.ertyio.suiterol.features.locations.application.LocationDeletionLinks
import io.github.ertyio.suiterol.features.locations.application.LocationDocumentRemover
import io.github.ertyio.suiterol.features.locations.application.LocationLinkTies
import io.github.ertyio.suiterol.features.locations.application.LocationNotFound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.Uuid

private class RecordingDeletionLinks : LocationDeletionLinks {
    val removed = mutableListOf<Uuid>()
    val frequents = mutableMapOf<Uuid, Int>()

    override fun ties(entityId: Uuid) = LocationLinkTies(0, 0, frequents[entityId] ?: 0, 0, 0, 0, 1)

    override fun removeAll(entityId: Uuid) {
        removed += entityId
    }
}

class LocationDeletionTest {
    private val world = World()
    private val links = RecordingDeletionLinks()
    private val documents = mutableListOf<Uuid>()
    private val delete =
        DeleteLocation(
            world.repository,
            links,
            world.knowledge,
            LocationDocumentRemover { documents += it },
            world.renamedOrMoved,
            world.transactions,
        )
    private val impact = LocationDeletionImpact(world.repository, links, world.knowledge)

    // Costa Rota > Puerto Gris > (Muelle > Almacen, Faro)
    private val coast = world.add("Costa Rota")
    private val port = world.add("Puerto Gris", parent = coast)
    private val pier = world.add("Muelle", parent = port)
    private val lighthouse = world.add("Faro", parent = port)
    private val warehouse = world.add("Almacen", parent = pier)

    @Test
    fun `a leaf is deleted with its links and its search document without a choice`() {
        delete(warehouse)
        assertEquals(setOf(coast, port, pier, lighthouse), world.repository.rows.keys)
        assertEquals(listOf(warehouse), links.removed)
        assertEquals(listOf(warehouse), documents)
    }

    @Test
    fun `a location with locations inside needs a choice and nothing changes without it`() {
        val failure = assertFailsWith<ContainedChoiceRequired> { delete(port) }
        assertEquals(3, failure.contained)
        assertEquals(5, world.repository.rows.size)
        assertEquals(emptyList(), links.removed)
    }

    @Test
    fun `moving up gives the children the parent of the deleted location and reindexes them`() {
        delete(port, ContainedMode.MOVE_UP)
        assertEquals(setOf(coast, pier, lighthouse, warehouse), world.repository.rows.keys)
        assertEquals(
            coast,
            world.repository.rows
                .getValue(pier)
                .parentId,
        )
        assertEquals(
            coast,
            world.repository.rows
                .getValue(lighthouse)
                .parentId,
        )
        assertEquals(
            pier,
            world.repository.rows
                .getValue(warehouse)
                .parentId,
        )
        assertEquals(setOf(pier, lighthouse), world.renamedOrMoved.ids.toSet())
        assertEquals(listOf(port), links.removed)
        assertEquals(listOf(port), documents)
    }

    @Test
    fun `moving up from the root leaves the children at the root`() {
        delete(coast, ContainedMode.MOVE_UP)
        assertEquals(
            null,
            world.repository.rows
                .getValue(port)
                .parentId,
        )
    }

    @Test
    fun `deleting with the contained ones removes the three levels deepest first`() {
        delete(port, ContainedMode.DELETE)
        assertEquals(setOf(coast), world.repository.rows.keys)
        assertEquals(port, links.removed.last())
        assertEquals(warehouse, links.removed.first())
        assertEquals(setOf(port, pier, lighthouse, warehouse), links.removed.toSet())
        assertEquals(links.removed, documents)
        assertEquals(emptyList(), world.renamedOrMoved.ids)
    }

    @Test
    fun `every deleted location freezes its last name in its copies and the impact counts the copies kept`() {
        world.knowledge.copies[port] = 2
        world.knowledge.copies[warehouse] = 1
        assertEquals(2, impact(port, ContainedMode.MOVE_UP).copiesKept)
        assertEquals(3, impact(port, ContainedMode.DELETE).copiesKept)
        delete(port, ContainedMode.DELETE)
        assertEquals(
            listOf(warehouse to "Almacen", pier to "Muelle", lighthouse to "Faro", port to "Puerto Gris").toSet(),
            world.knowledge.removed.toSet(),
        )
        assertEquals(port to "Puerto Gris", world.knowledge.removed.last())
    }

    @Test
    fun `deleting an unknown location fails`() {
        assertFailsWith<LocationNotFound> { delete(Uuid.random()) }
        assertFailsWith<LocationNotFound> { impact(Uuid.random()) }
    }

    @Test
    fun `the impact counts every location below in both modes and sums the links only when deleting them`() {
        links.frequents[port] = 1
        links.frequents[pier] = 1
        links.frequents[warehouse] = 3
        val up = impact(port, ContainedMode.MOVE_UP)
        assertEquals(3, up.contained)
        assertEquals(1, up.ties.frequents)
        assertEquals(1, up.ties.mentionedIn)
        val all = impact(port, ContainedMode.DELETE)
        assertEquals(3, all.contained)
        assertEquals(5, all.ties.frequents)
        assertEquals(4, all.ties.mentionedIn)
        assertEquals("Puerto Gris", all.name)
        assertEquals(1, impact(port).ties.frequents)
        assertEquals(0, impact(warehouse).contained)
        assertEquals(5, world.repository.rows.size)
    }
}
