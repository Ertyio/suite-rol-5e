// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.adapters.persistencesqlite.npcs.SqliteNpcRepository
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.LinkUseCases
import io.github.ertyio.suiterol.features.npcs.application.CampaignRoles
import io.github.ertyio.suiterol.features.npcs.application.CreateNpc
import io.github.ertyio.suiterol.features.npcs.application.CreateNpcAtLocation
import io.github.ertyio.suiterol.features.npcs.application.DeleteNpc
import io.github.ertyio.suiterol.features.npcs.application.EntityRenamed
import io.github.ertyio.suiterol.features.npcs.application.FrequentedLocationNames
import io.github.ertyio.suiterol.features.npcs.application.GetNpc
import io.github.ertyio.suiterol.features.npcs.application.ListNpcs
import io.github.ertyio.suiterol.features.npcs.application.MemberOrganizationNames
import io.github.ertyio.suiterol.features.npcs.application.NpcDeletionImpact
import io.github.ertyio.suiterol.features.npcs.application.NpcDeletionLinks
import io.github.ertyio.suiterol.features.npcs.application.NpcDocumentRemover
import io.github.ertyio.suiterol.features.npcs.application.NpcLinkTies
import io.github.ertyio.suiterol.features.npcs.application.NpcLocationLinker
import io.github.ertyio.suiterol.features.npcs.application.NpcRepository
import io.github.ertyio.suiterol.features.npcs.application.NpcSearchIndexer
import io.github.ertyio.suiterol.features.npcs.application.NpcType
import io.github.ertyio.suiterol.features.npcs.application.NpcUseCases
import io.github.ertyio.suiterol.features.npcs.application.PortraitImages
import io.github.ertyio.suiterol.features.npcs.application.RemoveNpcPortrait
import io.github.ertyio.suiterol.features.npcs.application.RewriteNpcText
import io.github.ertyio.suiterol.features.npcs.application.SetNpcPortrait
import io.github.ertyio.suiterol.features.npcs.application.SuggestNpcRoles
import io.github.ertyio.suiterol.features.npcs.application.TextMentions
import io.github.ertyio.suiterol.features.npcs.application.UpdateNpc
import kotlin.uuid.Uuid

/** The NPCs. */
internal object NpcWiring : EntityTypeWiring<NpcUseCases> {
    override val type: EntityType = EntityType.NPC

    override fun wire(context: CampaignContext): WiredEntityType<NpcUseCases> {
        val repository = SqliteNpcRepository(context.connection.database)
        val locationNames = FrequentedLocationNames { frequentedLocationNames(context.links, it) }
        val organizationNames = MemberOrganizationNames { organizationNames(context.links, it) }
        val useCases = useCases(context, repository, locationNames, organizationNames)
        val roles =
            CharacterRoles(
                { repository.all().map { RoleOwner(it.id, it.createdAt, it.roles) } },
                { context.links.classNamesOfCharacters(type) },
            )
        return WiredEntityType(
            NpcType(repository, locationNames, organizationNames, roles) { useCases.rewriteText },
            useCases,
        )
    }

    override fun detached(plainText: MarkdownPlainText): EntityTypeDefinition =
        NpcType(unavailable(), unavailable(), unavailable()) { noUseCase() }

    private fun useCases(
        context: CampaignContext,
        repository: NpcRepository,
        locationNames: FrequentedLocationNames,
        organizationNames: MemberOrganizationNames,
    ): NpcUseCases {
        val transactions = context.transactions
        val npcs = OwnedEntities(type, context)
        val indexer = NpcSearchIndexer(context::index)
        val mentions = TextMentions(npcs::syncMentions)
        val links = NpcLinks(npcs)
        val create = CreateNpc(repository, indexer, mentions, transactions, context.clock)
        return NpcUseCases(
            create = create,
            get = GetNpc(repository),
            list = ListNpcs(repository),
            update =
                UpdateNpc(
                    repository,
                    indexer,
                    locationNames,
                    organizationNames,
                    mentions,
                    EntityRenamed(npcs::renamed),
                    transactions,
                    context.clock,
                ),
            roleSuggestions = SuggestNpcRoles(CampaignRoles(context::campaignRoles)),
            createAtLocation =
                CreateNpcAtLocation(
                    create,
                    NpcLocationLinker { npcId, locationId -> context.links.addFrequents(npcId, locationId) },
                    transactions,
                ),
            rewriteText = RewriteNpcText(repository, indexer, locationNames, organizationNames, transactions),
            delete = DeleteNpc(repository, links, NpcDocumentRemover(npcs::removeDocument), transactions),
            deletionImpact = NpcDeletionImpact(repository, links),
            setPortrait = SetNpcPortrait(repository, PortraitImages(context::imageExists), transactions),
            removePortrait = RemoveNpcPortrait(repository, transactions),
        )
    }
}

private class NpcLinks(
    private val npcs: OwnedEntities,
) : NpcDeletionLinks {
    override fun ties(entityId: Uuid) =
        npcs.linkImpact(entityId).run {
            NpcLinkTies(memberships, attitudes, frequents, operatesIn, about, highlights, mentionedIn, items = holds)
        }

    override fun removeAll(entityId: Uuid) = npcs.removeLinks(entityId)
}

/** The frequented locations of an NPC and every location containing them, each once, as search text (FR-031). */
private fun frequentedLocationNames(
    links: LinkUseCases,
    npcId: Uuid,
): List<String> =
    try {
        links
            .frequentedLocations(npcId)
            .flatMap { it.path }
            .distinctBy { it.ref.id }
            .map { listOfNotNull(it.name, it.disambiguator).joinToString(" ") }
    } catch (_: EntityNotFound) {
        emptyList()
    }
