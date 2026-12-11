// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.concepts.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.concepts.domain.WorldConcept
import kotlin.uuid.Uuid

/** Persistence of the concepts of the open campaign. Implemented by the persistence adapter. */
interface WorldConceptRepository {
    /** Stores a new concept with its types. */
    fun insert(concept: WorldConcept)

    /** Replaces the stored values and types of the concept with the same id. */
    fun update(concept: WorldConcept)

    fun find(id: Uuid): WorldConcept?

    /** Concepts whose name has the same [NameKey], in no particular order. */
    fun findByNameKey(key: NameKey): List<WorldConcept>

    /** Every concept, in no particular order. */
    fun all(): List<WorldConcept>

    /**
     * The distinct types in use, in order of first use (the oldest concept that has a type first); case and accent
     * variants of one type may repeat, as an imported package may bring them.
     */
    fun allTypes(): List<String>

    /** Removes the concept and its types; its links and search document are removed by the caller. */
    fun delete(id: Uuid)

    fun count(): Int
}

/** Keeps the search document of a concept in sync; wired to the search feature in `apps/api` (spec 014 FR-006). */
fun interface WorldConceptSearchIndexer {
    fun index(document: SearchDocument)
}

/**
 * Synchronises the mentions of a long text of an entity of this feature and returns the canonical text to store
 * (spec 007 FR-003, FR-004); wired to `links` in `apps/api`. Called inside the write transaction, before indexing.
 */
fun interface TextMentions {
    /** [markdown] null means no text. */
    fun sync(
        entityId: Uuid,
        field: MentionField,
        markdown: String?,
    ): String?
}

/**
 * Called inside the write transaction after the name or disambiguator of an entity of this feature changed, so the
 * texts that mention it carry the new name and are reindexed (FR-010); wired to `links` in `apps/api`.
 */
fun interface EntityRenamed {
    fun renamed(entityId: Uuid)
}

/**
 * The common knowledge block of a concept, read for its search document so that no write drops it from the
 * index; wired to `knowledge` in `apps/api` (ADR-0002, spec 008 FR-019).
 */
interface WorldConceptCommonKnowledge {
    /** The Markdown of the block of [id], or null when there is none. */
    fun text(id: Uuid): String?

    /** The plain text of the bold spans of the block of [id], or null when there is none. */
    fun emphasis(id: Uuid): String?
}

/**
 * What deleting a concept does to the common knowledge copies; wired to `knowledge` in `apps/api` (spec 008
 * FR-010, FR-020).
 */
interface WorldConceptKnowledge {
    /** How many PCs keep a copy of the block of [id]. */
    fun copiesKept(id: Uuid): Int

    /** Deletes the block of [id] and keeps its copies, which store [lastName] from now on. */
    fun sourceRemoved(
        id: Uuid,
        lastName: String,
    )
}

/** The search document of [concept] with its block read through [knowledge]. */
internal fun searchDocumentOf(
    concept: WorldConcept,
    knowledge: WorldConceptCommonKnowledge,
): SearchDocument = concept.toSearchDocument(knowledge.text(concept.id), knowledge.emphasis(concept.id))
