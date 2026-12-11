// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.domain

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchTraits

/** What the search needs to know of each entity type (spec 015 FR-009); the owners of the types declare it. */
interface SearchRules {
    /**
     * The weak-field rule (spec 008 plan section 2.3, replacing the information-only rule of spec 007 FR-016): a field
     * is weak when a match in it says little about what the entity is, such as the text of an information item or a
     * common knowledge block. A result is weak when every field it matches in is weak.
     */
    fun isWeakField(
        type: EntityType,
        field: String,
    ): Boolean

    /** Whether a result of [type] takes its name and its marks from the summary, because it can have no name. */
    fun namedBySummary(type: EntityType): Boolean
}

/** The [SearchRules] given by the [SearchTraits] of each type; the common knowledge is weak for every type. */
class TraitSearchRules(
    private val traitsOf: (EntityType) -> SearchTraits,
) : SearchRules {
    override fun isWeakField(
        type: EntityType,
        field: String,
    ): Boolean = field == COMMON_KNOWLEDGE_FIELD || field in traitsOf(type).weakFields

    override fun namedBySummary(type: EntityType): Boolean = traitsOf(type).namedBySummary
}
