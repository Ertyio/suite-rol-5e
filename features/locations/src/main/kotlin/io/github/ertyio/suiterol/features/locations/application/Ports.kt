// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.locations.domain.Location
import kotlin.uuid.Uuid

/** Persistence of the locations of the open campaign. Implemented by the persistence adapter. */
interface LocationRepository {
    /** Stores a new location with its types. */
    fun insert(location: Location)

    /** Replaces the stored values and types of the location with the same id. */
    fun update(location: Location)

    fun find(id: Uuid): Location?

    /** Locations whose name has the same [NameKey], in no particular order. */
    fun findByNameKey(key: NameKey): List<Location>

    /** The locations directly inside [parentId], in no particular order. */
    fun childrenOf(parentId: Uuid): List<Location>

    /** Every location of the campaign, in no particular order. */
    fun all(): List<Location>

    /** The distinct type tags in use (case variants may repeat). */
    fun allTypes(): List<String>

    /** Removes the location and its types; its links and search document are removed by the caller. */
    fun delete(id: Uuid)

    /** Sets [toParentId] (null: the root) as the parent of every location directly inside [fromParentId]. */
    fun moveChildren(
        fromParentId: Uuid,
        toParentId: Uuid?,
    )

    fun count(): Int
}

/** Keeps the search document of a location in sync; wired to the search feature in `apps/api` (FR-026). */
fun interface LocationSearchIndexer {
    fun index(document: SearchDocument)
}

/**
 * Called inside the write transaction after a location was renamed (name or disambiguator) or moved, so the search
 * documents of the NPCs that frequent it or a location inside it are rebuilt (FR-026); wired in `apps/api`.
 */
fun interface LocationRenamedOrMoved {
    fun changed(locationId: Uuid)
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
 * The common knowledge block of a location, read for its search document so that no write drops it from the
 * index; wired to `knowledge` in `apps/api` (ADR-0002, spec 008 FR-019).
 */
interface LocationCommonKnowledge {
    /** The Markdown of the block of [id], or null when there is none. */
    fun text(id: Uuid): String?

    /** The plain text of the bold spans of the block of [id], or null when there is none. */
    fun emphasis(id: Uuid): String?
}

/**
 * What deleting a location does to the common knowledge copies; wired to `knowledge` in `apps/api` (spec 008 FR-010,
 * FR-020).
 */
interface LocationKnowledge {
    /** How many PCs keep a copy of the block of [id]. */
    fun copiesKept(id: Uuid): Int

    /** Deletes the block of [id] and keeps its copies, which store [lastName] from now on. */
    fun sourceRemoved(
        id: Uuid,
        lastName: String,
    )
}

/** The search document of [location] with its block read through [knowledge]. */
internal fun searchDocumentOf(
    location: Location,
    knowledge: LocationCommonKnowledge,
): SearchDocument = location.toSearchDocument(knowledge.text(location.id), knowledge.emphasis(location.id))
