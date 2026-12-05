// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.domain.Link
import kotlin.time.Clock
import kotlin.uuid.Uuid

private fun informationRef(id: Uuid) = EntityRef(EntityType.INFORMATION, id)

/** FR-004, FR-005: an information item is about an entity; adding the link again changes nothing. */
class AddAbout(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Links the item [itemId] to the entity [entityId], whose type is found among those `ABOUT` admits. Returns true
     * when the link is new. Throws [EntityNotFound] for an unknown item and [AboutTargetNotFound] for an entity that
     * is not a PC, NPC, location or organization of the campaign; nothing is stored then.
     */
    operator fun invoke(
        itemId: Uuid,
        entityId: Uuid,
    ): Boolean =
        transactions.inTransaction {
            directory.require(informationRef(itemId))
            val target =
                LinkKind.ABOUT.targetTypes
                    .map { EntityRef(it, entityId) }
                    .firstOrNull { directory.summary(it) != null }
                    ?: throw AboutTargetNotFound(entityId)
            repository.insertIfAbsent(
                Link(Uuid.generateV7(), LinkKind.ABOUT, informationRef(itemId), target, clock.now()),
            )
        }
}

/** FR-005: an information item is no longer about an entity; removing a link that does not exist changes nothing. */
class RemoveAbout(
    private val repository: LinkRepository,
    private val transactions: TransactionRunner,
) {
    /** True when there was a link to remove. */
    operator fun invoke(
        itemId: Uuid,
        entityId: Uuid,
    ): Boolean = transactions.inTransaction { repository.delete(LinkKind.ABOUT, itemId, entityId) }
}

/** FR-006, FR-012: the entities each of the items [itemIds] is about, in the order they were linked. */
class AboutTargets(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /** Items without links are absent from the result; targets that no longer exist are left out. */
    operator fun invoke(itemIds: Collection<Uuid>): Map<Uuid, List<EntitySummary>> {
        if (itemIds.isEmpty()) return emptyMap()
        val summaries = mutableMapOf<EntityRef, EntitySummary?>()
        return repository
            .fromSources(LinkKind.ABOUT, itemIds)
            .groupBy({ it.source.id }, { link -> summaries.getOrPut(link.target) { directory.summary(link.target) } })
            .mapValues { (_, targets) -> targets.filterNotNull() }
            .filterValues { it.isNotEmpty() }
    }
}

/** FR-006, FR-013: the ids of the items about an entity. */
class AboutSources(
    private val repository: LinkRepository,
) {
    operator fun invoke(entityId: Uuid): Set<Uuid> =
        repository.toTargets(LinkKind.ABOUT, listOf(entityId)).mapTo(linkedSetOf()) { it.source.id }
}

/** FR-021: removes every `ABOUT` link of an item that is being deleted. */
class RemoveAllAbout(
    private val repository: LinkRepository,
    private val transactions: TransactionRunner,
) {
    operator fun invoke(itemId: Uuid) {
        transactions.inTransaction { repository.deleteFromSource(LinkKind.ABOUT, itemId) }
    }
}
