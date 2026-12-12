// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.items.application

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.items.domain.Item
import io.github.ertyio.suiterol.features.items.domain.ItemRef
import io.github.ertyio.suiterol.features.items.domain.STARTING_TYPES
import io.github.ertyio.suiterol.features.items.domain.canonicalType
import io.github.ertyio.suiterol.features.items.domain.itemOrder
import io.github.ertyio.suiterol.features.items.domain.suggestTypes
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives. */
@Suppress("LongParameterList")
class ItemUseCases(
    val create: CreateItem,
    val get: GetItem,
    val list: ListItems,
    val update: UpdateItem,
    val typeSuggestions: SuggestItemTypes,
    val rewriteText: RewriteItemText,
    val delete: DeleteItem,
    val deletionImpact: ItemDeletionImpact,
)

/** Values of a new object; text values are validated and trimmed by [CreateItem]. */
data class NewItem(
    val name: String,
    val disambiguator: String? = null,
    val description: String? = null,
    val types: List<String> = emptyList(),
    val secret: String? = null,
)

/** Requested changes of an object; a [Change.Keep] field is left as it is. */
data class ItemChanges(
    val name: Change<String> = Change.Keep,
    val disambiguator: Change<String?> = Change.Keep,
    val description: Change<String?> = Change.Keep,
    val types: Change<List<String>> = Change.Keep,
    val secret: Change<String?> = Change.Keep,
)

private fun ItemRepository.requireItem(id: Uuid): Item = find(id) ?: throw ItemNotFound(id)

private fun ItemRepository.sameNameAs(
    name: String,
    disambiguator: String?,
    except: Uuid?,
): List<ItemRef> {
    val disambiguatorKey = disambiguator?.let { NameKey.of(it) }
    return findByNameKey(NameKey.of(name))
        .filter { it.id != except }
        .filter { disambiguatorKey == null || it.disambiguator?.let(NameKey::of) == disambiguatorKey }
        .map { it.toRef() }
        .sortedWith(itemOrder)
}

private class Validated(
    val name: String,
    val disambiguator: String?,
    val description: String?,
    val types: List<String>,
    val secret: String?,
)

private fun validate(
    name: String,
    disambiguator: String?,
    description: String?,
    types: List<String>,
    secret: String?,
): Validated =
    TextRules.validate {
        Validated(
            required("name", name, TextRules.NAME_MAX),
            optional("disambiguator", disambiguator, TextRules.DISAMBIGUATOR_MAX),
            optional("description", description, TextRules.LONG_TEXT_MAX),
            tags("types", types, TextRules.TAG_MAX),
            optional("secret", secret, TextRules.LONG_TEXT_MAX),
        )
    }

/** Spec 016 FR-001, FR-004: creates an object from a name alone or a fuller sheet. */
class CreateItem(
    private val repository: ItemRepository,
    private val indexer: ItemSearchIndexer,
    private val mentions: TextMentions,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws `InvalidFields` or [DuplicateItemName]; nothing is saved then. The description and the secret
     * are stored canonical.
     */
    operator fun invoke(new: NewItem): Item {
        val valid = validate(new.name, new.disambiguator, new.description, new.types, new.secret)
        return transactions.inTransaction {
            val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = null)
            if (matches.isNotEmpty()) throw DuplicateItemName(matches)
            val now = clock.now()
            val id = Uuid.generateV7()
            val item =
                Item(
                    id,
                    valid.name,
                    valid.disambiguator,
                    mentions.sync(id, MentionField.DESCRIPTION, valid.description),
                    valid.types.map { canonicalType(it, STARTING_TYPES + repository.allTypes()) },
                    mentions.sync(id, MentionField.SECRET, valid.secret),
                    now,
                    now,
                )
            repository.insert(item)
            indexer.index(searchDocumentOf(item))
            item
        }
    }
}

/** An object with all its values. */
class GetItem(
    private val repository: ItemRepository,
) {
    /** Throws [ItemNotFound]. */
    operator fun invoke(id: Uuid): Item = repository.requireItem(id)
}

/** Spec 016 FR-002: every object, ordered alphabetically ignoring case and accents. */
class ListItems(
    private val repository: ItemRepository,
) {
    operator fun invoke(): List<ItemRef> = repository.all().map { it.toRef() }.sortedWith(itemOrder)
}

/** Spec 016 FR-001, FR-004: changes values, types or secret part of an object. */
@Suppress("LongParameterList")
class UpdateItem(
    private val repository: ItemRepository,
    private val indexer: ItemSearchIndexer,
    private val mentions: TextMentions,
    private val entityRenamed: EntityRenamed,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws `InvalidFields`, [ItemNotFound] or [DuplicateItemName]; nothing changes then. A
     * description or secret that is set is stored canonical and its mentions are synchronised; a rename reaches the
     * texts that mention the item.
     */
    operator fun invoke(
        id: Uuid,
        changes: ItemChanges,
    ): Item =
        transactions.inTransaction {
            val current = repository.requireItem(id)
            val valid =
                validate(
                    (changes.name as? Change.Set)?.value ?: current.name,
                    if (changes.disambiguator is Change.Set) changes.disambiguator.value else current.disambiguator,
                    if (changes.description is Change.Set) changes.description.value else current.description,
                    (changes.types as? Change.Set)?.value ?: current.types,
                    if (changes.secret is Change.Set) changes.secret.value else current.secret,
                )
            if (renamed(current, valid)) {
                val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = id)
                if (matches.isNotEmpty()) throw DuplicateItemName(matches)
            }
            val types = if (changes.types is Change.Set) canonicalTypes(valid.types) else valid.types
            val updated =
                current.copy(
                    name = valid.name,
                    disambiguator = valid.disambiguator,
                    description = canonical(id, MentionField.DESCRIPTION, changes.description, valid.description),
                    types = types,
                    secret = canonical(id, MentionField.SECRET, changes.secret, valid.secret),
                    updatedAt = clock.now(),
                )
            repository.update(updated)
            indexer.index(searchDocumentOf(updated))
            if (current.name != updated.name || current.disambiguator != updated.disambiguator) {
                entityRenamed.renamed(id)
            }
            updated
        }

    private fun canonicalTypes(types: List<String>): List<String> {
        val known = STARTING_TYPES + repository.allTypes()
        return types.map { canonicalType(it, known) }
    }

    private fun canonical(
        id: Uuid,
        field: MentionField,
        change: Change<String?>,
        value: String?,
    ): String? = if (change is Change.Set) mentions.sync(id, field, value) else value

    private fun renamed(
        current: Item,
        valid: Validated,
    ): Boolean =
        NameKey.of(current.name) != NameKey.of(valid.name) ||
            current.disambiguator?.let(NameKey::of) != valid.disambiguator?.let(NameKey::of)
}

/**
 * FR-013 of spec 007: stores a text rewritten because a mention changed (a rename or a deletion), without touching
 * `updatedAt`, and reindexes the item. The links do not change.
 */
class RewriteItemText(
    private val repository: ItemRepository,
    private val indexer: ItemSearchIndexer,
    private val transactions: TransactionRunner,
) {
    /** Throws [ItemNotFound], or [IllegalArgumentException] for a [field] an object has no text for. */
    operator fun invoke(
        id: Uuid,
        field: MentionField,
        markdown: String,
    ) {
        transactions.inTransaction {
            val current = repository.requireItem(id)
            val rewritten =
                when (field) {
                    MentionField.DESCRIPTION -> current.copy(description = markdown)
                    MentionField.SECRET -> current.copy(secret = markdown)
                    else -> throw IllegalArgumentException("An object has no text '${field.stored}'")
                }
            repository.update(rewritten)
            indexer.index(searchDocumentOf(rewritten))
        }
    }
}

/** Spec 016 FR-003: the starting types and the types already used in the campaign, in that order, at most 20. */
class SuggestItemTypes(
    private val repository: ItemRepository,
) {
    operator fun invoke(prefix: String): List<String> = suggestTypes(prefix, repository.allTypes())
}
