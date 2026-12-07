// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.LocationOfOrganization
import io.github.ertyio.suiterol.features.links.domain.OrganizationAtLocation
import io.github.ertyio.suiterol.features.links.domain.OrganizationMember
import io.github.ertyio.suiterol.features.links.domain.OrganizationOfNpc
import io.github.ertyio.suiterol.features.links.domain.OrganizationOfPc
import io.github.ertyio.suiterol.features.links.domain.summaryOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The NPC or PC with this id; throws [EntityNotFound] when there is neither. */
private fun EntityDirectory.member(id: Uuid): EntityRef =
    listOf(npcRef(id), pcRef(id)).firstOrNull { summary(it) != null } ?: throw EntityNotFound(npcRef(id))

/** FR-014: an NPC or a PC joins an organization; adding it again changes nothing. */
class AddMember(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val membershipChanged: MembershipChanged,
    private val relationsChanged: RelationsChanged,
) {
    /** Throws [EntityNotFound] when the organization does not exist or [memberId] is not an NPC or a PC. */
    operator fun invoke(
        organizationId: Uuid,
        memberId: Uuid,
    ) {
        transactions.inTransaction {
            val organization = directory.require(organizationRef(organizationId)).ref
            val member = directory.member(memberId)
            val link = Link(Uuid.generateV7(), LinkKind.MEMBER_OF, member, organization, clock.now())
            if (repository.insertIfAbsent(link)) {
                membershipChanged.changed(member)
                relationsChanged.changed(member, organization)
            }
        }
    }
}

/** FR-014: a member leaves an organization; removing one that is not a member changes nothing. */
class RemoveMember(
    private val repository: LinkRepository,
    private val transactions: TransactionRunner,
    private val membershipChanged: MembershipChanged,
    private val relationsChanged: RelationsChanged,
) {
    operator fun invoke(
        organizationId: Uuid,
        memberId: Uuid,
    ) {
        transactions.inTransaction {
            val link = repository.find(LinkKind.MEMBER_OF, memberId, organizationId)
            if (link != null && repository.delete(LinkKind.MEMBER_OF, memberId, organizationId)) {
                membershipChanged.changed(link.source)
                relationsChanged.changed(link.source, link.target)
            }
        }
    }
}

private fun memberGroup(summary: EntitySummary): Int =
    when {
        summary.ref.type == EntityType.NPC -> 0
        !summary.inactive -> 1
        else -> 2
    }

/** FR-013, FR-005: the members, NPCs first, then active PCs, then inactive PCs, each group by name. */
class MembersOfOrganization(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /** Throws [EntityNotFound] when the organization does not exist. */
    operator fun invoke(organizationId: Uuid): List<OrganizationMember> {
        directory.require(organizationRef(organizationId))
        return repository
            .toTargets(LinkKind.MEMBER_OF, listOf(organizationId))
            .mapNotNull { link -> directory.summary(link.source)?.let { OrganizationMember(link.id, it) } }
            .sortedWith(compareBy<OrganizationMember> { memberGroup(it.member) }.thenBy(summaryOrder) { it.member })
    }
}

/** FR-014: the organizations an NPC belongs to, by name. */
class OrganizationsOfNpc(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /** Throws [EntityNotFound] when the NPC does not exist. */
    operator fun invoke(npcId: Uuid): List<OrganizationOfNpc> {
        directory.require(npcRef(npcId))
        return repository
            .fromSource(LinkKind.MEMBER_OF, npcId)
            .mapNotNull { link -> directory.summary(link.target)?.let { OrganizationOfNpc(link.id, it) } }
            .sortedWith(compareBy(summaryOrder) { it.organization })
    }
}

/** FR-004, FR-024, FR-025: the organizations a PC belongs to, with types, description and the PC's highlight. */
class OrganizationsOfPc(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val details: OrganizationDetails,
) {
    /** Throws [EntityNotFound] when the PC does not exist. */
    operator fun invoke(pcId: Uuid): List<OrganizationOfPc> {
        directory.require(pcRef(pcId))
        val highlighted = repository.highlighted(pcId)
        return repository
            .fromSource(LinkKind.MEMBER_OF, pcId)
            .mapNotNull { link ->
                val organization = directory.summary(link.target) ?: return@mapNotNull null
                val info = details.of(organization.ref.id)
                OrganizationOfPc(
                    link.id,
                    organization,
                    info?.types.orEmpty(),
                    info?.description,
                    link.id in highlighted,
                )
            }.sortedWith(compareBy(summaryOrder) { it.organization })
    }
}

/** FR-022: the organizations an NPC or a PC belongs to, for its search document; no existence check. */
class MemberOrganizations(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    operator fun invoke(memberId: Uuid): List<EntitySummary> =
        repository
            .fromSource(LinkKind.MEMBER_OF, memberId)
            .mapNotNull { directory.summary(it.target) }
            .sortedWith(summaryOrder)
}

/** FR-015: an organization operates in a location; adding it again changes nothing. */
class AddOperatesIn(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val relationsChanged: RelationsChanged,
) {
    /** Throws [EntityNotFound] when the organization or the location does not exist. */
    operator fun invoke(
        organizationId: Uuid,
        locationId: Uuid,
    ) {
        transactions.inTransaction {
            val organization = directory.require(organizationRef(organizationId)).ref
            val location = directory.require(locationRef(locationId)).ref
            val link = Link(Uuid.generateV7(), LinkKind.OPERATES_IN, organization, location, clock.now())
            if (repository.insertIfAbsent(link)) relationsChanged.changed(organization, location)
        }
    }
}

/** FR-015: an organization no longer operates in a location; one that did not changes nothing. */
class RemoveOperatesIn(
    private val repository: LinkRepository,
    private val transactions: TransactionRunner,
    private val relationsChanged: RelationsChanged,
) {
    operator fun invoke(
        organizationId: Uuid,
        locationId: Uuid,
    ) {
        transactions.inTransaction {
            if (repository.delete(LinkKind.OPERATES_IN, organizationId, locationId)) {
                relationsChanged.changed(organizationRef(organizationId), locationRef(locationId))
            }
        }
    }
}

/** FR-013: the locations where an organization operates, by name, each with its path. */
class LocationsOfOrganization(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val tree: LocationTree,
) {
    /** Throws [EntityNotFound] when the organization does not exist. */
    operator fun invoke(organizationId: Uuid): List<LocationOfOrganization> {
        directory.require(organizationRef(organizationId))
        return repository
            .fromSource(LinkKind.OPERATES_IN, organizationId)
            .mapNotNull { link ->
                directory.summary(link.target)?.let { LocationOfOrganization(link.id, it, tree.path(it.ref.id)) }
            }.sortedWith(compareBy(summaryOrder) { it.location })
    }
}

/** FR-015: the organizations operating in a location and, on request, in the locations below it. */
class OrganizationsOfLocation(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val tree: LocationTree,
) {
    /**
     * Each organization appears once per location it operates in, ordered by organization name and then by relative
     * path. Throws [EntityNotFound] when the location does not exist.
     */
    operator fun invoke(
        locationId: Uuid,
        includeContained: Boolean,
    ): List<OrganizationAtLocation> {
        val opened = directory.require(locationRef(locationId))
        val relativePaths = tree.relativePaths(opened, includeContained)
        return repository
            .toTargets(LinkKind.OPERATES_IN, relativePaths.keys)
            .mapNotNull { link ->
                val (location, relative) = relativePaths.getValue(link.target.id)
                directory.summary(link.source)?.let { OrganizationAtLocation(link.id, it, location, relative) }
            }.sortedWith(
                compareBy<OrganizationAtLocation, EntitySummary>(summaryOrder) { it.organization }
                    .thenBy { entry -> entry.relativePath.joinToString("/") { it.name.lowercase() } }
                    .thenBy {
                        it.location.ref.id
                            .toString()
                    },
            )
    }
}
