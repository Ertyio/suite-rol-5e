// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.concepts.application

import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import kotlin.uuid.Uuid

/** What a concept is tied to (spec 014 FR-008); the shape `links` gives, copied so no feature imports it. Its free
 * relations are counted by the REST layer with those of every type (spec 009 FR-019). */
data class WorldConceptLinkTies(
    /** Texts of other entities that mention the concept. */
    val mentionedIn: Int,
    /** Information items about the concept. */
    val informationItems: Int,
)

/** The links of an entity for its deletion; wired to the `links` use cases in `apps/api` (ADR-0002). */
interface WorldConceptDeletionLinks {
    /** The counts of the links of [entityId]; throws when it does not exist. */
    fun ties(entityId: Uuid): WorldConceptLinkTies

    /** Turns the mentions of [entityId] into text and deletes every link from or to it. */
    fun removeAll(entityId: Uuid)
}

/** Removes the search document of an entity; wired to the search feature in `apps/api`. */
fun interface WorldConceptDocumentRemover {
    fun remove(entityId: Uuid)
}

/** Spec 014 FR-008: what deleting the concept takes with it. */
data class WorldConceptImpact(
    val name: String,
    val ties: WorldConceptLinkTies,
    /** How many PCs keep a copy of the block, which survives the deletion (spec 008 FR-020). */
    val copiesKept: Int,
)

/** Spec 014 FR-008: the counts the deletion dialog shows. */
class WorldConceptDeletionImpact(
    private val repository: WorldConceptRepository,
    private val links: WorldConceptDeletionLinks,
    private val knowledge: WorldConceptKnowledge,
) {
    /** Reads only. Throws [WorldConceptNotFound]. */
    operator fun invoke(id: Uuid): WorldConceptImpact {
        val concept = repository.find(id) ?: throw WorldConceptNotFound(id)
        return WorldConceptImpact(concept.name, links.ties(id), knowledge.copiesKept(id))
    }
}

/**
 * Spec 014 FR-008: deletes the concept, its block (the copies stay), its links, its mentions (turned into text) and its
 * search document, atomically.
 */
class DeleteWorldConcept(
    private val repository: WorldConceptRepository,
    private val links: WorldConceptDeletionLinks,
    private val knowledge: WorldConceptKnowledge,
    private val documents: WorldConceptDocumentRemover,
    private val transactions: TransactionRunner,
) {
    /** Throws [WorldConceptNotFound]; nothing changes then. */
    operator fun invoke(id: Uuid) {
        transactions.inTransaction {
            val concept = repository.find(id) ?: throw WorldConceptNotFound(id)
            knowledge.sourceRemoved(id, concept.name)
            links.removeAll(id)
            repository.delete(id)
            documents.remove(id)
        }
    }
}
