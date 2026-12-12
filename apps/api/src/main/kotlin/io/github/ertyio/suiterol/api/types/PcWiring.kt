// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.adapters.persistencesqlite.playercharacters.SqlitePcRepository
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.LinkUseCases
import io.github.ertyio.suiterol.features.playercharacters.application.CampaignRoles
import io.github.ertyio.suiterol.features.playercharacters.application.CreatePc
import io.github.ertyio.suiterol.features.playercharacters.application.DeletePc
import io.github.ertyio.suiterol.features.playercharacters.application.EntityRenamed
import io.github.ertyio.suiterol.features.playercharacters.application.GetPc
import io.github.ertyio.suiterol.features.playercharacters.application.ListPcs
import io.github.ertyio.suiterol.features.playercharacters.application.PcDeletionImpact
import io.github.ertyio.suiterol.features.playercharacters.application.PcDeletionLinks
import io.github.ertyio.suiterol.features.playercharacters.application.PcDocumentRemover
import io.github.ertyio.suiterol.features.playercharacters.application.PcKnowledge
import io.github.ertyio.suiterol.features.playercharacters.application.PcLinkTies
import io.github.ertyio.suiterol.features.playercharacters.application.PcLocationNames
import io.github.ertyio.suiterol.features.playercharacters.application.PcOrganizationNames
import io.github.ertyio.suiterol.features.playercharacters.application.PcRepository
import io.github.ertyio.suiterol.features.playercharacters.application.PcSearchIndexer
import io.github.ertyio.suiterol.features.playercharacters.application.PcType
import io.github.ertyio.suiterol.features.playercharacters.application.PcUseCases
import io.github.ertyio.suiterol.features.playercharacters.application.PortraitImages
import io.github.ertyio.suiterol.features.playercharacters.application.RemovePcPortrait
import io.github.ertyio.suiterol.features.playercharacters.application.RewritePcText
import io.github.ertyio.suiterol.features.playercharacters.application.SetPcPortrait
import io.github.ertyio.suiterol.features.playercharacters.application.SuggestPcRoles
import io.github.ertyio.suiterol.features.playercharacters.application.TextMentions
import io.github.ertyio.suiterol.features.playercharacters.application.UpdatePc
import kotlin.uuid.Uuid

/** The player characters. */
internal object PcWiring : EntityTypeWiring<PcUseCases> {
    override val type: EntityType = EntityType.PC

    override fun wire(context: CampaignContext): WiredEntityType<PcUseCases> {
        val repository = SqlitePcRepository(context.connection.database)
        val organizationNames = PcOrganizationNames { organizationNames(context.links, it) }
        val locationNames = PcLocationNames { knownLocationNames(context.links, it) }
        val useCases = useCases(context, repository, organizationNames, locationNames)
        val roles =
            CharacterRoles(
                { repository.all().map { RoleOwner(it.id, it.createdAt, it.roles) } },
                { context.links.classNamesOfCharacters(type) },
            )
        return WiredEntityType(
            PcType(repository, organizationNames, locationNames, roles) { useCases.rewriteText },
            useCases,
        )
    }

    override fun detached(plainText: MarkdownPlainText): EntityTypeDefinition =
        PcType(unavailable(), unavailable(), unavailable()) { noUseCase() }

    private fun useCases(
        context: CampaignContext,
        repository: PcRepository,
        organizationNames: PcOrganizationNames,
        locationNames: PcLocationNames,
    ): PcUseCases {
        val transactions = context.transactions
        val pcs = OwnedEntities(type, context)
        val indexer = PcSearchIndexer(context::index)
        val mentions = TextMentions(pcs::syncMentions)
        val links = PcLinks(pcs)
        val copies = PcCopies(context)
        return PcUseCases(
            create = CreatePc(repository, indexer, mentions, transactions, context.clock),
            get = GetPc(repository),
            list = ListPcs(repository),
            update =
                UpdatePc(
                    repository,
                    indexer,
                    organizationNames,
                    locationNames,
                    mentions,
                    EntityRenamed(pcs::renamed),
                    transactions,
                    context.clock,
                ),
            rewriteText = RewritePcText(repository, indexer, organizationNames, locationNames, transactions),
            roleSuggestions = SuggestPcRoles(CampaignRoles(context::campaignRoles)),
            delete = DeletePc(repository, links, copies, PcDocumentRemover(pcs::removeDocument), transactions),
            deletionImpact = PcDeletionImpact(repository, links, copies),
            setPortrait = SetPcPortrait(repository, PortraitImages(context::imageExists), transactions),
            removePortrait = RemovePcPortrait(repository, transactions),
        )
    }
}

private class PcLinks(
    private val pcs: OwnedEntities,
) : PcDeletionLinks {
    override fun ties(entityId: Uuid) =
        pcs.linkImpact(entityId).run {
            PcLinkTies(memberships, attitudes, frequents, operatesIn, about, highlights, mentionedIn, items = holds)
        }

    override fun removeAll(entityId: Uuid) = pcs.removeLinks(entityId)
}

/** What the deletion of a PC does to its copies (spec 008 FR-020), over the `knowledge` use cases. */
private class PcCopies(
    private val context: CampaignContext,
) : PcKnowledge {
    override fun copiesOf(pcId: Uuid): Int = context.knowledge.copiesOf(pcId)

    override fun pcRemoved(pcId: Uuid) = context.knowledge.pcRemoved(pcId)
}

/** The known locations of a PC and every location containing them, each once, as search text (spec 008 FR-007). */
private fun knownLocationNames(
    links: LinkUseCases,
    pcId: Uuid,
): List<String> =
    try {
        links
            .pcFrequents(pcId)
            .flatMap { it.path }
            .distinctBy { it.ref.id }
            .map { listOfNotNull(it.name, it.disambiguator).joinToString(" ") }
    } catch (_: EntityNotFound) {
        emptyList()
    }
