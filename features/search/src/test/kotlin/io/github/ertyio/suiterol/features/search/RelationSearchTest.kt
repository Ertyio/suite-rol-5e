// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import io.github.ertyio.suiterol.features.search.application.EntityResult
import io.github.ertyio.suiterol.features.search.application.IndexDocument
import io.github.ertyio.suiterol.features.search.application.IndexRelations
import io.github.ertyio.suiterol.features.search.application.RelationIndexStore
import io.github.ertyio.suiterol.features.search.application.RelationResult
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import io.github.ertyio.suiterol.features.search.application.SearchResult
import io.github.ertyio.suiterol.features.search.application.TermAlternative
import io.github.ertyio.suiterol.features.search.domain.FragmentPart
import io.github.ertyio.suiterol.features.search.domain.RelationDocument
import io.github.ertyio.suiterol.features.search.domain.RelationHit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

/** A relation store over a list of documents; matching is simplified to prefixes of the words of each text. */
internal class FakeRelationStore : RelationIndexStore {
    val documents = mutableListOf<RelationDocument>()
    val findCalls = mutableListOf<List<List<TermAlternative>>>()

    override fun replaceBetween(
        a: Uuid,
        b: Uuid,
        documents: List<RelationDocument>,
    ) {
        this.documents.removeAll { setOf(it.sourceId, it.targetId) == setOf(a, b) }
        this.documents += documents
    }

    override fun replaceInvolving(
        entityId: Uuid,
        documents: List<RelationDocument>,
    ) {
        removeInvolving(entityId)
        this.documents += documents
    }

    override fun removeInvolving(entityId: Uuid) {
        documents.removeAll { it.sourceId == entityId || it.targetId == entityId }
    }

    override fun replaceAll(documents: List<RelationDocument>) {
        this.documents.clear()
        this.documents += documents
    }

    override fun isEmpty() = documents.isEmpty()

    private fun matches(
        alternatives: List<TermAlternative>,
        text: String?,
    ) = text.orEmpty().lowercase().split(" ").any { token ->
        alternatives.any { if (it.prefix) token.startsWith(it.term) else token == it.term }
    }

    override fun find(
        words: List<List<TermAlternative>>,
        limit: Int,
    ): List<RelationHit> {
        findCalls += words
        return documents
            .filter { doc ->
                val texts = listOf(doc.sourceReading, doc.targetReading, doc.sourceName, doc.targetName)
                words.all { word -> texts.any { matches(word, it) } } &&
                    words.any { word -> matches(word, doc.sourceReading) || matches(word, doc.targetReading) }
            }.sortedBy { it.key }
            .take(limit)
            .map { doc ->
                val fromSource = words.any { matches(it, doc.sourceReading) }
                RelationHit(
                    doc.key,
                    !fromSource,
                    listOf(FragmentPart(if (fromSource) doc.sourceReading else doc.targetReading.orEmpty(), true)),
                )
            }
    }
}

class RelationSearchTest {
    private val entityStore = FakeStore()
    private val relationStore = FakeRelationStore()
    private val index = IndexDocument(entityStore)
    private val search = SearchEntities(entityStore, testRules, relationStore = relationStore)

    private fun npc(
        name: String,
        description: String? = null,
    ): EntityRef {
        val ref = EntityRef(EntityType.NPC, Uuid.random())
        index(
            SearchDocument(
                ref,
                listOfNotNull(
                    SearchField("name", name, false),
                    description?.let { SearchField("description", it, false) },
                ),
            ),
        )
        return ref
    }

    private fun relation(
        key: String,
        reading: String,
        inverse: String? = null,
        source: String = "Varo",
        target: String = "Elira",
    ) = RelationDocument(key, Uuid.random(), Uuid.random(), reading, inverse, source, target)

    private fun List<SearchResult>.labels() =
        map {
            when (it) {
                is EntityResult -> "E:${it.name}"
                is RelationResult -> "R:${it.key}"
            }
        }

    @Test
    fun `entities fully in the name group come first, then relations, then the other entities`() {
        npc("Hermano Mayor")
        npc("Bran", description = "es hermano de nadie")
        relationStore.replaceAll(listOf(relation("r1", "hermano de")))
        assertEquals(listOf("E:Hermano Mayor", "R:r1", "E:Bran"), search("hermano").labels())
    }

    @Test
    fun `approximate entities go after the relations`() {
        npc("Hermana")
        npc("Hermano")
        relationStore.replaceAll(listOf(relation("r1", "hermano de")))
        val results = search("hermano")
        assertEquals(listOf("E:Hermano", "R:r1", "E:Hermana"), results.labels())
        assertEquals(true, (results.last() as EntityResult).approximate)
    }

    @Test
    fun `the limit counts entities and relations together`() {
        npc("Hermano Mayor")
        relationStore.replaceAll((1..5).map { relation("r$it", "hermano de") })
        assertEquals(listOf("E:Hermano Mayor", "R:r1", "R:r2"), search("hermano", limit = 3).labels())
        assertEquals(1, search("hermano", limit = 1).size)
    }

    @Test
    fun `a relation result carries its key, its direction and the matched reading`() {
        relationStore.replaceAll(listOf(relation("r1", "hermano de", "hermana de")))
        val byTarget = search("hermana").single() as RelationResult
        assertEquals("r1", byTarget.key)
        assertEquals(true, byTarget.fromTarget)
        assertEquals(listOf(FragmentPart("hermana de", true)), byTarget.fragment)
        val bySource = search("hermano").single() as RelationResult
        assertEquals(false, bySource.fromTarget)
    }

    @Test
    fun `stop words are dropped before the relation store is asked`() {
        relationStore.replaceAll(listOf(relation("r1", "hermano de", target = "Elira")))
        assertEquals(listOf("R:r1"), search("hermano de elira").labels())
        assertEquals(listOf("hermano", "elira"), relationStore.findCalls.single().map { it.single().term })
    }

    @Test
    fun `relations can be left out and names only never returns them`() {
        relationStore.replaceAll(listOf(relation("r1", "hermano de")))
        npc("Hermano")
        assertEquals(listOf("E:Hermano"), search("hermano", relations = false).labels())
        assertEquals(listOf("E:Hermano"), search("hermano", namesOnly = true).labels())
        assertEquals(0, relationStore.findCalls.size)
    }

    @Test
    fun `entities can be left out to search for relations alone`() {
        relationStore.replaceAll(listOf(relation("r1", "hermano de")))
        npc("Hermano")
        assertEquals(listOf("R:r1"), search("hermano", entities = false).labels())
    }

    @Test
    fun `without a relation store only entities are found`() {
        npc("Hermano")
        assertEquals(listOf("E:Hermano"), SearchEntities(entityStore, testRules)("hermano").labels())
    }

    @Test
    fun `an empty query asks nothing of either store`() {
        assertEquals(emptyList(), search("  "))
        assertEquals(0, relationStore.findCalls.size)
    }

    @Test
    fun `index relations replaces and removes by pair and by entity, and rebuilds everything`() {
        val relations = IndexRelations(relationStore)
        val a = Uuid.random()
        val b = Uuid.random()
        val c = Uuid.random()
        val ab = RelationDocument("ab", a, b, "hermano de", null, "A", "B")
        val bc = RelationDocument("bc", b, c, "amigo de", null, "B", "C")
        relations.rebuild(listOf(ab, bc))
        assertEquals(setOf("ab", "bc"), relationStore.documents.map { it.key }.toSet())
        relations.between(b, a, listOf(ab.copy(key = "ab2")))
        assertEquals(setOf("ab2", "bc"), relationStore.documents.map { it.key }.toSet())
        relations.involving(c, emptyList())
        assertEquals(setOf("ab2"), relationStore.documents.map { it.key }.toSet())
        relations.remove(a)
        assertEquals(emptyList(), relationStore.documents)
    }
}
