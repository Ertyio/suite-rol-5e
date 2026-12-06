// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClassRef
import io.github.ertyio.suiterol.features.characterclasses.domain.characterClassOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives. */
class CharacterClassUseCases(
    val create: CreateCharacterClass,
    val get: GetCharacterClass,
    val list: ListCharacterClasses,
    val rename: RenameCharacterClass,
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

/** FR-001: changes the name of a class; the texts that mention it carry the new name. */
class RenameCharacterClass(
    private val repository: CharacterClassRepository,
    private val indexer: CharacterClassSearchIndexer,
    private val knowledge: CharacterClassCommonKnowledge,
    private val entityRenamed: EntityRenamed,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws `InvalidFields`, [CharacterClassNotFound] or [DuplicateCharacterClassName]; nothing changes then.
     * Writing the same name again changes nothing, not even `updatedAt`.
     */
    operator fun invoke(
        id: Uuid,
        name: String,
    ): CharacterClass {
        val valid = validName(name)
        return transactions.inTransaction {
            val current = repository.find(id) ?: throw CharacterClassNotFound(id)
            if (current.name == valid) return@inTransaction current
            if (NameKey.of(current.name) != NameKey.of(valid)) {
                val matches = repository.sameNameAs(valid, except = id)
                if (matches.isNotEmpty()) throw DuplicateCharacterClassName(matches)
            }
            val updated = current.copy(name = valid, updatedAt = clock.now())
            repository.update(updated)
            indexer.index(searchDocumentOf(updated, knowledge))
            entityRenamed.renamed(id)
            updated
        }
    }
}
