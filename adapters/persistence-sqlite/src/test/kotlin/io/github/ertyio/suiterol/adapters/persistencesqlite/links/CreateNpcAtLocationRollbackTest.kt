// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.links

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteTransactionRunner
import io.github.ertyio.suiterol.adapters.persistencesqlite.npcs.SqliteNpcRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.search.SqliteSearchIndexStore
import io.github.ertyio.suiterol.adapters.persistencesqlite.search.testSearchRules
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.application.AddFrequents
import io.github.ertyio.suiterol.features.links.application.EntityDirectory
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.FrequentsChanged
import io.github.ertyio.suiterol.features.links.application.LinkRepository
import io.github.ertyio.suiterol.features.links.application.RelationsChanged
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.npcs.application.CreateNpc
import io.github.ertyio.suiterol.features.npcs.application.CreateNpcAtLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.npcs.application.NpcLocationLinker
import io.github.ertyio.suiterol.features.npcs.application.NpcSearchIndexer
import io.github.ertyio.suiterol.features.search.application.IndexDocument
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** FR-022: a failing link write undoes the NPC, its roles and its search document (real SQLite transaction). */
class CreateNpcAtLocationRollbackTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-npc-link-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }

    @AfterTest
    fun closeAll() = databases.close()

    private class FailingLinks(
        private val delegate: LinkRepository,
    ) : LinkRepository by delegate {
        override fun insertIfAbsent(link: Link): Boolean {
            delegate.insertIfAbsent(link)
            error("link write failed")
        }
    }

    private fun run(
        locationExists: Boolean,
        failingWrite: Boolean,
        block: (CreateNpcAtLocation, SqliteNpcRepository, SearchEntities, LinkRepository) -> Unit,
    ) = databases.withCampaign(campaign) { connection ->
        val transactions = SqliteTransactionRunner(connection.database)
        val npcs = SqliteNpcRepository(connection.database)
        val searchStore = SqliteSearchIndexStore(connection.database, connection.driver, testSearchRules)
        val links = SqliteLinkRepository(connection.database)
        val directory = KnownEntities(locationExists)
        val addFrequents =
            AddFrequents(
                if (failingWrite) FailingLinks(links) else links,
                directory,
                transactions,
                Clock.System,
                FrequentsChanged {},
                RelationsChanged { _, _ -> },
            )
        val linker = NpcLocationLinker { npc, location -> addFrequents(npc, location) }
        val indexer = NpcSearchIndexer(IndexDocument(searchStore)::invoke)
        val create = CreateNpc(npcs, indexer, { _, _, text -> text }, transactions, Clock.System)
        block(
            CreateNpcAtLocation(create, linker, transactions),
            npcs,
            SearchEntities(searchStore, testSearchRules),
            links,
        )
    }

    /** Knows every NPC id it is asked about and, when [locationExists], every location id. */
    private class KnownEntities(
        private val locationExists: Boolean,
    ) : EntityDirectory {
        override fun summary(ref: EntityRef): EntitySummary? =
            if (ref.type == EntityType.LOCATION && !locationExists) {
                null
            } else {
                EntitySummary(ref, "Entity", null)
            }
    }

    @Test
    fun `a failing link write leaves no NPC, role or search document`() =
        run(locationExists = true, failingWrite = true) { createAtLocation, npcs, search, links ->
            val location = Uuid.generateV7()
            assertFailsWith<IllegalStateException> {
                createAtLocation(location, NewNpc("Elira", roles = listOf("mercader")))
            }
            assertEquals(0, npcs.count())
            assertEquals(emptyList(), npcs.allRoles())
            assertEquals(emptyList(), search("elira"))
            assertEquals(emptyList(), links.toTargets(LinkKind.FREQUENTS, listOf(location)))
        }

    @Test
    fun `an unknown location leaves no NPC`() =
        run(locationExists = false, failingWrite = false) { createAtLocation, npcs, search, _ ->
            assertFailsWith<EntityNotFound> { createAtLocation(Uuid.generateV7(), NewNpc("Elira")) }
            assertEquals(0, npcs.count())
            assertEquals(emptyList(), search("elira"))
        }

    @Test
    fun `a successful creation stores the NPC and the link`() =
        run(locationExists = true, failingWrite = false) { createAtLocation, npcs, _, links ->
            val location = Uuid.generateV7()
            val npc = createAtLocation(location, NewNpc("Elira"))
            assertEquals(1, npcs.count())
            val stored = links.toTargets(LinkKind.FREQUENTS, listOf(location))
            assertEquals(listOf(npc.id), stored.map { it.source.id })
        }
}
