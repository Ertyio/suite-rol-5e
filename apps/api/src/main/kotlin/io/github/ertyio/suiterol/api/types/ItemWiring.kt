// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.adapters.persistencesqlite.items.SqliteItemRepository
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition
import io.github.ertyio.suiterol.features.items.application.CreateItem
import io.github.ertyio.suiterol.features.items.application.DeleteItem
import io.github.ertyio.suiterol.features.items.application.EntityRenamed
import io.github.ertyio.suiterol.features.items.application.GetItem
import io.github.ertyio.suiterol.features.items.application.ItemDeletionImpact
import io.github.ertyio.suiterol.features.items.application.ItemDeletionLinks
import io.github.ertyio.suiterol.features.items.application.ItemDocumentRemover
import io.github.ertyio.suiterol.features.items.application.ItemLinkTies
import io.github.ertyio.suiterol.features.items.application.ItemRepository
import io.github.ertyio.suiterol.features.items.application.ItemSearchIndexer
import io.github.ertyio.suiterol.features.items.application.ItemType
import io.github.ertyio.suiterol.features.items.application.ItemUseCases
import io.github.ertyio.suiterol.features.items.application.ListItems
import io.github.ertyio.suiterol.features.items.application.RewriteItemText
import io.github.ertyio.suiterol.features.items.application.SuggestItemTypes
import io.github.ertyio.suiterol.features.items.application.TextMentions
import io.github.ertyio.suiterol.features.items.application.UpdateItem
import kotlin.uuid.Uuid

/** The objects of the story (spec 016). */
internal object ItemWiring : EntityTypeWiring<ItemUseCases> {
    override val type: EntityType = EntityType.ITEM

    override fun wire(context: CampaignContext): WiredEntityType<ItemUseCases> {
        val repository = SqliteItemRepository(context.connection.database)
        val useCases = useCases(context, repository)
        return WiredEntityType(ItemType(repository) { useCases.rewriteText }, useCases)
    }

    override fun detached(plainText: MarkdownPlainText): EntityTypeDefinition = ItemType(unavailable()) { noUseCase() }

    private fun useCases(
        context: CampaignContext,
        repository: ItemRepository,
    ): ItemUseCases {
        val transactions = context.transactions
        val items = OwnedEntities(type, context)
        val indexer = ItemSearchIndexer(context::index)
        val mentions = TextMentions(items::syncMentions)
        val links = ItemLinks(items)
        return ItemUseCases(
            create = CreateItem(repository, indexer, mentions, transactions, context.clock),
            get = GetItem(repository),
            list = ListItems(repository),
            update =
                UpdateItem(
                    repository,
                    indexer,
                    mentions,
                    EntityRenamed(items::renamed),
                    transactions,
                    context.clock,
                ),
            typeSuggestions = SuggestItemTypes(repository),
            rewriteText = RewriteItemText(repository, indexer, transactions),
            delete = DeleteItem(repository, links, ItemDocumentRemover(items::removeDocument), transactions),
            deletionImpact = ItemDeletionImpact(repository, links),
        )
    }
}

private class ItemLinks(
    private val items: OwnedEntities,
) : ItemDeletionLinks {
    override fun ties(entityId: Uuid) =
        items.linkImpact(entityId).run {
            ItemLinkTies(mentionedIn = mentionedIn, informationItems = about, holders = holds, locations = locatedIn)
        }

    override fun removeAll(entityId: Uuid) = items.removeLinks(entityId)
}
