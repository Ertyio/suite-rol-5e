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
    fun `entity types are NPC, LOCATION, PC and ORGANIZATION`() {
        assertEquals(
            listOf(EntityType.NPC, EntityType.LOCATION, EntityType.PC, EntityType.ORGANIZATION),
            EntityType.entries,
        )
    }

    @Test
    fun `refs are equal by type and id`() {
        assertEquals(EntityRef(EntityType.NPC, id), EntityRef(EntityType.NPC, id))
        assertNotEquals(EntityRef(EntityType.NPC, id), EntityRef(EntityType.LOCATION, id))
    }

    @Test
    fun `link kinds declare their source types and target type`() {
        assertEquals(setOf(EntityType.NPC), LinkKind.FREQUENTS.sourceTypes)
        assertEquals(EntityType.LOCATION, LinkKind.FREQUENTS.targetType)
        assertEquals(setOf(EntityType.NPC, EntityType.PC), LinkKind.MEMBER_OF.sourceTypes)
        assertEquals(EntityType.ORGANIZATION, LinkKind.MEMBER_OF.targetType)
        assertEquals(setOf(EntityType.ORGANIZATION), LinkKind.OPERATES_IN.sourceTypes)
        assertEquals(EntityType.LOCATION, LinkKind.OPERATES_IN.targetType)
        assertEquals(setOf(EntityType.NPC), LinkKind.ATTITUDE_TOWARDS.sourceTypes)
        assertEquals(EntityType.PC, LinkKind.ATTITUDE_TOWARDS.targetType)
    }

    @Test
    fun `admits checks both ends`() {
        assertTrue(LinkKind.FREQUENTS.admits(EntityType.NPC, EntityType.LOCATION))
        assertFalse(LinkKind.FREQUENTS.admits(EntityType.PC, EntityType.LOCATION))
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
            }
        assertNull(describer.summary(id))
        assertNull(describer.searchDocument(id))
        val runner =
            object : TransactionRunner {
                override fun <T> inTransaction(block: () -> T): T = block()
            }
        assertEquals(3, runner.inTransaction { runner.inTransaction { 3 } })
    }
}
