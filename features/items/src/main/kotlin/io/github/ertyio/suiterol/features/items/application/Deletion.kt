// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.items.application

import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import kotlin.uuid.Uuid

/**
 * What an object is tied to (spec 016 FR-008); the shape `links` gives, copied so no feature imports it. Its free
 * relations are counted by the REST layer with those of every type (spec 009 FR-019). The holders and the locations
 * of the object are the PCs and NPCs that have it and the locations it is in (spec 016 FR-008).
 */
data class ItemLinkTies(
    /** Texts of other entities that mention the object. */
    val mentionedIn: Int,
    /** Information items about the object. */
    val informationItems: Int,
    /** PCs and NPCs that have the object ("Tiene"); they stay. */
    val holders: Int = 0,
    /** Locations the object is in ("Está en"); they stay. */
    val locations: Int = 0,
)

/** The links of an entity for its deletion; wired to the `links` use cases in `apps/api` (ADR-0002). */
interface ItemDeletionLinks {
    /** The counts of the links of [entityId]; throws when it does not exist. */
    fun ties(entityId: Uuid): ItemLinkTies

    /** Turns the mentions of [entityId] into text and deletes every link from or to it. */
    fun removeAll(entityId: Uuid)
}

/** Removes the search document of an entity; wired to the search feature in `apps/api`. */
fun interface ItemDocumentRemover {
    fun remove(entityId: Uuid)
}

/** Spec 016 FR-008: what deleting the object takes with it. */
data class ItemImpact(
    val name: String,
    val ties: ItemLinkTies,
)

/** Spec 016 FR-008: the counts the deletion dialog shows. */
class ItemDeletionImpact(
    private val repository: ItemRepository,
    private val links: ItemDeletionLinks,
) {
    /** Reads only. Throws [ItemNotFound]. */
    operator fun invoke(id: Uuid): ItemImpact {
        val item = repository.find(id) ?: throw ItemNotFound(id)
        return ItemImpact(item.name, links.ties(id))
    }
}

/**
 * Spec 016 FR-008: deletes the object, its links, its mentions (turned into text) and its search document,
 * atomically.
 */
class DeleteItem(
    private val repository: ItemRepository,
    private val links: ItemDeletionLinks,
    private val documents: ItemDocumentRemover,
    private val transactions: TransactionRunner,
) {
    /** Throws [ItemNotFound]; nothing changes then. */
    operator fun invoke(id: Uuid) {
        transactions.inTransaction {
            repository.find(id) ?: throw ItemNotFound(id)
            links.removeAll(id)
            repository.delete(id)
            documents.remove(id)
        }
    }
}
