// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.domain.FrequentedLocation
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.NpcAtLocation
import io.github.ertyio.suiterol.features.links.domain.summaryOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives (plan 004 section 2.5): one use case per operation. */
@Suppress("LongParameterList")
class LinkUseCases(
    val addFrequents: AddFrequents,
    val removeFrequents: RemoveFrequents,
    val frequentedLocations: FrequentedLocations,
    val npcsOfLocation: NpcsOfLocation,
    val setAttitude: SetAttitude,
    val removeAttitude: RemoveAttitude,
    val attitudesOfNpc: AttitudesOfNpc,
    val attitudesTowardsPc: AttitudesTowardsPc,
    val addMember: AddMember,
    val removeMember: RemoveMember,
    val membersOfOrganization: MembersOfOrganization,
    val organizationsOfNpc: OrganizationsOfNpc,
    val organizationsOfPc: OrganizationsOfPc,
    val memberOrganizations: MemberOrganizations,
    val addOperatesIn: AddOperatesIn,
    val removeOperatesIn: RemoveOperatesIn,
    val locationsOfOrganization: LocationsOfOrganization,
    val organizationsOfLocation: OrganizationsOfLocation,
    val highlightRelation: HighlightRelation,
    val unhighlightRelation: UnhighlightRelation,
    val addAbout: AddAbout,
    val removeAbout: RemoveAbout,
    val aboutTargets: AboutTargets,
    val aboutSources: AboutSources,
    val addPcFrequents: AddPcFrequents,
    val removePcFrequents: RemovePcFrequents,
    val pcFrequents: PcFrequents,
    val pcsAtLocation: PcsAtLocation,
    val pcsOfLocation: PcsOfLocation,
    val setClass: SetClass,
    val unsetClass: UnsetClass,
    val classesOf: ClassesOf,
    val classHolders: ClassHolders,
    val classNamesOfCharacters: ClassNamesOfCharacters,
    val knowledgeSourcesOf: KnowledgeSourcesOf,
    val addSpecialization: AddSpecialization,
    val removeSpecialization: RemoveSpecialization,
    val classLineage: ClassLineage,
    val setHolding: SetHolding,
    val removeHolding: RemoveHolding,
    val holdersOfItem: HoldersOfItem,
    val inventoryOfNpc: InventoryOfNpc,
    val inventoryOfPc: InventoryOfPc,
    val setLocatedIn: SetLocatedIn,
    val removeLocatedIn: RemoveLocatedIn,
    val locationsOfItem: LocationsOfItem,
    val itemsOfLocation: ItemsOfLocation,
)

internal fun EntityDirectory.require(ref: EntityRef): EntitySummary = summary(ref) ?: throw EntityNotFound(ref)

internal fun npcRef(id: Uuid) = EntityRef(EntityType.NPC, id)

internal fun pcRef(id: Uuid) = EntityRef(EntityType.PC, id)

internal fun characterClassRef(id: Uuid) = EntityRef(EntityType.CHARACTER_CLASS, id)

internal fun locationRef(id: Uuid) = EntityRef(EntityType.LOCATION, id)

internal fun itemRef(id: Uuid) = EntityRef(EntityType.ITEM, id)

internal fun organizationRef(id: Uuid) = EntityRef(EntityType.ORGANIZATION, id)

/**
 * The location [opened] and, when [includeContained], every location below it, each with its path relative to
 * [opened] (empty for [opened] itself), keyed by id.
 */
internal fun LocationTree.relativePaths(
    opened: EntitySummary,
    includeContained: Boolean,
): Map<Uuid, Pair<EntitySummary, List<EntitySummary>>> {
    val locationId = opened.ref.id
    val relativePaths = linkedMapOf(locationId to (opened to emptyList<EntitySummary>()))
    if (includeContained) {
        descendants(locationId).forEach { below ->
            val path = path(below.ref.id)
            relativePaths[below.ref.id] = below to path.dropWhile { it.ref.id != locationId }.drop(1)
        }
    }
    return relativePaths
}

/** FR-021: an NPC frequents a location; adding it again changes nothing. */
class AddFrequents(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val frequentsChanged: FrequentsChanged,
    private val relationsChanged: RelationsChanged,
) {
    /** Throws [EntityNotFound] when the NPC or the location does not exist; nothing is stored then. */
    operator fun invoke(
        npcId: Uuid,
        locationId: Uuid,
    ) {
        transactions.inTransaction {
            directory.require(npcRef(npcId))
            directory.require(locationRef(locationId))
            val stored =
                repository.insertIfAbsent(
                    Link(
                        Uuid.generateV7(),
                        LinkKind.FREQUENTS,
                        npcRef(npcId),
                        locationRef(locationId),
                        clock.now(),
                    ),
                )
            if (stored) {
                frequentsChanged.changed(npcRef(npcId))
                relationsChanged.changed(npcRef(npcId), locationRef(locationId))
            }
        }
    }
}

/** FR-021: an NPC no longer frequents a location; removing a link that does not exist changes nothing. */
class RemoveFrequents(
    private val repository: LinkRepository,
    private val transactions: TransactionRunner,
    private val frequentsChanged: FrequentsChanged,
    private val relationsChanged: RelationsChanged,
) {
    operator fun invoke(
        npcId: Uuid,
        locationId: Uuid,
    ) {
        transactions.inTransaction {
            if (repository.delete(LinkKind.FREQUENTS, npcId, locationId)) {
                frequentsChanged.changed(npcRef(npcId))
                relationsChanged.changed(npcRef(npcId), locationRef(locationId))
            }
        }
    }
}

/** FR-023: the locations an NPC frequents, each with its path, ordered alphabetically by location. */
class FrequentedLocations(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val tree: LocationTree,
) {
    /** Throws [EntityNotFound] when the NPC does not exist. */
    operator fun invoke(npcId: Uuid): List<FrequentedLocation> {
        directory.require(npcRef(npcId))
        return repository
            .fromSource(LinkKind.FREQUENTS, npcId)
            .mapNotNull { directory.summary(it.target) }
            .map { FrequentedLocation(it, tree.path(it.ref.id)) }
            .sortedWith(compareBy(summaryOrder) { it.location })
    }
}

/** FR-023: the NPCs that frequent a location and, on request, those of the locations below it. */
class NpcsOfLocation(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val tree: LocationTree,
) {
    /**
     * Each NPC appears once per location it frequents, ordered by NPC name and then by relative path. Throws
     * [EntityNotFound] when the location does not exist.
     */
    operator fun invoke(
        locationId: Uuid,
        includeContained: Boolean,
    ): List<NpcAtLocation> {
        val opened = directory.require(locationRef(locationId))
        val relativePaths = tree.relativePaths(opened, includeContained)
        return repository
            .toTargets(LinkKind.FREQUENTS, relativePaths.keys)
            .filter { it.source.type == EntityType.NPC }
            .mapNotNull { link ->
                val (location, relative) = relativePaths.getValue(link.target.id)
                directory.summary(link.source)?.let { NpcAtLocation(it, location, relative) }
            }.sortedWith(
                compareBy<NpcAtLocation, EntitySummary>(summaryOrder) { it.npc }
                    .thenBy { entry -> entry.relativePath.joinToString("/") { it.name.lowercase() } }
                    .thenBy {
                        it.location.ref.id
                            .toString()
                    },
            )
    }
}
