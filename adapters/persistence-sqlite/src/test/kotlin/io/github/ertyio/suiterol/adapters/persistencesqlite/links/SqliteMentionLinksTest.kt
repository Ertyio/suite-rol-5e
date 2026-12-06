// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.links

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.features.links.application.LinkRepository
import io.github.ertyio.suiterol.features.links.domain.Link
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteMentionLinksTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-mention-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val now = Instant.fromEpochMilliseconds(1_700_000_000_123)

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepository(block: (LinkRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqliteLinkRepository(it.database)) }

    private fun npc() = EntityRef(EntityType.NPC, Uuid.generateV7())

    private fun place() = EntityRef(EntityType.LOCATION, Uuid.generateV7())

    private fun mention(
        source: EntityRef,
        target: EntityRef,
        field: MentionField,
        at: Long = 0,
    ) = Link(
        Uuid.generateV7(),
        LinkKind.MENTION,
        source,
        target,
        Instant.fromEpochMilliseconds(now.toEpochMilliseconds() + at),
        field = field,
    )

    @Test
    fun `stores mentions with their field and reads them back by target`() =
        withRepository { repository ->
            val source = npc()
            val port = place()
            val description = mention(source, port, MentionField.DESCRIPTION, at = 1)
            val secret = mention(source, port, MentionField.SECRET, at = 2)
            repository.replaceMentions(source.id, MentionField.DESCRIPTION, listOf(description))
            repository.replaceMentions(source.id, MentionField.SECRET, listOf(secret))
            assertEquals(listOf(description, secret), repository.toTargets(LinkKind.MENTION, listOf(port.id)))
            assertEquals(listOf(description, secret), repository.fromSource(LinkKind.MENTION, source.id))
        }

    @Test
    fun `replacing the mentions of one field leaves the other fields and other sources alone`() =
        withRepository { repository ->
            val source = npc()
            val other = npc()
            val port = place()
            val bay = place()
            val kept = mention(source, port, MentionField.SECRET)
            val foreign = mention(other, port, MentionField.DESCRIPTION)
            repository.replaceMentions(source.id, MentionField.SECRET, listOf(kept))
            repository.replaceMentions(other.id, MentionField.DESCRIPTION, listOf(foreign))
            repository.replaceMentions(
                source.id,
                MentionField.DESCRIPTION,
                listOf(mention(source, port, MentionField.DESCRIPTION)),
            )
            val replacement = mention(source, bay, MentionField.DESCRIPTION)
            repository.replaceMentions(source.id, MentionField.DESCRIPTION, listOf(replacement))
            assertEquals(
                setOf(kept, replacement, foreign),
                repository.involving(port.id).plus(repository.involving(bay.id)).toSet(),
            )
            repository.replaceMentions(source.id, MentionField.DESCRIPTION, emptyList())
            assertEquals(setOf(kept, foreign), repository.involving(port.id).toSet())
            assertEquals(emptyList(), repository.involving(bay.id))
        }

    @Test
    fun `two mentions of one target in one field are refused by the unique index`() =
        withRepository { repository ->
            val source = npc()
            val port = place()
            val twice = listOf(mention(source, port, MentionField.TEXT), mention(source, port, MentionField.TEXT))
            assertFailsWith<Exception> { repository.replaceMentions(source.id, MentionField.TEXT, twice) }
            assertEquals(emptyList(), repository.involving(port.id))
        }

    @Test
    fun `a mention is not stored through insertIfAbsent and a foreign link is not replaced in`() =
        withRepository { repository ->
            val source = npc()
            val link = mention(source, place(), MentionField.TEXT)
            assertFailsWith<IllegalArgumentException> { repository.insertIfAbsent(link) }
            assertFailsWith<IllegalArgumentException> {
                repository.replaceMentions(source.id, MentionField.SECRET, listOf(link))
            }
        }

    @Test
    fun `involving reads the links of any kind from or to an entity and counts their highlights`() =
        withRepository { repository ->
            val elira = npc()
            val port = place()
            val kael = EntityRef(EntityType.PC, Uuid.generateV7())
            val frequents = Link(Uuid.generateV7(), LinkKind.FREQUENTS, elira, port, now)
            val attitude = Link(Uuid.generateV7(), LinkKind.ATTITUDE_TOWARDS, elira, kael, now, "ALLY", "x")
            val mentioned = mention(kael, elira, MentionField.BONDS, at = 5)
            repository.insertIfAbsent(frequents)
            repository.insertIfAbsent(attitude)
            repository.replaceMentions(kael.id, MentionField.BONDS, listOf(mentioned))
            repository.addHighlight(attitude.id, kael.id, now)
            assertEquals(listOf(frequents, attitude, mentioned), repository.involving(elira.id))
            assertEquals(listOf(frequents), repository.involving(port.id))
            assertEquals(1, repository.highlightCountOf(elira.id))
            assertEquals(1, repository.highlightCountOf(kael.id))
            assertEquals(0, repository.highlightCountOf(port.id))
        }

    @Test
    fun `deleting every link of an entity removes both directions, mentions and highlights`() =
        withRepository { repository ->
            val elira = npc()
            val port = place()
            val kael = EntityRef(EntityType.PC, Uuid.generateV7())
            val stays = Link(Uuid.generateV7(), LinkKind.FREQUENTS, npc(), port, now)
            val attitude = Link(Uuid.generateV7(), LinkKind.ATTITUDE_TOWARDS, elira, kael, now, "ALLY", null)
            repository.insertIfAbsent(stays)
            repository.insertIfAbsent(Link(Uuid.generateV7(), LinkKind.FREQUENTS, elira, port, now))
            repository.insertIfAbsent(attitude)
            repository.replaceMentions(elira.id, MentionField.SECRET, listOf(mention(elira, port, MentionField.SECRET)))
            repository.replaceMentions(port.id, MentionField.TEXT, listOf(mention(port, elira, MentionField.TEXT)))
            repository.addHighlight(attitude.id, kael.id, now)
            repository.deleteAllOf(elira.id)
            assertEquals(emptyList(), repository.involving(elira.id))
            assertEquals(listOf(stays), repository.involving(port.id))
            assertEquals(emptySet(), repository.highlighted(kael.id))
            assertEquals(0, repository.highlightCountOf(kael.id))
        }

    @Test
    fun `deleting the PC that holds a highlight removes it`() =
        withRepository { repository ->
            val kael = EntityRef(EntityType.PC, Uuid.generateV7())
            val attitude = Link(Uuid.generateV7(), LinkKind.ATTITUDE_TOWARDS, npc(), kael, now, "ALLY", null)
            repository.insertIfAbsent(attitude)
            repository.addHighlight(attitude.id, kael.id, now)
            repository.deleteAllOf(kael.id)
            assertEquals(null, repository.findById(attitude.id))
            assertEquals(emptySet(), repository.highlighted(kael.id))
        }
}
