// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs.application

import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import kotlin.uuid.Uuid

/** What an entity is tied to, by kind of link (FR-011); the shape `links` gives, copied so no feature imports it. */
data class NpcLinkTies(
    val memberships: Int,
    val attitudes: Int,
    val frequents: Int,
    val operatesIn: Int,
    val about: Int,
    val highlights: Int,
    val mentionedIn: Int,
    /** Spec 016 FR-019: the objects the NPC has; they stay, only their link goes. */
    val items: Int = 0,
) {
    /** The counts of both. */
    operator fun plus(other: NpcLinkTies) =
        NpcLinkTies(
            memberships + other.memberships,
            attitudes + other.attitudes,
            frequents + other.frequents,
            operatesIn + other.operatesIn,
            about + other.about,
            highlights + other.highlights,
            mentionedIn + other.mentionedIn,
            items + other.items,
        )
}

/** The links of an entity for its deletion; wired to the `links` use cases in `apps/api` (ADR-0002). */
interface NpcDeletionLinks {
    /** The counts of the links of [entityId]; throws when it does not exist. */
    fun ties(entityId: Uuid): NpcLinkTies

    /** Turns the mentions of [entityId] into text and deletes every link from or to it, with its highlights. */
    fun removeAll(entityId: Uuid)
}

/** Removes the search document of an entity; wired to the search feature in `apps/api`. */
fun interface NpcDocumentRemover {
    fun remove(entityId: Uuid)
}

/** FR-011: what deleting the NPC takes with it. */
data class NpcImpact(
    val name: String,
    val ties: NpcLinkTies,
)

/** FR-011: the counts the deletion dialog shows. */
class NpcDeletionImpact(
    private val repository: NpcRepository,
    private val links: NpcDeletionLinks,
) {
    /** Reads only. Throws [NpcNotFound]. */
    operator fun invoke(id: Uuid): NpcImpact {
        val npc = repository.find(id) ?: throw NpcNotFound(id)
        return NpcImpact(npc.name, links.ties(id))
    }
}

/** FR-012: deletes the NPC, its links, its mentions (turned into text) and its search document, atomically. */
class DeleteNpc(
    private val repository: NpcRepository,
    private val links: NpcDeletionLinks,
    private val documents: NpcDocumentRemover,
    private val transactions: TransactionRunner,
) {
    /** Throws [NpcNotFound]; nothing changes then. */
    operator fun invoke(id: Uuid) {
        transactions.inTransaction {
            repository.find(id) ?: throw NpcNotFound(id)
            links.removeAll(id)
            repository.delete(id)
            documents.remove(id)
        }
    }
}
