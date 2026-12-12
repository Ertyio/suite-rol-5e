// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.information

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchTraits
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.information.application.InfoItemRepository
import io.github.ertyio.suiterol.features.information.application.InfoItemType
import io.github.ertyio.suiterol.features.information.application.InfoSearchIndexer
import io.github.ertyio.suiterol.features.information.application.PlainText
import io.github.ertyio.suiterol.features.information.application.RewriteInfoText
import io.github.ertyio.suiterol.features.information.domain.InfoItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class InfoItemTypeStore : InfoItemRepository {
    val rows = linkedMapOf<Uuid, InfoItem>()

    override fun insert(item: InfoItem) {
        rows[item.id] = item
    }

    override fun update(item: InfoItem) {
        rows[item.id] = item
    }

    override fun find(id: Uuid): InfoItem? = rows[id]

    override fun all(
        draft: Boolean?,
        rumor: Boolean?,
    ): List<InfoItem> = rows.values.filter { draft == null && rumor == null }

    override fun delete(id: Uuid) = error("unused")

    override fun count(): Int = rows.size
}

private object DirectTransactions : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = block()
}

private object SameText : PlainText {
    override fun convert(markdown: String): String = markdown

    override fun emphasis(markdown: String): String = ""
}

/** Spec 015 FR-001: what the rest of the system reads of the type `INFORMATION`. */
class InfoItemTypeTest {
    private val now = Instant.parse("2026-12-11T10:00:00Z")
    private val store = InfoItemTypeStore()
    private val indexed = mutableListOf<EntityRef>()
    private val index =
        object : InfoSearchIndexer {
            override fun index(document: SearchDocument) {
                indexed += document.ref
            }

            override fun remove(ref: EntityRef) = error("unused")
        }
    private val rewriteText = RewriteInfoText(store, index, SameText, {}, DirectTransactions)
    private val definition = InfoItemType(store, SameText) { rewriteText }

    private fun add(name: String): InfoItem {
        val entity = InfoItem(Uuid.generateV7(), name, "Un rumor", false, false, now, now)
        store.insert(entity)
        return entity
    }

    @Test
    fun `reads its own texts and no other`() {
        val entity = add("Uno")
        assertEquals("Un rumor", definition.texts.read(entity.id, MentionField.TEXT))
        for (field in MentionField.entries - setOf(MentionField.TEXT)) {
            assertNull(definition.texts.read(entity.id, field), "$field")
        }
        assertNull(definition.texts.read(Uuid.generateV7(), MentionField.TEXT))
    }

    @Test
    fun `rewrites a text through the use case, which reindexes the entity`() {
        val entity = add("Uno")
        for (field in listOf(MentionField.TEXT)) {
            definition.texts.rewrite(entity.id, field, "Nuevo $field")
            assertEquals("Nuevo $field", definition.texts.read(entity.id, field))
        }
        assertEquals(List(1) { EntityRef(EntityType.INFORMATION, entity.id) }, indexed)
        assertFailsWith<IllegalArgumentException> {
            definition.texts.rewrite(entity.id, MentionField.COMMON_KNOWLEDGE, "x")
        }
    }

    @Test
    fun `counts its entities and gives their references`() {
        assertEquals(0, definition.census.count())
        val ids = listOf(add("Uno").id, add("Dos").id)
        assertEquals(2, definition.census.count())
        assertEquals(ids.map { EntityRef(EntityType.INFORMATION, it) }, definition.census.refs())
    }

    @Test
    fun `declares its type, its part in the common knowledge and its search traits`() {
        assertEquals(EntityType.INFORMATION, definition.type)
        assertEquals(KnowledgeRole.NONE, definition.knowledgeRole)
        assertEquals(SearchTraits(weakFields = setOf("text"), namedBySummary = true), definition.searchTraits)
    }
}
