// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.uuid.Uuid

/** Spec 015 FR-001, FR-002: one definition per entity type, checked when the registry is created. */
class EntityTypeRegistryTest {
    private class FakeDescriber(
        override val type: EntityType,
    ) : EntityDescriber {
        override val porting: PortableContributor get() = error("unused")

        override fun summary(id: Uuid): EntitySummary? = null

        override fun searchDocument(id: Uuid): SearchDocument? = null
    }

    private class FakeDefinition(
        type: EntityType,
    ) : EntityTypeDefinition {
        override val describer: EntityDescriber = FakeDescriber(type)
        override val texts: MentionTexts get() = error("unused")
        override val census: EntityCensus get() = error("unused")
        override val knowledgeRole: KnowledgeRole = KnowledgeRole.NONE
        override val searchTraits: SearchTraits = SearchTraits()
        override val packaging: PackageEntry =
            PackageEntry(
                type = type,
                position = type.ordinal,
                folder = type.name,
                tipo = type.name,
                label = type.name,
                noun = type.name,
                samples = listOf(PackageSample(type.name, 1, example = true) { error("unused") }),
            )
    }

    private val definitions = EntityType.entries.map { FakeDefinition(it) }

    @Test
    fun `keeps the registration order and finds a definition by its type`() {
        val registered = definitions.reversed()
        val registry = EntityTypeRegistry(registered)
        assertEquals<List<EntityTypeDefinition>>(registered, registry.all)
        for (definition in definitions) assertSame(definition, registry[definition.type])
    }

    @Test
    fun `a definition has no classification unless its owner provides one`() {
        assertEquals(null, definitions.first().classification)
        val roles =
            object : Classification {
                override val kind = ClassificationKind.ROLE

                override fun labels(): List<ClassLabel> = emptyList()
            }
        val classified =
            object : EntityTypeDefinition by definitions.first() {
                override val classification: Classification = roles
            }
        assertSame(roles, classified.classification)
    }

    @Test
    fun `a type without a definition is refused with its name`() {
        for (type in EntityType.entries) {
            val error =
                assertFailsWith<IllegalArgumentException> {
                    EntityTypeRegistry(definitions.filter { it.type != type })
                }
            assertEquals("Entity types without a definition: $type", error.message)
        }
    }

    @Test
    fun `a type with two definitions is refused with its name`() {
        for (type in EntityType.entries) {
            val error =
                assertFailsWith<IllegalArgumentException> { EntityTypeRegistry(definitions + FakeDefinition(type)) }
            assertEquals("Entity types with more than one definition: $type", error.message)
        }
    }

    @Test
    fun `an empty list names every type`() {
        val message = assertFailsWith<IllegalArgumentException> { EntityTypeRegistry(emptyList()) }.message.orEmpty()
        for (type in EntityType.entries) assertContains(message, type.name)
    }

    @Test
    fun `by default a type has no search trait`() {
        assertEquals(emptySet(), SearchTraits().weakFields)
        assertFalse(SearchTraits().namedBySummary)
    }

    @Test
    fun `a package entry needs exactly one example sample`() {
        fun sample(example: Boolean) = PackageSample("x", 1, example) { error("unused") }
        for (samples in listOf(emptyList(), listOf(sample(false)), listOf(sample(true), sample(true)))) {
            assertFailsWith<IllegalArgumentException> {
                PackageEntry(
                    EntityType.NPC,
                    0,
                    "f",
                    "t",
                    "L",
                    "n",
                    samples = samples,
                )
            }
        }
        PackageEntry(EntityType.NPC, 0, "f", "t", "L", "n", samples = listOf(sample(false), sample(true)))
    }
}
