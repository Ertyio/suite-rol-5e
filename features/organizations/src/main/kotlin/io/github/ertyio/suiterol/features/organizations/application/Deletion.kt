// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations.application

import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import kotlin.uuid.Uuid

/** What an entity is tied to, by kind of link (FR-011); the shape `links` gives, copied so no feature imports it. */
data class OrganizationLinkTies(
    val memberships: Int,
    val attitudes: Int,
    val frequents: Int,
    val operatesIn: Int,
    val about: Int,
    val highlights: Int,
    val mentionedIn: Int,
) {
    /** The counts of both. */
    operator fun plus(other: OrganizationLinkTies) =
        OrganizationLinkTies(
            memberships + other.memberships,
            attitudes + other.attitudes,
            frequents + other.frequents,
            operatesIn + other.operatesIn,
            about + other.about,
            highlights + other.highlights,
            mentionedIn + other.mentionedIn,
        )
}

/** The links of an entity for its deletion; wired to the `links` use cases in `apps/api` (ADR-0002). */
interface OrganizationDeletionLinks {
    /** The counts of the links of [entityId]; throws when it does not exist. */
    fun ties(entityId: Uuid): OrganizationLinkTies

    /** Turns the mentions of [entityId] into text and deletes every link from or to it, with its highlights. */
    fun removeAll(entityId: Uuid)
}

/** Removes the search document of an entity; wired to the search feature in `apps/api`. */
fun interface OrganizationDocumentRemover {
    fun remove(entityId: Uuid)
}

/** FR-011: what deleting the organization takes with it. */
data class OrganizationImpact(
    val name: String,
    val ties: OrganizationLinkTies,
    /** How many PCs keep a copy of the block, which survives the deletion (spec 008 FR-020). */
    val copiesKept: Int,
)

/** FR-011: the counts the deletion dialog shows. */
class OrganizationDeletionImpact(
    private val repository: OrganizationRepository,
    private val links: OrganizationDeletionLinks,
    private val knowledge: OrganizationKnowledge,
) {
    /** Reads only. Throws [OrganizationNotFound]. */
    operator fun invoke(id: Uuid): OrganizationImpact {
        val organization = repository.find(id) ?: throw OrganizationNotFound(id)
        return OrganizationImpact(organization.name, links.ties(id), knowledge.copiesKept(id))
    }
}

/**
 * FR-012: deletes the organization, its block (the copies stay), its links, its mentions (turned into text) and its
 * search document, atomically.
 */
class DeleteOrganization(
    private val repository: OrganizationRepository,
    private val links: OrganizationDeletionLinks,
    private val knowledge: OrganizationKnowledge,
    private val documents: OrganizationDocumentRemover,
    private val transactions: TransactionRunner,
) {
    /** Throws [OrganizationNotFound]; nothing changes then. */
    operator fun invoke(id: Uuid) {
        transactions.inTransaction {
            val organization = repository.find(id) ?: throw OrganizationNotFound(id)
            knowledge.sourceRemoved(id, organization.name)
            links.removeAll(id)
            repository.delete(id)
            documents.remove(id)
        }
    }
}
