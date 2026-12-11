// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.concepts

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptPorting
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptRepository
import io.github.ertyio.suiterol.features.concepts.domain.WorldConcept
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class PortingWorldConceptStore : WorldConceptRepository {
    val rows = linkedMapOf<Uuid, WorldConcept>()

    override fun insert(concept: WorldConcept) {
        rows[concept.id] = concept
    }

    override fun all(): List<WorldConcept> = rows.values.toList()

    override fun find(id: Uuid): WorldConcept? = rows[id]

    override fun update(concept: WorldConcept) = error("unused")

    override fun findByNameKey(key: NameKey): List<WorldConcept> = error("unused")

    override fun allTypes(): List<String> = error("unused")

    override fun delete(id: Uuid) = error("unused")

    override fun count(): Int = rows.size
}

class WorldConceptPortingTest {
    private val store = PortingWorldConceptStore()
    private val porting = WorldConceptPorting(store)
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val created = Instant.parse("2026-01-02T03:04:05Z")

    private fun part(name: String): PortablePart {
        val ref = EntityRef(EntityType.WORLD_CONCEPT, Uuid.generateV7())
        return PortablePart(ref, mapOf("nombre" to PortableValue.Text(name)))
    }

    @Test
    fun `owns the concepto keys and the sections Descripción and Secreto`() {
        assertEquals(
            listOf("nombre", "distintivo", "tipos", "creado", "modificado"),
            porting.keys(EntityType.WORLD_CONCEPT).map { it.name },
        )
        assertEquals(
            listOf("Descripción", "Secreto (solo DM)"),
            porting.sections(EntityType.WORLD_CONCEPT).sortedBy { it.order }.map { it.heading },
        )
        assertTrue(porting.keys(EntityType.LOCATION).isEmpty())
    }

    @Test
    fun `exports and imports every key and section`() {
        val types = listOf("gremio", "culto")
        val full =
            WorldConcept(Uuid.generateV7(), "Gremio", "de herreros", "Herreros", types, "Contrabando", created, now)
        store.insert(full)
        val exported = porting.export()
        val texts = listOf(PortableText("Descripción", "Herreros"), PortableText("Secreto (solo DM)", "Contrabando"))
        assertEquals(texts, exported.single().texts)
        val other = PortingWorldConceptStore()
        WorldConceptPorting(other).import(exported, now)
        assertEquals(full, other.find(full.id))
        assertEquals(exported, WorldConceptPorting(other).export())
    }

    @Test
    fun `repeated names are an error on the later one`() {
        val problems = porting.check(listOf(part("Gremio"), part("gremio"), part("Culto")), emptySet())
        assertEquals(1, problems.size)
    }

    @Test
    fun `a name that is blank after trimming is an error`() {
        val problems = porting.check(listOf(part("   "), part("Culto")), emptySet())
        assertEquals(1, problems.size)
        assertTrue("nombre" in problems.single().message)
    }

    @Test
    fun `import trims the types and keeps the first spelling of the repeated ones`() {
        val base = part("Idiomas")
        val types = listOf(" idioma ", "Tradición", "tradicion", "IDIOMA", "  ")
        val header = base.header + ("tipos" to PortableValue.Items(types.map { PortableValue.Text(it) }))
        porting.import(listOf(base.copy(header = header)), now)
        assertEquals(listOf("idioma", "Tradición"), store.find(base.ref.id)?.types)
    }

    @Test
    fun `names only concepts`() {
        val part = part("Gremio")
        assertEquals("Gremio", porting.nameOf(part))
        assertNull(porting.nameOf(part.copy(ref = EntityRef(EntityType.NPC, part.ref.id))))
    }
}
