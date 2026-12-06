// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.organizations.domain.Organization
import kotlin.uuid.Uuid

/** Persistence of the organizations of the open campaign. Implemented by the persistence adapter. */
interface OrganizationRepository {
    /** Stores a new organization with its types. */
    fun insert(organization: Organization)

    /** Replaces the stored values and types of the organization with the same id. */
    fun update(organization: Organization)

    fun find(id: Uuid): Organization?

    /** Organizations whose name has the same [NameKey], in no particular order. */
    fun findByNameKey(key: NameKey): List<Organization>

    /** Every organization, in no particular order. */
    fun all(): List<Organization>

    /** The distinct types in use (case variants may repeat). */
    fun allTypes(): List<String>

    /** Removes the organization and its types; its links and search document are removed by the caller. */
    fun delete(id: Uuid)

    fun count(): Int
}

/**
 * Called inside the write transaction after an organization's name or disambiguator changed, so the search documents
 * of its members, which index both (FR-022, FR-023), are rebuilt; wired to `links` in `apps/api`. The write is
 * already visible to the callee.
 */
fun interface OrganizationRenamed {
    fun renamed(organizationId: Uuid)
}

/** Keeps the search document of an organization in sync; wired to the search feature in `apps/api` (FR-023). */
fun interface OrganizationSearchIndexer {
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
 * The common knowledge block of an organization, read for its search document so that no write drops it from the
 * index; wired to `knowledge` in `apps/api` (ADR-0002, spec 008 FR-019).
 */
interface OrganizationCommonKnowledge {
    /** The Markdown of the block of [id], or null when there is none. */
    fun text(id: Uuid): String?

    /** The plain text of the bold spans of the block of [id], or null when there is none. */
    fun emphasis(id: Uuid): String?
}

/**
 * What deleting an organization does to the common knowledge copies; wired to `knowledge` in `apps/api` (spec 008
 * FR-010, FR-020).
 */
interface OrganizationKnowledge {
    /** How many PCs keep a copy of the block of [id]. */
    fun copiesKept(id: Uuid): Int

    /** Deletes the block of [id] and keeps its copies, which store [lastName] from now on. */
    fun sourceRemoved(
        id: Uuid,
        lastName: String,
    )
}

/** The search document of [organization] with its block read through [knowledge]. */
internal fun searchDocumentOf(
    organization: Organization,
    knowledge: OrganizationCommonKnowledge,
): SearchDocument = organization.toSearchDocument(knowledge.text(organization.id), knowledge.emphasis(organization.id))
