// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.LinkNotFound
import io.github.ertyio.suiterol.features.links.domain.RelationRowFilter
import io.github.ertyio.suiterol.features.links.domain.TypedRelationKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

/** Spec 016 FR-009 to FR-013, FR-017: "Tiene" and "Está en". */
class HoldingUseCasesTest {
    private val world = World()
    private val elira = world.entities.npc("Elira")
    private val kael = world.entities.pc("Kael")
    private val needle = world.entities.item("Aguja del Alba")
    private val port = world.entities.location("Puerto Gris")

    @Test
    fun `a PC or an NPC has an object with quantity and unit, one link per pair that replaces them`() {
        world.setHolding(needle, elira, "2.50", " kg ")
        world.setHolding(needle, kael, null, null)
        val held = world.inventoryOfNpc(elira).single()
        assertEquals("2.50", held.quantity)
        assertEquals("kg", held.unit)
        assertNull(world.inventoryOfPc(kael).single().quantity)
        world.setHolding(needle, elira, null, "un saco")
        assertEquals(2, world.links.rows.size)
        val again = world.inventoryOfNpc(elira).single()
        assertNull(again.quantity)
        assertEquals("un saco", again.unit)
        assertEquals(held.linkId, again.linkId)
    }

    @Test
    fun `an invalid quantity or unit stores nothing and leaves the old values`() {
        world.setHolding(needle, elira, "2.5", "kg")
        listOf("0", "-1", "dos", "1234567890123", "0.1234567").forEach {
            assertFailsWith<InvalidFields> { world.setHolding(needle, elira, it, "kg") }
        }
        assertFailsWith<InvalidFields> { world.setHolding(needle, elira, null, "u".repeat(21)) }
        assertFailsWith<InvalidFields> { world.setHolding(needle, kael, "0", null) }
        assertEquals("2.5", world.inventoryOfNpc(elira).single().quantity)
        assertEquals(emptyList(), world.inventoryOfPc(kael))
    }

    @Test
    fun `only a PC or an NPC holds, and the object must exist`() {
        val guild = world.entities.organization("Gremio de la Marea")
        assertFailsWith<EntityNotFound> { world.setHolding(needle, guild, null, null) }
        assertFailsWith<EntityNotFound> { world.setHolding(needle, Uuid.random(), null, null) }
        assertFailsWith<EntityNotFound> { world.setHolding(Uuid.random(), elira, null, null) }
        assertFailsWith<EntityNotFound> { world.setHolding(port, elira, null, null) }
        assertEquals(emptyList(), world.links.rows)
    }

    @Test
    fun `holders are listed mixed by name ignoring case and accents, and inventories by object name`() {
        val alvaro = world.entities.npc("Álvaro")
        val beatriz = world.entities.pc("beatriz")
        listOf(kael, elira, alvaro, beatriz).forEach { world.setHolding(needle, it, null, null) }
        val holders = world.holdersOfItem(needle)
        assertEquals(listOf("Álvaro", "beatriz", "Elira", "Kael"), holders.map { it.holder.name })
        assertEquals(
            listOf(EntityType.NPC, EntityType.PC, EntityType.NPC, EntityType.PC),
            holders.map { it.holder.ref.type },
        )
        val amber = world.entities.item("ámbar antiguo")
        val keyA = world.entities.item("Llave", "del faro")
        val keyB = world.entities.item("Llave", "de la cripta")
        listOf(needle, keyA, amber, keyB).forEach { world.setHolding(it, elira, null, null) }
        assertEquals(
            listOf("Aguja del Alba", "ámbar antiguo", "Llave", "Llave"),
            world.inventoryOfNpc(elira).map { it.item.name },
        )
        assertEquals(
            listOf("de la cripta", "del faro"),
            world.inventoryOfNpc(elira).mapNotNull { it.item.disambiguator },
        )
    }

    @Test
    fun `removing a holding keeps the object and the other holders, and removing it again is harmless`() {
        world.setHolding(needle, elira, null, null)
        world.setHolding(needle, kael, null, null)
        world.removeHolding(needle, elira)
        world.removeHolding(needle, elira)
        assertEquals(listOf(kael), world.holdersOfItem(needle).map { it.holder.ref.id })
        assertEquals(emptyList(), world.inventoryOfNpc(elira))
    }

    @Test
    fun `holding changes only the relations of the pair and creates no location`() {
        world.setHolding(needle, elira, null, null)
        assertEquals(
            listOf(
                world.links.rows
                    .single()
                    .let { it.source to it.target },
            ),
            world.relationsChanged.pairs,
        )
        assertTrue(world.links.rows.none { it.kind == LinkKind.LOCATED_IN })
        assertEquals(emptyList(), world.locationsOfItem(needle))
    }

    @Test
    fun `an object is in several locations, each with its own quantity, never added up`() {
        val warehouse = world.entities.location("Almacén del puerto", port)
        world.setLocatedIn(needle, port, "10", "kg")
        world.setLocatedIn(needle, warehouse, "120", "kg")
        world.setLocatedIn(needle, port, "100", "kg")
        val found = world.locationsOfItem(needle)
        assertEquals(listOf("Almacén del puerto", "Puerto Gris"), found.map { it.location.name })
        assertEquals(listOf("120", "100"), found.map { it.quantity })
        assertEquals(listOf("Puerto Gris", "Almacén del puerto"), found.first().path.map { it.name })
        assertFailsWith<InvalidFields> { world.setLocatedIn(needle, port, "0", null) }
        assertFailsWith<EntityNotFound> { world.setLocatedIn(needle, Uuid.random(), null, null) }
        assertFailsWith<EntityNotFound> { world.setLocatedIn(needle, elira, null, null) }
        world.removeLocatedIn(needle, port)
        world.removeLocatedIn(needle, port)
        assertEquals(listOf("Almacén del puerto"), world.locationsOfItem(needle).map { it.location.name })
    }

    @Test
    fun `the objects of a location include those below it with the relative path, one row per link`() {
        val warehouse = world.entities.location("Almacén del puerto", port)
        val cellar = world.entities.location("Sótano", warehouse)
        val lighthouse = world.entities.location("Faro")
        val horn = world.entities.item("Cuerno de Bruma")
        world.setLocatedIn(needle, warehouse, "120", "kg")
        world.setLocatedIn(needle, cellar, "3", "cajas")
        world.setLocatedIn(horn, port, null, null)
        world.setLocatedIn(world.entities.item("Mapa del Faro"), lighthouse, null, null)
        assertEquals(listOf("Cuerno de Bruma"), world.itemsOfLocation(port, false).map { it.item.name })
        val all = world.itemsOfLocation(port, true)
        assertEquals(3, all.size)
        assertEquals(listOf("Aguja del Alba", "Aguja del Alba", "Cuerno de Bruma"), all.map { it.item.name })
        assertEquals(
            listOf(listOf("Almacén del puerto"), listOf("Almacén del puerto", "Sótano")),
            all.take(2).map { row -> row.relativePath.map { it.name } },
        )
        assertEquals(emptyList(), all.last().relativePath)
        assertFailsWith<EntityNotFound> { world.itemsOfLocation(Uuid.random(), true) }
    }

    @Test
    fun `neither kind can be highlighted by a PC`() {
        world.setHolding(needle, kael, null, null)
        val link = world.links.rows.single()
        assertFailsWith<LinkNotFound> { world.highlight(kael, link.id) }
        assertEquals(emptySet(), world.links.highlights)
        assertFailsWith<LinkNotFound> { world.unhighlight(kael, link.id) }
    }

    @Test
    fun `deleting a holder or a location removes only its links, the object stays`() {
        world.setHolding(needle, elira, "1", null)
        world.setLocatedIn(needle, port, "1", null)
        world.removeEntityLinks(EntityRef(EntityType.NPC, elira))
        assertEquals(emptyList(), world.holdersOfItem(needle))
        assertEquals(1, world.locationsOfItem(needle).size)
        world.removeEntityLinks(EntityRef(EntityType.LOCATION, port))
        assertEquals(emptyList(), world.locationsOfItem(needle))
        assertEquals(emptyList(), world.links.rows)
    }

    @Test
    fun `the section lists both kinds as typed rows with their quantity and unit, and searches them by reading`() {
        world.setHolding(needle, elira, "2.5", "kg")
        world.setHolding(needle, kael, null, null)
        world.setLocatedIn(needle, port, "120", "kg")
        val rows = world.listRelationRows()
        assertEquals(3, rows.size)
        val typed = rows.flatMap { it.typed }
        assertEquals(setOf(TypedRelationKind.HOLDS, TypedRelationKind.LOCATED_IN), typed.map { it.kind }.toSet())
        assertEquals(
            listOf("2.5" to "kg"),
            typed.filter { it.kind == TypedRelationKind.HOLDS && it.source.id == elira }.map { it.quantity to it.unit },
        )
        assertEquals(
            listOf(null to null),
            typed.filter { it.kind == TypedRelationKind.HOLDS && it.source.id == kael }.map { it.quantity to it.unit },
        )
        val held = world.listRelationRows(RelationRowFilter(typedKind = TypedRelationKind.HOLDS))
        assertEquals(2, held.size)
        val texts =
            world.relationDocuments.involving(needle).map {
                "${it.sourceName}|${it.sourceReading}|${it.targetReading}|${it.targetName}"
            }
        assertTrue("Elira|tiene|en manos de|Aguja del Alba" in texts, texts.toString())
        assertTrue("Aguja del Alba|está en|alberga|Puerto Gris" in texts, texts.toString())
    }

    @Test
    fun `the deletion counts of a holder, an object and a location include the holds and the places`() {
        world.setHolding(needle, elira, null, null)
        world.setHolding(needle, kael, null, null)
        world.setLocatedIn(needle, port, null, null)
        val npc = world.linkCounts(EntityRef(EntityType.NPC, elira))
        assertEquals(1, npc.holds)
        assertEquals(0, npc.locatedIn)
        val item = world.linkCounts(EntityRef(EntityType.ITEM, needle))
        assertEquals(2, item.holds)
        assertEquals(1, item.locatedIn)
        assertEquals(1, world.linkCounts(EntityRef(EntityType.LOCATION, port)).locatedIn)
    }
}
