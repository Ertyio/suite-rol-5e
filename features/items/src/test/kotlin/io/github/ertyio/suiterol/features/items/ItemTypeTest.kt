// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.items

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.ClassLabel
import io.github.ertyio.suiterol.core.entitygraph.ClassificationKind
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchTraits
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.items.application.ItemRepository
import io.github.ertyio.suiterol.features.items.application.ItemType
import io.github.ertyio.suiterol.features.items.application.RewriteItemText
import io.github.ertyio.suiterol.features.items.domain.Item
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class ItemTypeStore : ItemRepository {
    val rows = linkedMapOf<Uuid, Item>()

    override fun insert(item: Item) {
        rows[item.id] = item
    }

    override fun update(item: Item) {
        rows[item.id] = item
    }

    override fun find(id: Uuid): Item? = rows[id]

    override fun all(): List<Item> = rows.values.toList()

    override fun findByNameKey(key: NameKey): List<Item> = error("unused")

    override fun allTypes(): List<String> = error("unused")

    override fun delete(id: Uuid) = error("unused")

    override fun count(): Int = rows.size
}

private object DirectTransactions : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = block()
}

/** Spec 015 FR-001: what the rest of the system reads of the type `ITEM`. */
class ItemTypeTest {
    private val now = Instant.parse("2026-12-11T10:00:00Z")
    private val store = ItemTypeStore()
    private val indexed = mutableListOf<EntityRef>()
    private val rewriteText = RewriteItemText(store, { indexed += it.ref }, DirectTransactions)
    private val definition = ItemType(store) { rewriteText }

    private fun add(name: String): Item {
        val entity = Item(Uuid.generateV7(), name, null, "Lengua muerta", emptyList(), "Aún se habla", now, now)
        store.insert(entity)
        return entity
    }

    @Test
    fun `reads its own texts and no other`() {
        val entity = add("Uno")
        assertEquals("Lengua muerta", definition.texts.read(entity.id, MentionField.DESCRIPTION))
        assertEquals("Aún se habla", definition.texts.read(entity.id, MentionField.SECRET))
        for (field in MentionField.entries - setOf(MentionField.DESCRIPTION, MentionField.SECRET)) {
            assertNull(definition.texts.read(entity.id, field), "$field")
        }
        assertNull(definition.texts.read(Uuid.generateV7(), MentionField.DESCRIPTION))
    }

    @Test
    fun `rewrites a text through the use case, which reindexes the entity`() {
        val entity = add("Uno")
        for (field in listOf(MentionField.DESCRIPTION, MentionField.SECRET)) {
            definition.texts.rewrite(entity.id, field, "Nuevo $field")
            assertEquals("Nuevo $field", definition.texts.read(entity.id, field))
        }
        assertEquals(List(2) { EntityRef(EntityType.ITEM, entity.id) }, indexed)
        assertFailsWith<IllegalArgumentException> {
            definition.texts.rewrite(entity.id, MentionField.COMMON_KNOWLEDGE, "x")
        }
    }

    @Test
    fun `counts its entities and gives their references`() {
        assertEquals(0, definition.census.count())
        val ids = listOf(add("Uno").id, add("Dos").id)
        assertEquals(2, definition.census.count())
        assertEquals(ids.map { EntityRef(EntityType.ITEM, it) }, definition.census.refs())
    }

    @Test
    fun `declares its type, no part in the common knowledge and its search traits`() {
        assertEquals(EntityType.ITEM, definition.type)
        assertEquals(KnowledgeRole.NONE, definition.knowledgeRole)
        assertEquals(SearchTraits(), definition.searchTraits)
    }

    @Test
    fun `classifies by its types, one label per entity and type as written`() {
        val classification = assertNotNull(definition.classification)
        assertEquals(ClassificationKind.TYPE, classification.kind)
        assertEquals(emptyList(), classification.labels())

        fun add(
            name: String,
            types: List<String>,
        ): Uuid {
            val id = Uuid.generateV7()
            store.insert(Item(id, name, null, null, types, null, now, now))
            return id
        }
        val first = add("Uno", listOf("Puerto", "ciudad"))
        val second = add("Dos", listOf("puerto"))
        add("Tres", emptyList())
        assertEquals(
            listOf(
                ClassLabel(first, "Puerto", now),
                ClassLabel(first, "ciudad", now),
                ClassLabel(second, "puerto", now),
            ),
            classification.labels(),
        )
    }
}
