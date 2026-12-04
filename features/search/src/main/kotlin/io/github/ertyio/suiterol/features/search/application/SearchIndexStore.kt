// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.search.domain.FragmentPart

/** One way a searched word may match an indexed word: by [prefix] (beginning of a word) or exactly. */
data class TermAlternative(
    /** The folded term. */
    val term: String,
    val prefix: Boolean,
)

/** The best matching field of an entity: [parts] is the whole field text with the matches highlighted. */
data class IndexHit(
    val ref: EntityRef,
    val name: String,
    val disambiguator: String?,
    val field: String,
    val parts: List<FragmentPart>,
)

/** Port towards the full-text index of the open campaign (ADR-0010). */
interface SearchIndexStore {
    /** Replaces every indexed field of [document]'s entity by the fields of [document]. */
    fun replace(document: SearchDocument)

    /** Removes every indexed field of [ref]. */
    fun remove(ref: EntityRef)

    /**
     * The entities having a field that matches every searched word, i.e. one of the alternatives of each
     * element of [words]. One hit per entity, with its best field: one of [nameFields] first, then the
     * best ranked. Entities with a hit in [nameFields] come before the others. At most [limit] hits.
     */
    fun find(
        words: List<List<TermAlternative>>,
        nameFields: Set<String>,
        limit: Int,
    ): List<IndexHit>

    /** The distinct folded terms of the index that are at least [minLength] characters long. */
    fun vocabulary(minLength: Int): List<String>
}
