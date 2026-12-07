// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.FreeRelationPatch
import io.github.ertyio.suiterol.features.links.application.NewFreeRelation
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.Uuid

/** Spec 010 FR-012: every writer of a free relation or of a typed link reports its pair, and only when it changed. */
class RelationsChangedTest {
    private val world = World()
    private val entities = world.entities
    private val elira = entities.npc("Elira")
    private val varo = entities.npc("Varo")
    private val kael = entities.pc("Kael")
    private val gremio = entities.organization("Gremio")
    private val puerto = entities.location("Puerto")
    private val herrero = entities.characterClass("Herrero")

    private fun npc(id: Uuid) = EntityRef(EntityType.NPC, id)

    private fun pc(id: Uuid) = EntityRef(EntityType.PC, id)

    private fun organization(id: Uuid) = EntityRef(EntityType.ORGANIZATION, id)

    private fun location(id: Uuid) = EntityRef(EntityType.LOCATION, id)

    private fun reported() =
        world.relationsChanged.pairs
            .toList()
            .also { world.relationsChanged.clear() }

    @Test
    fun `adding and removing a frequented location of an NPC report the pair`() {
        world.add(elira, puerto)
        assertEquals(listOf(npc(elira) to location(puerto)), reported())
        world.remove(elira, puerto)
        assertEquals(listOf(npc(elira) to location(puerto)), reported())
    }

    @Test
    fun `adding and removing a known location of a PC report the pair`() {
        world.addPcFrequents(kael, puerto)
        assertEquals(listOf(pc(kael) to location(puerto)), reported())
        world.removePcFrequents(kael, puerto)
        assertEquals(listOf(pc(kael) to location(puerto)), reported())
    }

    @Test
    fun `adding and removing a member report the pair, for an NPC and a PC`() {
        world.addMember(gremio, elira)
        world.addMember(gremio, kael)
        assertEquals(listOf(npc(elira) to organization(gremio), pc(kael) to organization(gremio)), reported())
        world.removeMember(gremio, elira)
        world.removeMember(gremio, kael)
        assertEquals(listOf(npc(elira) to organization(gremio), pc(kael) to organization(gremio)), reported())
    }

    @Test
    fun `adding and removing an operating location report the pair`() {
        world.addOperatesIn(gremio, puerto)
        assertEquals(listOf(organization(gremio) to location(puerto)), reported())
        world.removeOperatesIn(gremio, puerto)
        assertEquals(listOf(organization(gremio) to location(puerto)), reported())
    }

    @Test
    fun `setting a class and unsetting it report the pair`() {
        world.setClass(npc(elira), herrero)
        assertEquals(listOf(npc(elira) to EntityRef(EntityType.CHARACTER_CLASS, herrero)), reported())
        world.unsetClass(npc(elira), herrero)
        assertEquals(listOf(npc(elira) to EntityRef(EntityType.CHARACTER_CLASS, herrero)), reported())
    }

    @Test
    fun `setting an attitude reports the pair when it is new and when it is replaced, removing it reports it too`() {
        world.setAttitude(elira, kael, AttitudeValue.TRUSTS, null)
        world.setAttitude(elira, kael, AttitudeValue.HOSTILE, "Cambió de bando")
        assertEquals(listOf(npc(elira) to pc(kael), npc(elira) to pc(kael)), reported())
        world.removeAttitude(elira, kael)
        assertEquals(listOf(npc(elira) to pc(kael)), reported())
    }

    @Test
    fun `nothing is reported when nothing changed`() {
        world.add(elira, puerto)
        world.addPcFrequents(kael, puerto)
        world.addMember(gremio, elira)
        world.addOperatesIn(gremio, puerto)
        world.setClass(npc(elira), herrero)
        world.setAttitude(elira, kael, AttitudeValue.TRUSTS, null)
        reported()
        world.add(elira, puerto)
        world.addPcFrequents(kael, puerto)
        world.addMember(gremio, elira)
        world.addOperatesIn(gremio, puerto)
        world.setClass(npc(elira), herrero)
        world.remove(varo, puerto)
        world.removePcFrequents(Uuid.random(), puerto)
        world.removeMember(gremio, varo)
        world.removeOperatesIn(Uuid.random(), puerto)
        world.unsetClass(npc(varo), herrero)
        world.removeAttitude(varo, kael)
        assertEquals(emptyList(), reported())
    }

    @Test
    fun `nothing is reported when a write is refused`() {
        assertFailsWith<EntityNotFound> { world.add(elira, Uuid.random()) }
        assertFailsWith<EntityNotFound> { world.addMember(Uuid.random(), elira) }
        assertFailsWith<EntityNotFound> { world.setAttitude(elira, Uuid.random(), AttitudeValue.TRUSTS, null) }
        assertEquals(emptyList(), reported())
    }

    @Test
    fun `creating, editing, inverting and deleting a free relation report its pair`() {
        val relation = world.createFreeRelation(NewFreeRelation(elira, varo, "hermana de", "hermano de")).relation
        assertEquals(listOf(npc(elira) to npc(varo)), reported())
        world.updateFreeRelation(relation.id, FreeRelationPatch(label = "hermana mayor de"))
        assertEquals(listOf(npc(elira) to npc(varo)), reported())
        world.updateFreeRelation(relation.id, FreeRelationPatch(invert = true))
        assertEquals(listOf(npc(varo) to npc(elira)), reported())
        world.deleteFreeRelation(relation.id)
        assertEquals(listOf(npc(varo) to npc(elira)), reported())
    }

    @Test
    fun `a refused free relation reports nothing`() {
        world.createFreeRelation(NewFreeRelation(elira, varo, "hermana de"))
        reported()
        assertFailsWith<EntityNotFound> { world.createFreeRelation(NewFreeRelation(elira, Uuid.random(), "x")) }
        assertEquals(emptyList(), reported())
    }
}
