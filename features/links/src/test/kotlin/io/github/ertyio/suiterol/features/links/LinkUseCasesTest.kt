// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.Visibility
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.Uuid

class LinkUseCasesTest {
    private val world = World()

    @Test
    fun `adding a frequents link stores one game-master-only link`() {
        val elira = world.entities.npc("Elira")
        val port = world.entities.location("Puerto Gris")
        world.add(elira, port)
        val link = world.links.rows.single()
        assertEquals(LinkKind.FREQUENTS, link.kind)
        assertEquals(elira, link.source.id)
        assertEquals(EntityType.LOCATION, link.target.type)
        assertEquals(port, link.target.id)
        assertEquals(Visibility.GameMasterOnly, link.visibility)
    }

    @Test
    fun `adding or removing a frequents link tells the NPC changed, and only when something changed`() {
        val elira = world.entities.npc("Elira")
        val port = world.entities.location("Puerto Gris")
        world.add(elira, port)
        world.add(elira, port)
        assertEquals(listOf(elira), world.changed.npcs)
        world.remove(elira, port)
        world.remove(elira, port)
        assertEquals(listOf(elira, elira), world.changed.npcs)
    }

    @Test
    fun `adding it again does not duplicate it`() {
        val elira = world.entities.npc("Elira")
        val port = world.entities.location("Puerto Gris")
        world.add(elira, port)
        world.add(elira, port)
        assertEquals(1, world.links.rows.size)
    }

    @Test
    fun `an unknown NPC or location is refused and nothing is stored`() {
        val elira = world.entities.npc("Elira")
        val port = world.entities.location("Puerto Gris")
        assertFailsWith<EntityNotFound> { world.add(Uuid.random(), port) }
        assertFailsWith<EntityNotFound> { world.add(elira, Uuid.random()) }
        // An NPC id given as a location does not count either.
        assertFailsWith<EntityNotFound> { world.add(elira, elira) }
        assertEquals(emptyList(), world.links.rows)
    }

    @Test
    fun `removing deletes the link and removing again is harmless`() {
        val elira = world.entities.npc("Elira")
        val port = world.entities.location("Puerto Gris")
        world.add(elira, port)
        world.remove(elira, port)
        world.remove(elira, port)
        assertEquals(emptyList(), world.links.rows)
    }

    @Test
    fun `an NPC may frequent several locations, listed by name with their path`() {
        val elira = world.entities.npc("Elira")
        val port = world.entities.location("Puerto Gris")
        val inn = world.entities.location("La Sirena Varada", port)
        val bay = world.entities.location("Bahía del Faro")
        listOf(inn, port, bay).forEach { world.add(elira, it) }
        val found = world.frequented(elira)
        assertEquals(listOf("Bahía del Faro", "La Sirena Varada", "Puerto Gris"), found.map { it.location.name })
        assertEquals(listOf("Puerto Gris", "La Sirena Varada"), found[1].path.map { it.name })
    }

    @Test
    fun `frequented locations of an unknown NPC are refused`() {
        assertFailsWith<EntityNotFound> { world.frequented(Uuid.random()) }
    }

    @Test
    fun `NPCs of a location are those of that location only unless contained ones are requested`() {
        val port = world.entities.location("Puerto Gris")
        val inn = world.entities.location("La Sirena Varada", port)
        val cellar = world.entities.location("Bodega", inn)
        val bay = world.entities.location("Bahía del Faro")
        val elira = world.entities.npc("Elira").also { world.add(it, cellar) }
        val brunilda = world.entities.npc("Brunilda").also { world.add(it, port) }
        world.entities.npc("Tomás").also { world.add(it, bay) }

        assertEquals(listOf(brunilda), world.npcsOf(port, includeContained = false).map { it.npc.ref.id })

        val withContained = world.npcsOf(port, includeContained = true)
        assertEquals(listOf(brunilda, elira), withContained.map { it.npc.ref.id })
        assertEquals(emptyList(), withContained[0].relativePath)
        assertEquals(listOf("La Sirena Varada", "Bodega"), withContained[1].relativePath.map { it.name })
        assertEquals("Bodega", withContained[1].location.name)
    }

    @Test
    fun `an NPC appears once per contained location it frequents`() {
        val port = world.entities.location("Puerto Gris")
        val inn = world.entities.location("La Sirena Varada", port)
        val pier = world.entities.location("Muelle", port)
        val elira = world.entities.npc("Elira")
        world.add(elira, inn)
        world.add(elira, pier)
        val found = world.npcsOf(port, includeContained = true)
        assertEquals(listOf("La Sirena Varada", "Muelle"), found.map { it.location.name })
        val paths = found.map { entry -> entry.relativePath.map { it.name } }
        assertEquals(listOf(listOf("La Sirena Varada"), listOf("Muelle")), paths)
    }

    @Test
    fun `NPCs of an unknown location are refused`() {
        assertFailsWith<EntityNotFound> { world.npcsOf(Uuid.random(), includeContained = true) }
    }
}
