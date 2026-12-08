// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.search

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.features.search.application.RelationIndexStore
import io.github.ertyio.suiterol.features.search.application.TermAlternative
import io.github.ertyio.suiterol.features.search.domain.FragmentPart
import io.github.ertyio.suiterol.features.search.domain.RelationDocument
import io.github.ertyio.suiterol.features.search.domain.RelationHit
import kotlin.uuid.Uuid

private const val OPEN = '\u0001'
private const val CLOSE = '\u0002'
private const val CHUNK = 500
private const val SOURCE_READING = 0
private const val TARGET_READING = 1

/**
 * [RelationIndexStore] over `relation_document` and the FTS5 table `relation_search` of a campaign database (spec 010
 * plan 3). The identifying columns live in `relation_document`, indexed, so no lookup by entity scans the FTS table.
 * Matching runs as raw SQL through [driver], as in [SqliteSearchIndexStore]. Callers wrap writes in a transaction.
 */
@Suppress("MagicNumber", "TooManyFunctions") // statement parameter and column positions
class SqliteRelationIndexStore(
    database: SuiteDatabase,
    private val driver: SqlDriver,
) : RelationIndexStore {
    private val queries = database.relationIndexQueries

    override fun replaceBetween(
        a: Uuid,
        b: Uuid,
        documents: List<RelationDocument>,
    ) {
        delete(queries.selectIdsBetween(a.toString(), b.toString()).executeAsList())
        documents.forEach(::insert)
    }

    override fun replaceInvolving(
        entityId: Uuid,
        documents: List<RelationDocument>,
    ) {
        delete(queries.selectIdsInvolving(entityId.toString()).executeAsList())
        documents.forEach(::insert)
    }

    override fun removeInvolving(entityId: Uuid) {
        delete(queries.selectIdsInvolving(entityId.toString()).executeAsList())
    }

    override fun replaceAll(documents: List<RelationDocument>) {
        queries.deleteAllSearchRows()
        queries.deleteAllDocuments()
        documents.forEach(::insert)
    }

    override fun isEmpty(): Boolean = !queries.hasDocuments().executeAsOne()

    private fun delete(ids: List<Long>) {
        ids.chunked(CHUNK).forEach { chunk ->
            queries.deleteSearchRows(chunk)
            queries.deleteDocuments(chunk)
        }
    }

    private fun insert(document: RelationDocument) {
        queries.selectIdByKey(document.key).executeAsOneOrNull()?.let { delete(listOf(it)) }
        val id = queries.nextId().executeAsOne()
        queries.insertSearchRow(
            id,
            document.sourceReading,
            document.targetReading,
            document.sourceName,
            document.targetName,
        )
        queries.insertDocument(id, document.key, document.sourceId.toString(), document.targetId.toString())
    }

    override fun find(
        words: List<List<TermAlternative>>,
        limit: Int,
    ): List<RelationHit> {
        if (words.isEmpty() || limit <= 0) return emptyList()
        val found = matching(words)
        val keys = keysOf(found.ranks.keys)
        val best =
            found.ranks.entries
                .filter { it.key in keys }
                .sortedWith(compareBy<Map.Entry<Long, Double>> { it.value }.thenBy { keys.getValue(it.key) })
                .take(limit)
        val all = words.joinToString(" OR ") { "(" + expression(it, null) + ")" }
        return best.map { (id, _) ->
            val fromTarget = found.inTarget.getOrDefault(id, 0) > found.inSource.getOrDefault(id, 0)
            val column = if (fromTarget) TARGET_READING else SOURCE_READING
            RelationHit(keys.getValue(id), fromTarget, highlighted(id, all, column))
        }
    }

    /**
     * The rows where every word matches some text and at least one word matches a reading (FR-010), with the sum of
     * the best rank of each word (lower is better), and how many words matched the reading from the source and the
     * reading from the target of each row: a result is read from the target only when more words match it there.
     */
    private class Matching(
        val ranks: Map<Long, Double>,
        val inSource: Map<Long, Int>,
        val inTarget: Map<Long, Int>,
    )

    private fun matching(words: List<List<TermAlternative>>): Matching {
        val everyWord = words.map { alternatives -> rowsMatching(expression(alternatives, null)) }
        var candidates: Map<Long, Double> = everyWord.first()
        everyWord.drop(1).forEach { rows ->
            candidates = candidates.filterKeys { it in rows }.mapValues { (id, rank) -> rank + rows.getValue(id) }
        }
        if (candidates.isEmpty()) return Matching(emptyMap(), emptyMap(), emptyMap())
        val inSource = wordsMatching(words, "source_reading")
        val inTarget = wordsMatching(words, "target_reading")
        return Matching(candidates.filterKeys { it in inSource || it in inTarget }, inSource, inTarget)
    }

    /** For each row, how many of [words] match its [column]. */
    private fun wordsMatching(
        words: List<List<TermAlternative>>,
        column: String,
    ): Map<Long, Int> =
        words
            .flatMap { rowsMatching(expression(it, column)).keys }
            .groupingBy { it }
            .eachCount()

    /** The FTS5 expression for one searched word through any of its alternatives, in [column] or in every text. */
    private fun expression(
        alternatives: List<TermAlternative>,
        column: String?,
    ): String {
        val terms =
            alternatives.joinToString(" OR ") { alternative ->
                "\"" + alternative.term.replace("\"", "\"\"") + "\"" + if (alternative.prefix) "*" else ""
            }
        return if (column == null) terms else "$column : ($terms)"
    }

    /** The rows matching [expression], with their bm25 rank (lower is better), keyed by rowid. */
    private fun rowsMatching(expression: String): Map<Long, Double> =
        driver
            .executeQuery(
                null,
                "SELECT rowid, bm25(relation_search) FROM relation_search WHERE relation_search MATCH ?",
                { cursor ->
                    val out = mutableMapOf<Long, Double>()
                    while (cursor.next().value) out[cursor.getLong(0)!!] = cursor.getDouble(1)!!
                    QueryResult.Value(out)
                },
                1,
            ) { bindString(0, expression) }
            .value

    private fun keysOf(ids: Collection<Long>): Map<Long, String> =
        ids
            .chunked(CHUNK)
            .flatMap { chunk -> queries.selectKeysOfIds(chunk).executeAsList() }
            .associate { it.id to it.relation_key }

    /** The text of [column] of the row [id], with the matches of [expression] between the marks, as parts. */
    private fun highlighted(
        id: Long,
        expression: String,
        column: Int,
    ): List<FragmentPart> =
        driver
            .executeQuery(
                null,
                "SELECT highlight(relation_search, $column, char(1), char(2)) FROM relation_search " +
                    "WHERE relation_search MATCH ? AND rowid = ?",
                { cursor ->
                    val marked = if (cursor.next().value) cursor.getString(0).orEmpty() else ""
                    QueryResult.Value(partsOf(marked))
                },
                2,
            ) {
                bindString(0, expression)
                bindLong(1, id)
            }.value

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
}
