// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.ClassLabel
import io.github.ertyio.suiterol.core.entitygraph.Classification
import io.github.ertyio.suiterol.core.entitygraph.ClassificationKind
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import kotlin.uuid.Uuid

/** One value of a "Tipo" or "Rol" filter and how many entities have it (spec 017 FR-019). */
data class FilterValue(
    val value: String,
    val count: Int,
)

/** The values of the filter of one entity type, in alphabetical order, and what they call themselves. */
data class ClassificationValues(
    val kind: ClassificationKind,
    val values: List<FilterValue>,
)

/** The comparison key of a label or a chosen value: ignoring case, accents and extra spaces (spec 017 FR-025). */
private fun ClassLabel.key(): String = NameKey.of(label).value

/**
 * The values of the filter of an entity type, read from its [Classification] (spec 017 FR-019, FR-020, FR-025):
 * labels that differ only in case or accents are one value, shown as written in the oldest entity that has it, with
 * the number of distinct entities that have it, in alphabetical order of the folded value. Strict: a value covers
 * only the entities that have exactly it (FR-021). [classificationOf] gives null for a type without filter.
 */
class FilterValues(
    private val classificationOf: (EntityType) -> Classification?,
) {
    /** Null when [type] has no classification. */
    operator fun invoke(type: EntityType): ClassificationValues? {
        val classification = classificationOf(type) ?: return null
        val byKey = classification.labels().filter { it.label.isNotBlank() }.groupBy { it.key() }
        val values =
            byKey.toSortedMap().values.map { group ->
                val oldest = group.minBy { it.createdAt }
                FilterValue(oldest.label.trim(), group.map { it.id }.distinct().size)
            }
        return ClassificationValues(classification.kind, values)
    }
}

/**
 * The ids of the entities of a type that have any of some values, compared ignoring case and accents (spec 017
 * FR-019, FR-024, FR-025). [classificationOf] gives null for a type without filter.
 */
class ClassifiedIds(
    private val classificationOf: (EntityType) -> Classification?,
) {
    /** Null when [type] has no classification. An empty [values] set matches no entity. */
    operator fun invoke(
        type: EntityType,
        values: Set<String>,
    ): Set<Uuid>? {
        val classification = classificationOf(type) ?: return null
        val wanted = values.map { NameKey.of(it).value }.toSet()
        return classification
            .labels()
            .filter { it.key() in wanted }
            .map { it.id }
            .toSet()
    }
}
