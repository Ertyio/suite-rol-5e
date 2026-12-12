// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs

import io.github.ertyio.suiterol.core.entitygraph.ClassLabel
import io.github.ertyio.suiterol.core.entitygraph.Classification
import io.github.ertyio.suiterol.core.entitygraph.ClassificationKind
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchTraits
import io.github.ertyio.suiterol.features.npcs.application.NpcType
import io.github.ertyio.suiterol.features.npcs.application.RewriteNpcText
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Spec 015 FR-001: what the rest of the system reads of the type `NPC`. */
class NpcTypeTest {
    private val now = Instant.parse("2026-12-11T10:00:00Z")
    private val store = FakeRepository()
    private val indexer = RecordingIndexer()
    private val rewriteText =
        RewriteNpcText(store, indexer, FakeLocationNames(), FakeOrganizationNames(), CountingTransactions())
    private val definition = NpcType(store, FakeLocationNames(), FakeOrganizationNames()) { rewriteText }

    private fun add(name: String): Npc {
        val entity = Npc(Uuid.generateV7(), name, null, "Cicatriz", null, emptyList(), now, now, secret = "Espía")
        store.insert(entity)
        return entity
    }

    @Test
    fun `reads its own texts and no other`() {
        val entity = add("Uno")
        assertEquals("Cicatriz", definition.texts.read(entity.id, MentionField.DESCRIPTION))
        assertEquals("Espía", definition.texts.read(entity.id, MentionField.SECRET))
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
        assertEquals(List(2) { EntityRef(EntityType.NPC, entity.id) }, indexer.documents.map { it.ref })
        assertFailsWith<IllegalArgumentException> {
            definition.texts.rewrite(entity.id, MentionField.COMMON_KNOWLEDGE, "x")
        }
    }

    @Test
    fun `counts its entities and gives their references`() {
        assertEquals(0, definition.census.count())
        val ids = listOf(add("Uno").id, add("Dos").id)
        assertEquals(2, definition.census.count())
        assertEquals(ids.map { EntityRef(EntityType.NPC, it) }, definition.census.refs())
    }

    @Test
    fun `declares its type, its part in the common knowledge and its search traits`() {
        assertEquals(EntityType.NPC, definition.type)
        assertEquals(KnowledgeRole.NONE, definition.knowledgeRole)
        assertEquals(SearchTraits(), definition.searchTraits)
    }

    @Test
    fun `has no classification until the composition root gives one`() {
        assertNull(definition.classification)
        val roles =
            object : Classification {
                override val kind = ClassificationKind.ROLE

                override fun labels(): List<ClassLabel> = emptyList()
            }
        assertSame(
            roles,
            NpcType(store, FakeLocationNames(), FakeOrganizationNames(), roles) { rewriteText }.classification,
        )
    }
}
