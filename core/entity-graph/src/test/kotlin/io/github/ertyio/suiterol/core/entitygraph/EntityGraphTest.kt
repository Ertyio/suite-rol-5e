// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.uuid.Uuid

class EntityGraphTest {
    private val id = Uuid.random()

    @Test
    fun `entity types are NPC and LOCATION`() {
        assertEquals(listOf(EntityType.NPC, EntityType.LOCATION), EntityType.entries)
    }

    @Test
    fun `refs are equal by type and id`() {
        assertEquals(EntityRef(EntityType.NPC, id), EntityRef(EntityType.NPC, id))
        assertNotEquals(EntityRef(EntityType.NPC, id), EntityRef(EntityType.LOCATION, id))
    }

    @Test
    fun `frequents links an NPC to a location`() {
        assertEquals(listOf(LinkKind.FREQUENTS), LinkKind.entries)
        assertEquals(EntityType.NPC, LinkKind.FREQUENTS.sourceType)
        assertEquals(EntityType.LOCATION, LinkKind.FREQUENTS.targetType)
    }

    @Test
    fun `visibility defaults to game master only`() {
        assertSame(Visibility.GameMasterOnly, Visibility.DEFAULT)
    }

    @Test
    fun `characters visibility compares by refs`() {
        val ref = EntityRef(EntityType.NPC, id)
        assertEquals(Visibility.Characters(setOf(ref)), Visibility.Characters(setOf(ref)))
        assertNotEquals<Visibility>(Visibility.Party, Visibility.GameMasterOnly)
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
