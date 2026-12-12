// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.adapters.persistencesqlite.concepts.SqliteWorldConceptRepository
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition
import io.github.ertyio.suiterol.features.concepts.application.CreateWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.DeleteWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.EntityRenamed
import io.github.ertyio.suiterol.features.concepts.application.GetWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.ListWorldConcepts
import io.github.ertyio.suiterol.features.concepts.application.RewriteWorldConceptText
import io.github.ertyio.suiterol.features.concepts.application.SuggestWorldConceptTypes
import io.github.ertyio.suiterol.features.concepts.application.TextMentions
import io.github.ertyio.suiterol.features.concepts.application.UpdateWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptCommonKnowledge
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptDeletionImpact
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptDeletionLinks
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptDocumentRemover
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptKnowledge
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptLinkTies
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptRepository
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptSearchIndexer
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptType
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptUseCases
import kotlin.uuid.Uuid

/** The concepts of the world. */
internal object WorldConceptWiring : EntityTypeWiring<WorldConceptUseCases> {
    override val type: EntityType = EntityType.WORLD_CONCEPT

    override fun wire(context: CampaignContext): WiredEntityType<WorldConceptUseCases> {
        val repository = SqliteWorldConceptRepository(context.connection.database)
        val block = WorldConceptBlock(context.blocks)
        val useCases = useCases(context, repository, block)
        return WiredEntityType(WorldConceptType(repository, block) { useCases.rewriteText }, useCases)
    }

    override fun detached(plainText: MarkdownPlainText): EntityTypeDefinition =
        WorldConceptType(unavailable(), unavailable()) { noUseCase() }

    private fun useCases(
        context: CampaignContext,
        repository: WorldConceptRepository,
        block: WorldConceptCommonKnowledge,
    ): WorldConceptUseCases {
        val transactions = context.transactions
        val concepts = OwnedEntities(type, context)
        val indexer = WorldConceptSearchIndexer(context::index)
        val mentions = TextMentions(concepts::syncMentions)
        val links = WorldConceptLinks(concepts)
        val knowledge = WorldConceptCopies(context.sourceKnowledge)
        return WorldConceptUseCases(
            create = CreateWorldConcept(repository, indexer, block, mentions, transactions, context.clock),
            get = GetWorldConcept(repository),
            list = ListWorldConcepts(repository),
            update =
                UpdateWorldConcept(
                    repository,
                    indexer,
                    block,
                    mentions,
                    EntityRenamed(concepts::renamed),
                    transactions,
                    context.clock,
                ),
            typeSuggestions = SuggestWorldConceptTypes(repository),
            rewriteText = RewriteWorldConceptText(repository, indexer, block, transactions),
            delete =
                DeleteWorldConcept(
                    repository,
                    links,
                    knowledge,
                    WorldConceptDocumentRemover(concepts::removeDocument),
                    transactions,
                ),
            deletionImpact = WorldConceptDeletionImpact(repository, links, knowledge),
        )
    }
}

private class WorldConceptBlock(
    private val blocks: BlockSearchText,
) : WorldConceptCommonKnowledge {
    override fun text(id: Uuid): String? = blocks.text(id)

    override fun emphasis(id: Uuid): String? = blocks.emphasis(id)
}

private class WorldConceptCopies(
    private val knowledge: SourceKnowledge,
) : WorldConceptKnowledge {
    override fun copiesKept(id: Uuid): Int = knowledge.copiesKept(id)

    override fun sourceRemoved(
        id: Uuid,
        lastName: String,
    ) = knowledge.sourceRemoved(id, lastName)
}

private class WorldConceptLinks(
    private val concepts: OwnedEntities,
) : WorldConceptDeletionLinks {
    override fun ties(entityId: Uuid) =
        concepts.linkImpact(entityId).run {
            WorldConceptLinkTies(mentionedIn = mentionedIn, informationItems = about)
        }

    override fun removeAll(entityId: Uuid) = concepts.removeLinks(entityId)
}
