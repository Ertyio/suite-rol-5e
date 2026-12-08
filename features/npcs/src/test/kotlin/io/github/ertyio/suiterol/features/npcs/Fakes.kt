// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.npcs.application.CreateNpc
import io.github.ertyio.suiterol.features.npcs.application.CreateNpcAtLocation
import io.github.ertyio.suiterol.features.npcs.application.FrequentedLocationNames
import io.github.ertyio.suiterol.features.npcs.application.GetNpc
import io.github.ertyio.suiterol.features.npcs.application.ListNpcs
import io.github.ertyio.suiterol.features.npcs.application.MemberOrganizationNames
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.npcs.application.NpcLocationLinker
import io.github.ertyio.suiterol.features.npcs.application.NpcRepository
import io.github.ertyio.suiterol.features.npcs.application.NpcSearchIndexer
import io.github.ertyio.suiterol.features.npcs.application.RewriteNpcText
import io.github.ertyio.suiterol.features.npcs.application.SuggestNpcRoles
import io.github.ertyio.suiterol.features.npcs.application.UpdateNpc
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

class FakeRepository : NpcRepository {
    val rows = linkedMapOf<Uuid, Npc>()

    override fun insert(npc: Npc) {
        rows[npc.id] = npc
    }

    override fun update(npc: Npc) {
        rows[npc.id] = npc
    }

    override fun find(id: Uuid): Npc? = rows[id]

    override fun findByNameKey(key: NameKey): List<Npc> = rows.values.filter { NameKey.of(it.name) == key }

    override fun all(): List<Npc> = rows.values.toList()

    override fun allRoles(): List<String> = rows.values.flatMap { it.roles }.distinct()

    override fun delete(id: Uuid) {
        rows.remove(id)
    }

    override fun count(): Int = rows.size

    override fun setPortrait(
        id: Uuid,
        imageId: Uuid?,
    ) {
        rows[id] = rows.getValue(id).copy(portraitImageId = imageId)
    }

    override fun clearPortrait(imageId: Uuid) {
        rows.replaceAll { _, npc -> if (npc.portraitImageId == imageId) npc.copy(portraitImageId = null) else npc }
    }

    override fun withPortrait(): List<Npc> = rows.values.filter { it.portraitImageId != null }
}

class RecordingIndexer : NpcSearchIndexer {
    val documents = mutableListOf<SearchDocument>()

    override fun index(document: SearchDocument) {
        documents += document
    }
}

class FakeLocationNames : FrequentedLocationNames {
    val names = mutableMapOf<Uuid, List<String>>()

    override fun of(npcId: Uuid): List<String> = names[npcId].orEmpty()
}

class FakeOrganizationNames : MemberOrganizationNames {
    val names = mutableMapOf<Uuid, List<String>>()

    override fun of(npcId: Uuid): List<String> = names[npcId].orEmpty()
}

class CountingTransactions : TransactionRunner {
    var runs = 0

    override fun <T> inTransaction(block: () -> T): T {
        runs++
        return block()
    }
}

class RecordingLinker : NpcLocationLinker {
    val links = mutableListOf<Pair<Uuid, Uuid>>()
    var failure: RuntimeException? = null

    override fun link(
        npcId: Uuid,
        locationId: Uuid,
    ) {
        failure?.let { throw it }
        links += npcId to locationId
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
    val locationNames = FakeLocationNames()
    val organizationNames = FakeOrganizationNames()
    val mentions = RecordingMentions()
    val renamed = RecordingRenamed()
    val create = CreateNpc(repository, indexer, mentions, transactions, FixedClock)
    val update =
        UpdateNpc(repository, indexer, locationNames, organizationNames, mentions, renamed, transactions, FixedClock)
    val rewrite = RewriteNpcText(repository, indexer, locationNames, organizationNames, transactions)
    val linker = RecordingLinker()
    val createAtLocation = CreateNpcAtLocation(create, linker, transactions)
    val get = GetNpc(repository)
    val list = ListNpcs(repository)
    val pcRoles = mutableListOf<String>()
    val suggestions = SuggestNpcRoles { repository.allRoles() + pcRoles }

    fun add(
        name: String,
        disambiguator: String? = null,
        roles: List<String> = emptyList(),
    ): Uuid = create(NewNpc(name, disambiguator, roles = roles)).id
}
