// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.flag
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.features.playercharacters.application.PcPorting
import io.github.ertyio.suiterol.features.playercharacters.application.PcRepository
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class PortingPcStore : PcRepository {
    val rows = linkedMapOf<Uuid, PlayerCharacter>()

    override fun insert(pc: PlayerCharacter) {
        rows[pc.id] = pc
    }

    override fun setPortrait(
        id: Uuid,
        imageId: Uuid?,
    ) {
        rows[id] = rows.getValue(id).copy(portraitImageId = imageId)
    }

    override fun all(): List<PlayerCharacter> = rows.values.toList()

    override fun update(pc: PlayerCharacter) = error("unused")

    override fun find(id: Uuid): PlayerCharacter? = rows[id]

    override fun findByNameKey(key: NameKey): List<PlayerCharacter> = error("unused")

    override fun allRoles(): List<String> = error("unused")

    override fun delete(id: Uuid) = error("unused")

    override fun clearPortrait(imageId: Uuid) = error("unused")

    override fun withPortrait(): List<PlayerCharacter> = error("unused")

    override fun count(): Int = rows.size
}

class PcPortingTest {
    private val store = PortingPcStore()
    private val porting = PcPorting(store)
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val created = Instant.parse("2026-01-02T03:04:05Z")

    private fun pc(
        name: String,
        active: Boolean = true,
    ) = PlayerCharacter(Uuid.generateV7(), name, null, null, null, null, active, created, created)

    private fun part(
        name: String,
        id: Uuid = Uuid.generateV7(),
    ) = PortablePart(EntityRef(EntityType.PC, id), mapOf("nombre" to PortableValue.Text(name, line = 2)))

    @Test
    fun `owns the pj keys and the sections Descripción corta and Vínculos`() {
        assertEquals(
            listOf("nombre", "distintivo", "jugador", "activo", "roles", "retrato", "creado", "modificado"),
            porting.keys(EntityType.PC).map { it.name },
        )
        assertEquals(
            listOf("Descripción corta", "Vínculos"),
            porting.sections(EntityType.PC).sortedBy { it.order }.map { it.heading },
        )
        assertTrue(porting.keys(EntityType.NPC).isEmpty())
    }

    @Test
    fun `activo is always written, also when false`() {
        store.insert(pc("Lyra", active = false))
        store.insert(pc("Tarn"))
        val parts = porting.export()
        assertEquals(listOf(false, true).toSet(), parts.map { it.header.flag("activo") }.toSet())
    }

    @Test
    fun `exports and imports every key and section`() {
        val full =
            PlayerCharacter(
                Uuid.generateV7(),
                "Lyra",
                "la exploradora",
                "Marta",
                "Corta",
                "Vínculos de Lyra",
                false,
                created,
                now,
                listOf("mercenaria"),
                Uuid.generateV7(),
            )
        store.insert(full)
        val exported = porting.export()
        val texts = listOf(PortableText("Descripción corta", "Corta"), PortableText("Vínculos", "Vínculos de Lyra"))
        assertEquals(texts, exported.single().texts)
        val other = PortingPcStore()
        PcPorting(other).import(exported, now)
        assertEquals(full, other.find(full.id))
        assertEquals(exported, PcPorting(other).export())
    }

    @Test
    fun `a PC without activo is active and a missing time takes the import time`() {
        val id = Uuid.generateV7()
        porting.import(listOf(part("Lyra", id = id)), now)
        val imported = store.find(id)!!
        assertTrue(imported.active)
        assertEquals(now, imported.createdAt)
    }

    @Test
    fun `repeated name and disambiguator and too long names are errors`() {
        val problems = porting.check(listOf(part("Lyra"), part("LYRA"), part("x".repeat(121))), emptySet())
        assertEquals(2, problems.size)
        assertTrue(problems.all { it.key == "nombre" && it.line == 2 })
    }

    @Test
    fun `names only PCs`() {
        val part = part("Lyra")
        assertEquals("Lyra", porting.nameOf(part))
        assertNull(porting.nameOf(part.copy(ref = EntityRef(EntityType.NPC, part.ref.id))))
        assertEquals("Lyra", part.header.text("nombre"))
    }
}
