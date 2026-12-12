// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.search

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.search.application.IndexHit
import io.github.ertyio.suiterol.features.search.application.SearchIndexStore
import io.github.ertyio.suiterol.features.search.application.TermAlternative
import io.github.ertyio.suiterol.features.search.domain.EMPHASIS_FIELDS
import io.github.ertyio.suiterol.features.search.domain.FragmentPart
import io.github.ertyio.suiterol.features.search.domain.SearchRules
import kotlin.uuid.Uuid

private const val OPEN = '\u0001'
private const val CLOSE = '\u0002'

/**
 * [SearchIndexStore] over the `search_entry` FTS5 table and the `search_vocab` table of a campaign
 * database (plan 004 section 3). Matching runs as raw SQL through [driver] because SQLDelight does not
 * model `MATCH`, `bm25` or `highlight`. Callers wrap writes in a transaction (FR-026).
 */
@Suppress("MagicNumber") // statement parameter and column positions
class SqliteSearchIndexStore(
    database: SuiteDatabase,
    private val driver: SqlDriver,
    private val rules: SearchRules,
) : SearchIndexStore {
    private val queries = database.searchQueries

    override fun replace(document: SearchDocument) {
        val type = document.ref.type.name
        val id = document.ref.id.toString()
        queries.deleteEntity(type, id)
        document.fields.forEach { queries.insertField(type, id, it.key, it.text) }
    }

    override fun remove(ref: EntityRef) {
        queries.deleteEntity(ref.type.name, ref.id.toString())
    }

    override fun removeField(field: String) {
        queries.deleteField(field)
    }

    // `search_vocab` is an fts5vocab table that SQLDelight cannot model, so this query is raw SQL.
    override fun vocabulary(minLength: Int): List<String> =
        driver
            .executeQuery(
                null,
                "SELECT term FROM search_vocab WHERE length(term) >= ? ORDER BY term",
                { cursor ->
                    val out = mutableListOf<String>()
                    while (cursor.next().value) out += cursor.getString(0)!!
                    QueryResult.Value(out)
                },
                1,
            ) { bindLong(0, minLength.toLong()) }
            .value

    override fun find(
        words: List<List<TermAlternative>>,
        nameFields: Set<String>,
        limit: Int,
        types: Set<EntityType>,
        aliasFields: Set<String>,
        only: Set<Uuid>?,
    ): List<IndexHit> {
        if (words.isEmpty() || limit <= 0) return emptyList()
        val candidates = LinkedHashMap<EntityRef, Candidate>()
        words.forEachIndexed { index, alternatives ->
            matchingRows(matchExpression(listOf(alternatives)), types).forEach { row ->
                if (only != null && row.ref.id !in only) return@forEach
                val candidate = candidates.getOrPut(row.ref) { Candidate(words.size) }
                if (row.field in aliasFields) {
                    candidate.addAlias(index, row)
                    return@forEach
                }
                candidate.add(
                    index,
                    row,
                    row.field in nameFields,
                    row.field in EMPHASIS_FIELDS,
                    rules.isWeakField(row.ref.type, row.field),
                )
            }
        }
        // Weak results last (spec 007 FR-016, spec 008: every matched field is weak), then the name group first, then
        // the best relevance; the sort is stable, so ties keep the order of the rows.
        val hits =
            candidates.entries
                .filter { it.value.matchesEveryWord() }
                .sortedWith(
                    compareBy(
                        { it.value.weak },
                        { !it.value.rankedWithNames() },
                        { it.value.score() },
                    ),
                ).take(limit)
        val labels = labelsOf(hits.map { it.key })
        return hits.map { (ref, candidate) ->
            val name = labels[ref to "name"].orEmpty()
            val disambiguator = labels[ref to "disambiguator"]
            val alias = candidate.singleAlias()
            when {
                candidate.allInName() -> {
                    IndexHit(ref, name, disambiguator, candidate.nameField!!, emptyList(), strong = true, weak = false)
                }

                alias != null -> {
                    IndexHit(
                        ref,
                        name,
                        disambiguator,
                        alias.field,
                        aliasParts(alias, words),
                        strong = true,
                        weak = false,
                    )
                }

                else -> {
                    val best = bestTextRow(ref, matchExpression(words), nameFields + aliasFields)
                    IndexHit(ref, name, disambiguator, best.field, best.parts, candidate.strong, candidate.weak)
                }
            }
        }
    }

    private class Row(
        val ref: EntityRef,
        val field: String,
        val rank: Double,
        val parts: List<FragmentPart>,
        val rowId: Long = 0,
    )

    /** One alias row and the words (by index) that matched in it, with the sum of their ranks. */
    private class AliasRow(
        val rowId: Long,
        val field: String,
        val words: MutableSet<Int> = mutableSetOf(),
        var score: Double = 0.0,
    )

    /**
     * What the rows of one entity say about the searched words: per word, the best rank of its rows and
     * whether one of them is in the name group. The score of an entity is the sum of the best ranks of its
     * words (bm25, lower is better), so every word counts once and an entity does not win by repeating one.
     */
    private class Candidate(
        size: Int,
    ) {
        private val best = arrayOfNulls<Double>(size)
        private val inName = BooleanArray(size)
        var nameField: String? = null

        /** A word matches in a name field or in the emphasis field (spec 007 FR-016). */
        var strong = false
            private set

        /** Every field a word matched in is weak by the rules of the types (spec 008, spec 015 FR-001). */
        var weak = true
            private set
            get() = field && singleAlias() == null

        fun add(
            word: Int,
            row: Row,
            nameRow: Boolean,
            emphasisRow: Boolean,
            weakRow: Boolean,
        ) {
            if (nameRow || emphasisRow) strong = true
            if (!weakRow) weak = false
            best[word] = minOf(best[word] ?: row.rank, row.rank)
            if (nameRow) {
                inName[word] = true
                nameField = nameField ?: row.field
            }
        }

        private val aliasRows = LinkedHashMap<Long, AliasRow>()

        /**
         * An alias row only counts for the alias rule (spec 017 FR-004): the text of an alias is also in the field it
         * comes from, so it never changes the score nor the weakness of an entity.
         */
        fun addAlias(
            word: Int,
            row: Row,
        ) {
            val alias = aliasRows.getOrPut(row.rowId) { AliasRow(row.rowId, row.field) }
            if (alias.words.add(word)) alias.score += row.rank
        }

        /** The alias row in which every word matches (the best ranked one), or null. */
        fun singleAlias(): AliasRow? = aliasRows.values.filter { it.words.size == best.size }.minByOrNull { it.score }

        fun matchesEveryWord() = best.all { it != null } || singleAlias() != null

        fun allInName() = inName.all { it }

        /** The name group matches, or one alias row does (FR-004). */
        fun rankedWithNames() = allInName() || singleAlias() != null

        fun score() = if (best.all { it != null }) best.sumOf { it ?: 0.0 } else singleAlias()?.score ?: 0.0
    }

    /** The rows of entities of [types] (all when empty) matching [expression], with their rank and no parts. */
    private fun matchingRows(
        expression: String,
        types: Set<EntityType>,
    ): List<Row> {
        val typeFilter = if (types.isEmpty()) "" else " AND entity_type IN (${types.joinToString(",") { "?" }})"
        return driver
            .executeQuery(
                null,
                "SELECT entity_type, entity_id, field, bm25(search_entry), rowid FROM search_entry " +
                    "WHERE search_entry MATCH ?$typeFilter ORDER BY rowid",
                { cursor ->
                    val out = mutableListOf<Row>()
                    while (cursor.next().value) {
                        val type = EntityType.valueOf(cursor.getString(0)!!)
                        val ref = EntityRef(type, Uuid.parse(cursor.getString(1)!!))
                        out += Row(ref, cursor.getString(2)!!, cursor.getDouble(3)!!, emptyList(), cursor.getLong(4)!!)
                    }
                    QueryResult.Value(out)
                },
                1 + types.size,
            ) {
                bindString(0, expression)
                types.forEachIndexed { index, type -> bindString(index + 1, type.name) }
            }.value
    }

    /**
     * The best ranked row of [ref] outside [nameFields] that matches any word of [expression], highlighted. The
     * emphasis fields come last: they repeat words of the text, which is what a result shows (spec 007 FR-016).
     */
    private fun bestTextRow(
        ref: EntityRef,
        expression: String,
        nameFields: Set<String>,
    ): Row {
        val marks = nameFields.joinToString(",") { "?" }
        val emphasisMarks = EMPHASIS_FIELDS.keys.joinToString(",") { "'$it'" }
        return driver
            .executeQuery(
                null,
                "SELECT field, bm25(search_entry), highlight(search_entry, 3, char(1), char(2)) " +
                    "FROM search_entry " +
                    "WHERE search_entry MATCH ? AND entity_type = ? AND entity_id = ? AND field NOT IN ($marks) " +
                    "ORDER BY field IN ($emphasisMarks), bm25(search_entry), rowid LIMIT 1",
                { cursor ->
                    check(cursor.next().value) { "no text row for a match outside the name group" }
                    val parts = partsOf(cursor.getString(2).orEmpty())
                    QueryResult.Value(Row(ref, cursor.getString(0)!!, cursor.getDouble(1)!!, parts))
                },
                3 + nameFields.size,
            ) {
                bindString(0, expression)
                bindString(1, ref.type.name)
                bindString(2, ref.id.toString())
                nameFields.forEachIndexed { index, field -> bindString(index + 3, field) }
            }.value
    }

    /** The text of the alias row [alias] with the matches of [words] highlighted (spec 017 FR-004). */
    private fun aliasParts(
        alias: AliasRow,
        words: List<List<TermAlternative>>,
    ): List<FragmentPart> =
        driver
            .executeQuery(
                null,
                "SELECT highlight(search_entry, 3, char(1), char(2)) FROM search_entry " +
                    "WHERE search_entry MATCH ? AND rowid = ?",
                { cursor ->
                    QueryResult.Value(if (cursor.next().value) partsOf(cursor.getString(0).orEmpty()) else emptyList())
                },
                2,
            ) {
                bindString(0, matchExpression(words))
                bindLong(1, alias.rowId)
            }.value

    /**
     * The name and disambiguator of every entity of [refs], keyed by entity and field. The columns that identify a
     * row are UNINDEXED, so any lookup by them scans the whole table: this reads them in one scan, not one per hit.
     */
    private fun labelsOf(refs: List<EntityRef>): Map<Pair<EntityRef, String>, String> {
        if (refs.isEmpty()) return emptyMap()
        val wanted = refs.toSet()
        val ids = refs.map { it.id.toString() }.distinct()
        return driver
            .executeQuery(
                null,
                "SELECT entity_type, entity_id, field, text FROM search_entry " +
                    "WHERE field IN ('name', 'disambiguator') AND entity_id IN (${ids.joinToString(",") { "?" }})",
                { cursor ->
                    val out = mutableMapOf<Pair<EntityRef, String>, String>()
                    while (cursor.next().value) {
                        val type = EntityType.valueOf(cursor.getString(0)!!)
                        val ref = EntityRef(type, Uuid.parse(cursor.getString(1)!!))
                        if (ref in wanted) out[ref to cursor.getString(2)!!] = cursor.getString(3)!!
                    }
                    QueryResult.Value(out)
                },
                ids.size,
            ) { ids.forEachIndexed { index, id -> bindString(index, id) } }
            .value
    }
}

/** A word matches through any of its alternatives; several words are joined with OR (callers check each). */
private fun matchExpression(words: List<List<TermAlternative>>): String =
    words.joinToString(" OR ") { alternatives ->
        alternatives.joinToString(" OR ", "(", ")") { alternative ->
            "\"" + alternative.term.replace("\"", "\"\"") + "\"" + if (alternative.prefix) "*" else ""
        }
    }

/** Splits a text where `highlight()` wrapped matches in [OPEN] and [CLOSE]. */
private fun partsOf(marked: String): List<FragmentPart> {
    val parts = mutableListOf<FragmentPart>()
    val current = StringBuilder()
    var highlighted = false

    fun flush() {
        if (current.isNotEmpty()) parts += FragmentPart(current.toString(), highlighted)
        current.clear()
    }
    for (char in marked) {
        when (char) {
            OPEN -> {
                flush()
                highlighted = true
            }

            CLOSE -> {
                flush()
                highlighted = false
            }

            else -> {
                current.append(char)
            }
        }
    }
    flush()
    return parts
}
