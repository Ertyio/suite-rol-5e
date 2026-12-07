// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.locations.application.AllLocations
import io.github.ertyio.suiterol.features.locations.application.CreateLocation
import io.github.ertyio.suiterol.features.locations.application.DescendantsOf
import io.github.ertyio.suiterol.features.locations.application.GetLocation
import io.github.ertyio.suiterol.features.locations.application.LocationRenamedOrMoved
import io.github.ertyio.suiterol.features.locations.application.LocationRepository
import io.github.ertyio.suiterol.features.locations.application.LocationSearchIndexer
import io.github.ertyio.suiterol.features.locations.application.LocationTree
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.locations.application.RewriteLocationText
import io.github.ertyio.suiterol.features.locations.application.SuggestLocationTypes
import io.github.ertyio.suiterol.features.locations.application.UpdateLocation
import io.github.ertyio.suiterol.features.locations.domain.Location
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

class FakeRepository : LocationRepository {
    val rows = linkedMapOf<Uuid, Location>()

    override fun insert(location: Location) {
        rows[location.id] = location
    }

    override fun update(location: Location) {
        rows[location.id] = location
    }

    override fun find(id: Uuid): Location? = rows[id]

    override fun findByNameKey(key: NameKey): List<Location> = rows.values.filter { NameKey.of(it.name) == key }

    override fun childrenOf(parentId: Uuid): List<Location> = rows.values.filter { it.parentId == parentId }

    override fun all(): List<Location> = rows.values.toList()

    override fun allTypes(): List<String> = rows.values.flatMap { it.types }.distinct()

    override fun delete(id: Uuid) {
        rows.remove(id)
    }

    override fun moveChildren(
        fromParentId: Uuid,
        toParentId: Uuid?,
    ) {
        rows.replaceAll { _, location ->
            if (location.parentId == fromParentId) location.copy(parentId = toParentId) else location
        }
    }

    override fun count(): Int = rows.size
}

class RecordingIndexer : LocationSearchIndexer {
    val documents = mutableListOf<SearchDocument>()

    override fun index(document: SearchDocument) {
        documents += document
    }
}

class RecordingRenamedOrMoved : LocationRenamedOrMoved {
    val ids = mutableListOf<Uuid>()

    override fun changed(locationId: Uuid) {
        ids += locationId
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
    val repository = FakeRepository()
    val indexer = RecordingIndexer()
    val transactions = CountingTransactions()
    val mentions = RecordingMentions()
    val renamed = RecordingRenamed()
    val knowledge = FakeKnowledge()
    val create = CreateLocation(repository, indexer, knowledge, mentions, transactions, FixedClock)
    val renamedOrMoved = RecordingRenamedOrMoved()
    val update =
        UpdateLocation(repository, indexer, knowledge, mentions, renamed, transactions, FixedClock, renamedOrMoved)
    val rewrite = RewriteLocationText(repository, indexer, knowledge, transactions)
    val get = GetLocation(repository)
    val tree = LocationTree(repository)
    val suggestions = SuggestLocationTypes(repository)
    val descendants = DescendantsOf(repository)
    val all = AllLocations(repository)

    fun add(
        name: String,
        parent: Uuid? = null,
        disambiguator: String? = null,
        types: List<String> = emptyList(),
    ): Uuid = create(NewLocation(name, disambiguator, null, types, parent)).location.id
}
