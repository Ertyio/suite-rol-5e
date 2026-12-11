// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchTraits
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassCommonKnowledge
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassRepository
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassType
import io.github.ertyio.suiterol.features.characterclasses.application.RewriteCharacterClassText
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class CharacterClassTypeStore : CharacterClassRepository {
    val rows = linkedMapOf<Uuid, CharacterClass>()

    override fun insert(characterClass: CharacterClass) {
        rows[characterClass.id] = characterClass
    }

    override fun update(characterClass: CharacterClass) {
        rows[characterClass.id] = characterClass
    }

    override fun find(id: Uuid): CharacterClass? = rows[id]

    override fun all(): List<CharacterClass> = rows.values.toList()

    override fun findByNameKey(key: NameKey): List<CharacterClass> = error("unused")

    override fun delete(id: Uuid) = error("unused")

    override fun count(): Int = rows.size
}

private object DirectTransactions : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = block()
}

private object NoBlock : CharacterClassCommonKnowledge {
    override fun text(id: Uuid): String? = null

    override fun emphasis(id: Uuid): String? = null
}

/** Spec 015 FR-001: what the rest of the system reads of the type `CHARACTER_CLASS`. */
class CharacterClassTypeTest {
    private val now = Instant.parse("2026-12-11T10:00:00Z")
    private val store = CharacterClassTypeStore()
    private val indexed = mutableListOf<EntityRef>()
    private val rewriteText = RewriteCharacterClassText(store, { indexed += it.ref }, NoBlock, DirectTransactions)
    private val definition = CharacterClassType(store, NoBlock) { rewriteText }

    private fun add(name: String): CharacterClass {
        val entity = CharacterClass(Uuid.generateV7(), name, now, now, "Templan el metal")
        store.insert(entity)
        return entity
    }

    @Test
    fun `reads its own texts and no other`() {
        val entity = add("Uno")
        assertEquals("Templan el metal", definition.texts.read(entity.id, MentionField.DESCRIPTION))
        for (field in MentionField.entries - setOf(MentionField.DESCRIPTION)) {
            assertNull(definition.texts.read(entity.id, field), "$field")
        }
        assertNull(definition.texts.read(Uuid.generateV7(), MentionField.DESCRIPTION))
    }

    @Test
    fun `rewrites a text through the use case, which reindexes the entity`() {
        val entity = add("Uno")
        for (field in listOf(MentionField.DESCRIPTION)) {
            definition.texts.rewrite(entity.id, field, "Nuevo $field")
            assertEquals("Nuevo $field", definition.texts.read(entity.id, field))
        }
        assertEquals(List(1) { EntityRef(EntityType.CHARACTER_CLASS, entity.id) }, indexed)
        assertFailsWith<IllegalArgumentException> {
            definition.texts.rewrite(entity.id, MentionField.COMMON_KNOWLEDGE, "x")
        }
    }

    @Test
    fun `counts its entities and gives their references`() {
        assertEquals(0, definition.census.count())
        val ids = listOf(add("Uno").id, add("Dos").id)
        assertEquals(2, definition.census.count())
        assertEquals(ids.map { EntityRef(EntityType.CHARACTER_CLASS, it) }, definition.census.refs())
    }

    @Test
    fun `declares its type, its part in the common knowledge and its search traits`() {
        assertEquals(EntityType.CHARACTER_CLASS, definition.type)
        assertEquals(KnowledgeRole.SOURCE, definition.knowledgeRole)
        assertEquals(SearchTraits(), definition.searchTraits)
    }
}
