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
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteAboutLinksTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-about-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val now = Instant.fromEpochMilliseconds(1_700_000_000_123)

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepository(block: (LinkRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqliteLinkRepository(it.database)) }

    private fun about(
        item: Uuid,
        target: EntityRef,
        at: Long = 0,
    ) = Link(
        Uuid.generateV7(),
        LinkKind.ABOUT,
        EntityRef(EntityType.INFORMATION, item),
        target,
        Instant.fromEpochMilliseconds(now.toEpochMilliseconds() + at),
    )

    @Test
    fun `reads the links of several sources at once, oldest first, and of nothing`() =
        withRepository { repository ->
            val first = Uuid.generateV7()
            val second = Uuid.generateV7()
            val other = Uuid.generateV7()
            val elira = EntityRef(EntityType.NPC, Uuid.generateV7())
            val puerto = EntityRef(EntityType.LOCATION, Uuid.generateV7())
            val late = about(first, elira, at = 2).also(repository::insertIfAbsent)
            val early = about(first, puerto, at = 1).also(repository::insertIfAbsent)
            val seconds = about(second, elira, at = 3).also(repository::insertIfAbsent)
            about(other, elira).also(repository::insertIfAbsent)
            assertEquals(listOf(early, late, seconds), repository.fromSources(LinkKind.ABOUT, listOf(first, second)))
            assertEquals(emptyList(), repository.fromSources(LinkKind.ABOUT, emptyList()))
            assertEquals(emptyList(), repository.fromSources(LinkKind.FREQUENTS, listOf(first)))
            assertEquals(3, repository.toTargets(LinkKind.ABOUT, listOf(elira.id)).size)
        }

    @Test
    fun `deletes every link of one source and no other`() =
        withRepository { repository ->
            val first = Uuid.generateV7()
            val second = Uuid.generateV7()
            val elira = EntityRef(EntityType.NPC, Uuid.generateV7())
            val puerto = EntityRef(EntityType.LOCATION, Uuid.generateV7())
            about(first, elira).also(repository::insertIfAbsent)
            about(first, puerto).also(repository::insertIfAbsent)
            val kept = about(second, elira).also(repository::insertIfAbsent)
            repository.deleteFromSource(LinkKind.ABOUT, first)
            assertEquals(emptyList(), repository.fromSource(LinkKind.ABOUT, first))
            assertEquals(listOf(kept), repository.fromSource(LinkKind.ABOUT, second))
        }

    @Test
    fun `the database refuses a second ABOUT link between the same two entities`() =
        databases.withCampaign(campaign) { connection ->
            val queries = connection.database.linkQueries
            val item = Uuid.generateV7().toString()
            val target = Uuid.generateV7().toString()

            fun insert() =
                queries.insertLink(
                    Uuid.generateV7().toString(),
                    "ABOUT",
                    "INFORMATION",
                    item,
                    "NPC",
                    target,
                    1L,
                    null,
                    null,
                    null,
                    null,
                )
            insert()
            assertFailsWith<Exception> { insert() }
            assertTrue(SqliteLinkRepository(connection.database).fromSource(LinkKind.ABOUT, Uuid.parse(item)).size == 1)
        }
}
