// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.domain.HeldItem
import io.github.ertyio.suiterol.features.links.domain.ItemHolder
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.summaryOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The PC or NPC with this id; throws [EntityNotFound] when there is neither (an organization is not a holder). */
private fun EntityDirectory.holder(id: Uuid): EntityRef =
    listOf(npcRef(id), pcRef(id)).firstOrNull { summary(it) != null } ?: throw EntityNotFound(npcRef(id))

/** Spec 016 FR-009, FR-012: a PC or an NPC has an object, with an optional quantity and unit, one link per pair. */
class SetHolding(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val relationsChanged: RelationsChanged,
) {
    /**
     * Stores the link, or replaces the quantity and the unit of the one that exists (nothing else is touched; FR-017).
     * Throws `InvalidFields` naming `quantity` or `unit` (nothing is stored) and [EntityNotFound] when the object does
     * not exist or [holderId] is neither a PC nor an NPC.
     */
    operator fun invoke(
        itemId: Uuid,
        holderId: Uuid,
        quantity: String?,
        unit: String?,
    ) {
        val amount = HoldingAmount.of(quantity, unit)
        transactions.inTransaction {
            val item = directory.require(itemRef(itemId)).ref
            val holder = directory.holder(holderId)
            val existing = repository.find(LinkKind.HOLDS, holder.id, itemId)
            if (existing != null) {
                repository.updateQuantity(existing.id, amount.quantity, amount.unit)
            } else {
                repository.insertIfAbsent(
                    Link(
                        Uuid.generateV7(),
                        LinkKind.HOLDS,
                        holder,
                        item,
                        clock.now(),
                        quantity = amount.quantity,
                        unit = amount.unit,
                    ),
                )
            }
            relationsChanged.changed(holder, item)
        }
    }
}

/** Spec 016 FR-012: a PC or an NPC no longer has an object; the object stays. */
class RemoveHolding(
    private val repository: LinkRepository,
    private val transactions: TransactionRunner,
    private val relationsChanged: RelationsChanged,
) {
    /** Removing a link that does not exist changes nothing. */
    operator fun invoke(
        itemId: Uuid,
        holderId: Uuid,
    ) {
        transactions.inTransaction {
            val link = repository.find(LinkKind.HOLDS, holderId, itemId)
            if (link != null && repository.delete(LinkKind.HOLDS, holderId, itemId)) {
                relationsChanged.changed(link.source, link.target)
            }
        }
    }
}

/** Spec 016 FR-012: the PCs and NPCs that have an object, by name ignoring case and accents, then disambiguator. */
class HoldersOfItem(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /** Throws [EntityNotFound] when the object does not exist. */
    operator fun invoke(itemId: Uuid): List<ItemHolder> {
        directory.require(itemRef(itemId))
        return repository
            .toTargets(LinkKind.HOLDS, listOf(itemId))
            .mapNotNull { link ->
                directory.summary(link.source)?.let { ItemHolder(link.id, it, link.quantity, link.unit) }
            }.sortedWith(compareBy(summaryOrder) { it.holder })
    }
}

private fun LinkRepository.inventory(
    holder: EntityRef,
    directory: EntityDirectory,
): List<HeldItem> =
    fromSource(LinkKind.HOLDS, holder.id)
        .mapNotNull { link -> directory.summary(link.target)?.let { HeldItem(link.id, it, link.quantity, link.unit) } }
        .sortedWith(compareBy(summaryOrder) { it.item })

/** Spec 016 FR-014: the objects an NPC has, by object name, then disambiguator. */
class InventoryOfNpc(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /** Throws [EntityNotFound] when the NPC does not exist. */
    operator fun invoke(npcId: Uuid): List<HeldItem> {
        directory.require(npcRef(npcId))
        return repository.inventory(npcRef(npcId), directory)
    }
}

/** Spec 016 FR-014: the objects a PC has, by object name, then disambiguator. */
class InventoryOfPc(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /** Throws [EntityNotFound] when the PC does not exist. */
    operator fun invoke(pcId: Uuid): List<HeldItem> {
        directory.require(pcRef(pcId))
        return repository.inventory(pcRef(pcId), directory)
    }
}
