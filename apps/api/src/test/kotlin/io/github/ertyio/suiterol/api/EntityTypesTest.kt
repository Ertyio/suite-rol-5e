// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.api.types.CampaignContext
import io.github.ertyio.suiterol.api.types.ENTITY_TYPES
import io.github.ertyio.suiterol.api.types.EntityTypeWiring
import io.github.ertyio.suiterol.api.types.NpcWiring
import io.github.ertyio.suiterol.api.types.detachedRegistry
import io.github.ertyio.suiterol.api.types.requireOneOfEachType
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime
import kotlin.uuid.Uuid

/** Spec 015 FR-002, NFR-005: the list of entity types and its check when the application starts. */
class EntityTypesTest {
    private fun inEmptyFolder(block: (Path) -> Unit) {
        val dataDir = Files.createTempDirectory("suite-entity-types")
        try {
            block(dataDir)
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    private fun refusalOf(entityTypes: List<EntityTypeWiring<*>>): String? {
        var message: String? = null
        inEmptyFolder { dataDir ->
            message =
                assertFailsWith<IllegalArgumentException> {
                    Composition(dataDir, Clock.System, entityTypes).close()
                }.message
            assertEquals(emptyList(), dataDir.listDirectoryEntries(), "it stops before it opens any file")
        }
        return message
    }

    @Test
    fun `the list follows the order in which an import writes the entities`() {
        assertEquals(
            listOf(
                EntityType.CHARACTER_CLASS,
                EntityType.LOCATION,
                EntityType.ORGANIZATION,
                EntityType.NPC,
                EntityType.PC,
                EntityType.INFORMATION,
                EntityType.WORLD_CONCEPT,
                EntityType.ITEM,
            ),
            detachedRegistry(ENTITY_TYPES).all.map { it.type },
        )
    }

    @Test
    fun `every wiring declares the type of the definition it builds`() {
        assertEquals(ENTITY_TYPES.map { it.type }, detachedRegistry(ENTITY_TYPES).all.map { it.type })
    }

    @Test
    fun `the application refuses to start without the definition of a type, and names it`() {
        assertEquals("Entity types without a definition: NPC", refusalOf(ENTITY_TYPES - NpcWiring))
    }

    @Test
    fun `the application refuses to start with two definitions of a type, and names it`() {
        assertEquals("Entity types with more than one definition: NPC", refusalOf(ENTITY_TYPES + NpcWiring))
    }

    @Test
    fun `the sources of common knowledge are the types that can have a block, and only the PC keeps copies`() {
        val byRole = detachedRegistry(ENTITY_TYPES).all.groupBy({ it.knowledgeRole }, { it.type })
        val sources =
            setOf(EntityType.ORGANIZATION, EntityType.LOCATION, EntityType.CHARACTER_CLASS, EntityType.WORLD_CONCEPT)
        assertEquals(sources, byRole.getValue(KnowledgeRole.SOURCE).toSet())
        assertEquals(listOf(EntityType.PC), byRole.getValue(KnowledgeRole.HOLDER))
    }

    @Test
    fun `a detached definition cannot read or write an entity`() {
        for (definition in detachedRegistry(ENTITY_TYPES).all) {
            assertFailsWith<IllegalStateException> { definition.census.count() }
            assertFailsWith<IllegalStateException> {
                definition.texts.rewrite(Uuid.random(), MentionField.DESCRIPTION, "x")
            }
        }
    }

    @Test
    fun `the check of the list takes under 10 ms and builds no definition`() {
        val limit = 10.milliseconds * (if (System.getenv("CI") == "true") CI_FACTOR else 1)
        // The first call is not measured: the coverage agent instruments the classes it loads, which the real
        // application does not.
        requireOneOfEachType(ENTITY_TYPES)
        val elapsed = measureTime { requireOneOfEachType(ENTITY_TYPES) }
        println("NFR-005 entity type check: $elapsed (limit $limit)")
        assertTrue(elapsed < limit, "the check of the entity types took $elapsed")
        // What would make the real, cold start slow is loading the classes of every feature to build the definitions.
        requireOneOfEachType(EntityType.entries.map { OnlyItsType(it) })
    }

    private class OnlyItsType(
        override val type: EntityType,
    ) : EntityTypeWiring<Any> {
        override fun wire(context: CampaignContext) = error("the check wired $type")

        override fun detached(plainText: MarkdownPlainText) = error("the check built the definition of $type")
    }

    private companion object {
        const val CI_FACTOR = 3
    }
}
