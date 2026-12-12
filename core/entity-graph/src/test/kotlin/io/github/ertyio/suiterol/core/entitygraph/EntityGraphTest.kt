// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class EntityGraphTest {
    private val id = Uuid.random()

    @Test
    fun `entity types are NPC, LOCATION, PC, ORGANIZATION, INFORMATION, CHARACTER_CLASS, WORLD_CONCEPT and ITEM`() {
        assertEquals(
            listOf(
                EntityType.NPC,
                EntityType.LOCATION,
                EntityType.PC,
                EntityType.ORGANIZATION,
                EntityType.INFORMATION,
                EntityType.CHARACTER_CLASS,
                EntityType.WORLD_CONCEPT,
                EntityType.ITEM,
            ),
            EntityType.entries,
        )
    }

    @Test
    fun `refs are equal by type and id`() {
        assertEquals(EntityRef(EntityType.NPC, id), EntityRef(EntityType.NPC, id))
        assertNotEquals(EntityRef(EntityType.NPC, id), EntityRef(EntityType.LOCATION, id))
    }

    @Test
    fun `link kinds declare their source types and target types`() {
        assertEquals(setOf(EntityType.NPC, EntityType.PC), LinkKind.FREQUENTS.sourceTypes)
        assertEquals(setOf(EntityType.LOCATION), LinkKind.FREQUENTS.targetTypes)
        assertEquals(setOf(EntityType.NPC, EntityType.PC), LinkKind.MEMBER_OF.sourceTypes)
        assertEquals(setOf(EntityType.ORGANIZATION), LinkKind.MEMBER_OF.targetTypes)
        assertEquals(setOf(EntityType.ORGANIZATION), LinkKind.OPERATES_IN.sourceTypes)
        assertEquals(setOf(EntityType.LOCATION), LinkKind.OPERATES_IN.targetTypes)
        assertEquals(setOf(EntityType.NPC), LinkKind.ATTITUDE_TOWARDS.sourceTypes)
        assertEquals(setOf(EntityType.PC), LinkKind.ATTITUDE_TOWARDS.targetTypes)
    }

    @Test
    fun `ABOUT goes from information to the six world entities`() {
        assertEquals(setOf(EntityType.INFORMATION), LinkKind.ABOUT.sourceTypes)
        assertEquals(
            setOf(
                EntityType.PC,
                EntityType.NPC,
                EntityType.LOCATION,
                EntityType.ORGANIZATION,
                EntityType.CHARACTER_CLASS,
                EntityType.WORLD_CONCEPT,
                EntityType.ITEM,
            ),
            LinkKind.ABOUT.targetTypes,
        )
        for (target in EntityType.entries) {
            val expected = target != EntityType.INFORMATION
            assertEquals(expected, LinkKind.ABOUT.admits(EntityType.INFORMATION, target))
        }
        assertFalse(LinkKind.ABOUT.admits(EntityType.NPC, EntityType.LOCATION))
        assertFalse(LinkKind.FREQUENTS.admits(EntityType.INFORMATION, EntityType.LOCATION))
    }

    @Test
    fun `FREE_RELATION admits every type at both ends`() {
        assertEquals(EntityType.entries.toSet(), LinkKind.FREE_RELATION.sourceTypes)
        assertEquals(EntityType.entries.toSet(), LinkKind.FREE_RELATION.targetTypes)
        for (source in EntityType.entries) {
            for (target in EntityType.entries) {
                assertTrue(LinkKind.FREE_RELATION.admits(source, target))
            }
        }
    }

    @Test
    fun `admits checks both ends`() {
        assertTrue(LinkKind.FREQUENTS.admits(EntityType.NPC, EntityType.LOCATION))
        assertTrue(LinkKind.FREQUENTS.admits(EntityType.PC, EntityType.LOCATION))
        assertFalse(LinkKind.FREQUENTS.admits(EntityType.ORGANIZATION, EntityType.LOCATION))
        assertFalse(LinkKind.FREQUENTS.admits(EntityType.NPC, EntityType.ORGANIZATION))
        assertTrue(LinkKind.MEMBER_OF.admits(EntityType.NPC, EntityType.ORGANIZATION))
        assertTrue(LinkKind.MEMBER_OF.admits(EntityType.PC, EntityType.ORGANIZATION))
        assertFalse(LinkKind.MEMBER_OF.admits(EntityType.LOCATION, EntityType.ORGANIZATION))
        assertTrue(LinkKind.OPERATES_IN.admits(EntityType.ORGANIZATION, EntityType.LOCATION))
        assertFalse(LinkKind.OPERATES_IN.admits(EntityType.NPC, EntityType.LOCATION))
        assertTrue(LinkKind.ATTITUDE_TOWARDS.admits(EntityType.NPC, EntityType.PC))
        assertFalse(LinkKind.ATTITUDE_TOWARDS.admits(EntityType.PC, EntityType.NPC))
    }

    @Test
    fun `summary is active by default`() {
        assertFalse(EntitySummary(EntityRef(EntityType.PC, id), "Thorin").inactive)
    }

    @Test
    fun `summary is neither draft nor rumor by default`() {
        val summary = EntitySummary(EntityRef(EntityType.INFORMATION, id), "A clue")
        assertFalse(summary.draft)
        assertFalse(summary.rumor)
    }

    @Test
    fun `search field is plain text by default`() {
        assertFalse(SearchField("name", "Elira", false).markdown)
        assertTrue(SearchField("text", "**x**", false, markdown = true).markdown)
    }

    @Test
    fun `summary has no disambiguator by default`() {
        assertNull(EntitySummary(EntityRef(EntityType.NPC, id), "Elira").disambiguator)
    }

    @Test
    fun `search document keeps its fields in order`() {
        val ref = EntityRef(EntityType.NPC, id)
        val fields = listOf(SearchField("name", "Elira", false), SearchField("motivations", "x", true))
        val doc = SearchDocument(ref, fields)
        assertEquals(listOf("name", "motivations"), doc.fields.map { it.key })
        assertEquals(true, doc.fields[1].secret)
    }

    @Test
    fun `describer and runner can be implemented`() {
        val describer =
            object : EntityDescriber {
                override val type = EntityType.NPC

                override fun summary(id: Uuid): EntitySummary? = null

                override fun searchDocument(id: Uuid): SearchDocument? = null

                override val porting: PortableContributor = NoPorting
            }
        assertNull(describer.summary(id))
        assertNull(describer.searchDocument(id))
        val runner =
            object : TransactionRunner {
                override fun <T> inTransaction(block: () -> T): T = block()
            }
        assertEquals(3, runner.inTransaction { runner.inTransaction { 3 } })
    }

    @Test
    fun `MENTION goes from any entity type to any entity type`() {
        for (source in EntityType.entries) {
            for (target in EntityType.entries) {
                assertTrue(LinkKind.MENTION.admits(source, target))
            }
        }
    }

    @Test
    fun `HAS_CLASS goes from a PC or an NPC to a class`() {
        assertEquals(setOf(EntityType.PC, EntityType.NPC), LinkKind.HAS_CLASS.sourceTypes)
        assertEquals(setOf(EntityType.CHARACTER_CLASS), LinkKind.HAS_CLASS.targetTypes)
        assertTrue(LinkKind.HAS_CLASS.admits(EntityType.PC, EntityType.CHARACTER_CLASS))
        assertTrue(LinkKind.HAS_CLASS.admits(EntityType.NPC, EntityType.CHARACTER_CLASS))
        assertFalse(LinkKind.HAS_CLASS.admits(EntityType.ORGANIZATION, EntityType.CHARACTER_CLASS))
        assertFalse(LinkKind.HAS_CLASS.admits(EntityType.PC, EntityType.NPC))
    }

    @Test
    fun `SPECIALIZES goes from a class to a class and a concept is a free relation end`() {
        assertEquals(setOf(EntityType.CHARACTER_CLASS), LinkKind.SPECIALIZES.sourceTypes)
        assertEquals(setOf(EntityType.CHARACTER_CLASS), LinkKind.SPECIALIZES.targetTypes)
        assertFalse(LinkKind.SPECIALIZES.admits(EntityType.WORLD_CONCEPT, EntityType.CHARACTER_CLASS))
        assertTrue(LinkKind.MENTION.admits(EntityType.WORLD_CONCEPT, EntityType.NPC))
        assertTrue(LinkKind.FREE_RELATION.admits(EntityType.NPC, EntityType.WORLD_CONCEPT))
        assertFalse(LinkKind.MEMBER_OF.admits(EntityType.NPC, EntityType.WORLD_CONCEPT))
    }

    @Test
    fun `HOLDS goes from an NPC or a PC to an item and LOCATED_IN from an item to a location`() {
        assertEquals(setOf(EntityType.NPC, EntityType.PC), LinkKind.HOLDS.sourceTypes)
        assertEquals(setOf(EntityType.ITEM), LinkKind.HOLDS.targetTypes)
        assertEquals(setOf(EntityType.ITEM), LinkKind.LOCATED_IN.sourceTypes)
        assertEquals(setOf(EntityType.LOCATION), LinkKind.LOCATED_IN.targetTypes)
        assertTrue(LinkKind.HOLDS.admits(EntityType.PC, EntityType.ITEM))
        assertFalse(LinkKind.HOLDS.admits(EntityType.ITEM, EntityType.NPC))
        assertFalse(LinkKind.HOLDS.admits(EntityType.ORGANIZATION, EntityType.ITEM))
        assertTrue(LinkKind.LOCATED_IN.admits(EntityType.ITEM, EntityType.LOCATION))
        assertFalse(LinkKind.LOCATED_IN.admits(EntityType.NPC, EntityType.LOCATION))
        assertTrue(LinkKind.MENTION.admits(EntityType.ITEM, EntityType.NPC))
        assertTrue(LinkKind.FREE_RELATION.admits(EntityType.ITEM, EntityType.WORLD_CONCEPT))
    }

    @Test
    fun `summary has no update instant by default`() {
        assertNull(EntitySummary(EntityRef(EntityType.NPC, id), "Elira").updatedAt)
    }

    @Test
    fun `mention fields carry their stored value`() {
        assertEquals(
            listOf("description", "secret", "bonds", "text", "commonKnowledge"),
            MentionField.entries.map { it.stored },
        )
        assertEquals(MentionField.BONDS, MentionField.fromStored("bonds"))
        assertEquals(MentionField.COMMON_KNOWLEDGE, MentionField.fromStored("commonKnowledge"))
        assertNull(MentionField.fromStored("title"))
    }
}
