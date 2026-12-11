// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import kotlin.uuid.Uuid

/** Persistence of the classes of the open campaign. Implemented by the persistence adapter. */
interface CharacterClassRepository {
    fun insert(characterClass: CharacterClass)

    /** Replaces the stored values of the class with the same id. */
    fun update(characterClass: CharacterClass)

    fun find(id: Uuid): CharacterClass?

    /** Classes whose name has the same [NameKey], in no particular order. */
    fun findByNameKey(key: NameKey): List<CharacterClass>

    /** Every class, in no particular order. */
    fun all(): List<CharacterClass>

    /** Removes the class; its links and search document are removed by the caller. */
    fun delete(id: Uuid)

    fun count(): Int
}

/** Keeps the search document of a class in sync; wired to the search feature in `apps/api`. */
fun interface CharacterClassSearchIndexer {
    fun index(document: SearchDocument)
}

/**
 * Synchronises the mentions of the description of a class and returns the canonical text to store (spec 007 FR-003,
 * FR-004); wired to `links` in `apps/api`. Called inside the write transaction, before indexing.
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
 * Called inside the write transaction after the name of a class changed, so the texts that mention it carry the new
 * name and are reindexed (spec 007 FR-010); wired to `links` in `apps/api`.
 */
fun interface EntityRenamed {
    fun renamed(entityId: Uuid)
}

/**
 * The common knowledge block of a class, read for its search document; wired to `knowledge` in `apps/api` (ADR-0002).
 */
interface CharacterClassCommonKnowledge {
    /** The Markdown of the block of [id], or null when there is none. */
    fun text(id: Uuid): String?

    /** The plain text of the bold spans of the block of [id], or null when there is none. */
    fun emphasis(id: Uuid): String?
}

/**
 * What deleting a class does to the common knowledge copies; wired to `knowledge` in `apps/api` (spec 008 FR-004,
 * FR-010).
 */
interface CharacterClassKnowledge {
    /** How many PCs keep a copy of the block of [id]. */
    fun copiesKept(id: Uuid): Int

    /** Deletes the block of [id] and keeps its copies, which store [lastName] from now on. */
    fun sourceRemoved(
        id: Uuid,
        lastName: String,
    )
}
