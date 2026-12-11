// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignConnection
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.knowledge.application.BlockStore
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeUseCases
import io.github.ertyio.suiterol.features.links.application.LinkImpact
import io.github.ertyio.suiterol.features.links.application.LinkUseCases
import kotlin.time.Clock
import kotlin.uuid.Uuid

/**
 * What the wiring of an entity type may use of its open campaign (spec 015 plan 2.3). [links], [knowledge] and every
 * function are for the ports: they work once the whole campaign is wired, not while it is being wired.
 */
internal interface CampaignContext {
    val connection: CampaignConnection
    val transactions: TransactionRunner
    val clock: Clock
    val plainText: MarkdownPlainText
    val blocks: BlockSearchText
    val sourceKnowledge: SourceKnowledge
    val links: LinkUseCases
    val knowledge: KnowledgeUseCases

    /** Puts [document] in the search index, replacing the one of the same entity. */
    fun index(document: SearchDocument)

    /** Removes the search document of [ref]. */
    fun removeDocument(ref: EntityRef)

    /** Rebuilds the search document of [ref] from its definition. */
    fun reindex(ref: EntityRef)

    /** Rebuilds every relation document of [entityId]: a rename, a new disambiguator or a move changes their text. */
    fun reindexRelations(entityId: Uuid)

    /** Synchronises the mentions of a text of [source] and returns the canonical text to store. */
    fun syncMentions(
        source: EntityRef,
        field: MentionField,
        markdown: String?,
    ): String?

    /** Carries the new name of [ref] to the texts that mention it and to its relation documents. */
    fun renamed(ref: EntityRef)

    /** The counts of the links of [ref]. */
    fun linkImpact(ref: EntityRef): LinkImpact

    /** Turns the mentions of [ref] into text and deletes its links. */
    fun removeLinks(ref: EntityRef)

    fun imageExists(imageId: Uuid): Boolean

    /** The roles of every NPC and PC; case variants may repeat. */
    fun campaignRoles(): List<String>
}

/** The calls of [context] for the entities of one [type], by id, as the ports of its owner declare them. */
internal class OwnedEntities(
    private val type: EntityType,
    private val context: CampaignContext,
) {
    fun syncMentions(
        id: Uuid,
        field: MentionField,
        markdown: String?,
    ): String? = context.syncMentions(EntityRef(type, id), field, markdown)

    fun renamed(id: Uuid) = context.renamed(EntityRef(type, id))

    fun linkImpact(id: Uuid): LinkImpact = context.linkImpact(EntityRef(type, id))

    fun removeLinks(id: Uuid) = context.removeLinks(EntityRef(type, id))

    fun removeDocument(id: Uuid) = context.removeDocument(EntityRef(type, id))
}

/**
 * The block of a source as its search document reads it (spec 008 FR-019): the Markdown and the plain text of its bold
 * spans. The wiring of each source adapts it to the port of its feature (ADR-0002: no feature imports another).
 */
internal class BlockSearchText(
    private val blocks: BlockStore,
    private val plainText: MarkdownPlainText,
) {
    fun text(id: Uuid): String? = blocks.findBlock(id)?.text

    fun emphasis(id: Uuid): String? = text(id)?.let(plainText::emphasis)?.takeIf { it.isNotBlank() }
}

/**
 * What the deletion of a source does to its block and copies (spec 008 FR-010, FR-020), over the `knowledge` use cases,
 * read lazily because they are built after the owners. The wiring of each source adapts it to the port of its feature.
 */
internal class SourceKnowledge(
    private val knowledgeProvider: () -> KnowledgeUseCases,
) {
    private val knowledge get() = knowledgeProvider()

    fun copiesKept(id: Uuid): Int = knowledge.copiesKept(id)

    fun sourceRemoved(
        id: Uuid,
        lastName: String,
    ) = knowledge.sourceRemoved(id, lastName)
}
