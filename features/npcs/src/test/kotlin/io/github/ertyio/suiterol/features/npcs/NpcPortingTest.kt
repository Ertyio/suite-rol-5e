// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortableKind
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.moment
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.features.npcs.application.NpcPorting
import io.github.ertyio.suiterol.features.npcs.domain.NarrativeStatus
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import io.github.ertyio.suiterol.features.npcs.domain.PartyStance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class NpcPortingTest {
    private val repository = FakeRepository()
    private val porting = NpcPorting(repository)
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val created = Instant.parse("2026-01-02T03:04:05Z")

    private fun npc(
        name: String,
        disambiguator: String? = null,
    ) = Npc(Uuid.generateV7(), name, disambiguator, null, null, emptyList(), created, created)

    private fun partOf(npc: Npc): PortablePart =
        PortablePart(
            EntityRef(EntityType.NPC, npc.id),
            mapOf(
                "nombre" to PortableValue.Text(npc.name, line = 3),
                "distintivo" to PortableValue.Text(npc.disambiguator.orEmpty()),
            ),
        )

    @Test
    fun `owns the pnj keys in file order and no other type`() {
        val keys = porting.keys(EntityType.NPC)
        assertEquals(
            listOf(
                "nombre",
                "distintivo",
                "roles",
                "relacion_con_la_party",
                "estado_narrativo",
                "retrato",
                "creado",
                "modificado",
            ),
            keys.map { it.name },
        )
        assertTrue(keys.first { it.name == "nombre" }.required)
        assertEquals(
            listOf("desconocido", "aliado", "acompañante", "ex-acompañante", "enemigo"),
            keys.first { it.name == "relacion_con_la_party" }.choices,
        )
        assertEquals(PortableKind.IMAGE, keys.first { it.name == "retrato" }.kind)
        assertEquals(
            listOf("Descripción", "Motivaciones", "Secreto (solo DM)"),
            porting.sections(EntityType.NPC).sortedBy { it.order }.map { it.heading },
        )
        assertTrue(porting.keys(EntityType.PC).isEmpty())
        assertTrue(porting.sections(EntityType.LOCATION).isEmpty())
    }

    @Test
    fun `exports every key and section of a full NPC in the language of the format`() {
        val portrait = Uuid.generateV7()
        val full =
            Npc(
                Uuid.generateV7(),
                "Elira",
                "la herrera",
                "Forja",
                "Venganza",
                listOf("herrera", "espía"),
                created,
                now,
                PartyStance.FORMER_COMPANION,
                NarrativeStatus.MISSING,
                "Secreto",
                portrait,
            )
        repository.insert(full)
        val part = porting.export().single()
        assertEquals(
            listOf(
                "nombre",
                "distintivo",
                "roles",
                "relacion_con_la_party",
                "estado_narrativo",
                "retrato",
                "creado",
                "modificado",
            ),
            part.header.keys.toList(),
        )
        assertEquals("ex-acompañante", part.header.text("relacion_con_la_party"))
        assertEquals("desaparecido", part.header.text("estado_narrativo"))
        assertEquals(PortableValue.Image(portrait), part.header["retrato"])
        assertEquals(created, part.header.moment("creado"))
        assertEquals(
            listOf(
                PortableText("Descripción", "Forja"),
                PortableText("Motivaciones", "Venganza"),
                PortableText("Secreto (solo DM)", "Secreto"),
            ),
            part.texts,
        )
    }

    @Test
    fun `a name alone exports only its name and times`() {
        repository.insert(npc("Borin"))
        assertEquals(
            listOf("nombre", "creado", "modificado"),
            porting
                .export()
                .single()
                .header.keys
                .toList(),
        )
        assertTrue(
            porting
                .export()
                .single()
                .texts
                .isEmpty(),
        )
    }

    @Test
    fun `importing the exported parts gives the same NPC and the same parts`() {
        val full =
            Npc(
                Uuid.generateV7(),
                "Elira",
                null,
                "Forja",
                null,
                listOf("herrera"),
                created,
                now,
                PartyStance.ALLY,
                NarrativeStatus.DEAD,
                "Secreto",
                Uuid.generateV7(),
            )
        repository.insert(full)
        val exported = porting.export()
        val other = FakeRepository()
        NpcPorting(other).import(exported, now)
        assertEquals(full, other.find(full.id))
        assertEquals(exported, NpcPorting(other).export())
    }

    @Test
    fun `a missing time takes the import time and a missing modification the creation`() {
        val id = Uuid.generateV7()
        val bare = PortablePart(EntityRef(EntityType.NPC, id), mapOf("nombre" to PortableValue.Text(" Borin ")))
        porting.import(listOf(bare), now)
        val npc = repository.find(id)!!
        assertEquals("Borin", npc.name)
        assertEquals(now, npc.createdAt)
        assertEquals(now, npc.updatedAt)
        assertNull(npc.partyStance)
    }

    @Test
    fun `two NPCs with the same name and disambiguator are an error on the second only`() {
        val first = npc("Elira")
        val second = npc("  elira ")
        val problems = porting.check(listOf(partOf(first), partOf(second)), emptySet())
        val later = listOf(first, second).maxBy { it.id.toString() }
        assertEquals(1, problems.size)
        assertEquals(later.id, problems.single().ref.id)
        assertEquals("nombre", problems.single().key)
        assertEquals(3, problems.single().line)
        assertTrue(!problems.single().warning)
    }

    @Test
    fun `the same name with different disambiguators is fine`() {
        val parts = listOf(partOf(npc("Elira", "la herrera")), partOf(npc("Elira", "la bruja")), partOf(npc("Elira")))
        assertTrue(porting.check(parts, emptySet()).isEmpty())
    }

    @Test
    fun `reports a name, a disambiguator and a text that are too long`() {
        val part =
            PortablePart(
                EntityRef(EntityType.NPC, Uuid.generateV7()),
                mapOf(
                    "nombre" to PortableValue.Text("x".repeat(121)),
                    "distintivo" to PortableValue.Text("y".repeat(61)),
                ),
                listOf(PortableText("Descripción", "z".repeat(10_001))),
            )
        assertEquals(3, porting.check(listOf(part), emptySet()).size)
    }

    @Test
    fun `names the NPC after its name and nobody else`() {
        val part = partOf(npc("Elira"))
        assertEquals("Elira", porting.nameOf(part))
        assertNull(porting.nameOf(part.copy(ref = EntityRef(EntityType.PC, part.ref.id))))
    }
}
