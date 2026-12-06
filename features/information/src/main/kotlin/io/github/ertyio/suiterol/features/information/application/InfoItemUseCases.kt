// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.information.application

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.information.domain.InfoItem
import io.github.ertyio.suiterol.features.information.domain.TEXT_MAX
import io.github.ertyio.suiterol.features.information.domain.TITLE_MAX
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives. */
@Suppress("LongParameterList")
class InformationUseCases(
    val create: CreateInfoItem,
    val get: GetInfoItem,
    val update: UpdateInfoItem,
    val list: ListInfoItems,
    val link: LinkAbout,
    val unlink: UnlinkAbout,
    val delete: DeleteInfoItem,
    val rewriteText: RewriteInfoText,
    val deletionImpact: InfoDeletionImpact,
)

/** An item with the name FR-002 gives it and the entities it is about. */
data class InfoItemView(
    val item: InfoItem,
    val displayName: String,
    val about: List<EntitySummary>,
)

/** Values of a new item; the text is validated and trimmed by [CreateInfoItem]. */
data class NewInfoItem(
    val text: String,
    val title: String? = null,
    val aboutEntityId: Uuid? = null,
)

/** Requested changes of an item; a [Change.Keep] field is left as it is. */
data class InfoItemChanges(
    val title: Change<String?> = Change.Keep,
    val text: Change<String> = Change.Keep,
    val draft: Change<Boolean> = Change.Keep,
    val rumor: Change<Boolean> = Change.Keep,
)

/** The canon filter of the view (FR-013). */
enum class CanonFilter { CANON, DRAFT }

/** The filters of the view (FR-013); a null member does not filter. */
data class InfoFilter(
    val canon: CanonFilter? = null,
    val rumor: Boolean? = null,
    val linked: Boolean? = null,
    val entityId: Uuid? = null,
)

private fun InfoItemRepository.require(id: Uuid): InfoItem = find(id) ?: throw InfoItemNotFound(id)

private class Validated(
    val title: String?,
    val text: String,
)

private fun validate(
    title: String?,
    text: String,
): Validated =
    TextRules.validate {
        Validated(optional("title", title, TITLE_MAX), required("text", text, TEXT_MAX))
    }

/** Builds the views of [items], reading their links in one query. */
private fun viewsOf(
    items: List<InfoItem>,
    about: AboutLinks,
    plain: PlainText,
): List<InfoItemView> {
    val targets = about.targetsOf(items.map { it.id })
    return items.map { InfoItemView(it, it.displayName(plain::convert), targets[it.id].orEmpty()) }
}

/** FR-001, FR-004: creates an item from its text alone, optionally linked to one entity. */
@Suppress("LongParameterList")
class CreateInfoItem(
    private val repository: InfoItemRepository,
    private val indexer: InfoSearchIndexer,
    private val about: AboutLinks,
    private val plain: PlainText,
    private val mentions: TextMentions,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws `InvalidFields`, or the not-found error of `links` for an unknown [NewInfoItem.aboutEntityId]; nothing
     * is saved then. The text is stored canonical.
     */
    operator fun invoke(new: NewInfoItem): InfoItemView {
        val valid = validate(new.title, new.text)
        return transactions.inTransaction {
            val now = clock.now()
            val id = Uuid.generateV7()
            val text = mentions.sync(id, MentionField.TEXT, valid.text) ?: valid.text
            val item = InfoItem(id, valid.title, text, false, false, now, now)
            repository.insert(item)
            indexer.index(item.toSearchDocument(plain::emphasis))
            new.aboutEntityId?.let { about.add(item.id, it) }
            viewsOf(listOf(item), about, plain).single()
        }
    }
}

/** An item with its links. */
class GetInfoItem(
    private val repository: InfoItemRepository,
    private val about: AboutLinks,
    private val plain: PlainText,
) {
    /** Throws [InfoItemNotFound]. */
    operator fun invoke(id: Uuid): InfoItemView = viewsOf(listOf(repository.require(id)), about, plain).single()
}

/** FR-003, FR-009, FR-010: changes title, text or marks; any change moves the item to the top of the view. */
@Suppress("LongParameterList")
class UpdateInfoItem(
    private val repository: InfoItemRepository,
    private val indexer: InfoSearchIndexer,
    private val about: AboutLinks,
    private val plain: PlainText,
    private val mentions: TextMentions,
    private val entityRenamed: EntityRenamed,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws `InvalidFields` or [InfoItemNotFound]; nothing changes then. A text that is set is stored canonical and
     * its mentions are synchronised; when the name of the item changes (its title or, untitled, its text), the texts
     * that mention it follow.
     */
    operator fun invoke(
        id: Uuid,
        changes: InfoItemChanges,
    ): InfoItemView =
        transactions.inTransaction {
            val current = repository.require(id)
            val valid =
                validate(
                    if (changes.title is Change.Set) changes.title.value else current.title,
                    (changes.text as? Change.Set)?.value ?: current.text,
                )
            val text =
                if (changes.text is Change.Set) {
                    mentions.sync(id, MentionField.TEXT, valid.text) ?: valid.text
                } else {
                    valid.text
                }
            val updated =
                current.copy(
                    title = valid.title,
                    text = text,
                    draft = (changes.draft as? Change.Set)?.value ?: current.draft,
                    rumor = (changes.rumor as? Change.Set)?.value ?: current.rumor,
                    updatedAt = clock.now(),
                )
            repository.update(updated)
            indexer.index(updated.toSearchDocument(plain::emphasis))
            if (updated.displayName(plain::convert) != current.displayName(plain::convert)) {
                entityRenamed.renamed(id)
            }
            viewsOf(listOf(updated), about, plain).single()
        }
}

/**
 * FR-013 of spec 007: stores the text rewritten because a mention changed (a rename or a deletion), without touching
 * `updatedAt`, and reindexes the item. The links do not change. An untitled item takes its name from its text, so
 * when the rewrite changes it the texts that mention the item follow (plan 007 section 2.3).
 */
class RewriteInfoText(
    private val repository: InfoItemRepository,
    private val indexer: InfoSearchIndexer,
    private val plain: PlainText,
    private val entityRenamed: EntityRenamed,
    private val transactions: TransactionRunner,
) {
    /** Throws [InfoItemNotFound], or [IllegalArgumentException] for a [field] that is not the text. */
    operator fun invoke(
        id: Uuid,
        field: MentionField,
        markdown: String,
    ) {
        require(field == MentionField.TEXT) { "An information item has no text '${field.stored}'" }
        transactions.inTransaction {
            val current = repository.require(id)
            val rewritten = current.copy(text = markdown)
            repository.update(rewritten)
            indexer.index(rewritten.toSearchDocument(plain::emphasis))
            if (rewritten.displayName(plain::convert) != current.displayName(plain::convert)) {
                entityRenamed.renamed(id)
            }
        }
    }
}

/** FR-005, FR-010, FR-012: links an item to an entity; the item moves to the top, its marks stay. */
class LinkAbout(
    private val repository: InfoItemRepository,
    private val about: AboutLinks,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws [InfoItemNotFound] or the not-found error of `links`; linking twice changes nothing. */
    operator fun invoke(
        itemId: Uuid,
        entityId: Uuid,
    ) {
        transactions.inTransaction {
            val item = repository.require(itemId)
            if (about.add(itemId, entityId)) repository.update(item.copy(updatedAt = clock.now()))
        }
    }
}

/** FR-005, FR-012: removes the link; removing one that does not exist changes nothing. */
class UnlinkAbout(
    private val repository: InfoItemRepository,
    private val about: AboutLinks,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws [InfoItemNotFound]. */
    operator fun invoke(
        itemId: Uuid,
        entityId: Uuid,
    ) {
        transactions.inTransaction {
            val item = repository.require(itemId)
            if (about.remove(itemId, entityId)) repository.update(item.copy(updatedAt = clock.now()))
        }
    }
}

/**
 * FR-006, FR-012, FR-013: the items of the campaign, filtered, the most recently changed first. The entity filter
 * takes only the items about the entity (spec 007 FR-008 as amended): those that only mention it are not listed.
 */
class ListInfoItems(
    private val repository: InfoItemRepository,
    private val about: AboutLinks,
    private val plain: PlainText,
) {
    operator fun invoke(filter: InfoFilter = InfoFilter()): List<InfoItemView> {
        val draft = filter.canon?.let { it == CanonFilter.DRAFT }
        val ofEntity = filter.entityId?.let { about.itemsAbout(it) }
        val items = repository.all(draft, filter.rumor).filter { ofEntity == null || it.id in ofEntity }
        val views = viewsOf(items, about, plain)
        return if (filter.linked == null) views else views.filter { (it.about.isNotEmpty()) == filter.linked }
    }
}

/**
 * FR-021, FR-015 of spec 007: deletes an item, every link from or to it (its `ABOUT` links and the mentions of it,
 * which become plain text) and its search document in one transaction.
 */
class DeleteInfoItem(
    private val repository: InfoItemRepository,
    private val indexer: InfoSearchIndexer,
    private val links: InfoDeletionLinks,
    private val transactions: TransactionRunner,
) {
    /** Throws [InfoItemNotFound]; the linked entities are not changed. */
    operator fun invoke(id: Uuid) {
        transactions.inTransaction {
            val item = repository.require(id)
            links.removeAll(id)
            repository.delete(id)
            indexer.remove(item.ref)
        }
    }
}

/** FR-015 of spec 007: the counts the deletion dialog shows; the name is the display name FR-002 gives the item. */
class InfoDeletionImpact(
    private val get: GetInfoItem,
    private val links: InfoDeletionLinks,
) {
    /** Reads only. Throws [InfoItemNotFound]. */
    operator fun invoke(id: Uuid): InfoImpact = InfoImpact(get(id).displayName, links.ties(id))
}
