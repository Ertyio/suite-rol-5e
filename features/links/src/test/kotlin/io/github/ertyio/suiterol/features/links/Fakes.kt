// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.application.AddFrequents
import io.github.ertyio.suiterol.features.links.application.EntityDirectory
import io.github.ertyio.suiterol.features.links.application.FrequentedLocations
import io.github.ertyio.suiterol.features.links.application.FrequentsChanged
import io.github.ertyio.suiterol.features.links.application.LinkRepository
import io.github.ertyio.suiterol.features.links.application.LocationTree
import io.github.ertyio.suiterol.features.links.application.NpcsOfLocation
import io.github.ertyio.suiterol.features.links.application.RemoveFrequents
import io.github.ertyio.suiterol.features.links.domain.Link
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

class FakeLinks : LinkRepository {
    val rows = mutableListOf<Link>()

    override fun insertIfAbsent(link: Link): Boolean {
        if (rows.any { it.kind == link.kind && it.source == link.source && it.target == link.target }) return false
        rows += link
        return true
    }

    override fun delete(
        kind: LinkKind,
        sourceId: Uuid,
        targetId: Uuid,
    ): Boolean = rows.removeAll { it.kind == kind && it.source.id == sourceId && it.target.id == targetId }

    override fun fromSource(
        kind: LinkKind,
        sourceId: Uuid,
    ): List<Link> = rows.filter { it.kind == kind && it.source.id == sourceId }

    override fun toTargets(
        kind: LinkKind,
        targetIds: Collection<Uuid>,
    ): List<Link> = rows.filter { it.kind == kind && it.target.id in targetIds }
}

/** NPCs and locations (with parents) held in memory; plays both [EntityDirectory] and [LocationTree]. */
class FakeWorld :
    EntityDirectory,
    LocationTree {
    private val summaries = mutableMapOf<EntityRef, EntitySummary>()
    private val parents = mutableMapOf<Uuid, Uuid?>()

    fun npc(
        name: String,
        disambiguator: String? = null,
    ): Uuid = add(EntityType.NPC, name, disambiguator)

    fun location(
        name: String,
        parent: Uuid? = null,
    ): Uuid = add(EntityType.LOCATION, name, null).also { parents[it] = parent }

    private fun add(
        type: EntityType,
        name: String,
        disambiguator: String?,
    ): Uuid {
        val ref = EntityRef(type, Uuid.generateV7())
        summaries[ref] = EntitySummary(ref, name, disambiguator)
        return ref.id
    }

    override fun summary(ref: EntityRef): EntitySummary? = summaries[ref]

    override fun path(locationId: Uuid): List<EntitySummary> {
        val path = mutableListOf<EntitySummary>()
        var current: Uuid? = locationId
        while (current != null) {
            path.add(0, summaries[EntityRef(EntityType.LOCATION, current)] ?: return emptyList())
            current = parents[current]
        }
        return path
    }

    override fun descendants(locationId: Uuid): List<EntitySummary> =
        parents.keys
            .filter { it != locationId && generateSequence(it) { id -> parents[id] }.any { id -> id == locationId } }
            .mapNotNull { summaries[EntityRef(EntityType.LOCATION, it)] }
}

class RecordingFrequentsChanged : FrequentsChanged {
    val npcs = mutableListOf<Uuid>()

    override fun changed(npcId: Uuid) {
        npcs += npcId
    }
}

class CountingTransactions : TransactionRunner {
    var runs = 0

    override fun <T> inTransaction(block: () -> T): T {
        runs++
        return block()
    }
}

object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2026-01-01T10:00:00Z")
}

/** The use cases over in-memory fakes. */
class World {
    val entities = FakeWorld()
    val links = FakeLinks()
    val transactions = CountingTransactions()
    val changed = RecordingFrequentsChanged()
    val add = AddFrequents(links, entities, transactions, FixedClock, changed)
    val remove = RemoveFrequents(links, transactions, changed)
    val frequented = FrequentedLocations(links, entities, entities)
    val npcsOf = NpcsOfLocation(links, entities, entities)
}
