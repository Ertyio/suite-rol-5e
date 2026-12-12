// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations.application

import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.locations.domain.Location
import kotlin.uuid.Uuid

/** FR-014: what happens to the locations inside a deleted location. */
enum class ContainedMode {
    /** They are deleted too, deepest first. */
    DELETE,

    /** They move to the parent of the deleted location (the root when it has none). */
    MOVE_UP,
}

/** What an entity is tied to, by kind of link (FR-011); the shape `links` gives, copied so no feature imports it. */
data class LocationLinkTies(
    val memberships: Int,
    val attitudes: Int,
    val frequents: Int,
    val operatesIn: Int,
    val about: Int,
    val highlights: Int,
    val mentionedIn: Int,
    /** Spec 016 FR-019: the objects in the location; they stay, only their link goes. */
    val items: Int = 0,
) {
    /** The counts of both. */
    operator fun plus(other: LocationLinkTies) =
        LocationLinkTies(
            memberships + other.memberships,
            attitudes + other.attitudes,
            frequents + other.frequents,
            operatesIn + other.operatesIn,
            about + other.about,
            highlights + other.highlights,
            mentionedIn + other.mentionedIn,
            items + other.items,
        )
}

/** The links of an entity for its deletion; wired to the `links` use cases in `apps/api` (ADR-0002). */
interface LocationDeletionLinks {
    /** The counts of the links of [entityId]; throws when it does not exist. */
    fun ties(entityId: Uuid): LocationLinkTies

    /** Turns the mentions of [entityId] into text and deletes every link from or to it, with its highlights. */
    fun removeAll(entityId: Uuid)
}

/** Removes the search document of a location; wired to the search feature in `apps/api`. */
fun interface LocationDocumentRemover {
    fun remove(entityId: Uuid)
}

/** FR-011, FR-014: what deleting a location takes with it; [contained] counts every location below it. */
data class LocationImpact(
    val name: String,
    val ties: LocationLinkTies,
    val contained: Int,
    /** How many PCs keep a copy of the block of the location (and of those deleted with it), spec 008 FR-020. */
    val copiesKept: Int,
)

/** The locations below [id], at every level, in breadth-first order (parents before children). */
private fun LocationRepository.below(id: Uuid): List<Location> {
    val byParent = all().groupBy { it.parentId }
    val found = mutableListOf<Location>()
    val seen = mutableSetOf(id)
    val pending = ArrayDeque(listOf(id))
    while (pending.isNotEmpty()) {
        for (child in byParent[pending.removeFirst()].orEmpty()) {
            if (seen.add(child.id)) {
                found += child
                pending.addLast(child.id)
            }
        }
    }
    return found
}

/** FR-011, FR-014: the counts the deletion dialog shows for the chosen way of treating the contained locations. */
class LocationDeletionImpact(
    private val repository: LocationRepository,
    private val links: LocationDeletionLinks,
    private val knowledge: LocationKnowledge,
) {
    /**
     * Reads only. [contained] decides what the link counts cover: [ContainedMode.DELETE] adds those of every
     * location below, [ContainedMode.MOVE_UP] (or null) counts the location alone. `contained` of the answer is
     * always the number of locations below, in both modes. Throws [LocationNotFound].
     */
    operator fun invoke(
        id: Uuid,
        contained: ContainedMode? = null,
    ): LocationImpact {
        val location = repository.find(id) ?: throw LocationNotFound(id)
        val below = repository.below(id)
        val subjects = if (contained == ContainedMode.DELETE) listOf(location) + below else listOf(location)
        val ties = subjects.map { links.ties(it.id) }.reduce(LocationLinkTies::plus)
        return LocationImpact(location.name, ties, below.size, subjects.sumOf { knowledge.copiesKept(it.id) })
    }
}

/** FR-012, FR-014: deletes a location with its links, its mentions and its search document, atomically. */
class DeleteLocation(
    private val repository: LocationRepository,
    private val links: LocationDeletionLinks,
    private val knowledge: LocationKnowledge,
    private val documents: LocationDocumentRemover,
    private val renamedOrMoved: LocationRenamedOrMoved,
    private val transactions: TransactionRunner,
) {
    /**
     * Throws [LocationNotFound], or [ContainedChoiceRequired] when the location has locations inside and
     * [contained] is null; nothing changes then. [ContainedMode.MOVE_UP] sets their parent to the parent of the
     * deleted location and reindexes the NPCs of each; [ContainedMode.DELETE] deletes them first, deepest first.
     */
    operator fun invoke(
        id: Uuid,
        contained: ContainedMode? = null,
    ) {
        transactions.inTransaction {
            val location = repository.find(id) ?: throw LocationNotFound(id)
            val children = repository.childrenOf(id)
            if (children.isNotEmpty() && contained == null) throw ContainedChoiceRequired(id, repository.below(id).size)
            if (contained == ContainedMode.DELETE) {
                repository.below(id).asReversed().forEach(::remove)
            } else if (children.isNotEmpty()) {
                repository.moveChildren(id, location.parentId)
                children.forEach { renamedOrMoved.changed(it.id) }
            }
            remove(location)
        }
    }

    private fun remove(location: Location) {
        knowledge.sourceRemoved(location.id, location.name)
        links.removeAll(location.id)
        repository.delete(location.id)
        documents.remove(location.id)
    }
}
