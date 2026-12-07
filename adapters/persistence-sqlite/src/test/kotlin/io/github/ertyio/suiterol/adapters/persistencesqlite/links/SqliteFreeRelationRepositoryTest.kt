// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.links

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.application.FreeRelationRepository
import io.github.ertyio.suiterol.features.links.application.LinkRepository
import io.github.ertyio.suiterol.features.links.domain.FreeRelation
import io.github.ertyio.suiterol.features.links.domain.FreeRelationFilter
import io.github.ertyio.suiterol.features.links.domain.LabelUse
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import io.github.ertyio.suiterol.features.links.domain.relationKey
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteFreeRelationRepositoryTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-free-relation-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val created = Instant.fromEpochMilliseconds(1_700_000_000_123)
    private val npc = EntityRef(EntityType.NPC, Uuid.generateV7())
    private val pc = EntityRef(EntityType.PC, Uuid.generateV7())
    private val place = EntityRef(EntityType.LOCATION, Uuid.generateV7())

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepositories(block: (FreeRelationRepository, LinkRepository) -> T): T =
        databases.withCampaign(campaign) {
            block(SqliteFreeRelationRepository(it.database), SqliteLinkRepository(it.database))
        }

    @Suppress("LongParameterList")
    private fun relation(
        source: EntityRef = npc,
        target: EntityRef = pc,
        label: String = "rival de",
        inverse: String? = null,
        categories: List<String> = emptyList(),
        validity: RelationValidity = RelationValidity.UNSPECIFIED,
        highlighted: Boolean = false,
    ) = FreeRelation(
        Uuid.generateV7(),
        source,
        target,
        label,
        inverse,
        categories,
        validity,
        draft = false,
        description = null,
        highlighted = highlighted,
        createdAt = created,
        updatedAt = created,
    )

    @Test
    fun `stores and reads back every field, with the categories in order`() =
        withRepositories { repository, _ ->
            val stored =
                relation(
                    inverse = "rival de",
                    categories = listOf("rivalidad", "Antigua", "zeta"),
                    validity = RelationValidity.PAST,
                ).copy(
                    draft = true,
                    description = "Desde la guerra",
                    highlighted = true,
                    updatedAt = created.plus(kotlin.time.Duration.parse("1s")),
                )
            repository.insert(stored)
            assertEquals(stored, repository.find(stored.id))
            assertEquals(stored, repository.findByEnds(npc.id, pc.id, relationKey("RIVAL de")))
            assertNull(repository.find(Uuid.random()))
            assertNull(repository.findByEnds(pc.id, npc.id, relationKey("rival de")))
        }

    @Test
    fun `the same ends, direction and label key are stored once, other directions and labels are free`() =
        withRepositories { repository, _ ->
            repository.insert(relation(label = "Rival de"))
            assertFailsWith<Exception> { repository.insert(relation(label = "RIVAL DE")) }
            repository.insert(relation(source = pc, target = npc, label = "Rival de"))
            repository.insert(relation(label = "amigo de"))
            assertEquals(3, repository.list(FreeRelationFilter()).size)
        }

    @Test
    fun `update replaces the ends, the texts, the marks and the categories`() =
        withRepositories { repository, _ ->
            val stored = relation(inverse = "x", categories = listOf("a", "b"))
            repository.insert(stored)
            val changed =
                stored.copy(
                    source = pc,
                    target = npc,
                    label = "Nuevo",
                    inverseLabel = null,
                    categories = listOf("c"),
                    validity = RelationValidity.FUTURE,
                    draft = true,
                    description = "d",
                    highlighted = true,
                    updatedAt = created.plus(kotlin.time.Duration.parse("1m")),
                )
            repository.update(changed)
            assertEquals(changed, repository.find(stored.id))
            assertEquals(1, repository.list(FreeRelationFilter()).size)
        }

    @Test
    fun `delete removes the relation and its categories`() =
        withRepositories { repository, _ ->
            val stored = relation(categories = listOf("a", "b"))
            repository.insert(stored)
            assertTrue(repository.delete(stored.id))
            assertFalse(repository.delete(stored.id))
            assertNull(repository.find(stored.id))
            assertEquals(emptyList(), repository.categories())
        }

    @Test
    fun `lists with the filters, two entities in either direction`() =
        withRepositories { repository, _ ->
            val ab = relation(npc, pc, "a", categories = listOf("Íntima"), validity = RelationValidity.PAST)
            val ba = relation(pc, npc, "b", categories = listOf("amistad"))
            val bc = relation(pc, place, "c", categories = listOf("íntima", "otra"))
            listOf(ab, ba, bc).forEach(repository::insert)

            fun labels(filter: FreeRelationFilter) = repository.list(filter).map { it.label }.toSet()
            assertEquals(setOf("a", "b", "c"), labels(FreeRelationFilter()))
            assertEquals(setOf("a", "b", "c"), labels(FreeRelationFilter(entityId = pc.id)))
            assertEquals(setOf("a", "b"), labels(FreeRelationFilter(entityId = npc.id)))
            assertEquals(setOf("a", "b"), labels(FreeRelationFilter(entityId = npc.id, otherEntityId = pc.id)))
            assertEquals(setOf("a", "b"), labels(FreeRelationFilter(entityId = pc.id, otherEntityId = npc.id)))
            assertEquals(setOf("a", "c"), labels(FreeRelationFilter(categoryKey = relationKey("INTIMA"))))
            assertEquals(setOf("a"), labels(FreeRelationFilter(validity = RelationValidity.PAST)))
            assertEquals(
                setOf("a"),
                labels(FreeRelationFilter(entityId = npc.id, categoryKey = "intima", validity = RelationValidity.PAST)),
            )
            assertEquals(emptySet(), labels(FreeRelationFilter(entityId = Uuid.random())))
            assertEquals(
                listOf("íntima", "otra"),
                repository.list(FreeRelationFilter(entityId = place.id)).single().categories,
            )
        }

    @Test
    fun `involving gives the relations of an entity with their categories`() =
        withRepositories { repository, _ ->
            val ab = relation(npc, pc, "a", categories = listOf("x", "y"))
            repository.insert(ab)
            repository.insert(relation(pc, place, "b"))
            assertEquals(listOf(ab), repository.involving(npc.id))
            assertEquals(2, repository.involving(pc.id).size)
        }

    @Test
    fun `categories give one spelling for each key`() =
        withRepositories { repository, _ ->
            repository.insert(relation(label = "a", categories = listOf("Íntima", "otra")))
            repository.insert(relation(source = pc, target = npc, label = "b", categories = listOf("Íntima")))
            assertEquals(setOf("Íntima", "otra"), repository.categories().toSet())
            assertEquals(2, repository.categories().size)
        }

    @Test
    fun `label uses count the relations of each pair of label and inverse`() =
        withRepositories { repository, _ ->
            repository.insert(relation(label = "hermana de", inverse = "hermano de"))
            repository.insert(relation(source = pc, target = npc, label = "hermana de", inverse = "hermano de"))
            repository.insert(relation(target = place, label = "hermana de"))
            assertEquals(
                setOf(LabelUse("hermana de", "hermano de", 2), LabelUse("hermana de", null, 1)),
                repository.labelUses().toSet(),
            )
        }

    @Test
    fun `a free relation is seen by the link repository as a link of its kind`() =
        withRepositories { repository, links ->
            val stored = relation()
            repository.insert(stored)
            val seen = links.involving(npc.id).single()
            assertEquals(LinkKind.FREE_RELATION, seen.kind)
            assertEquals(stored.id, seen.id)
            assertEquals(stored.source, seen.source)
            assertEquals(stored.target, seen.target)
            assertEquals(stored.createdAt, seen.createdAt)
        }

    @Test
    fun `insertIfAbsent rejects a FREE_RELATION link`() =
        withRepositories { _, links ->
            assertFailsWith<IllegalArgumentException> {
                links.insertIfAbsent(Link(Uuid.generateV7(), LinkKind.FREE_RELATION, npc, pc, created))
            }
        }

    @Test
    fun `deleting every link of an entity deletes its free relations with their categories`() =
        withRepositories { repository, links ->
            val mine = relation(npc, pc, "a", categories = listOf("x"))
            val other = relation(pc, place, "b", categories = listOf("y"))
            repository.insert(mine)
            repository.insert(other)
            links.deleteAllOf(npc.id)
            assertNull(repository.find(mine.id))
            assertEquals(other, repository.find(other.id))
            assertEquals(listOf("y"), repository.categories())
            databases.withCampaign(campaign) {
                val count =
                    it.database.freeRelationQueries
                        .selectCategoriesOf(mine.id.toString())
                        .executeAsList()
                assertEquals(emptyList(), count)
            }
        }
}
