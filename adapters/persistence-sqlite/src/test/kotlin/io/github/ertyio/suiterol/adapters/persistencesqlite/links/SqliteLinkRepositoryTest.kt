// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.links

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.application.LinkRepository
import io.github.ertyio.suiterol.features.links.domain.Link
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteLinkRepositoryTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-link-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val now = Instant.fromEpochMilliseconds(1_700_000_000_123)

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepository(block: (LinkRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqliteLinkRepository(it.database)) }

    private fun frequents(
        npc: Uuid,
        location: Uuid,
    ) = Link(
        Uuid.generateV7(),
        LinkKind.FREQUENTS,
        EntityRef(EntityType.NPC, npc),
        EntityRef(EntityType.LOCATION, location),
        now,
    )

    @Test
    fun `stores and reads back a link by source and by target`() =
        withRepository { repository ->
            val npc = Uuid.generateV7()
            val location = Uuid.generateV7()
            val link = frequents(npc, location)
            assertTrue(repository.insertIfAbsent(link))
            assertEquals(listOf(link), repository.fromSource(LinkKind.FREQUENTS, npc))
            assertEquals(listOf(link), repository.toTargets(LinkKind.FREQUENTS, listOf(location, Uuid.random())))
            assertEquals(emptyList(), repository.fromSource(LinkKind.FREQUENTS, Uuid.random()))
            assertEquals(emptyList(), repository.toTargets(LinkKind.FREQUENTS, emptyList()))
        }

    @Test
    fun `the same link is stored once`() =
        withRepository { repository ->
            val npc = Uuid.generateV7()
            val location = Uuid.generateV7()
            assertTrue(repository.insertIfAbsent(frequents(npc, location)))
            assertFalse(repository.insertIfAbsent(frequents(npc, location)))
            assertEquals(1, repository.fromSource(LinkKind.FREQUENTS, npc).size)
        }

    @Test
    fun `an NPC may have several locations and a location several NPCs`() =
        withRepository { repository ->
            val elira = Uuid.generateV7()
            val brunilda = Uuid.generateV7()
            val port = Uuid.generateV7()
            val bay = Uuid.generateV7()
            listOf(elira to port, elira to bay, brunilda to port).forEach { (n, l) ->
                repository.insertIfAbsent(frequents(n, l))
            }
            val locations = repository.fromSource(LinkKind.FREQUENTS, elira).map { it.target.id }
            assertEquals(setOf(port, bay), locations.toSet())
            val npcs = repository.toTargets(LinkKind.FREQUENTS, listOf(port)).map { it.source.id }
            assertEquals(setOf(elira, brunilda), npcs.toSet())
        }

    @Test
    fun `deleting removes only that link and says whether it existed`() =
        withRepository { repository ->
            val npc = Uuid.generateV7()
            val port = Uuid.generateV7()
            val bay = Uuid.generateV7()
            repository.insertIfAbsent(frequents(npc, port))
            repository.insertIfAbsent(frequents(npc, bay))
            assertTrue(repository.delete(LinkKind.FREQUENTS, npc, port))
            assertFalse(repository.delete(LinkKind.FREQUENTS, npc, port))
            assertEquals(listOf(bay), repository.fromSource(LinkKind.FREQUENTS, npc).map { it.target.id })
        }

    @Test
    fun `keeps the attitude and the note`() =
        withRepository { repository ->
            val npc = Uuid.generateV7()
            val pc = Uuid.generateV7()
            val link =
                Link(
                    Uuid.generateV7(),
                    LinkKind.ATTITUDE_TOWARDS,
                    EntityRef(EntityType.NPC, npc),
                    EntityRef(EntityType.PC, pc),
                    now,
                    attitude = "TRUSTS",
                    note = "Owes a favour",
                )
            assertTrue(repository.insertIfAbsent(link))
            assertEquals(listOf(link), repository.fromSource(LinkKind.ATTITUDE_TOWARDS, npc))
        }
}
