// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.features.organizations.application.OrganizationPorting
import io.github.ertyio.suiterol.features.organizations.application.OrganizationRepository
import io.github.ertyio.suiterol.features.organizations.domain.Organization
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class PortingOrganizationStore : OrganizationRepository {
    val rows = linkedMapOf<Uuid, Organization>()

    override fun insert(organization: Organization) {
        rows[organization.id] = organization
    }

    override fun all(): List<Organization> = rows.values.toList()

    override fun find(id: Uuid): Organization? = rows[id]

    override fun update(organization: Organization) = error("unused")

    override fun findByNameKey(key: NameKey): List<Organization> = error("unused")

    override fun allTypes(): List<String> = error("unused")

    override fun delete(id: Uuid) = error("unused")

    override fun count(): Int = rows.size
}

class OrganizationPortingTest {
    private val store = PortingOrganizationStore()
    private val porting = OrganizationPorting(store)
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val created = Instant.parse("2026-01-02T03:04:05Z")

    private fun part(name: String): PortablePart {
        val ref = EntityRef(EntityType.ORGANIZATION, Uuid.generateV7())
        return PortablePart(ref, mapOf("nombre" to PortableValue.Text(name)))
    }

    @Test
    fun `owns the organizacion keys and the sections Descripción and Secreto`() {
        assertEquals(
            listOf("nombre", "distintivo", "tipos", "creado", "modificado"),
            porting.keys(EntityType.ORGANIZATION).map { it.name },
        )
        assertEquals(
            listOf("Descripción", "Secreto (solo DM)"),
            porting.sections(EntityType.ORGANIZATION).sortedBy { it.order }.map { it.heading },
        )
        assertTrue(porting.keys(EntityType.LOCATION).isEmpty())
    }

    @Test
    fun `exports and imports every key and section`() {
        val types = listOf("gremio", "culto")
        val full =
            Organization(Uuid.generateV7(), "Gremio", "de herreros", "Herreros", types, "Contrabando", created, now)
        store.insert(full)
        val exported = porting.export()
        val texts = listOf(PortableText("Descripción", "Herreros"), PortableText("Secreto (solo DM)", "Contrabando"))
        assertEquals(texts, exported.single().texts)
        val other = PortingOrganizationStore()
        OrganizationPorting(other).import(exported, now)
        assertEquals(full, other.find(full.id))
        assertEquals(exported, OrganizationPorting(other).export())
    }

    @Test
    fun `repeated names are an error on the later one`() {
        val problems = porting.check(listOf(part("Gremio"), part("gremio"), part("Culto")), emptySet())
        assertEquals(1, problems.size)
    }

    @Test
    fun `a common knowledge block of up to 20 000 characters is not a length problem of the organization`() {
        val block = PortableText("Conocimiento común", "a".repeat(20_000))
        val long = PortableText("Descripción", "a".repeat(10_001))
        val withBlock = part("Gremio").copy(texts = listOf(block))
        val withLongDescription = part("Culto").copy(texts = listOf(long))
        assertTrue(porting.check(listOf(withBlock), emptySet()).isEmpty())
        assertEquals(1, porting.check(listOf(withLongDescription), emptySet()).size)
    }

    @Test
    fun `names only organizations`() {
        val part = part("Gremio")
        assertEquals("Gremio", porting.nameOf(part))
        assertNull(porting.nameOf(part.copy(ref = EntityRef(EntityType.NPC, part.ref.id))))
    }
}
