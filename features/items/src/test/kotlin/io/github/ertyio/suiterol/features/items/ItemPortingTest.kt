// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.items

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.features.items.application.ItemPorting
import io.github.ertyio.suiterol.features.items.application.ItemRepository
import io.github.ertyio.suiterol.features.items.domain.Item
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class PortingItemStore : ItemRepository {
    val rows = linkedMapOf<Uuid, Item>()

    override fun insert(item: Item) {
        rows[item.id] = item
    }

    override fun all(): List<Item> = rows.values.toList()

    override fun find(id: Uuid): Item? = rows[id]

    override fun update(item: Item) = error("unused")

    override fun findByNameKey(key: NameKey): List<Item> = error("unused")

    override fun allTypes(): List<String> = error("unused")

    override fun delete(id: Uuid) = error("unused")

    override fun count(): Int = rows.size
}

class ItemPortingTest {
    private val store = PortingItemStore()
    private val porting = ItemPorting(store)
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val created = Instant.parse("2026-01-02T03:04:05Z")

    private fun part(name: String): PortablePart {
        val ref = EntityRef(EntityType.ITEM, Uuid.generateV7())
        return PortablePart(ref, mapOf("nombre" to PortableValue.Text(name)))
    }

    @Test
    fun `owns the objeto keys and the sections Descripción and Secreto`() {
        assertEquals(
            listOf("nombre", "distintivo", "tipos", "creado", "modificado"),
            porting.keys(EntityType.ITEM).map { it.name },
        )
        assertEquals(
            listOf("Descripción", "Secreto (solo DM)"),
            porting.sections(EntityType.ITEM).sortedBy { it.order }.map { it.heading },
        )
        assertTrue(porting.keys(EntityType.LOCATION).isEmpty())
    }

    @Test
    fun `exports and imports every key and section`() {
        val types = listOf("gremio", "culto")
        val full =
            Item(Uuid.generateV7(), "Gremio", "de herreros", "Herreros", types, "Contrabando", created, now)
        store.insert(full)
        val exported = porting.export()
        val texts = listOf(PortableText("Descripción", "Herreros"), PortableText("Secreto (solo DM)", "Contrabando"))
        assertEquals(texts, exported.single().texts)
        val other = PortingItemStore()
        ItemPorting(other).import(exported, now)
        assertEquals(full, other.find(full.id))
        assertEquals(exported, ItemPorting(other).export())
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
    fun `names only items`() {
        val part = part("Gremio")
        assertEquals("Gremio", porting.nameOf(part))
        assertNull(porting.nameOf(part.copy(ref = EntityRef(EntityType.NPC, part.ref.id))))
    }
}
