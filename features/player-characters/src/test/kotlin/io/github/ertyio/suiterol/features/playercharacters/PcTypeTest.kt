// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.ClassLabel
import io.github.ertyio.suiterol.core.entitygraph.Classification
import io.github.ertyio.suiterol.core.entitygraph.ClassificationKind
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchTraits
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.playercharacters.application.PcRepository
import io.github.ertyio.suiterol.features.playercharacters.application.PcType
import io.github.ertyio.suiterol.features.playercharacters.application.RewritePcText
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class PcTypeStore : PcRepository {
    val rows = linkedMapOf<Uuid, PlayerCharacter>()

    override fun insert(pc: PlayerCharacter) {
        rows[pc.id] = pc
    }

    override fun update(pc: PlayerCharacter) {
        rows[pc.id] = pc
    }

    override fun find(id: Uuid): PlayerCharacter? = rows[id]

    override fun all(): List<PlayerCharacter> = rows.values.toList()

    override fun findByNameKey(key: NameKey): List<PlayerCharacter> = error("unused")

    override fun allRoles(): List<String> = error("unused")

    override fun setPortrait(
        id: Uuid,
        imageId: Uuid?,
    ) = error("unused")

    override fun clearPortrait(imageId: Uuid) = error("unused")

    override fun withPortrait(): List<PlayerCharacter> = error("unused")

    override fun delete(id: Uuid) = error("unused")

    override fun count(): Int = rows.size
}

private object DirectTransactions : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = block()
}

/** Spec 015 FR-001: what the rest of the system reads of the type `PC`. */
class PcTypeTest {
    private val now = Instant.parse("2026-12-11T10:00:00Z")
    private val store = PcTypeStore()
    private val indexed = mutableListOf<EntityRef>()
    private val rewriteText =
        RewritePcText(store, { indexed += it.ref }, { emptyList() }, { emptyList() }, DirectTransactions)
    private val definition = PcType(store, { emptyList() }, { emptyList() }) { rewriteText }

    private fun add(name: String): PlayerCharacter {
        val entity = PlayerCharacter(Uuid.generateV7(), name, null, null, "Alto", "Su hermana", true, now, now)
        store.insert(entity)
        return entity
    }

    @Test
    fun `reads its own texts and no other`() {
        val entity = add("Uno")
        assertEquals("Alto", definition.texts.read(entity.id, MentionField.DESCRIPTION))
        assertEquals("Su hermana", definition.texts.read(entity.id, MentionField.BONDS))
        for (field in MentionField.entries - setOf(MentionField.DESCRIPTION, MentionField.BONDS)) {
            assertNull(definition.texts.read(entity.id, field), "$field")
        }
        assertNull(definition.texts.read(Uuid.generateV7(), MentionField.DESCRIPTION))
    }

    @Test
    fun `rewrites a text through the use case, which reindexes the entity`() {
        val entity = add("Uno")
        for (field in listOf(MentionField.DESCRIPTION, MentionField.BONDS)) {
            definition.texts.rewrite(entity.id, field, "Nuevo $field")
            assertEquals("Nuevo $field", definition.texts.read(entity.id, field))
        }
        assertEquals(List(2) { EntityRef(EntityType.PC, entity.id) }, indexed)
        assertFailsWith<IllegalArgumentException> {
            definition.texts.rewrite(entity.id, MentionField.COMMON_KNOWLEDGE, "x")
        }
    }

    @Test
    fun `counts its entities and gives their references`() {
        assertEquals(0, definition.census.count())
        val ids = listOf(add("Uno").id, add("Dos").id)
        assertEquals(2, definition.census.count())
        assertEquals(ids.map { EntityRef(EntityType.PC, it) }, definition.census.refs())
    }

    @Test
    fun `declares its type, its part in the common knowledge and its search traits`() {
        assertEquals(EntityType.PC, definition.type)
        assertEquals(KnowledgeRole.HOLDER, definition.knowledgeRole)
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
        assertSame(roles, PcType(store, { emptyList() }, { emptyList() }, roles) { rewriteText }.classification)
    }
}
