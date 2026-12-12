// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import io.github.ertyio.suiterol.features.search.domain.ALIAS_FIELD
import io.github.ertyio.suiterol.features.search.domain.ALIAS_FIELDS
import io.github.ertyio.suiterol.features.search.domain.ALIAS_SOURCES
import io.github.ertyio.suiterol.features.search.domain.AliasMarks
import io.github.ertyio.suiterol.features.search.domain.FragmentPart
import io.github.ertyio.suiterol.features.search.domain.NAME_GROUP
import io.github.ertyio.suiterol.features.search.domain.SECRET_ALIAS_FIELD
import io.github.ertyio.suiterol.features.search.domain.STOP_WORDS
import io.github.ertyio.suiterol.features.search.domain.SearchRules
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
    /**
     * The alias that matched, as plain text (spec 017 FR-004), null when the match is not an alias. Then
     * [matchedField] is null for an alias of the main text and `secret` for one of the secret part (FR-005), and
     * [fragment] is null.
     */
    val alias: String? = null,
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
                .flatMap { field -> listOf(field.converted()) + aliasesOf(field) }
                .filter { it.text.isNotBlank() }
        store.replace(SearchDocument(document.ref, indexed))
    }

    private fun SearchField.converted() = if (markdown) copy(text = plainText.convert(text), markdown = false) else this

    /**
     * One field per alias mark of a Markdown field in [ALIAS_SOURCES] (spec 017 plan 2.3), its plain text; secret as
     * the field it comes from. Read before the conversion, which drops the marks.
     */
    private fun aliasesOf(field: SearchField): List<SearchField> {
        val target = ALIAS_SOURCES[field.key]
        return if (!field.markdown || target == null) {
            emptyList()
        } else {
            AliasMarks.aliases(field.text).map { SearchField(target, plainText.convert(it), field.secret) }
        }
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
    private val rules: SearchRules,
    private val summaries: ResultSummaries = ResultSummaries { emptyMap() },
    private val relationStore: RelationIndexStore? = null,
) {
    /**
     * [namesOnly] keeps only the entities whose words all match the name group (name and disambiguator), as the
     * mention suggestions need (spec 007 FR-001); an information item without a title has no name, so it is never
     * found. It never returns relations either. [exclude] leaves out the entity with that id; it is dropped before the
     * [limit] is applied. With [relations] false no relation is returned, and with [entities] false no entity
     * (a search for the type `RELATION` alone). With [namesOnly], an alias that starts with the typed text also
     * qualifies (spec 017 FR-006); an entity found by name and by alias comes once, by name. With [only], just the
     * entities with those ids are results, applied before the [limit] and without relations (spec 017 FR-024).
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
        only: Set<Uuid>? = null,
    ): List<SearchResult> {
        val words = withoutStopWords(searchedWords(query))
        if (words.isEmpty()) return emptyList()
        val prefixes = words.map { listOf(TermAlternative(it, prefix = true)) }
        val withRelations = relations && !namesOnly && only == null
        val found = if (withRelations && relationStore != null) relationStore.find(prefixes, limit) else emptyList()
        val hits =
            if (entities) entityResults(words, prefixes, types, limit, namesOnly, exclude, query, only) else emptyList()
        val (byName, others) =
            hits.partition { !it.approximate && (it.matchedField == null || it.alias != null) }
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
        query: String,
        only: Set<Uuid>?,
    ): List<EntityResult> {
        val wanted = limit + if (exclude == null) 0 else 1

        val typed = withoutLeadingStopWords(NameKey.of(query).value)

        fun IndexHit.suggestible() =
            field in NAME_GROUP || (field in ALIAS_FIELDS && aliasText().startsWithFolded(typed))

        fun List<IndexHit>.kept() = filter { (!namesOnly || it.suggestible()) && it.ref.id != exclude }

        // The store already puts weak results last (FR-016); approximate hits are still looked for while
        // the strong exact hits do not fill the limit, and they go before the weak results.
        val exact = store.find(prefixes, NAME_GROUP, wanted, types, ALIAS_FIELDS, only).kept()
        val strongExact = if (namesOnly) exact.size else exact.count { !it.weak }
        val approximate =
            if (strongExact >= limit) emptyList() else approximateOnly(words, exact, types, wanted, only).kept()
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
     * Takes the name and the marks from the summary of the results whose type is named by it (an untitled information
     * item has no `name` row in the index), in one batch. Other entities are not looked up.
     */
    private fun withSummaries(results: List<EntityResult>): List<EntityResult> {
        val refs = results.filter { rules.namedBySummary(it.ref.type) }.map { it.ref }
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
        only: Set<Uuid>?,
    ): List<IndexHit> {
        val alternatives = words.map { word -> listOf(TermAlternative(word, prefix = true)) + candidatesOf(word) }
        if (alternatives.all { it.size == 1 }) return emptyList()
        val known = exact.map { it.ref }.toSet()
        return store.find(alternatives, NAME_GROUP, limit, types, ALIAS_FIELDS, only).filter { it.ref !in known }
    }

    private fun candidatesOf(word: String): List<TermAlternative> =
        fuzzyCandidates(word, store.vocabulary(minimumTermLength(word))).map { TermAlternative(it, prefix = false) }

    private fun IndexHit.aliasText() = parts.joinToString("") { it.text }

    private fun IndexHit.toResult(approximate: Boolean): EntityResult {
        val inName = field in NAME_GROUP
        val aliased = field in ALIAS_FIELDS
        return EntityResult(
            ref = ref,
            name = name,
            disambiguator = disambiguator,
            matchedField =
                when {
                    inName || field == ALIAS_FIELD -> null
                    field == SECRET_ALIAS_FIELD -> "secret"
                    else -> displayedField(field)
                },
            fragment = if (inName || aliased) null else trimFragment(parts),
            approximate = approximate,
            alias = if (aliased) aliasText() else null,
        )
    }
}

/** Spec 017 FR-006: an alias "la Hermandad" starts with "herm": its leading stop words do not count. */
private fun String.startsWithFolded(typed: String) = withoutLeadingStopWords(NameKey.of(this).value).startsWith(typed)

private fun withoutLeadingStopWords(folded: String): String {
    val words = folded.trim().split(" ")
    val rest = words.dropWhile { it in STOP_WORDS }
    return if (rest.isEmpty()) folded.trim() else rest.joinToString(" ")
}
