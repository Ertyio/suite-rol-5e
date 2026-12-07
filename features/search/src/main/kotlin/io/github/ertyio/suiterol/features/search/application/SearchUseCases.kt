// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.search.domain.FragmentPart
import io.github.ertyio.suiterol.features.search.domain.NAME_GROUP
import io.github.ertyio.suiterol.features.search.domain.RELATIONS_FIELD
import io.github.ertyio.suiterol.features.search.domain.displayedField
import io.github.ertyio.suiterol.features.search.domain.fuzzyCandidates
import io.github.ertyio.suiterol.features.search.domain.minimumTermLength
import io.github.ertyio.suiterol.features.search.domain.searchedWords
import io.github.ertyio.suiterol.features.search.domain.trimFragment
import io.github.ertyio.suiterol.features.search.domain.withoutStopWords
import kotlin.uuid.Uuid

/** Maximum number of results of a search (FR-024). */
const val MAX_RESULTS = 50

/** A search result: an entity or a relation (spec 010 FR-011). */
sealed interface SearchResult

/** An entity found by a search. [matchedField] and [fragment] are null when the match is in the name group. */
data class EntityResult(
    val ref: EntityRef,
    val name: String,
    val disambiguator: String?,
    val matchedField: String?,
    val fragment: List<FragmentPart>?,
    /** True when the entity was found only through approximate matching (FR-029). */
    val approximate: Boolean,
    /** Marks of an information item (spec 006 FR-016); false for every other entity. */
    val draft: Boolean = false,
    val rumor: Boolean = false,
) : SearchResult

/**
 * A relation found by a search (spec 010 FR-011): [key] is its free relation's or typed link's key, [fromTarget] says
 * the words matched the reading from the target, and [fragment] is the matched reading, highlighted.
 */
data class RelationResult(
    val key: String,
    val fromTarget: Boolean,
    val fragment: List<FragmentPart>,
) : SearchResult

/**
 * Indexes the searchable fields of an entity, replacing the previous ones, secret fields included (FR-020):
 * they are never in the name group, so they never count as a name match. Called by the indexers of the
 * entity features inside their write transaction (FR-026).
 */
class IndexDocument(
    private val store: SearchIndexStore,
    private val plainText: PlainText = PlainText { it },
) {
    operator fun invoke(document: SearchDocument) {
        val indexed =
            document.fields
                .map { if (it.markdown) it.copy(text = plainText.convert(it.text), markdown = false) else it }
                .filter { it.text.isNotBlank() }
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
 *
 * With a [relationStore], relations are results too (spec 010 FR-010, FR-011): the entities whose words all match the
 * name group come first, then the relations, then the other entities (approximate and weak ones last), and the limit
 * counts them all.
 */
class SearchEntities(
    private val store: SearchIndexStore,
    private val summaries: ResultSummaries = ResultSummaries { emptyMap() },
    private val relationStore: RelationIndexStore? = null,
) {
    /**
     * [namesOnly] keeps only the entities whose words all match the name group (name and disambiguator), as the
     * mention suggestions need (spec 007 FR-001); an information item without a title has no name, so it is never
     * found. It never returns relations either. [exclude] leaves out the entity with that id; it is dropped before the
     * [limit] is applied. With [relations] false no relation is returned, and with [entities] false no entity
     * (a search for the type `RELATION` alone).
     */
    @Suppress("LongParameterList")
    operator fun invoke(
        query: String,
        types: Set<EntityType> = emptySet(),
        limit: Int = MAX_RESULTS,
        namesOnly: Boolean = false,
        exclude: Uuid? = null,
        relations: Boolean = true,
        entities: Boolean = true,
    ): List<SearchResult> {
        val words = withoutStopWords(searchedWords(query))
        if (words.isEmpty()) return emptyList()
        val prefixes = words.map { listOf(TermAlternative(it, prefix = true)) }
        val found =
            if (relations && !namesOnly && relationStore != null) relationStore.find(prefixes, limit) else emptyList()
        val hits =
            if (entities) entityResults(words, prefixes, types, limit, namesOnly, exclude) else emptyList()
        val (byName, others) = hits.partition { !it.approximate && it.matchedField == null }
        val relationResults = found.map { RelationResult(it.key, it.fromTarget, trimFragment(it.parts)) }
        return (byName + relationResults + others).take(limit)
    }

    @Suppress("LongParameterList")
    private fun entityResults(
        words: List<String>,
        prefixes: List<List<TermAlternative>>,
        types: Set<EntityType>,
        limit: Int,
        namesOnly: Boolean,
        exclude: Uuid?,
    ): List<EntityResult> {
        val wanted = limit + if (exclude == null) 0 else 1

        fun List<IndexHit>.kept() = filter { (!namesOnly || it.field in NAME_GROUP) && it.ref.id != exclude }

        // The store already puts weak results last (FR-016); approximate hits are still looked for while
        // the strong exact hits do not fill the limit, and they go before the weak results.
        val exact = store.find(prefixes, NAME_GROUP, wanted, types).kept()
        val strongExact = if (namesOnly) exact.size else exact.count { !it.weak }
        val approximate =
            if (strongExact >= limit) emptyList() else approximateOnly(words, exact, types, wanted).kept()
        val ranked = exact.map { it to false } + approximate.map { it to true }
        val ordered = if (namesOnly) ranked else weakLast(ranked)
        return withSummaries(ordered.take(limit).toResults())
    }

    private fun List<Pair<IndexHit, Boolean>>.toResults() = map { (hit, approximate) -> hit.toResult(approximate) }

    /**
     * Spec 007 FR-016, spec 008: a stable partition that moves the weak results (every matched field is the text of an
     * information item or a block) after every other result, approximate ones included; each group keeps its order.
     */
    private fun weakLast(ranked: List<Pair<IndexHit, Boolean>>): List<Pair<IndexHit, Boolean>> {
        val (weak, rest) = ranked.partition { (hit, _) -> hit.weak }
        return rest + weak
    }

    /**
     * Takes the name and the marks of information items from their summaries, in one batch: an untitled item has
     * no `name` row in the index. Other entities are not looked up.
     */
    private fun withSummaries(results: List<EntityResult>): List<EntityResult> {
        val refs = results.filter { it.ref.type == EntityType.INFORMATION }.map { it.ref }
        if (refs.isEmpty()) return results
        val found = summaries.of(refs)
        return results.map { result ->
            val summary = found[result.ref] ?: return@map result
            result.copy(
                name = result.name.ifBlank { summary.name },
                draft = summary.draft,
                rumor = summary.rumor,
            )
        }
    }

    private fun approximateOnly(
        words: List<String>,
        exact: List<IndexHit>,
        types: Set<EntityType>,
        limit: Int,
    ): List<IndexHit> {
        val alternatives = words.map { word -> listOf(TermAlternative(word, prefix = true)) + candidatesOf(word) }
        if (alternatives.all { it.size == 1 }) return emptyList()
        val known = exact.map { it.ref }.toSet()
        return store.find(alternatives, NAME_GROUP, limit, types).filter {
            it.ref !in known &&
                it.field != RELATIONS_FIELD
        }
    }

    private fun candidatesOf(word: String): List<TermAlternative> =
        fuzzyCandidates(word, store.vocabulary(minimumTermLength(word))).map { TermAlternative(it, prefix = false) }

    private fun IndexHit.toResult(approximate: Boolean): EntityResult {
        val inName = field in NAME_GROUP
        return EntityResult(
            ref = ref,
            name = name,
            disambiguator = disambiguator,
            matchedField = if (inName) null else displayedField(field),
            fragment = if (inName) null else trimFragment(parts),
            approximate = approximate,
        )
    }
}
