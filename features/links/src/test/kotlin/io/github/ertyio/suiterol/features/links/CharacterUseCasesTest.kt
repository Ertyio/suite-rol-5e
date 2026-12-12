// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.Uuid

private fun pc(id: Uuid) = EntityRef(EntityType.PC, id)

private fun npc(id: Uuid) = EntityRef(EntityType.NPC, id)

/** Spec 008 FR-002, FR-006, FR-007, FR-012, FR-013: classes of characters and the locations a PC knows. */
class CharacterUseCasesTest {
    private val world = World()

    @Test
    fun `a PC and an NPC have a class once, and holders and classes list them alphabetically`() {
        val rogue = world.entities.characterClass("Pícaro")
        val borin = world.entities.pc("Borin")
        val elira = world.entities.npc("Elira")
        world.setClass(npc(elira), rogue)
        world.setClass(pc(borin), rogue)
        world.setClass(pc(borin), rogue)
        assertEquals(2, world.links.rows.size)
        assertEquals(listOf("Borin", "Elira"), world.classHolders(rogue).map { it.name })
        assertEquals(listOf(EntityType.PC, EntityType.NPC), world.classHolders(rogue).map { it.ref.type })
        assertEquals(listOf("Pícaro"), world.classesOf(pc(borin)).map { it.name })
    }

    @Test
    fun `lists the class names of every character of one type in one pass`() {
        val rogue = world.entities.characterClass("Pícaro")
        val smith = world.entities.characterClass("Herrero")
        val borin = world.entities.pc("Borin")
        val elira = world.entities.npc("Elira")
        world.setClass(npc(elira), rogue)
        world.setClass(npc(elira), smith)
        world.setClass(pc(borin), rogue)
        assertEquals(setOf(elira to "Pícaro", elira to "Herrero"), world.classNames(EntityType.NPC).toSet())
        assertEquals(listOf(borin to "Pícaro"), world.classNames(EntityType.PC))
        assertFailsWith<IllegalArgumentException> { world.classNames(EntityType.LOCATION) }
    }

    @Test
    fun `an unknown character or class is refused and nothing is stored`() {
        val rogue = world.entities.characterClass("Pícaro")
        val borin = world.entities.pc("Borin")
        assertFailsWith<EntityNotFound> { world.setClass(pc(Uuid.random()), rogue) }
        assertFailsWith<EntityNotFound> { world.setClass(pc(borin), Uuid.random()) }
        // A PC id given as an NPC does not count.
        assertFailsWith<EntityNotFound> { world.setClass(npc(borin), rogue) }
        assertFailsWith<EntityNotFound> { world.classesOf(npc(borin)) }
        assertFailsWith<EntityNotFound> { world.classHolders(Uuid.random()) }
        assertEquals(emptyList(), world.links.rows)
    }

    @Test
    fun `removing a class only removes the link`() {
        val rogue = world.entities.characterClass("Pícaro")
        val borin = world.entities.pc("Borin")
        world.setClass(pc(borin), rogue)
        world.unsetClass(pc(borin), rogue)
        world.unsetClass(pc(borin), rogue)
        assertEquals(emptyList(), world.classesOf(pc(borin)))
        assertEquals("Pícaro", world.entities.summary(EntityRef(EntityType.CHARACTER_CLASS, rogue))?.name)
    }

    @Test
    fun `a PC knows a location once, with its path, and the PC is told on each real change`() {
        val mira = world.entities.pc("Mira")
        val port = world.entities.location("Puerto Gris")
        val bay = world.entities.location("Bahía del Faro", parent = port)
        world.addPcFrequents(mira, bay)
        world.addPcFrequents(mira, port)
        world.addPcFrequents(mira, port)
        assertEquals(listOf("Bahía del Faro", "Puerto Gris"), world.pcFrequents(mira).map { it.location.name })
        assertEquals(
            listOf("Puerto Gris", "Bahía del Faro"),
            world
                .pcFrequents(mira)
                .first()
                .path
                .map { it.name },
        )
        assertEquals(listOf(mira, mira), world.changed.npcs)
        world.removePcFrequents(mira, port)
        world.removePcFrequents(mira, port)
        assertEquals(listOf("Bahía del Faro"), world.pcFrequents(mira).map { it.location.name })
        assertEquals(3, world.changed.npcs.size)
    }

    @Test
    fun `an unknown PC or location is refused, and an NPC is not a PC`() {
        val mira = world.entities.pc("Mira")
        val elira = world.entities.npc("Elira")
        val port = world.entities.location("Puerto Gris")
        assertFailsWith<EntityNotFound> { world.addPcFrequents(Uuid.random(), port) }
        assertFailsWith<EntityNotFound> { world.addPcFrequents(mira, Uuid.random()) }
        assertFailsWith<EntityNotFound> { world.addPcFrequents(elira, port) }
        assertFailsWith<EntityNotFound> { world.pcFrequents(elira) }
        assertEquals(emptyList(), world.links.rows)
    }

    @Test
    fun `the NPCs of a location leave out the PCs that know it, which have their own list`() {
        val mira = world.entities.pc("Mira")
        val elira = world.entities.npc("Elira")
        val port = world.entities.location("Puerto Gris")
        val bay = world.entities.location("Bahía del Faro", parent = port)
        world.addPcFrequents(mira, bay)
        world.add(elira, port)
        assertEquals(listOf("Elira"), world.npcsOf(port, includeContained = true).map { it.npc.name })
        assertEquals(listOf("Mira"), world.pcsOfLocation(port).map { it.name })
    }

    @Test
    fun `the PCs of a location are those that know it, plus those of contained locations on request`() {
        val port = world.entities.location("Puerto Gris")
        val inn = world.entities.location("La Sirena Varada", port)
        val cellar = world.entities.location("Bodega", inn)
        val bay = world.entities.location("Bahía del Faro")
        val mira = world.entities.pc("Mira")
        val borin = world.entities.pc("Borin", inactive = true)
        val elira = world.entities.npc("Elira")
        world.addPcFrequents(mira, cellar)
        world.addPcFrequents(borin, port)
        world.addPcFrequents(mira, bay)
        world.add(elira, port)

        assertEquals(listOf("Borin"), world.pcsAt(port, includeContained = false).map { it.pc.name })
        assertEquals(
            true,
            world
                .pcsAt(port, includeContained = false)
                .single()
                .pc.inactive,
        )

        val found = world.pcsAt(port, includeContained = true)
        assertEquals(listOf("Borin", "Mira"), found.map { it.pc.name })
        assertEquals(emptyList(), found[0].relativePath)
        assertEquals("Bodega", found[1].location.name)
        assertEquals(listOf("La Sirena Varada", "Bodega"), found[1].relativePath.map { it.name })
    }

    @Test
    fun `a PC appears once per contained location it knows, ordered by relative path`() {
        val port = world.entities.location("Puerto Gris")
        val inn = world.entities.location("La Sirena Varada", port)
        val pier = world.entities.location("Muelle", port)
        val mira = world.entities.pc("Mira")
        world.addPcFrequents(mira, pier)
        world.addPcFrequents(mira, inn)
        val found = world.pcsAt(port, includeContained = true)
        assertEquals(listOf("La Sirena Varada", "Muelle"), found.map { it.location.name })
    }

    @Test
    fun `the PCs of an unknown location are refused`() {
        assertFailsWith<EntityNotFound> { world.pcsAt(Uuid.random(), includeContained = true) }
    }

    @Test
    fun `knowledge sources gather organizations, known locations and classes in link order`() {
        val mira = world.entities.pc("Mira")
        val guild = world.entities.organization("Gremio")
        val cult = world.entities.organization("Culto")
        val port = world.entities.location("Puerto Gris")
        val rogue = world.entities.characterClass("Pícaro")
        world.addMember(guild, mira)
        world.addMember(cult, mira)
        world.addPcFrequents(mira, port)
        world.setClass(pc(mira), rogue)
        val sources = world.knowledgeSources(mira)
        assertEquals(listOf(guild, cult), sources.organizations)
        assertEquals(listOf(port), sources.locations)
        assertEquals(listOf(rogue), sources.classes)
        assertEquals(emptyList(), world.knowledgeSources(Uuid.random()).classes)
    }

    @Test
    fun `deleting a class removes its links and tells nobody to reindex`() {
        val rogue = world.entities.characterClass("Pícaro")
        val borin = world.entities.pc("Borin")
        world.setClass(pc(borin), rogue)
        assertEquals(1, world.linkCounts(EntityRef(EntityType.CHARACTER_CLASS, rogue)).roles)
        world.removeEntityLinks(EntityRef(EntityType.CHARACTER_CLASS, rogue))
        assertEquals(emptyList(), world.links.rows.filter { it.kind == LinkKind.HAS_CLASS })
        assertEquals(emptyList(), world.changed.npcs)
    }

    @Test
    fun `deleting a location tells the PCs that knew it`() {
        val mira = world.entities.pc("Mira")
        val port = world.entities.location("Puerto Gris")
        world.addPcFrequents(mira, port)
        world.changed.npcs.clear()
        world.removeEntityLinks(EntityRef(EntityType.LOCATION, port))
        assertEquals(listOf(mira), world.changed.npcs)
    }
}
