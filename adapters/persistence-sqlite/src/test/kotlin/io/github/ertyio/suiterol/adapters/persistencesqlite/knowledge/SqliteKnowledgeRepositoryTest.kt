// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.knowledge

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.adapters.persistencesqlite.playercharacters.SqlitePcRepository
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeRepository
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeBlock
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeCopy
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteKnowledgeRepositoryTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-knowledge-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val t1 = Instant.fromEpochMilliseconds(1_700_000_000_123)
    private val t2 = Instant.fromEpochMilliseconds(1_700_000_999_999)

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepository(block: (KnowledgeRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqliteKnowledgeRepository(it.database)) }

    private fun block(
        type: EntityType = EntityType.ORGANIZATION,
        text: String = "Texto",
    ) = CommonKnowledgeBlock(EntityRef(type, Uuid.generateV7()), text, t1)

    private fun copy(
        pc: Uuid,
        source: CommonKnowledgeBlock,
        name: String = "Gremio",
    ) = CommonKnowledgeCopy(pc, source.source, name, source.text, t2)

    @Test
    fun `stores a block and replaces it by its source`() =
        withRepository { repository ->
            val guild = block(text = "Uno")
            repository.saveBlock(guild)
            assertEquals(guild, repository.findBlock(guild.source.id))
            val changed = guild.copy(text = "Dos", updatedAt = t2)
            repository.saveBlock(changed)
            assertEquals(changed, repository.findBlock(guild.source.id))
            assertNull(repository.findBlock(Uuid.random()))
        }

    @Test
    fun `lists every block and every copy of the campaign`() =
        withRepository { repository ->
            val guild = block().also(repository::saveBlock)
            val port = block(EntityType.LOCATION).also(repository::saveBlock)
            val kael = Uuid.generateV7()
            val mira = Uuid.generateV7()
            val first = copy(kael, guild).also(repository::saveCopy)
            val second = copy(mira, port, "Puerto").also(repository::saveCopy)
            assertEquals(setOf(guild, port), repository.allBlocks().toSet())
            assertEquals(setOf(first, second), repository.allCopies().toSet())
        }

    @Test
    fun `finds the blocks that exist among several sources`() =
        withRepository { repository ->
            val guild = block().also(repository::saveBlock)
            val port = block(EntityType.LOCATION).also(repository::saveBlock)
            block(EntityType.CHARACTER_CLASS).also(repository::saveBlock)
            val found = repository.findBlocks(listOf(guild.source.id, port.source.id, Uuid.random()))
            assertEquals(setOf(guild, port), found.toSet())
            assertEquals(emptyList(), repository.findBlocks(emptyList()))
        }

    @Test
    fun `deleting a block leaves the copies`() =
        withRepository { repository ->
            val guild = block().also(repository::saveBlock)
            val pc = Uuid.generateV7()
            repository.saveCopy(copy(pc, guild))
            repository.deleteBlock(guild.source.id)
            assertNull(repository.findBlock(guild.source.id))
            assertEquals(1, repository.countCopiesOfSource(guild.source.id))
        }

    @Test
    fun `a PC holds one copy per source and a new one replaces it`() =
        withRepository { repository ->
            val guild = block(text = "Uno")
            val pc = Uuid.generateV7()
            repository.saveCopy(copy(pc, guild))
            assertEquals(copy(pc, guild), repository.findCopy(pc, guild.source.id))
            val replaced = copy(pc, guild.copy(text = "Dos"))
            repository.saveCopy(replaced)
            assertEquals(listOf(replaced), repository.copiesOfPc(pc))
            assertNull(repository.findCopy(Uuid.random(), guild.source.id))
        }

    @Test
    fun `lists the copies of a PC and of a source`() =
        withRepository { repository ->
            val guild = block()
            val port = block(EntityType.LOCATION)
            val kael = Uuid.generateV7()
            val mira = Uuid.generateV7()
            repository.saveCopy(copy(kael, guild))
            repository.saveCopy(copy(kael, port, "Puerto"))
            repository.saveCopy(copy(mira, guild))
            assertEquals(
                setOf(guild.source.id, port.source.id),
                repository.copiesOfPc(kael).map { it.source.id }.toSet(),
            )
            assertEquals(setOf(kael, mira), repository.copiesOfSource(guild.source.id).map { it.pc }.toSet())
            assertEquals(2, repository.countCopiesOfPc(kael))
            assertEquals(2, repository.countCopiesOfSource(guild.source.id))
            assertEquals(0, repository.countCopiesOfPc(Uuid.random()))
        }

    @Test
    fun `removes one copy and says whether there was one`() =
        withRepository { repository ->
            val guild = block()
            val kael = Uuid.generateV7()
            repository.saveCopy(copy(kael, guild))
            assertTrue(repository.deleteCopy(kael, guild.source.id))
            assertFalse(repository.deleteCopy(kael, guild.source.id))
            assertNull(repository.findCopy(kael, guild.source.id))
        }

    @Test
    fun `removes every copy of a PC and no other`() =
        withRepository { repository ->
            val guild = block()
            val port = block(EntityType.LOCATION)
            val kael = Uuid.generateV7()
            val mira = Uuid.generateV7()
            repository.saveCopy(copy(kael, guild))
            repository.saveCopy(copy(kael, port))
            repository.saveCopy(copy(mira, guild))
            repository.deleteCopiesOfPc(kael)
            assertEquals(emptyList(), repository.copiesOfPc(kael))
            assertEquals(1, repository.countCopiesOfPc(mira))
        }

    @Test
    fun `freezes the source name in every copy of the source only`() =
        withRepository { repository ->
            val guild = block()
            val port = block(EntityType.LOCATION)
            val kael = Uuid.generateV7()
            val mira = Uuid.generateV7()
            repository.saveCopy(copy(kael, guild, "Gremio"))
            repository.saveCopy(copy(mira, guild, "Gremio"))
            repository.saveCopy(copy(kael, port, "Puerto"))
            repository.renameSourceInCopies(guild.source.id, "Gremio final")
            assertEquals("Gremio final", repository.findCopy(kael, guild.source.id)?.sourceName)
            assertEquals("Gremio final", repository.findCopy(mira, guild.source.id)?.sourceName)
            assertEquals("Puerto", repository.findCopy(kael, port.source.id)?.sourceName)
        }

    @Test
    fun `the pc_role queries store roles in order, list them and delete them`() {
        val pc =
            PlayerCharacter(Uuid.generateV7(), "Kael", null, null, null, null, true, t1, t1)
        databases.withCampaign(campaign) {
            SqlitePcRepository(it.database).insert(pc)
            val queries = it.database.playerCharacterQueries
            queries.insertRole(pc.id.toString(), "Ladrón", NameKey.of("Ladrón").value)
            queries.insertRole(pc.id.toString(), "Guía", NameKey.of("Guía").value)
            assertEquals(listOf("Ladrón", "Guía"), queries.allRoleRows().executeAsList().map { row -> row.role })
            assertEquals(setOf("Ladrón", "Guía"), queries.distinctRoles().executeAsList().toSet())
            queries.deleteRoles(pc.id.toString())
            assertEquals(emptyList(), queries.allRoleRows().executeAsList())
        }
    }
}
