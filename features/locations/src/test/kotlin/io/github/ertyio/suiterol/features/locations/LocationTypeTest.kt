// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations

import io.github.ertyio.suiterol.core.entitygraph.ClassLabel
import io.github.ertyio.suiterol.core.entitygraph.ClassificationKind
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchTraits
import io.github.ertyio.suiterol.features.locations.application.LocationType
import io.github.ertyio.suiterol.features.locations.application.RewriteLocationText
import io.github.ertyio.suiterol.features.locations.domain.Location
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Spec 015 FR-001: what the rest of the system reads of the type `LOCATION`. */
class LocationTypeTest {
    private val now = Instant.parse("2026-12-11T10:00:00Z")
    private val store = FakeRepository()
    private val indexer = RecordingIndexer()
    private val rewriteText = RewriteLocationText(store, indexer, FakeKnowledge(), CountingTransactions())
    private val definition = LocationType(store, FakeKnowledge()) { rewriteText }

    private fun add(name: String): Location {
        val entity = Location(Uuid.generateV7(), name, null, "Brumoso", emptyList(), null, now, now, secret = "Túnel")
        store.insert(entity)
        return entity
    }

    @Test
    fun `reads its own texts and no other`() {
        val entity = add("Uno")
        assertEquals("Brumoso", definition.texts.read(entity.id, MentionField.DESCRIPTION))
        assertEquals("Túnel", definition.texts.read(entity.id, MentionField.SECRET))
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
        assertEquals(List(2) { EntityRef(EntityType.LOCATION, entity.id) }, indexer.documents.map { it.ref })
        assertFailsWith<IllegalArgumentException> {
            definition.texts.rewrite(entity.id, MentionField.COMMON_KNOWLEDGE, "x")
        }
    }

    @Test
    fun `counts its entities and gives their references`() {
        assertEquals(0, definition.census.count())
        val ids = listOf(add("Uno").id, add("Dos").id)
        assertEquals(2, definition.census.count())
        assertEquals(ids.map { EntityRef(EntityType.LOCATION, it) }, definition.census.refs())
    }

    @Test
    fun `declares its type, its part in the common knowledge and its search traits`() {
        assertEquals(EntityType.LOCATION, definition.type)
        assertEquals(KnowledgeRole.SOURCE, definition.knowledgeRole)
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
            store.insert(Location(id, name, null, null, types, null, now, now))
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
