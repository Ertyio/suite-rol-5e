// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import io.github.ertyio.suiterol.features.search.application.IndexDocument
import io.github.ertyio.suiterol.features.search.application.PlainText
import io.github.ertyio.suiterol.features.search.application.ResultSummaries
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

/** FR-018 and FR-016: markdown fields are indexed as plain text; information results take name and marks. */
class MarkdownAndSummariesTest {
    private val store = FakeStore()
    private val stripBold = PlainText { it.replace("**", "") }
    private val index = IndexDocument(store, stripBold)

    @Test
    fun `every markdown field is converted, whatever its key, and plain fields are kept as they are`() {
        val ref = EntityRef(EntityType.NPC, Uuid.random())
        index(
            SearchDocument(
                ref,
                listOf(
                    SearchField("name", "Elira", secret = false),
                    SearchField("description", "un **tesoro**", secret = false, markdown = true),
                    SearchField("secret", "es **espía**", secret = true, markdown = true),
                    SearchField("bonds", "ama el **mar**", secret = false, markdown = true),
                    SearchField("tags", "**literal**", secret = false),
                ),
            ),
        )
        assertEquals(
            listOf("Elira", "un tesoro", "es espía", "ama el mar", "**literal**"),
            store.documents.getValue(ref).map { it.text },
        )
    }

    @Test
    fun `a markdown field that is blank once converted is not indexed`() {
        val ref = EntityRef(EntityType.NPC, Uuid.random())
        index(SearchDocument(ref, listOf(SearchField("text", "****", secret = false, markdown = true))))
        assertEquals(emptyList(), store.documents.getValue(ref))
    }

    @Test
    fun `an untitled information hit takes its name and marks from the summaries, in one batch`() {
        val untitled = EntityRef(EntityType.INFORMATION, Uuid.random())
        val titled = EntityRef(EntityType.INFORMATION, Uuid.random())
        val npc = EntityRef(EntityType.NPC, Uuid.random())
        index(SearchDocument(untitled, listOf(SearchField("text", "Valther vende mapas", false, markdown = true))))
        index(SearchDocument(titled, listOf(SearchField("name", "Mapas viejos", false))))
        index(SearchDocument(npc, listOf(SearchField("name", "Mapas Bran", false))))
        val requests = mutableListOf<List<EntityRef>>()
        val summaries =
            ResultSummaries { refs ->
                requests += refs
                mapOf(
                    untitled to EntitySummary(untitled, "Valther vende mapas", draft = true),
                    titled to EntitySummary(titled, "Mapas viejos", rumor = true),
                )
            }
        val results = EntitiesOnly(SearchEntities(store, testRules, summaries))("mapas").associateBy { it.ref }
        assertEquals(1, requests.size)
        assertEquals(setOf(untitled, titled), requests.single().toSet())
        assertEquals("Valther vende mapas", results.getValue(untitled).name)
        assertEquals(true to false, results.getValue(untitled).let { it.draft to it.rumor })
        assertEquals(false to true, results.getValue(titled).let { it.draft to it.rumor })
        assertEquals(false to false, results.getValue(npc).let { it.draft to it.rumor })
        assertNull(results.getValue(titled).matchedField)
    }

    @Test
    fun `no information hit means no summaries lookup`() {
        val npc = EntityRef(EntityType.NPC, Uuid.random())
        index(SearchDocument(npc, listOf(SearchField("name", "Elira", false))))
        var calls = 0
        val summaries = ResultSummaries { calls++.let { emptyMap() } }
        SearchEntities(store, testRules, summaries)("elira")
        assertEquals(0, calls)
    }
}
