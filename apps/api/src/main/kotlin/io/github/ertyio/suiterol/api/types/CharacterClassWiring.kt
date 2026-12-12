// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.adapters.persistencesqlite.characterclasses.SqliteCharacterClassRepository
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassCommonKnowledge
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDeletionImpact
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDeletionLinks
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDocumentRemover
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassKnowledge
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassLinkTies
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassRepository
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassSearchIndexer
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassType
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassUseCases
import io.github.ertyio.suiterol.features.characterclasses.application.CreateCharacterClass
import io.github.ertyio.suiterol.features.characterclasses.application.DeleteCharacterClass
import io.github.ertyio.suiterol.features.characterclasses.application.EntityRenamed
import io.github.ertyio.suiterol.features.characterclasses.application.GetCharacterClass
import io.github.ertyio.suiterol.features.characterclasses.application.ListCharacterClasses
import io.github.ertyio.suiterol.features.characterclasses.application.RewriteCharacterClassText
import io.github.ertyio.suiterol.features.characterclasses.application.TextMentions
import io.github.ertyio.suiterol.features.characterclasses.application.UpdateCharacterClass
import kotlin.uuid.Uuid

/** The classes and trades. */
internal object CharacterClassWiring : EntityTypeWiring<CharacterClassUseCases> {
    override val type: EntityType = EntityType.CHARACTER_CLASS

    override fun wire(context: CampaignContext): WiredEntityType<CharacterClassUseCases> {
        val repository = SqliteCharacterClassRepository(context.connection.database)
        val block = CharacterClassBlock(context.blocks)
        val useCases = useCases(context, repository, block)
        return WiredEntityType(CharacterClassType(repository, block) { useCases.rewriteText }, useCases)
    }

    override fun detached(plainText: MarkdownPlainText): EntityTypeDefinition =
        CharacterClassType(unavailable(), unavailable()) { noUseCase() }

    private fun useCases(
        context: CampaignContext,
        repository: CharacterClassRepository,
        block: CharacterClassCommonKnowledge,
    ): CharacterClassUseCases {
        val transactions = context.transactions
        val classes = OwnedEntities(type, context)
        val indexer = CharacterClassSearchIndexer(context::index)
        val links = CharacterClassLinks(classes)
        val knowledge = CharacterClassCopies(context.sourceKnowledge)
        return CharacterClassUseCases(
            create = CreateCharacterClass(repository, indexer, block, transactions, context.clock),
            get = GetCharacterClass(repository),
            list = ListCharacterClasses(repository),
            update =
                UpdateCharacterClass(
                    repository,
                    indexer,
                    block,
                    TextMentions(classes::syncMentions),
                    EntityRenamed(classes::renamed),
                    transactions,
                    context.clock,
                ),
            rewriteText = RewriteCharacterClassText(repository, indexer, block, transactions),
            delete =
                DeleteCharacterClass(
                    repository,
                    links,
                    knowledge,
                    CharacterClassDocumentRemover(classes::removeDocument),
                    transactions,
                ),
            deletionImpact = CharacterClassDeletionImpact(repository, links, knowledge),
        )
    }
}

private class CharacterClassBlock(
    private val blocks: BlockSearchText,
) : CharacterClassCommonKnowledge {
    override fun text(id: Uuid): String? = blocks.text(id)

    override fun emphasis(id: Uuid): String? = blocks.emphasis(id)
}

private class CharacterClassCopies(
    private val knowledge: SourceKnowledge,
) : CharacterClassKnowledge {
    override fun copiesKept(id: Uuid): Int = knowledge.copiesKept(id)

    override fun sourceRemoved(
        id: Uuid,
        lastName: String,
    ) = knowledge.sourceRemoved(id, lastName)
}

private class CharacterClassLinks(
    private val classes: OwnedEntities,
) : CharacterClassDeletionLinks {
    override fun ties(entityId: Uuid) =
        classes.linkImpact(entityId).run {
            CharacterClassLinkTies(roles, mentionedIn, specializations, informationItems = about)
        }

    override fun removeAll(entityId: Uuid) = classes.removeLinks(entityId)
}
