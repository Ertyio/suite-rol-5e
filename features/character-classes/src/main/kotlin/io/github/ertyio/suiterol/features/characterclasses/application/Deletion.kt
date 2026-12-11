// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses.application

import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import kotlin.uuid.Uuid

/**
 * What a class is tied to: the characters that have it in their roles, the texts that mention it (FR-004), its
 * specialization links in both directions (spec 014 FR-020) and the information items about it (FR-014).
 */
data class CharacterClassLinkTies(
    val roles: Int,
    val mentionedIn: Int,
    val specializations: Int = 0,
    val informationItems: Int = 0,
)

/** The links of a class for its deletion; wired to the `links` use cases in `apps/api` (ADR-0002). */
interface CharacterClassDeletionLinks {
    /** The counts of the links of [entityId]; throws when it does not exist. */
    fun ties(entityId: Uuid): CharacterClassLinkTies

    /** Turns the mentions of [entityId] into text and deletes every link from or to it. */
    fun removeAll(entityId: Uuid)
}

/** Removes the search document of an entity; wired to the search feature in `apps/api`. */
fun interface CharacterClassDocumentRemover {
    fun remove(entityId: Uuid)
}

/** FR-004: what deleting the class takes with it, and the copies it leaves. */
data class CharacterClassImpact(
    val name: String,
    val ties: CharacterClassLinkTies,
    val copiesKept: Int,
)

/** FR-004: the counts the deletion dialog shows. */
class CharacterClassDeletionImpact(
    private val repository: CharacterClassRepository,
    private val links: CharacterClassDeletionLinks,
    private val knowledge: CharacterClassKnowledge,
) {
    /** Reads only. Throws [CharacterClassNotFound]. */
    operator fun invoke(id: Uuid): CharacterClassImpact {
        val characterClass = repository.find(id) ?: throw CharacterClassNotFound(id)
        return CharacterClassImpact(characterClass.name, links.ties(id), knowledge.copiesKept(id))
    }
}

/**
 * FR-004: deletes the class, its block, its role, "Sobre" and specialization links, its mentions (turned into text)
 * and its search document, atomically. The copies stay (FR-010, FR-016) and so do the information items (FR-014).
 */
class DeleteCharacterClass(
    private val repository: CharacterClassRepository,
    private val links: CharacterClassDeletionLinks,
    private val knowledge: CharacterClassKnowledge,
    private val documents: CharacterClassDocumentRemover,
    private val transactions: TransactionRunner,
) {
    /** Throws [CharacterClassNotFound]; nothing changes then. */
    operator fun invoke(id: Uuid) {
        transactions.inTransaction {
            val characterClass = repository.find(id) ?: throw CharacterClassNotFound(id)
            knowledge.sourceRemoved(id, characterClass.name)
            links.removeAll(id)
            repository.delete(id)
            documents.remove(id)
        }
    }
}
