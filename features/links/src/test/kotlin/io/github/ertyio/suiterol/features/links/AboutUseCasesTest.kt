// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.application.AboutTargetNotFound
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class AboutUseCasesTest {
    private val world = World()
    private val entities = world.entities

    @Test
    fun `an item is about each of the four entity types and linking twice stores one link`() {
        val item = entities.information("Rumor")
        val targets =
            listOf(entities.npc("Elira"), entities.pc("Kael"), entities.location("Puerto"), entities.organization("G"))
        targets.forEach { assertTrue(world.addAbout(item, it)) }
        assertFalse(world.addAbout(item, targets.first()))
        assertEquals(4, world.links.rows.size)
        assertTrue(world.links.rows.all { it.kind == LinkKind.ABOUT && it.source.type == EntityType.INFORMATION })
        assertEquals(
            listOf(EntityType.NPC, EntityType.PC, EntityType.LOCATION, EntityType.ORGANIZATION),
            world.links.rows.map { it.target.type },
        )
    }

    @Test
    fun `an unknown item or an entity that is not one of the four types is refused and nothing is stored`() {
        val item = entities.information("Rumor")
        val other = entities.information("Otra")
        assertFailsWith<EntityNotFound> { world.addAbout(Uuid.random(), entities.npc("Elira")) }
        assertFailsWith<AboutTargetNotFound> { world.addAbout(item, Uuid.random()) }
        assertFailsWith<AboutTargetNotFound> { world.addAbout(item, other) }
        assertEquals(emptyList(), world.links.rows)
    }

    @Test
    fun `removing a link that does not exist changes nothing and removing one reports it`() {
        val item = entities.information("Rumor")
        val elira = entities.npc("Elira")
        assertFalse(world.removeAbout(item, elira))
        world.addAbout(item, elira)
        assertTrue(world.removeAbout(item, elira))
        assertEquals(emptyList(), world.links.rows)
    }

    @Test
    fun `targets are listed per item in link order and sources by entity`() {
        val first = entities.information("Uno")
        val second = entities.information("Dos")
        val alone = entities.information("Tres")
        val elira = entities.npc("Elira")
        val puerto = entities.location("Puerto")
        world.addAbout(first, puerto)
        world.addAbout(first, elira)
        world.addAbout(second, elira)
        val targets = world.aboutTargets(listOf(first, second, alone))
        assertEquals(listOf("Puerto", "Elira"), targets.getValue(first).map { it.name })
        assertEquals(listOf("Elira"), targets.getValue(second).map { it.name })
        assertFalse(alone in targets)
        assertEquals(setOf(first, second), world.aboutSources(elira))
        assertEquals(emptyMap(), world.aboutTargets(emptyList()))
    }

    @Test
    fun `removing every link of an item keeps those of other items`() {
        val first = entities.information("Uno")
        val second = entities.information("Dos")
        val elira = entities.npc("Elira")
        world.addAbout(first, elira)
        world.addAbout(second, elira)
        world.removeAllAbout(first)
        assertEquals(setOf(second), world.aboutSources(elira))
    }
}
