// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses.application

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClassRef
import io.github.ertyio.suiterol.features.characterclasses.domain.characterClassOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives. */
@Suppress("LongParameterList")
class CharacterClassUseCases(
    val create: CreateCharacterClass,
    val get: GetCharacterClass,
    val list: ListCharacterClasses,
    val update: UpdateCharacterClass,
    val rewriteText: RewriteCharacterClassText,
    val delete: DeleteCharacterClass,
    val deletionImpact: CharacterClassDeletionImpact,
)

private fun CharacterClassRepository.sameNameAs(
    name: String,
    except: Uuid?,
): List<CharacterClassRef> =
    findByNameKey(NameKey.of(name))
        .filter { it.id != except }
        .map { it.toRef() }
        .sortedWith(characterClassOrder)

private fun validName(name: String): String = TextRules.validate { required("name", name, TextRules.NAME_MAX) }

/** FR-001: creates a class from its name. */
class CreateCharacterClass(
    private val repository: CharacterClassRepository,
    private val indexer: CharacterClassSearchIndexer,
    private val knowledge: CharacterClassCommonKnowledge,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws `InvalidFields` or [DuplicateCharacterClassName]; nothing is saved then. */
    operator fun invoke(name: String): CharacterClass {
        val valid = validName(name)
        return transactions.inTransaction {
            val matches = repository.sameNameAs(valid, except = null)
            if (matches.isNotEmpty()) throw DuplicateCharacterClassName(matches)
            val now = clock.now()
            val characterClass = CharacterClass(Uuid.generateV7(), valid, now, now)
            repository.insert(characterClass)
            indexer.index(searchDocumentOf(characterClass, knowledge))
            characterClass
        }
    }
}

/** A class with all its values. */
class GetCharacterClass(
    private val repository: CharacterClassRepository,
) {
    /** Throws [CharacterClassNotFound]. */
    operator fun invoke(id: Uuid): CharacterClass = repository.find(id) ?: throw CharacterClassNotFound(id)
}

/** FR-001: every class, ordered alphabetically ignoring case and accents. */
class ListCharacterClasses(
    private val repository: CharacterClassRepository,
) {
    operator fun invoke(): List<CharacterClassRef> = repository.all().map { it.toRef() }.sortedWith(characterClassOrder)
}

/** Requested changes of a class; a [Change.Keep] field is left as it is (patch semantics, spec 014 FR-015). */
data class CharacterClassChanges(
    val name: Change<String> = Change.Keep,
    val description: Change<String?> = Change.Keep,
)

/**
 * FR-001, spec 014 FR-015: changes the name or the description of a class; the texts that mention it carry the new
 * name, and the mentions of its description are synchronised.
 */
@Suppress("LongParameterList")
class UpdateCharacterClass(
    private val repository: CharacterClassRepository,
    private val indexer: CharacterClassSearchIndexer,
    private val knowledge: CharacterClassCommonKnowledge,
    private val mentions: TextMentions,
    private val entityRenamed: EntityRenamed,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws `InvalidFields`, [CharacterClassNotFound] or [DuplicateCharacterClassName]; nothing changes then.
     * Writing the same values again changes nothing, not even `updatedAt`. A description that is set is stored
     * canonical; a blank one clears it.
     */
    operator fun invoke(
        id: Uuid,
        changes: CharacterClassChanges,
    ): CharacterClass {
        val (newName, newDescription) =
            TextRules.validate {
                val name = (changes.name as? Change.Set)?.let { required("name", it.value, TextRules.NAME_MAX) }
                val description =
                    (changes.description as? Change.Set)?.let {
                        optional("description", it.value, TextRules.LONG_TEXT_MAX)
                    }
                name to description
            }
        return transactions.inTransaction {
            val current = repository.find(id) ?: throw CharacterClassNotFound(id)
            val name = newName ?: current.name
            if (name != current.name && NameKey.of(current.name) != NameKey.of(name)) {
                val matches = repository.sameNameAs(name, except = id)
                if (matches.isNotEmpty()) throw DuplicateCharacterClassName(matches)
            }
            val description =
                if (changes.description is Change.Set) {
                    mentions.sync(id, MentionField.DESCRIPTION, newDescription)
                } else {
                    current.description
                }
            if (name == current.name && description == current.description) return@inTransaction current
            val updated = current.copy(name = name, description = description, updatedAt = clock.now())
            repository.update(updated)
            indexer.index(searchDocumentOf(updated, knowledge))
            if (name != current.name) entityRenamed.renamed(id)
            updated
        }
    }
}

/**
 * FR-013 of spec 007: stores a description rewritten because a mention changed (a rename or a deletion), without
 * touching `updatedAt`, and reindexes the class. The links do not change.
 */
class RewriteCharacterClassText(
    private val repository: CharacterClassRepository,
    private val indexer: CharacterClassSearchIndexer,
    private val knowledge: CharacterClassCommonKnowledge,
    private val transactions: TransactionRunner,
) {
    /** Throws [CharacterClassNotFound], or [IllegalArgumentException] for a [field] a class has no text for. */
    operator fun invoke(
        id: Uuid,
        field: MentionField,
        markdown: String,
    ) {
        require(field == MentionField.DESCRIPTION) { "A class has no text '${field.stored}'" }
        transactions.inTransaction {
            val current = repository.find(id) ?: throw CharacterClassNotFound(id)
            val rewritten = current.copy(description = markdown)
            repository.update(rewritten)
            indexer.index(searchDocumentOf(rewritten, knowledge))
        }
    }
}
