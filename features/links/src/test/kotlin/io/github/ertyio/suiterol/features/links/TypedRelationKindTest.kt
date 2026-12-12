// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.TypedRelationKind
import io.github.ertyio.suiterol.features.links.domain.toTypedRelation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class TypedRelationKindTest {
    @Test
    fun `the readings are those of the spec table, from the source and from the target`() {
        val table =
            mapOf(
                TypedRelationKind.MEMBER_OF to ("miembro de" to "tiene como miembro"),
                TypedRelationKind.FREQUENTS to ("frecuenta" to "es frecuentada por"),
                TypedRelationKind.KNOWS to ("conoce" to "es conocida por"),
                TypedRelationKind.OPERATES_IN to ("opera en" to "tiene operando a"),
                TypedRelationKind.INSIDE to ("dentro de" to "contiene"),
                TypedRelationKind.ATTITUDE_TOWARDS to ("actitud hacia" to "actitud de"),
                TypedRelationKind.ROLE to ("tiene el rol" to "es rol de"),
                TypedRelationKind.SPECIALIZES to ("es especialización de" to "tiene como especialización"),
                TypedRelationKind.HOLDS to ("tiene" to "en manos de"),
                TypedRelationKind.LOCATED_IN to ("está en" to "alberga"),
            )
        assertEquals(TypedRelationKind.entries.toSet(), table.keys)
        table.forEach { (kind, readings) ->
            assertEquals(readings.first, kind.reading(fromSource = true), kind.name)
            assertEquals(readings.second, kind.reading(fromSource = false), kind.name)
        }
    }

    @Test
    fun `each kind admits the types of the spec table in that direction only`() {
        fun admits(
            kind: TypedRelationKind,
            source: EntityType,
            target: EntityType,
        ) = kind.admits(source, target)
        assertTrue(admits(TypedRelationKind.MEMBER_OF, EntityType.NPC, EntityType.ORGANIZATION))
        assertTrue(admits(TypedRelationKind.MEMBER_OF, EntityType.PC, EntityType.ORGANIZATION))
        assertFalse(admits(TypedRelationKind.MEMBER_OF, EntityType.ORGANIZATION, EntityType.NPC))
        assertTrue(admits(TypedRelationKind.FREQUENTS, EntityType.NPC, EntityType.LOCATION))
        assertFalse(admits(TypedRelationKind.FREQUENTS, EntityType.PC, EntityType.LOCATION))
        assertTrue(admits(TypedRelationKind.KNOWS, EntityType.PC, EntityType.LOCATION))
        assertFalse(admits(TypedRelationKind.KNOWS, EntityType.NPC, EntityType.LOCATION))
        assertTrue(admits(TypedRelationKind.OPERATES_IN, EntityType.ORGANIZATION, EntityType.LOCATION))
        assertTrue(admits(TypedRelationKind.INSIDE, EntityType.LOCATION, EntityType.LOCATION))
        assertTrue(admits(TypedRelationKind.ATTITUDE_TOWARDS, EntityType.NPC, EntityType.PC))
        assertFalse(admits(TypedRelationKind.ATTITUDE_TOWARDS, EntityType.PC, EntityType.NPC))
        assertTrue(admits(TypedRelationKind.ROLE, EntityType.NPC, EntityType.CHARACTER_CLASS))
        assertTrue(admits(TypedRelationKind.ROLE, EntityType.PC, EntityType.CHARACTER_CLASS))
        assertFalse(admits(TypedRelationKind.ROLE, EntityType.ORGANIZATION, EntityType.CHARACTER_CLASS))
        assertTrue(admits(TypedRelationKind.SPECIALIZES, EntityType.CHARACTER_CLASS, EntityType.CHARACTER_CLASS))
        assertFalse(admits(TypedRelationKind.SPECIALIZES, EntityType.NPC, EntityType.CHARACTER_CLASS))
        assertFalse(admits(TypedRelationKind.SPECIALIZES, EntityType.CHARACTER_CLASS, EntityType.WORLD_CONCEPT))
    }

    @Test
    fun `at most one kind fits a pair of types in one direction`() {
        for (source in EntityType.entries) {
            for (target in EntityType.entries) {
                assertTrue(TypedRelationKind.entries.count { it.admits(source, target) } <= 1, "$source -> $target")
            }
        }
    }

    private fun link(
        kind: LinkKind,
        source: EntityType,
        target: EntityType,
    ) = Link(
        Uuid.generateV7(),
        kind,
        EntityRef(source, Uuid.generateV7()),
        EntityRef(target, Uuid.generateV7()),
        FixedClock.now(),
    )

    @Test
    fun `the frequents link is frequents from an NPC and knows from a PC, and the other stored kinds map one to one`() {
        fun kindOf(link: Link) = TypedRelationKind.of(link)
        assertEquals(TypedRelationKind.FREQUENTS, kindOf(link(LinkKind.FREQUENTS, EntityType.NPC, EntityType.LOCATION)))
        assertEquals(TypedRelationKind.KNOWS, kindOf(link(LinkKind.FREQUENTS, EntityType.PC, EntityType.LOCATION)))
        assertEquals(
            TypedRelationKind.MEMBER_OF,
            kindOf(link(LinkKind.MEMBER_OF, EntityType.NPC, EntityType.ORGANIZATION)),
        )
        assertEquals(
            TypedRelationKind.OPERATES_IN,
            kindOf(link(LinkKind.OPERATES_IN, EntityType.ORGANIZATION, EntityType.LOCATION)),
        )
        assertEquals(
            TypedRelationKind.ATTITUDE_TOWARDS,
            kindOf(link(LinkKind.ATTITUDE_TOWARDS, EntityType.NPC, EntityType.PC)),
        )
        assertEquals(
            TypedRelationKind.ROLE,
            kindOf(link(LinkKind.HAS_CLASS, EntityType.PC, EntityType.CHARACTER_CLASS)),
        )
        assertEquals(
            TypedRelationKind.SPECIALIZES,
            kindOf(link(LinkKind.SPECIALIZES, EntityType.CHARACTER_CLASS, EntityType.CHARACTER_CLASS)),
        )
    }

    @Test
    fun `mentions, about links and free relations are not typed relations`() {
        assertNull(link(LinkKind.MENTION, EntityType.NPC, EntityType.LOCATION).toTypedRelation())
        assertNull(link(LinkKind.ABOUT, EntityType.INFORMATION, EntityType.NPC).toTypedRelation())
        assertNull(link(LinkKind.FREE_RELATION, EntityType.NPC, EntityType.PC).toTypedRelation())
        assertEquals(
            setOf(
                LinkKind.FREQUENTS,
                LinkKind.MEMBER_OF,
                LinkKind.OPERATES_IN,
                LinkKind.ATTITUDE_TOWARDS,
                LinkKind.HAS_CLASS,
                LinkKind.SPECIALIZES,
                LinkKind.HOLDS,
                LinkKind.LOCATED_IN,
            ),
            TypedRelationKind.storedLinkKinds,
        )
    }

    @Test
    fun `a stored link keeps its id as the key and an attitude carries its value and note`() {
        val stored =
            link(
                LinkKind.ATTITUDE_TOWARDS,
                EntityType.NPC,
                EntityType.PC,
            ).copy(attitude = "TRUSTS", note = "Le debe un favor")
        val relation = checkNotNull(stored.toTypedRelation())
        assertEquals(stored.id.toString(), relation.key)
        assertEquals(stored.id, relation.linkId)
        assertEquals("TRUSTS", relation.attitude?.name)
        assertEquals("Le debe un favor", relation.note)
        val member = checkNotNull(link(LinkKind.MEMBER_OF, EntityType.NPC, EntityType.ORGANIZATION).toTypedRelation())
        assertNull(member.attitude)
        assertNull(member.note)
    }
}
