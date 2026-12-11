// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignConnection
import io.github.ertyio.suiterol.adapters.persistencesqlite.organizations.SqliteOrganizationRepository
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition
import io.github.ertyio.suiterol.features.links.application.LinkUseCases
import io.github.ertyio.suiterol.features.links.application.OrganizationDetails
import io.github.ertyio.suiterol.features.links.domain.OrganizationInfo
import io.github.ertyio.suiterol.features.organizations.application.CreateOrganization
import io.github.ertyio.suiterol.features.organizations.application.DeleteOrganization
import io.github.ertyio.suiterol.features.organizations.application.EntityRenamed
import io.github.ertyio.suiterol.features.organizations.application.GetOrganization
import io.github.ertyio.suiterol.features.organizations.application.ListOrganizations
import io.github.ertyio.suiterol.features.organizations.application.OrganizationCommonKnowledge
import io.github.ertyio.suiterol.features.organizations.application.OrganizationDeletionImpact
import io.github.ertyio.suiterol.features.organizations.application.OrganizationDeletionLinks
import io.github.ertyio.suiterol.features.organizations.application.OrganizationDocumentRemover
import io.github.ertyio.suiterol.features.organizations.application.OrganizationKnowledge
import io.github.ertyio.suiterol.features.organizations.application.OrganizationLinkTies
import io.github.ertyio.suiterol.features.organizations.application.OrganizationRenamed
import io.github.ertyio.suiterol.features.organizations.application.OrganizationRepository
import io.github.ertyio.suiterol.features.organizations.application.OrganizationSearchIndexer
import io.github.ertyio.suiterol.features.organizations.application.OrganizationType
import io.github.ertyio.suiterol.features.organizations.application.OrganizationUseCases
import io.github.ertyio.suiterol.features.organizations.application.RewriteOrganizationText
import io.github.ertyio.suiterol.features.organizations.application.SuggestOrganizationTypes
import io.github.ertyio.suiterol.features.organizations.application.TextMentions
import io.github.ertyio.suiterol.features.organizations.application.UpdateOrganization
import kotlin.uuid.Uuid

/** The organizations. */
internal object OrganizationWiring : EntityTypeWiring<OrganizationUseCases> {
    override val type: EntityType = EntityType.ORGANIZATION

    override fun wire(context: CampaignContext): WiredEntityType<OrganizationUseCases> {
        val repository = SqliteOrganizationRepository(context.connection.database)
        val block = OrganizationBlock(context.blocks)
        val useCases = useCases(context, repository, block)
        return WiredEntityType(OrganizationType(repository, block) { useCases.rewriteText }, useCases)
    }

    override fun detached(plainText: MarkdownPlainText): EntityTypeDefinition =
        OrganizationType(unavailable(), unavailable()) { noUseCase() }

    private fun useCases(
        context: CampaignContext,
        repository: OrganizationRepository,
        block: OrganizationCommonKnowledge,
    ): OrganizationUseCases {
        val transactions = context.transactions
        val organizations = OwnedEntities(type, context)
        val indexer = OrganizationSearchIndexer(context::index)
        val reindexMembers =
            OrganizationRenamed { organizationId ->
                context.links.membersOfOrganization(organizationId).forEach { context.reindex(it.member.ref) }
            }
        val mentions = TextMentions(organizations::syncMentions)
        val links = OrganizationLinks(organizations)
        val knowledge = OrganizationCopies(context.sourceKnowledge)
        return OrganizationUseCases(
            create = CreateOrganization(repository, indexer, block, mentions, transactions, context.clock),
            get = GetOrganization(repository),
            list = ListOrganizations(repository),
            update =
                UpdateOrganization(
                    repository,
                    indexer,
                    block,
                    reindexMembers,
                    mentions,
                    EntityRenamed(organizations::renamed),
                    transactions,
                    context.clock,
                ),
            typeSuggestions = SuggestOrganizationTypes(repository),
            rewriteText = RewriteOrganizationText(repository, indexer, block, transactions),
            delete =
                DeleteOrganization(
                    repository,
                    links,
                    knowledge,
                    OrganizationDocumentRemover(organizations::removeDocument),
                    transactions,
                ),
            deletionImpact = OrganizationDeletionImpact(repository, links, knowledge),
        )
    }
}

private class OrganizationBlock(
    private val blocks: BlockSearchText,
) : OrganizationCommonKnowledge {
    override fun text(id: Uuid): String? = blocks.text(id)

    override fun emphasis(id: Uuid): String? = blocks.emphasis(id)
}

private class OrganizationCopies(
    private val knowledge: SourceKnowledge,
) : OrganizationKnowledge {
    override fun copiesKept(id: Uuid): Int = knowledge.copiesKept(id)

    override fun sourceRemoved(
        id: Uuid,
        lastName: String,
    ) = knowledge.sourceRemoved(id, lastName)
}

private class OrganizationLinks(
    private val organizations: OwnedEntities,
) : OrganizationDeletionLinks {
    override fun ties(entityId: Uuid) =
        organizations.linkImpact(entityId).run {
            OrganizationLinkTies(memberships, attitudes, frequents, operatesIn, about, highlights, mentionedIn)
        }

    override fun removeAll(entityId: Uuid) = organizations.removeLinks(entityId)
}

/** The types and the description of the organizations of [connection] as `links` reads them. */
internal fun organizationDetails(connection: CampaignConnection): OrganizationDetails {
    val repository = SqliteOrganizationRepository(connection.database)
    return OrganizationDetails { id -> repository.find(id)?.let { OrganizationInfo(it.types, it.description) } }
}

/** The organizations a member belongs to, as search text: "Name Disambiguator", each once (FR-022). */
internal fun organizationNames(
    links: LinkUseCases,
    memberId: Uuid,
): List<String> =
    links
        .memberOrganizations(memberId)
        .map { listOfNotNull(it.name, it.disambiguator).joinToString(" ") }
