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
import io.github.ertyio.suiterol.features.search.domain.FragmentPart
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
    ): List<IndexHit> {
        if (words.isEmpty() || limit <= 0) return emptyList()
        return matchingRows(matchExpression(words), nameFields)
            .distinctBy { it.ref }
            .take(limit)
            .map { row ->
                val name = textOf(row.ref, "name").orEmpty()
                IndexHit(row.ref, name, textOf(row.ref, "disambiguator"), row.field, row.parts)
            }
    }

    private class Row(
        val ref: EntityRef,
        val field: String,
        val parts: List<FragmentPart>,
    )

    /** Rows that match, name group first and then best ranked, so the first row of an entity is its best. */
    private fun matchingRows(
        expression: String,
        nameFields: Set<String>,
    ): List<Row> {
        val marks = nameFields.joinToString(",") { "?" }
        val sql =
            "SELECT entity_type, entity_id, field, highlight(search_entry, 3, char(1), char(2)) " +
                "FROM search_entry WHERE search_entry MATCH ? " +
                "ORDER BY (field IN ($marks)) DESC, bm25(search_entry), rowid"
        return driver
            .executeQuery(
                null,
                sql,
                { cursor ->
                    val out = mutableListOf<Row>()
                    while (cursor.next().value) {
                        val type = EntityType.valueOf(cursor.getString(0)!!)
                        val ref = EntityRef(type, Uuid.parse(cursor.getString(1)!!))
                        out += Row(ref, cursor.getString(2)!!, partsOf(cursor.getString(3).orEmpty()))
                    }
                    QueryResult.Value(out)
                },
                1 + nameFields.size,
            ) {
                bindString(0, expression)
                nameFields.forEachIndexed { index, field -> bindString(index + 1, field) }
            }.value
    }

    private fun textOf(
        ref: EntityRef,
        field: String,
    ): String? = queries.fieldText(ref.type.name, ref.id.toString(), field).executeAsOneOrNull()?.text

    private fun matchExpression(words: List<List<TermAlternative>>): String =
        words.joinToString(" AND ") { alternatives ->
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
}
