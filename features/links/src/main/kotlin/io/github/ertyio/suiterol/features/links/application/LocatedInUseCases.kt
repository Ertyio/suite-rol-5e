// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.domain.ItemAtLocation
import io.github.ertyio.suiterol.features.links.domain.ItemLocation
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.summaryOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** Spec 016 FR-009, FR-013: an object is in a location, with an optional quantity and unit, one link per pair. */
class SetLocatedIn(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val relationsChanged: RelationsChanged,
) {
    /**
     * Stores the link, or replaces the quantity and the unit of the one that exists. Holding implies no "Está en" and
     * the reverse (FR-017). Throws `InvalidFields` naming `quantity` or `unit` (nothing is stored) and
     * [EntityNotFound] when the object or the location does not exist.
     */
    operator fun invoke(
        itemId: Uuid,
        locationId: Uuid,
        quantity: String?,
        unit: String?,
    ) {
        val amount = HoldingAmount.of(quantity, unit)
        transactions.inTransaction {
            val item = directory.require(itemRef(itemId)).ref
            val location = directory.require(locationRef(locationId)).ref
            val existing = repository.find(LinkKind.LOCATED_IN, itemId, locationId)
            if (existing != null) {
                repository.updateQuantity(existing.id, amount.quantity, amount.unit)
            } else {
                repository.insertIfAbsent(
                    Link(
                        Uuid.generateV7(),
                        LinkKind.LOCATED_IN,
                        item,
                        location,
                        clock.now(),
                        quantity = amount.quantity,
                        unit = amount.unit,
                    ),
                )
            }
            relationsChanged.changed(item, location)
        }
    }
}

/** Spec 016 FR-013: an object is no longer in a location; one that was not there changes nothing. */
class RemoveLocatedIn(
    private val repository: LinkRepository,
    private val transactions: TransactionRunner,
    private val relationsChanged: RelationsChanged,
) {
    operator fun invoke(
        itemId: Uuid,
        locationId: Uuid,
    ) {
        transactions.inTransaction {
            val link = repository.find(LinkKind.LOCATED_IN, itemId, locationId)
            if (link != null && repository.delete(LinkKind.LOCATED_IN, itemId, locationId)) {
                relationsChanged.changed(link.source, link.target)
            }
        }
    }
}

/** Spec 016 FR-013: the locations where an object is, by name, each with its path. */
class LocationsOfItem(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val tree: LocationTree,
) {
    /** Throws [EntityNotFound] when the object does not exist. */
    operator fun invoke(itemId: Uuid): List<ItemLocation> {
        directory.require(itemRef(itemId))
        return repository
            .fromSource(LinkKind.LOCATED_IN, itemId)
            .mapNotNull { link ->
                directory.summary(link.target)?.let {
                    ItemLocation(link.id, it, tree.path(it.ref.id), link.quantity, link.unit)
                }
            }.sortedWith(compareBy(summaryOrder) { it.location })
    }
}

/** Spec 016 FR-013: the objects in a location and, on request, in the locations below it. */
class ItemsOfLocation(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val tree: LocationTree,
) {
    /**
     * One row per link (quantities are never added up, FR-011), ordered by object name and then by relative path.
     * Throws [EntityNotFound] when the location does not exist.
     */
    operator fun invoke(
        locationId: Uuid,
        includeContained: Boolean,
    ): List<ItemAtLocation> {
        val opened = directory.require(locationRef(locationId))
        val relativePaths = tree.relativePaths(opened, includeContained)
        return repository
            .toTargets(LinkKind.LOCATED_IN, relativePaths.keys)
            .mapNotNull { link ->
                val (location, relative) = relativePaths.getValue(link.target.id)
                directory.summary(link.source)?.let {
                    ItemAtLocation(link.id, it, location, relative, link.quantity, link.unit)
                }
            }.sortedWith(
                compareBy<ItemAtLocation, EntitySummary>(summaryOrder) { it.item }
                    .thenBy { entry -> entry.relativePath.joinToString("/") { it.name.lowercase() } }
                    .thenBy {
                        it.location.ref.id
                            .toString()
                    },
            )
    }
}
