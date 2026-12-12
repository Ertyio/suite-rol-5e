// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.CreateCampaign
import io.github.ertyio.suiterol.core.campaign.application.DeleteCampaign
import io.github.ertyio.suiterol.core.campaign.application.GetCampaign
import io.github.ertyio.suiterol.core.campaign.application.ListCampaigns
import io.github.ertyio.suiterol.core.campaign.application.OpenCampaign
import io.github.ertyio.suiterol.core.campaign.application.UpdateCampaign
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassUseCases
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptUseCases
import io.github.ertyio.suiterol.features.images.application.ImageUseCases
import io.github.ertyio.suiterol.features.information.application.InformationUseCases
import io.github.ertyio.suiterol.features.items.application.ItemUseCases
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeUseCases
import io.github.ertyio.suiterol.features.links.application.FindEntity
import io.github.ertyio.suiterol.features.links.application.FreeRelationUseCases
import io.github.ertyio.suiterol.features.links.application.LinkUseCases
import io.github.ertyio.suiterol.features.links.application.MentionedIn
import io.github.ertyio.suiterol.features.locations.application.LocationUseCases
import io.github.ertyio.suiterol.features.npcs.application.NpcUseCases
import io.github.ertyio.suiterol.features.organizations.application.OrganizationUseCases
import io.github.ertyio.suiterol.features.playercharacters.application.PcUseCases
import io.github.ertyio.suiterol.features.search.application.ClassifiedIds
import io.github.ertyio.suiterol.features.search.application.FilterValues
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import kotlin.uuid.Uuid

/** The use cases that manage campaigns themselves (they do not need a campaign database). */
class CampaignUseCases(
    val create: CreateCampaign,
    val list: ListCampaigns,
    val get: GetCampaign,
    val open: OpenCampaign,
    val update: UpdateCampaign,
    val delete: DeleteCampaign,
)

/**
 * The use cases of each feature, bound to the database of the campaign of the current request.
 * Accessors are added by the feature tasks (search, locations, NPCs, links).
 */
interface CampaignServices {
    /** Direct search over the NPCs and locations of the campaign. */
    val search: SearchEntities

    /** The values of the "Tipo" or "Rol" filter of an entity type (spec 017 FR-019, FR-020). */
    val filterValues: FilterValues

    /** The ids of the entities of a type that have any of some types or roles (spec 017 FR-024). */
    val classifiedIds: ClassifiedIds

    /** What each list route keeps when it is given `value` (spec 017 FR-019, FR-020). */
    val listFilters: ListFilters

    /** The locations of the campaign. */
    val locations: LocationUseCases

    /** The NPCs of the campaign. */
    val npcs: NpcUseCases

    /** The links between the entities of the campaign. */
    val links: LinkUseCases

    /** The player characters of the campaign. */
    val playerCharacters: PcUseCases

    /** The organizations of the campaign. */
    val organizations: OrganizationUseCases

    /** The world concepts of the campaign. */
    val concepts: WorldConceptUseCases

    /** The objects of the campaign (spec 016). */
    val items: ItemUseCases

    /** The information items of the campaign. */
    val information: InformationUseCases

    /** The classes and trades of the campaign (spec 008). */
    val characterClasses: CharacterClassUseCases

    /** The common knowledge blocks and copies of the campaign (spec 008). */
    val knowledge: KnowledgeUseCases

    /** The free relations between entities of the campaign (spec 009). */
    val freeRelations: FreeRelationUseCases

    /** The images of the campaign (spec 012). */
    val images: ImageUseCases

    /** The texts that mention an entity (spec 007 FR-006). */
    val mentionedIn: MentionedIn

    /** The entity with an id, whatever its type (spec 007 FR-003). */
    val findEntity: FindEntity
}

/** The ids that a list keeps when it is filtered by types or roles; each knows the type of its own list. */
fun interface ListFilter {
    /** The ids of the entities that have any of [values], compared ignoring case and accents. */
    fun idsWith(values: Set<String>): Set<Uuid>
}

/** The filter of each list route that has a "Tipo" or "Rol" filter (spec 017). */
class ListFilters(
    val locations: ListFilter,
    val organizations: ListFilter,
    val concepts: ListFilter,
    val items: ListFilter,
    val npcs: ListFilter,
    val playerCharacters: ListFilter,
)

/** Port of the routes towards the composition root (plan 004 section 2.5). */
interface CampaignGateway {
    /** Use cases over the list of campaigns (`index.db`). */
    val campaigns: CampaignUseCases

    /** The export and import of a whole campaign (spec 013); they open the campaign databases themselves. */
    val portability: PortabilityUseCases

    /**
     * Runs [block] with the services bound to the database of campaign [campaignId], holding the single
     * campaign lock. Throws `CampaignNotFound` when the campaign does not exist.
     */
    fun <T> inCampaign(
        campaignId: CampaignId,
        block: (CampaignServices) -> T,
    ): T
}
