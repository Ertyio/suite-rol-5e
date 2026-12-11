// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.reference
import io.github.ertyio.suiterol.features.locations.application.LocationPorting
import io.github.ertyio.suiterol.features.locations.domain.Location
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class LocationPortingTest {
    private val repository = FakeRepository()
    private val porting = LocationPorting(repository)
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val created = Instant.parse("2026-01-02T03:04:05Z")

    private fun ref(id: Uuid) = EntityRef(EntityType.LOCATION, id)

    private fun part(
        id: Uuid,
        name: String,
        parent: Uuid? = null,
    ) = PortablePart(
        ref(id),
        buildMap {
            put("nombre", PortableValue.Text(name))
            parent?.let { put("dentro_de", PortableValue.Reference(ref(it), line = 7)) }
        },
    )

    @Test
    fun `owns the ubicacion keys and the sections Descripción and Secreto`() {
        assertEquals(
            listOf("nombre", "distintivo", "tipos", "dentro_de", "creado", "modificado"),
            porting.keys(EntityType.LOCATION).map { it.name },
        )
        val parent = porting.keys(EntityType.LOCATION).first { it.name == "dentro_de" }
        assertEquals(setOf(EntityType.LOCATION), parent.targets)
        assertEquals(
            listOf("Descripción", "Secreto (solo DM)"),
            porting.sections(EntityType.LOCATION).sortedBy { it.order }.map { it.heading },
        )
        assertTrue(porting.keys(EntityType.ORGANIZATION).isEmpty())
    }

    @Test
    fun `exports the parent as dentro_de and imports parents first`() {
        val parent = Uuid.parse("ffffffff-ffff-7fff-bfff-ffffffffffff")
        val child = Uuid.parse("00000000-0000-7000-8000-000000000001")
        val inside = Location(child, "Puerto", "viejo", "Un puerto", listOf("ciudad"), parent, created, now, "Faro")
        val outside = Location(parent, "Costa", null, null, emptyList(), null, created, created)
        repository.insert(inside)
        repository.insert(outside)
        val exported = porting.export()
        assertEquals(ref(parent), exported.first { it.ref.id == child }.header.reference("dentro_de"))
        assertEquals(
            listOf(PortableText("Descripción", "Un puerto"), PortableText("Secreto (solo DM)", "Faro")),
            exported.first { it.ref.id == child }.texts,
        )
        val inserted = mutableListOf<Uuid>()
        val other = FakeRepository()
        val recording =
            object : io.github.ertyio.suiterol.features.locations.application.LocationRepository by other {
                override fun insert(location: Location) {
                    inserted += location.id
                    other.insert(location)
                }
            }
        LocationPorting(recording).import(exported, now)
        assertEquals(listOf(parent, child), inserted)
        assertEquals(inside, other.find(child))
        assertEquals(exported, LocationPorting(other).export())
    }

    @Test
    fun `a location inside itself is an error`() {
        val id = Uuid.generateV7()
        val problems = porting.check(listOf(part(id, "Costa", parent = id)), emptySet())
        assertEquals(1, problems.size)
        assertEquals("dentro_de", problems.single().key)
        assertEquals(7, problems.single().line)
    }

    @Test
    fun `a cycle is an error on each location of it, and a chain is not`() {
        val a = Uuid.generateV7()
        val b = Uuid.generateV7()
        val c = Uuid.generateV7()
        val cycle = porting.check(listOf(part(a, "A", b), part(b, "B", c), part(c, "C", a)), emptySet())
        assertEquals(3, cycle.size)
        assertTrue(porting.check(listOf(part(a, "A", b), part(b, "B", c), part(c, "C")), emptySet()).isEmpty())
    }

    @Test
    fun `repeated names are an error`() {
        val parts = listOf(part(Uuid.generateV7(), "Costa"), part(Uuid.generateV7(), "costa"))
        val problems = porting.check(parts, emptySet())
        assertEquals(1, problems.size)
    }

    @Test
    fun `a common knowledge block of up to 20 000 characters is not a length problem of the location`() {
        val block = PortableText("Conocimiento común", "a".repeat(20_000))
        val long = PortableText("Descripción", "a".repeat(10_001))
        val withBlock = part(Uuid.generateV7(), "Costa").copy(texts = listOf(block))
        val withLongDescription = part(Uuid.generateV7(), "Faro").copy(texts = listOf(long))
        assertTrue(porting.check(listOf(withBlock), emptySet()).isEmpty())
        assertEquals(1, porting.check(listOf(withLongDescription), emptySet()).size)
    }

    @Test
    fun `names only locations`() {
        val part = part(Uuid.generateV7(), "Costa")
        assertEquals("Costa", porting.nameOf(part))
        assertNull(porting.nameOf(part.copy(ref = EntityRef(EntityType.PC, part.ref.id))))
    }
}
