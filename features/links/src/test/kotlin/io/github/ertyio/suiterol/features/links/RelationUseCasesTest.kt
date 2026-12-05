// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.LinkNotFound
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.links.domain.OrganizationInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class RelationUseCasesTest {
    private val world = World()
    private val entities = world.entities

    @Test
    fun `an attitude is one link per NPC and PC and setting it again replaces value and note`() {
        val elira = entities.npc("Elira")
        val kael = entities.pc("Kael")
        val first = world.setAttitude(elira, kael, AttitudeValue.DISTRUSTS, " Le debe dinero ")
        assertEquals("Le debe dinero", first.note)
        val second = world.setAttitude(elira, kael, AttitudeValue.HOSTILE, null)
        assertEquals(first.linkId, second.linkId)
        val link = world.links.rows.single()
        assertEquals(LinkKind.ATTITUDE_TOWARDS, link.kind)
        assertEquals("HOSTILE", link.attitude)
        assertNull(link.note)
    }

    @Test
    fun `a note without a value, an empty value and a long note are refused and nothing is stored`() {
        val elira = entities.npc("Elira")
        val kael = entities.pc("Kael")
        val withoutValue = assertFailsWith<InvalidFields> { world.setAttitude(elira, kael, null, "Una nota") }
        assertEquals(listOf("value" to FieldErrorCode.REQUIRED), withoutValue.errors.map { it.field to it.code })
        val tooLong =
            assertFailsWith<InvalidFields> { world.setAttitude(elira, kael, AttitudeValue.TRUSTS, "x".repeat(501)) }
        assertEquals(listOf("note" to FieldErrorCode.TOO_LONG), tooLong.errors.map { it.field to it.code })
        world.setAttitude(elira, kael, AttitudeValue.TRUSTS, "x".repeat(500))
        assertEquals(1, world.links.rows.size)
    }

    @Test
    fun `an attitude needs an existing NPC and PC`() {
        val elira = entities.npc("Elira")
        val kael = entities.pc("Kael")
        assertFailsWith<EntityNotFound> { world.setAttitude(elira, Uuid.random(), AttitudeValue.TRUSTS, null) }
        assertFailsWith<EntityNotFound> { world.setAttitude(Uuid.random(), kael, AttitudeValue.TRUSTS, null) }
        assertFailsWith<EntityNotFound> { world.setAttitude(kael, elira, AttitudeValue.TRUSTS, null) }
        assertEquals(emptyList(), world.links.rows)
    }

    @Test
    fun `removing an attitude deletes it with its highlights and removing it again is harmless`() {
        val elira = entities.npc("Elira")
        val kael = entities.pc("Kael")
        val attitude = world.setAttitude(elira, kael, AttitudeValue.TRUSTS, "Le salvó la vida")
        world.highlight(kael, attitude.linkId)
        world.removeAttitude(elira, kael)
        world.removeAttitude(elira, kael)
        assertEquals(emptyList(), world.links.rows)
        assertEquals(emptySet(), world.links.highlights)
    }

    @Test
    fun `the attitudes of an NPC list active PCs first and mark the inactive ones`() {
        val elira = entities.npc("Elira")
        val zoe = entities.pc("Zoe")
        val agata = entities.pc("Ágata", inactive = true)
        val bruno = entities.pc("Bruno")
        listOf(zoe, agata, bruno).forEach { world.setAttitude(elira, it, AttitudeValue.NEUTRAL, null) }
        val listed = world.attitudesOfNpc(elira)
        assertEquals(listOf("Bruno", "Zoe", "Ágata"), listed.map { it.pc.name })
        assertEquals(listOf(false, false, true), listed.map { it.pc.inactive })
        assertFailsWith<EntityNotFound> { world.attitudesOfNpc(Uuid.random()) }
    }

    @Test
    fun `the attitudes towards a PC are ordered by NPC name and carry the PC's highlight`() {
        val kael = entities.pc("Kael")
        val lyra = entities.pc("Lyra")
        val marla = entities.npc("Marla")
        val elira = entities.npc("Elira")
        world.setAttitude(marla, kael, AttitudeValue.TRUSTS, null)
        val distrust = world.setAttitude(elira, kael, AttitudeValue.DISTRUSTS, "Le debe dinero")
        world.setAttitude(elira, lyra, AttitudeValue.TRUSTS, null)
        world.highlight(kael, distrust.linkId)
        val listed = world.attitudesTowardsPc(kael)
        assertEquals(listOf("Elira", "Marla"), listed.map { it.npc.name })
        assertEquals(listOf(true, false), listed.map { it.highlighted })
        assertFalse(world.attitudesTowardsPc(lyra).single().highlighted)
    }

    @Test
    fun `adding a member is idempotent, resolves its type and tells it changed once`() {
        val gremio = entities.organization("Gremio de la Marea")
        val elira = entities.npc("Elira")
        val kael = entities.pc("Kael")
        world.addMember(gremio, elira)
        world.addMember(gremio, elira)
        world.addMember(gremio, kael)
        assertEquals(2, world.links.rows.size)
        assertTrue(world.links.rows.all { it.kind == LinkKind.MEMBER_OF && it.target.id == gremio })
        assertEquals(
            listOf(EntityRef(EntityType.NPC, elira), EntityRef(EntityType.PC, kael)),
            world.membership.members,
        )
    }

    @Test
    fun `only an existing NPC or PC can join an existing organization`() {
        val gremio = entities.organization("Gremio de la Marea")
        val port = entities.location("Puerto Gris")
        assertFailsWith<EntityNotFound> { world.addMember(gremio, Uuid.random()) }
        assertFailsWith<EntityNotFound> { world.addMember(gremio, port) }
        assertFailsWith<EntityNotFound> { world.addMember(Uuid.random(), entities.npc("Elira")) }
        assertFailsWith<EntityNotFound> { world.addMember(entities.npc("Brunilda"), entities.npc("Marla")) }
        assertEquals(emptyList(), world.links.rows)
    }

    @Test
    fun `removing a member deletes the link and its highlights, and tells the member only when something changed`() {
        val gremio = entities.organization("Gremio de la Marea")
        val kael = entities.pc("Kael")
        world.addMember(gremio, kael)
        val linkId = world.organizationsOfPc(kael).single().linkId
        world.highlight(kael, linkId)
        world.removeMember(gremio, kael)
        world.removeMember(gremio, kael)
        assertEquals(emptyList(), world.links.rows)
        assertEquals(emptySet(), world.links.highlights)
        val ref = EntityRef(EntityType.PC, kael)
        assertEquals(listOf(ref, ref), world.membership.members)
    }

    @Test
    fun `members are NPCs first, then active PCs, then inactive PCs, each by name`() {
        val gremio = entities.organization("Gremio de la Marea")
        listOf(
            entities.npc("Zoe"),
            entities.pc("Ágata", inactive = true),
            entities.npc("Brunilda"),
            entities.pc("Marta"),
            entities.pc("Kael"),
        ).forEach { world.addMember(gremio, it) }
        val listed = world.members(gremio)
        assertEquals(listOf("Brunilda", "Zoe", "Kael", "Marta", "Ágata"), listed.map { it.member.name })
        assertEquals(listOf(false, false, false, false, true), listed.map { it.member.inactive })
        assertFailsWith<EntityNotFound> { world.members(Uuid.random()) }
    }

    @Test
    fun `the organizations of an NPC and of a PC, the latter with types, description and highlight`() {
        val gremio = entities.organization("Gremio de la Marea")
        val culto = entities.organization("Culto del Abismo")
        world.organizationInfo[culto] = OrganizationInfo(listOf("culto"), "Adoran lo que duerme")
        val elira = entities.npc("Elira")
        val kael = entities.pc("Kael")
        listOf(gremio, culto).forEach {
            world.addMember(it, elira)
            world.addMember(it, kael)
        }
        val ofNpc = world.organizationsOfNpc(elira)
        assertEquals(listOf("Culto del Abismo", "Gremio de la Marea"), ofNpc.map { it.organization.name })
        world.highlight(kael, world.organizationsOfPc(kael).first { it.organization.ref.id == culto }.linkId)
        val ofPc = world.organizationsOfPc(kael)
        assertEquals(listOf("Culto del Abismo", "Gremio de la Marea"), ofPc.map { it.organization.name })
        assertEquals(listOf("culto"), ofPc[0].types)
        assertEquals("Adoran lo que duerme", ofPc[0].description)
        assertEquals(listOf(true, false), ofPc.map { it.highlighted })
        assertEquals(emptyList(), ofPc[1].types)
        assertEquals(listOf("Culto del Abismo", "Gremio de la Marea"), world.memberOrganizations(kael).map { it.name })
        assertEquals(emptyList(), world.memberOrganizations(Uuid.random()))
    }

    @Test
    fun `operating in a location is idempotent and removable`() {
        val gremio = entities.organization("Gremio de la Marea")
        val port = entities.location("Puerto Gris")
        world.addOperatesIn(gremio, port)
        world.addOperatesIn(gremio, port)
        assertEquals(1, world.links.rows.size)
        assertEquals(
            LinkKind.OPERATES_IN,
            world.links.rows
                .single()
                .kind,
        )
        assertFailsWith<EntityNotFound> { world.addOperatesIn(Uuid.random(), port) }
        assertFailsWith<EntityNotFound> { world.addOperatesIn(gremio, Uuid.random()) }
        assertFailsWith<EntityNotFound> { world.addOperatesIn(gremio, entities.npc("Elira")) }
        world.removeOperatesIn(gremio, port)
        world.removeOperatesIn(gremio, port)
        assertEquals(emptyList(), world.links.rows)
    }

    @Test
    fun `the locations of an organization carry their path and a location can include its contained ones`() {
        val gremio = entities.organization("Gremio de la Marea")
        val culto = entities.organization("Culto del Abismo")
        val port = entities.location("Puerto Gris")
        val dock = entities.location("Muelle Viejo", port)
        val warehouse = entities.location("Almacén 3", dock)
        world.addOperatesIn(gremio, port)
        world.addOperatesIn(gremio, warehouse)
        world.addOperatesIn(culto, dock)
        val ofOrganization = world.locationsOfOrganization(gremio)
        assertEquals(listOf("Almacén 3", "Puerto Gris"), ofOrganization.map { it.location.name })
        assertEquals(listOf("Puerto Gris", "Muelle Viejo", "Almacén 3"), ofOrganization[0].path.map { it.name })
        val direct = world.organizationsOfLocation(port, false)
        assertEquals(listOf("Gremio de la Marea"), direct.map { it.organization.name })
        val all = world.organizationsOfLocation(port, true)
        val names = listOf("Culto del Abismo", "Gremio de la Marea", "Gremio de la Marea")
        assertEquals(names, all.map { it.organization.name })
        assertEquals(
            listOf("Muelle Viejo", "", "Muelle Viejo › Almacén 3"),
            all.map { entry -> entry.relativePath.joinToString(" › ") { it.name } },
        )
        assertFailsWith<EntityNotFound> { world.organizationsOfLocation(Uuid.random(), false) }
        assertFailsWith<EntityNotFound> { world.locationsOfOrganization(Uuid.random()) }
    }

    @Test
    fun `a highlight needs a link that has the PC as an end`() {
        val elira = entities.npc("Elira")
        val kael = entities.pc("Kael")
        val lyra = entities.pc("Lyra")
        val attitude = world.setAttitude(elira, lyra, AttitudeValue.TRUSTS, null)
        assertFailsWith<LinkNotFound> { world.highlight(kael, attitude.linkId) }
        assertFailsWith<LinkNotFound> { world.highlight(kael, Uuid.random()) }
        assertFailsWith<EntityNotFound> { world.highlight(Uuid.random(), attitude.linkId) }
        assertFailsWith<LinkNotFound> { world.unhighlight(kael, attitude.linkId) }
        assertEquals(emptySet(), world.links.highlights)
        world.highlight(lyra, attitude.linkId)
        world.highlight(lyra, attitude.linkId)
        assertEquals(setOf(attitude.linkId to lyra), world.links.highlights)
        world.unhighlight(lyra, attitude.linkId)
        world.unhighlight(lyra, attitude.linkId)
        world.unhighlight(lyra, Uuid.random())
        assertEquals(emptySet(), world.links.highlights)
    }

    @Test
    fun `an inactive PC keeps its highlights and its attitude change keeps the link id`() {
        val elira = entities.npc("Elira")
        val kael = entities.pc("Kael", inactive = true)
        val attitude = world.setAttitude(elira, kael, AttitudeValue.TRUSTS, null)
        world.highlight(kael, attitude.linkId)
        world.setAttitude(elira, kael, AttitudeValue.HOSTILE, "Traición")
        assertTrue(world.attitudesTowardsPc(kael).single().highlighted)
    }
}
