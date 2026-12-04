// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import io.github.ertyio.suiterol.features.search.application.IndexDocument
import io.github.ertyio.suiterol.features.search.application.IndexHit
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import io.github.ertyio.suiterol.features.search.application.SearchIndexStore
import io.github.ertyio.suiterol.features.search.application.TermAlternative
import io.github.ertyio.suiterol.features.search.domain.FragmentPart
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

/** A store over a list of documents: a word matches by prefix or exactly, per field, ignoring case. */
private class FakeStore : SearchIndexStore {
    val documents = mutableMapOf<EntityRef, List<SearchField>>()
    val findCalls = mutableListOf<List<List<TermAlternative>>>()

    override fun replace(document: SearchDocument) {
        documents[document.ref] = document.fields
    }

    override fun remove(ref: EntityRef) {
        documents.remove(ref)
    }

    override fun find(
        words: List<List<TermAlternative>>,
        nameFields: Set<String>,
        limit: Int,
    ): List<IndexHit> {
        findCalls += words
        val hits =
            documents.mapNotNull { (ref, fields) ->
                val row =
                    fields.firstOrNull { field ->
                        val tokens = field.text.lowercase().split(" ")
                        words.all { alternatives ->
                            alternatives.any { a -> tokens.any { matches(a, it) } }
                        }
                    } ?: return@mapNotNull null
                val name = fields.first { it.key == "name" }.text
                IndexHit(ref, name, null, row.key, listOf(FragmentPart(row.text, true)))
            }
        return hits.sortedBy { it.field !in nameFields }.take(limit)
    }

    private fun matches(
        alternative: TermAlternative,
        token: String,
    ) = if (alternative.prefix) token.startsWith(alternative.term) else token == alternative.term

    override fun vocabulary(minLength: Int): List<String> =
        documents.values
            .flatten()
            .flatMap { it.text.lowercase().split(" ") }
            .filter { it.length >= minLength }
            .distinct()
}

class SearchEntitiesTest {
    private val store = FakeStore()
    private val index = IndexDocument(store)
    private val search = SearchEntities(store)

    private fun add(
        name: String,
        description: String? = null,
        secret: String? = null,
    ): EntityRef {
        val ref = EntityRef(EntityType.NPC, Uuid.random())
        val fields =
            listOfNotNull(
                SearchField("name", name, false),
                description?.let { SearchField("description", it, false) },
                secret?.let { SearchField("description", it, true) },
            )
        index(SearchDocument(ref, fields))
        return ref
    }

    @Test
    fun `an empty or symbol-only query returns nothing and does not touch the store`() {
        add("Elira")
        assertEquals(emptyList(), search("  "))
        assertEquals(emptyList(), search("?!"))
        assertEquals(0, store.findCalls.size)
    }

    @Test
    fun `a name match has no field and no fragment, a text match has both`() {
        add("Elira", description = "mercader")
        val byName = search("eli").single()
        assertNull(byName.matchedField)
        assertNull(byName.fragment)
        assertEquals(false, byName.approximate)
        val byText = search("merca").single()
        assertEquals("description", byText.matchedField)
        assertEquals(listOf(FragmentPart("mercader", true)), byText.fragment)
    }

    @Test
    fun `secret fields and blank fields are not indexed`() {
        val ref = add("Elira", secret = "traidora")
        assertEquals(listOf("name"), store.documents.getValue(ref).map { it.key })
    }

    @Test
    fun `approximate results come after exact ones and are marked`() {
        add("Mara")
        add("Marta")
        val results = search("marta")
        assertEquals(listOf("Marta", "Mara"), results.map { it.name })
        assertEquals(listOf(false, true), results.map { it.approximate })
    }

    @Test
    fun `short words are not searched approximately`() {
        add("Ana")
        assertEquals(emptyList(), search("ama"))
        assertEquals(1, store.findCalls.size)
    }

    @Test
    fun `with several words each must match, exactly or approximately`() {
        add("Elira Vance")
        add("Elira Gris")
        assertEquals(listOf("Elira Vance"), search("elira van").map { it.name })
        assertEquals(listOf("Elira Vance"), search("elria vence").map { it.name })
    }

    @Test
    fun `the second query is skipped when the exact ones fill the limit`() {
        add("Marta")
        add("Martin")
        assertEquals(1, search("mart", limit = 1).size)
        assertEquals(1, store.findCalls.size)
    }

    @Test
    fun `the limit applies to the whole result`() {
        add("Marta")
        add("Mara")
        assertEquals(listOf("Marta"), search("marta", limit = 1).map { it.name })
    }
}
