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
import io.github.ertyio.suiterol.features.links.domain.LinkHighlight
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

    private fun link(
        kind: LinkKind,
        source: EntityRef,
        target: EntityRef,
    ) = Link(Uuid.generateV7(), kind, source, target, now)

    @Test
    fun `every kind keeps one link per pair`() =
        withRepository { repository ->
            val npc = EntityRef(EntityType.NPC, Uuid.generateV7())
            val pc = EntityRef(EntityType.PC, Uuid.generateV7())
            val organization = EntityRef(EntityType.ORGANIZATION, Uuid.generateV7())
            val location = EntityRef(EntityType.LOCATION, Uuid.generateV7())
            val pairs =
                listOf(
                    Triple(LinkKind.FREQUENTS, npc, location),
                    Triple(LinkKind.MEMBER_OF, npc, organization),
                    Triple(LinkKind.MEMBER_OF, pc, organization),
                    Triple(LinkKind.OPERATES_IN, organization, location),
                    Triple(LinkKind.ATTITUDE_TOWARDS, npc, pc),
                )
            pairs.forEach { (kind, source, target) ->
                assertTrue(repository.insertIfAbsent(link(kind, source, target)))
            }
            pairs.forEach { (kind, source, target) ->
                assertFalse(repository.insertIfAbsent(link(kind, source, target)), "$kind $source")
                assertEquals(kind, repository.find(kind, source.id, target.id)?.kind)
            }
            assertEquals(null, repository.find(LinkKind.MEMBER_OF, npc.id, location.id))
            assertEquals(
                setOf(npc.id, pc.id),
                repository.toTargets(LinkKind.MEMBER_OF, listOf(organization.id)).map { it.source.id }.toSet(),
            )
        }

    @Test
    fun `finds a link by id and replaces the attitude and the note in place`() =
        withRepository { repository ->
            val npc = EntityRef(EntityType.NPC, Uuid.generateV7())
            val pc = EntityRef(EntityType.PC, Uuid.generateV7())
            val link = link(LinkKind.ATTITUDE_TOWARDS, npc, pc).copy(attitude = "TRUSTS", note = "Salvó su vida")
            repository.insertIfAbsent(link)
            assertEquals(link, repository.findById(link.id))
            assertEquals(null, repository.findById(Uuid.generateV7()))
            repository.updateAttitude(link.id, "HOSTILE", null)
            assertEquals(link.copy(attitude = "HOSTILE", note = null), repository.findById(link.id))
            assertEquals(1, repository.fromSource(LinkKind.ATTITUDE_TOWARDS, npc.id).size)
        }

    @Test
    fun `highlights are stored once per link and PC and deleted with their link`() =
        withRepository { repository ->
            val npc = EntityRef(EntityType.NPC, Uuid.generateV7())
            val pc = EntityRef(EntityType.PC, Uuid.generateV7())
            val other = Uuid.generateV7()
            val attitude = link(LinkKind.ATTITUDE_TOWARDS, npc, pc)
            val kept = link(LinkKind.ATTITUDE_TOWARDS, npc, EntityRef(EntityType.PC, other))
            repository.insertIfAbsent(attitude)
            repository.insertIfAbsent(kept)
            repository.addHighlight(attitude.id, pc.id, now)
            repository.addHighlight(attitude.id, pc.id, now)
            repository.addHighlight(kept.id, other, now)
            assertEquals(setOf(attitude.id), repository.highlighted(pc.id))
            repository.removeHighlight(attitude.id, pc.id)
            assertEquals(emptySet(), repository.highlighted(pc.id))
            repository.addHighlight(attitude.id, pc.id, now)
            assertTrue(repository.delete(LinkKind.ATTITUDE_TOWARDS, npc.id, pc.id))
            assertEquals(emptySet(), repository.highlighted(pc.id))
            assertEquals(setOf(kept.id), repository.highlighted(other))
        }

    @Test
    fun `ofKinds lists the links of those kinds of one entity, either end, or of all, oldest first`() =
        withRepository { repository ->
            val elira = Uuid.generateV7()
            val varo = Uuid.generateV7()
            val port = Uuid.generateV7()
            val guild = Uuid.generateV7()
            val first = frequents(elira, port).copy(createdAt = Instant.fromEpochMilliseconds(200))
            val second = frequents(varo, port).copy(createdAt = Instant.fromEpochMilliseconds(100))
            val member =
                Link(
                    Uuid.generateV7(),
                    LinkKind.MEMBER_OF,
                    EntityRef(EntityType.NPC, elira),
                    EntityRef(EntityType.ORGANIZATION, guild),
                    now,
                )
            val about =
                Link(
                    Uuid.generateV7(),
                    LinkKind.ABOUT,
                    EntityRef(EntityType.INFORMATION, Uuid.generateV7()),
                    EntityRef(EntityType.NPC, elira),
                    now,
                )
            listOf(first, second, member, about).forEach { repository.insertIfAbsent(it) }
            assertEquals(listOf(second, first), repository.ofKinds(setOf(LinkKind.FREQUENTS), null))
            assertEquals(listOf(second, first), repository.ofKinds(setOf(LinkKind.FREQUENTS), port))
            assertEquals(listOf(first), repository.ofKinds(setOf(LinkKind.FREQUENTS), elira))
            assertEquals(
                setOf(first, member),
                repository.ofKinds(setOf(LinkKind.FREQUENTS, LinkKind.MEMBER_OF), elira).toSet(),
            )
            assertEquals(listOf(member), repository.ofKinds(setOf(LinkKind.MEMBER_OF), guild))
            assertEquals(emptyList(), repository.ofKinds(emptySet(), elira))
            assertEquals(emptyList(), repository.ofKinds(setOf(LinkKind.OPERATES_IN), elira))
        }

    @Test
    fun `lists every highlight oldest first`() =
        withRepository { repository ->
            val link = frequents(Uuid.generateV7(), Uuid.generateV7()).also { repository.insertIfAbsent(it) }
            val early = Uuid.generateV7()
            val late = Uuid.generateV7()
            repository.addHighlight(link.id, late, Instant.fromEpochMilliseconds(2_000))
            repository.addHighlight(link.id, early, Instant.fromEpochMilliseconds(1_000))
            assertEquals(
                listOf(
                    LinkHighlight(link.id, early, Instant.fromEpochMilliseconds(1_000)),
                    LinkHighlight(link.id, late, Instant.fromEpochMilliseconds(2_000)),
                ),
                repository.allHighlights(),
            )
        }

    private fun specialization(
        child: Uuid,
        parent: Uuid,
    ) = Link(
        Uuid.generateV7(),
        LinkKind.SPECIALIZES,
        EntityRef(EntityType.CHARACTER_CLASS, child),
        EntityRef(EntityType.CHARACTER_CLASS, parent),
        now,
    )

    @Test
    fun `reads every specialization edge in one list and stores a pair once`() =
        withRepository { repository ->
            val smith = Uuid.generateV7()
            val engraver = Uuid.generateV7()
            val echoForger = Uuid.generateV7()
            assertEquals(emptyList(), repository.specializationEdges())
            assertTrue(repository.insertIfAbsent(specialization(echoForger, smith)))
            assertTrue(repository.insertIfAbsent(specialization(echoForger, engraver)))
            assertFalse(repository.insertIfAbsent(specialization(echoForger, smith)))
            repository.insertIfAbsent(frequents(Uuid.generateV7(), Uuid.generateV7()))
            assertEquals(
                setOf(echoForger to smith, echoForger to engraver),
                repository.specializationEdges().toSet(),
            )
            assertEquals(2, repository.specializationEdges().size)
            assertTrue(repository.delete(LinkKind.SPECIALIZES, echoForger, smith))
            assertEquals(listOf(echoForger to engraver), repository.specializationEdges())
        }

    @Test
    fun `a thousand classes and two thousand specializations are read in one go`() =
        withRepository { repository ->
            val classes = List(1_000) { Uuid.generateV7() }
            val edges = mutableSetOf<Pair<Uuid, Uuid>>()
            for (i in 1 until classes.size) {
                edges += classes[i] to classes[i / 2]
                if (i > 2) edges += classes[i] to classes[i / 3]
            }
            repository.specializationEdges()
            edges.forEach { (child, parent) -> repository.insertIfAbsent(specialization(child, parent)) }
            assertEquals(edges, repository.specializationEdges().toSet())
        }

    private fun holds(
        holder: Uuid,
        item: Uuid,
        quantity: String?,
        unit: String?,
    ) = Link(
        Uuid.generateV7(),
        LinkKind.HOLDS,
        EntityRef(EntityType.NPC, holder),
        EntityRef(EntityType.ITEM, item),
        now,
        quantity = quantity,
        unit = unit,
    )

    @Test
    fun `a quantity is stored and read back as the text it was written, digit by digit`() =
        withRepository { repository ->
            val elira = Uuid.generateV7()
            val quantities = listOf("0.000001", "123456789012.5", "2.50", "007", "3")
            val items = quantities.map { Uuid.generateV7() }
            quantities.zip(items).forEach { (quantity, item) ->
                assertTrue(repository.insertIfAbsent(holds(elira, item, quantity, "kg")))
            }
            val read = repository.fromSource(LinkKind.HOLDS, elira)
            assertEquals(quantities, read.map { it.quantity })
            assertEquals(List(quantities.size) { "kg" }, read.map { it.unit })
            assertEquals(read.first(), repository.find(LinkKind.HOLDS, elira, items.first()))
            assertEquals(read.last(), repository.findById(read.last().id))
        }

    @Test
    fun `updating the quantity replaces both values, even with none, and keeps the link`() =
        withRepository { repository ->
            val elira = Uuid.generateV7()
            val needle = Uuid.generateV7()
            val link = holds(elira, needle, "2.5", "kg")
            repository.insertIfAbsent(link)
            repository.updateQuantity(link.id, "2.50", null)
            assertEquals(link.copy(quantity = "2.50", unit = null), repository.find(LinkKind.HOLDS, elira, needle))
            repository.updateQuantity(link.id, null, null)
            assertEquals(link.copy(quantity = null, unit = null), repository.findById(link.id))
        }

    @Test
    fun `a pair holds one HOLDS and one LOCATED_IN at most, whatever the code does`() =
        withRepository { repository ->
            val elira = Uuid.generateV7()
            val needle = Uuid.generateV7()
            val port = Uuid.generateV7()
            assertTrue(repository.insertIfAbsent(holds(elira, needle, "1", null)))
            assertFalse(repository.insertIfAbsent(holds(elira, needle, "2", null)))
            val placed =
                Link(
                    Uuid.generateV7(),
                    LinkKind.LOCATED_IN,
                    EntityRef(EntityType.ITEM, needle),
                    EntityRef(EntityType.LOCATION, port),
                    now,
                    quantity = "120",
                    unit = "kg",
                )
            assertTrue(repository.insertIfAbsent(placed))
            assertFalse(repository.insertIfAbsent(placed.copy(id = Uuid.generateV7(), quantity = "5")))
            assertEquals(listOf(placed), repository.toTargets(LinkKind.LOCATED_IN, listOf(port)))
            assertEquals("1", repository.find(LinkKind.HOLDS, elira, needle)?.quantity)
        }
}
