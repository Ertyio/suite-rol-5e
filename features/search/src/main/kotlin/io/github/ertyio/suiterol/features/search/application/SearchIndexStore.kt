// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.search.domain.FragmentPart

/** One way a searched word may match an indexed word: by [prefix] (beginning of a word) or exactly. */
data class TermAlternative(
    /** The folded term. */
    val term: String,
    val prefix: Boolean,
)

/** The best matching field of an entity: [parts] is the whole field text with the matches highlighted
 * (empty when [field] is in the name group). */
data class IndexHit(
    val ref: EntityRef,
    val name: String,
    val disambiguator: String?,
    val field: String,
    val parts: List<FragmentPart>,
    /**
     * True when some searched word matches in a name field or in the `emphasis` field (spec 007 FR-016), whatever
     * the best field of [parts] is.
     */
    val strong: Boolean = false,
    /**
     * True when every field the entity matches in is weak (spec 008, the weak-field rule): the text of an information
     * item or a common knowledge block. Weak hits go after every other (spec 007 FR-016). It defaults to the
     * information-only rule of spec 007 for stores that only tell [strong].
     */
    val weak: Boolean = ref.type == EntityType.INFORMATION && !strong,
)

/** Port towards the full-text index of the open campaign (ADR-0010). */
interface SearchIndexStore {
    /** Replaces every indexed field of [document]'s entity by the fields of [document]. */
    fun replace(document: SearchDocument)

    /** Removes every indexed field of [ref]. */
    fun remove(ref: EntityRef)

    /** Removes the indexed rows called [field] of every entity (a field that is no longer indexed). */
    fun removeField(field: String)

    /**
     * The entities in which every element of [words] (one of its alternatives) matches some field, the
     * words possibly in different fields. Entities whose words all match in [nameFields] come first, then
     * the others, each group by relevance. One hit per entity: for the name group any of its [nameFields]
     * (parts may be empty), otherwise the best field outside [nameFields] with its highlighted parts (the `emphasis`
     * field only when no other field matches). [IndexHit.strong] tells that a word matches in a name field or in
     * `emphasis` or in `commonKnowledgeEmphasis`. Hits whose every matched field is weak ([IndexHit.weak]: the text of
     * an information item, a common knowledge block) come after every other hit (spec 007 FR-016, spec 008), so the
     * [limit] never keeps one in place of a later hit.
     * Only entities whose type is in [types] (every type when empty), applied before the [limit]. At most [limit] hits.
     */
    fun find(
        words: List<List<TermAlternative>>,
        nameFields: Set<String>,
        limit: Int,
        types: Set<EntityType> = emptySet(),
    ): List<IndexHit>

    /** The distinct folded terms of the index that are at least [minLength] characters long. */
    fun vocabulary(minLength: Int): List<String>
}
