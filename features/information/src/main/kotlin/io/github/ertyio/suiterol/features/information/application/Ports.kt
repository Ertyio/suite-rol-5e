// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.information.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.information.domain.InfoItem
import kotlin.uuid.Uuid

/** Persistence of the information items of the open campaign. Implemented by the persistence adapter. */
interface InfoItemRepository {
    fun insert(item: InfoItem)

    /** Replaces the stored values of the item with the same id. */
    fun update(item: InfoItem)

    fun find(id: Uuid): InfoItem?

    /** Removes the item; its links and search document are removed by the caller. */
    fun delete(id: Uuid)

    /**
     * Every item whose `draft` and `rumor` equal the given values (a null value does not filter), the most
     * recently changed first.
     */
    fun all(
        draft: Boolean?,
        rumor: Boolean?,
    ): List<InfoItem>

    fun count(): Int
}

/** Keeps the search document of an item in sync; wired to the search feature in `apps/api` (FR-016). */
interface InfoSearchIndexer {
    fun index(document: SearchDocument)

    fun remove(ref: EntityRef)
}

/** Converts Markdown into plain text; implemented by `adapters/markdown`. */
fun interface PlainText {
    /** The plain text of [markdown]: no formatting marks, with every line break kept. */
    fun convert(markdown: String): String
}

/** The `ABOUT` links of the items; wired to the `links` use cases in `apps/api` (ADR-0002). */
interface AboutLinks {
    /**
     * Links the item to the entity [entityId] (a PC, NPC, location or organization); true when the link is new.
     * Throws (a not-found error of `links`) when the entity does not exist; nothing is stored then.
     */
    fun add(
        itemId: Uuid,
        entityId: Uuid,
    ): Boolean

    /** Removes the link; true when there was one. */
    fun remove(
        itemId: Uuid,
        entityId: Uuid,
    ): Boolean

    /** The entities each of [itemIds] is about; items without links are absent. */
    fun targetsOf(itemIds: Collection<Uuid>): Map<Uuid, List<EntitySummary>>

    /** The ids of the items about the entity [entityId]. */
    fun itemsAbout(entityId: Uuid): Set<Uuid>

    /** Removes every link of the item. */
    fun removeAll(itemId: Uuid)
}
