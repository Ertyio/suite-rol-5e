// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.search.domain.FragmentPart
import io.github.ertyio.suiterol.features.search.domain.NAME_GROUP
import io.github.ertyio.suiterol.features.search.domain.fuzzyCandidates
import io.github.ertyio.suiterol.features.search.domain.minimumTermLength
import io.github.ertyio.suiterol.features.search.domain.searchedWords
import io.github.ertyio.suiterol.features.search.domain.trimFragment
import io.github.ertyio.suiterol.features.search.domain.withoutStopWords

/** Maximum number of results of a search (FR-024). */
const val MAX_RESULTS = 50

/** A search result. [matchedField] and [fragment] are null when the match is in the name group. */
data class SearchResult(
    val ref: EntityRef,
    val name: String,
    val disambiguator: String?,
    val matchedField: String?,
    val fragment: List<FragmentPart>?,
    /** True when the entity was found only through approximate matching (FR-029). */
    val approximate: Boolean,
)

/**
 * Indexes the searchable fields of an entity, replacing the previous ones, secret fields included (FR-020):
 * they are never in the name group, so they never count as a name match. Called by the indexers of the
 * entity features inside their write transaction (FR-026).
 */
class IndexDocument(
    private val store: SearchIndexStore,
) {
    operator fun invoke(document: SearchDocument) {
        val indexed = document.fields.filter { it.text.isNotBlank() }
        store.replace(SearchDocument(document.ref, indexed))
    }
}

/** Removes an entity from the index. */
class RemoveDocument(
    private val store: SearchIndexStore,
) {
    operator fun invoke(ref: EntityRef) = store.remove(ref)
}

/**
 * Direct search (FR-024, FR-025, FR-029, FR-030): stop words are ignored; every remaining word must match
 * the beginning of an indexed word of the entity, in any of its fields; name matches come first; then the
 * entities that match only approximately. [types] restricts the results to those entity types (all when empty),
 * before the limit (FR-021).
 */
class SearchEntities(
    private val store: SearchIndexStore,
) {
    operator fun invoke(
        query: String,
        types: Set<EntityType> = emptySet(),
        limit: Int = MAX_RESULTS,
    ): List<SearchResult> {
        val words = withoutStopWords(searchedWords(query))
        if (words.isEmpty()) return emptyList()
        val exact = store.find(words.map { listOf(TermAlternative(it, prefix = true)) }, NAME_GROUP, limit, types)
        val results = exact.map { it.toResult(approximate = false) }
        val approximate = if (results.size >= limit) emptyList() else approximateOnly(words, exact, types, limit)
        return (results + approximate).take(limit)
    }

    private fun approximateOnly(
        words: List<String>,
        exact: List<IndexHit>,
        types: Set<EntityType>,
        limit: Int,
    ): List<SearchResult> {
        val alternatives = words.map { word -> listOf(TermAlternative(word, prefix = true)) + candidatesOf(word) }
        if (alternatives.all { it.size == 1 }) return emptyList()
        val known = exact.map { it.ref }.toSet()
        return store
            .find(alternatives, NAME_GROUP, limit, types)
            .filter { it.ref !in known }
            .map { it.toResult(approximate = true) }
    }

    private fun candidatesOf(word: String): List<TermAlternative> =
        fuzzyCandidates(word, store.vocabulary(minimumTermLength(word))).map { TermAlternative(it, prefix = false) }

    private fun IndexHit.toResult(approximate: Boolean): SearchResult {
        val inName = field in NAME_GROUP
        return SearchResult(
            ref = ref,
            name = name,
            disambiguator = disambiguator,
            matchedField = if (inName) null else field,
            fragment = if (inName) null else trimFragment(parts),
            approximate = approximate,
        )
    }
}
