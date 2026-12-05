// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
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
