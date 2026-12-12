// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * The free labels the entities of one type are classified by, for the "Tipo" and "Rol" filters (spec 017
 * FR-019-FR-026). A classification only classifies: choosing a label changes nothing and gives it no behaviour.
 */
interface Classification {
    /** Whether the labels are types ("Tipo") or roles ("Rol"). */
    val kind: ClassificationKind

    /**
     * One [ClassLabel] per entity and label, as written; the same label may repeat, in other spelling too. An entity
     * with no label has none.
     */
    fun labels(): List<ClassLabel>
}

/** What a [Classification] calls its labels (spec 017 FR-019, FR-020). */
enum class ClassificationKind {
    /** The free types of locations, organizations, concepts and objects: the filter "Tipo". */
    TYPE,

    /** The roles of NPCs and PCs, with the names of their classes or trades: the filter "Rol". */
    ROLE,
}

/** One [label] of the entity [id], as written, with the creation time of the entity (the oldest spelling wins). */
data class ClassLabel(
    val id: Uuid,
    val label: String,
    val createdAt: Instant,
)
