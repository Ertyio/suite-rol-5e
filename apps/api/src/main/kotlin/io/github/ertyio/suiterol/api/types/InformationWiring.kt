// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.adapters.persistencesqlite.information.SqliteInfoItemRepository
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.information.application.AboutLinks
import io.github.ertyio.suiterol.features.information.application.CreateInfoItem
import io.github.ertyio.suiterol.features.information.application.DeleteInfoItem
import io.github.ertyio.suiterol.features.information.application.EntityRenamed
import io.github.ertyio.suiterol.features.information.application.GetInfoItem
import io.github.ertyio.suiterol.features.information.application.InfoDeletionImpact
import io.github.ertyio.suiterol.features.information.application.InfoDeletionLinks
import io.github.ertyio.suiterol.features.information.application.InfoItemRepository
import io.github.ertyio.suiterol.features.information.application.InfoItemType
import io.github.ertyio.suiterol.features.information.application.InfoLinkTies
import io.github.ertyio.suiterol.features.information.application.InfoSearchIndexer
import io.github.ertyio.suiterol.features.information.application.InformationUseCases
import io.github.ertyio.suiterol.features.information.application.LinkAbout
import io.github.ertyio.suiterol.features.information.application.ListInfoItems
import io.github.ertyio.suiterol.features.information.application.RewriteInfoText
import io.github.ertyio.suiterol.features.information.application.TextMentions
import io.github.ertyio.suiterol.features.information.application.UnlinkAbout
import io.github.ertyio.suiterol.features.information.application.UpdateInfoItem
import kotlin.uuid.Uuid

/** The information items. */
internal object InformationWiring : EntityTypeWiring<InformationUseCases> {
    override val type: EntityType = EntityType.INFORMATION

    override fun wire(context: CampaignContext): WiredEntityType<InformationUseCases> {
        val repository = SqliteInfoItemRepository(context.connection.database)
        val useCases = useCases(context, repository)
        return WiredEntityType(InfoItemType(repository, context.plainText) { useCases.rewriteText }, useCases)
    }

    override fun detached(plainText: MarkdownPlainText): EntityTypeDefinition =
        InfoItemType(unavailable(), plainText) { noUseCase() }

    private fun useCases(
        context: CampaignContext,
        repository: InfoItemRepository,
    ): InformationUseCases {
        val transactions = context.transactions
        val clock = context.clock
        val plainText = context.plainText
        val items = OwnedEntities(type, context)
        val indexer = InfoItemIndexer(context)
        val about = LinkedAbout(context)
        val mentions = TextMentions(items::syncMentions)
        val entityRenamed = EntityRenamed(items::renamed)
        val links = InfoLinks(items)
        val get = GetInfoItem(repository, about, plainText)
        return InformationUseCases(
            create = CreateInfoItem(repository, indexer, about, plainText, mentions, transactions, clock),
            get = get,
            update =
                UpdateInfoItem(
                    repository,
                    indexer,
                    about,
                    plainText,
                    mentions,
                    entityRenamed,
                    transactions,
                    clock,
                ),
            list = ListInfoItems(repository, about, plainText),
            link = LinkAbout(repository, about, transactions, clock),
            unlink = UnlinkAbout(repository, about, transactions, clock),
            delete = DeleteInfoItem(repository, indexer, links, transactions),
            rewriteText = RewriteInfoText(repository, indexer, plainText, entityRenamed, transactions),
            deletionImpact = InfoDeletionImpact(get, links),
        )
    }
}

private class InfoLinks(
    private val items: OwnedEntities,
) : InfoDeletionLinks {
    override fun ties(itemId: Uuid) =
        items.linkImpact(itemId).run {
            InfoLinkTies(memberships, attitudes, frequents, operatesIn, about, highlights, mentionedIn)
        }

    override fun removeAll(itemId: Uuid) = items.removeLinks(itemId)
}

/** The search index as `information` sees it. */
private class InfoItemIndexer(
    private val context: CampaignContext,
) : InfoSearchIndexer {
    override fun index(document: SearchDocument) = context.index(document)

    override fun remove(ref: EntityRef) = context.removeDocument(ref)
}

/** The `ABOUT` links as `information` sees them, over the `links` use cases (ADR-0002: no feature imports another). */
private class LinkedAbout(
    private val context: CampaignContext,
) : AboutLinks {
    private val links get() = context.links

    override fun add(
        itemId: Uuid,
        entityId: Uuid,
    ) = links.addAbout(itemId, entityId)

    override fun remove(
        itemId: Uuid,
        entityId: Uuid,
    ) = links.removeAbout(itemId, entityId)

    override fun targetsOf(itemIds: Collection<Uuid>) = links.aboutTargets(itemIds)

    override fun itemsAbout(entityId: Uuid) = links.aboutSources(entityId)
}
