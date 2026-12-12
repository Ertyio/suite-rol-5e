// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.items.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.items.domain.Item
import kotlin.uuid.Uuid

/** Persistence of the objects of the open campaign. Implemented by the persistence adapter. */
interface ItemRepository {
    /** Stores a new object with its types. */
    fun insert(item: Item)

    /** Replaces the stored values and types of the item with the same id. */
    fun update(item: Item)

    fun find(id: Uuid): Item?

    /** Objects whose name has the same [NameKey], in no particular order. */
    fun findByNameKey(key: NameKey): List<Item>

    /** Every object, in no particular order. */
    fun all(): List<Item>

    /**
     * The distinct types in use, in order of first use (the oldest object that has a type first); case and accent
     * variants of one type may repeat, as an imported package may bring them.
     */
    fun allTypes(): List<String>

    /** Removes the object and its types; its links and search document are removed by the caller. */
    fun delete(id: Uuid)

    fun count(): Int
}

/** Keeps the search document of an object in sync; wired to the search feature in `apps/api` (spec 016 FR-006). */
fun interface ItemSearchIndexer {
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

/** The search document of [item]. */
internal fun searchDocumentOf(item: Item): SearchDocument = item.toSearchDocument()
