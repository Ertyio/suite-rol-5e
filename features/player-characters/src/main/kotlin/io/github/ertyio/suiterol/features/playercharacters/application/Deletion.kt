// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters.application

import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import kotlin.uuid.Uuid

/** What an entity is tied to, by kind of link (FR-011); the shape `links` gives, copied so no feature imports it. */
data class PcLinkTies(
    val memberships: Int,
    val attitudes: Int,
    val frequents: Int,
    val operatesIn: Int,
    val about: Int,
    val highlights: Int,
    val mentionedIn: Int,
    /** Spec 016 FR-019: the objects the PC has; they stay, only their link goes. */
    val items: Int = 0,
) {
    /** The counts of both. */
    operator fun plus(other: PcLinkTies) =
        PcLinkTies(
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
interface PcDeletionLinks {
    /** The counts of the links of [entityId]; throws when it does not exist. */
    fun ties(entityId: Uuid): PcLinkTies

    /** Turns the mentions of [entityId] into text and deletes every link from or to it, with its highlights. */
    fun removeAll(entityId: Uuid)
}

/** Removes the search document of an entity; wired to the search feature in `apps/api`. */
fun interface PcDocumentRemover {
    fun remove(entityId: Uuid)
}

/** What deleting a PC does to its common knowledge copies; wired to `knowledge` in `apps/api` (spec 008 FR-020). */
interface PcKnowledge {
    /** How many copies the PC holds. */
    fun copiesOf(pcId: Uuid): Int

    /** Deletes every copy of the PC. */
    fun pcRemoved(pcId: Uuid)
}

/** FR-011: what deleting the PC takes with it. */
data class PcImpact(
    val name: String,
    val ties: PcLinkTies,
    /** The copies of common knowledge it holds, which are deleted with it (spec 008 FR-020). */
    val copies: Int,
)

/** FR-011: the counts the deletion dialog shows. */
class PcDeletionImpact(
    private val repository: PcRepository,
    private val links: PcDeletionLinks,
    private val knowledge: PcKnowledge,
) {
    /** Reads only. Throws [PcNotFound]. */
    operator fun invoke(id: Uuid): PcImpact {
        val pc = repository.find(id) ?: throw PcNotFound(id)
        return PcImpact(pc.name, links.ties(id), knowledge.copiesOf(id))
    }
}

/**
 * FR-012: deletes the PC, its copies of common knowledge, its links, its mentions (turned into text) and its search
 * document, atomically.
 */
class DeletePc(
    private val repository: PcRepository,
    private val links: PcDeletionLinks,
    private val knowledge: PcKnowledge,
    private val documents: PcDocumentRemover,
    private val transactions: TransactionRunner,
) {
    /** Throws [PcNotFound]; nothing changes then. */
    operator fun invoke(id: Uuid) {
        transactions.inTransaction {
            repository.find(id) ?: throw PcNotFound(id)
            knowledge.pcRemoved(id)
            links.removeAll(id)
            repository.delete(id)
            documents.remove(id)
        }
    }
}
