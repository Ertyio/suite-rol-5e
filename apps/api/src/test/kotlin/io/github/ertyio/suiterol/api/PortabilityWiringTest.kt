// SPDX-License-Identifier: AGPL-3.0-or-later
// Test code: long scenarios and fixtures read better whole.
@file:Suppress("LongMethod", "NestedBlockDepth", "MaxLineLength", "MagicNumber")

package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.portability.application.ImageCheck
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Spec 013 plan 2.7: what the composition root registers for the export and import. */
class PortabilityWiringTest {
    private fun withComposition(block: (Composition, SeededWorld) -> Unit) {
        val dataDir = Files.createTempDirectory("suite-portability-wiring")
        try {
            Composition(dataDir).use { composition -> block(composition, PortabilityFixtures.seed(composition)) }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `every describer exposes a contributor that owns the name of its type`() =
        withComposition { composition, world ->
            val types = composition.withEntityTypes(world.campaign) { it.all }
            assertEquals(EntityType.entries, types.map { it.type }.sorted())
            for (definition in types) {
                val type = definition.type
                val keys =
                    definition.describer.porting
                        .keys(type)
                        .map { it.name }
                val nameKey = if (type == EntityType.INFORMATION) "titulo" else "nombre"
                assertContains(keys, nameKey, "the contributor of $type has no '$nameKey'")
            }
        }

    @Test
    fun `the keys of a type are unique across the contributors of the context`() =
        withComposition { composition, world ->
            val contributors = composition.run(world.campaign.value) { it.contributors }
            assertEquals(10, contributors.size, "eight owners, links and knowledge")
            for (type in EntityType.entries) {
                val names = contributors.flatMap { it.keys(type) }.map { it.name }
                // `creado` and `modificado` are declared by every owner of the type's entity; the rest is declared once.
                val repeated =
                    names
                        .groupingBy { it }
                        .eachCount()
                        .filter { it.value > 1 }
                        .keys - setOf("creado", "modificado")
                assertTrue(repeated.isEmpty(), "$type: keys declared by more than one contributor: $repeated")
            }
        }

    @Test
    fun `the detached context declares the same keys and sections as the one of a campaign`() =
        withComposition { composition, world ->
            val real = composition.run(world.campaign.value) { it.contributors }
            val detached = composition.detached { it.contributors }
            assertEquals(real.size, detached.size)
            for (type in EntityType.entries) {
                assertEquals(real.map { it.keys(type) }, detached.map { it.keys(type) }, "keys of $type")
                assertEquals(real.map { it.sections(type) }, detached.map { it.sections(type) }, "sections of $type")
            }
        }

    @Test
    fun `a detached context checks images and has no campaign`() =
        withComposition { composition, _ ->
            composition.detached { context ->
                assertNull(context.campaign)
                assertIs<ImageCheck.Valid>(context.images.check(ImageSamples.png()))
                assertIs<ImageCheck.Invalid>(context.images.check(ImageSamples.pdf()))
                assertIs<ImageCheck.Invalid>(context.images.check(ImageSamples.pngOfSize(10 * 1024 * 1024 + 1)))
                assertEquals(context.images.digest(ImageSamples.png()), context.images.digest(ImageSamples.png()))
                assertFailsWith<IllegalStateException> { context.images.all() }
                assertFailsWith<IllegalStateException> { context.transactions.inTransaction { } }
            }
        }

    @Test
    fun `running on an unknown campaign throws the not-found error`() =
        withComposition { composition, _ ->
            assertFailsWith<io.github.ertyio.suiterol.core.campaign.application.CampaignNotFound> {
                composition.run(kotlin.uuid.Uuid.generateV7()) { }
            }
        }
}
