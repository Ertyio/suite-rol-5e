// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.NewFreeRelation
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.RelationClass
import io.github.ertyio.suiterol.features.links.domain.RelationRow
import io.github.ertyio.suiterol.features.links.domain.RelationRowFilter
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import io.github.ertyio.suiterol.features.links.domain.TypedRelationKind
import io.github.ertyio.suiterol.features.links.domain.relationKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class ListRelationRowsTest {
    private val world = World()
    private val entities = world.entities
    private val elira = entities.npc("Elira")
    private val varo = entities.npc("Varo")
    private val kael = entities.pc("Kael")
    private val gremio = entities.organization("Gremio")
    private val puerto = entities.location("Puerto")
    private val herrero = entities.characterClass("Herrero")
    private val forjador = entities.characterClass("Forjador de ecos")

    @Suppress("LongParameterList")
    private fun free(
        source: Uuid,
        target: Uuid,
        label: String = "hermano de",
        inverse: String? = "hermana de",
        categories: List<String> = emptyList(),
        validity: RelationValidity = RelationValidity.UNSPECIFIED,
        highlighted: Boolean = false,
    ) = world
        .createFreeRelation(
            NewFreeRelation(source, target, label, inverse, categories, validity, highlighted = highlighted),
        ).relation

    private fun rows(filter: RelationRowFilter = RelationRowFilter()) = world.listRelationRows(filter)

    private fun RelationRow.describe() =
        "${source.name}|${relation?.label}|${target.name}|${typed.joinToString(",") { it.kind.name }}"

    private fun setCreatedAt(
        kind: LinkKind,
        at: Instant,
    ) = world.links.rows.replaceAll { if (it.kind == kind) it.copy(createdAt = at) else it }

    @Test
    fun `every typed kind is listed with its own row, dentro de included`() {
        val inn = entities.location("Posada", parent = puerto)
        world.addMember(gremio, elira)
        world.add(elira, puerto)
        world.addPcFrequents(kael, puerto)
        world.addOperatesIn(gremio, puerto)
        world.setAttitude(elira, kael, AttitudeValue.TRUSTS, "Le debe un favor")
        world.setClass(EntityRef(EntityType.NPC, elira), herrero)
        world.addSpecialization(forjador, herrero)
        val listed = rows()
        assertEquals(
            setOf(
                TypedRelationKind.MEMBER_OF,
                TypedRelationKind.FREQUENTS,
                TypedRelationKind.KNOWS,
                TypedRelationKind.OPERATES_IN,
                TypedRelationKind.INSIDE,
                TypedRelationKind.ATTITUDE_TOWARDS,
                TypedRelationKind.ROLE,
                TypedRelationKind.SPECIALIZES,
            ),
            listed.flatMap { it.typed }.map { it.kind }.toSet(),
        )
        assertEquals(8, listed.size)
        assertEquals(setOf(null), listed.map { it.relation }.toSet())
        assertEquals(listOf(1), listed.map { it.typed.size }.distinct())
        val inside = listed.single { it.typed.single().kind == TypedRelationKind.INSIDE }
        assertEquals("Posada", inside.source.name)
        assertEquals("Puerto", inside.target.name)
        assertEquals("inside:$inn", inside.typed.single().key)
        assertNull(inside.typed.single().linkId)
        val attitude = listed.single { it.typed.single().kind == TypedRelationKind.ATTITUDE_TOWARDS }.typed.single()
        assertEquals(AttitudeValue.TRUSTS, attitude.attitude)
        assertEquals("Le debe un favor", attitude.note)
        assertEquals(
            world.links.rows
                .single { it.kind == LinkKind.ATTITUDE_TOWARDS }
                .id,
            attitude.linkId,
        )
    }

    @Test
    fun `a specialization is a typed row between two classes, found by kind and by either class`() {
        world.addSpecialization(forjador, herrero)
        world.setClass(EntityRef(EntityType.NPC, elira), herrero)
        val specialization = rows(RelationRowFilter(typedKind = TypedRelationKind.SPECIALIZES))
        assertEquals(listOf("Forjador de ecos|null|Herrero|SPECIALIZES"), specialization.map { it.describe() })
        assertEquals(
            listOf("Forjador de ecos|null|Herrero|SPECIALIZES"),
            rows(RelationRowFilter(entityId = forjador)).map { it.describe() },
        )
        assertEquals(
            setOf("Forjador de ecos|null|Herrero|SPECIALIZES", "Elira|null|Herrero|ROLE"),
            rows(RelationRowFilter(entityId = herrero)).map { it.describe() }.toSet(),
        )
        assertEquals(emptyList(), rows(RelationRowFilter(typedKind = TypedRelationKind.ROLE, entityId = forjador)))
    }

    @Test
    fun `mentions and about links are not listed`() {
        val item = entities.information("Pista")
        world.addAbout(item, elira)
        world.links.rows +=
            Link(
                Uuid.generateV7(),
                LinkKind.MENTION,
                EntityRef(EntityType.NPC, elira),
                EntityRef(EntityType.LOCATION, puerto),
                FixedClock.now(),
                field = MentionField.DESCRIPTION,
            )
        assertEquals(emptyList(), rows())
    }

    @Test
    fun `a typed link is a chip on each free row of its pair, with no row of its own`() {
        world.addMember(gremio, elira)
        free(elira, gremio, "aliada de", null)
        free(elira, gremio, "deudora de", null)
        val listed = rows()
        assertEquals(2, listed.size)
        assertEquals(setOf("aliada de", "deudora de"), listed.map { it.relation?.label }.toSet())
        listed.forEach { assertEquals(listOf(TypedRelationKind.MEMBER_OF), it.typed.map { chip -> chip.kind }) }
    }

    @Test
    fun `a free relation stored the other way round carries the typed link and the pair has no row of its own`() {
        world.addMember(gremio, elira)
        free(gremio, elira, "tiene como maestra a", null)
        free(elira, gremio, "espía de", null)
        val listed = rows()
        assertEquals(
            setOf("Gremio|tiene como maestra a|Elira|MEMBER_OF", "Elira|espía de|Gremio|MEMBER_OF"),
            listed.map { it.describe() }.toSet(),
        )
        assertEquals(2, listed.size)
    }

    @Test
    fun `a typed link has its own row only when the pair has no free relation in either direction`() {
        world.addMember(gremio, elira)
        world.addMember(gremio, varo)
        free(gremio, varo, "tiene como aprendiz a", null)
        assertEquals(
            setOf("Gremio|tiene como aprendiz a|Varo|MEMBER_OF", "Elira|null|Gremio|MEMBER_OF"),
            rows().map { it.describe() }.toSet(),
        )
        assertEquals(
            listOf("Gremio|tiene como aprendiz a|Varo|MEMBER_OF"),
            rows(RelationRowFilter(entityId = varo)).map { it.describe() },
        )
    }

    @Test
    fun `dentro de is a chip on the free rows of its pair in either direction`() {
        val inn = entities.location("Posada", parent = puerto)
        free(puerto, inn, "alberga a", null)
        assertEquals(
            listOf("Puerto|alberga a|Posada|INSIDE"),
            rows().map { it.describe() },
        )
    }

    @Test
    fun `the entity filters give both ends and the other end filter keeps either direction`() {
        world.addMember(gremio, elira)
        world.addMember(gremio, varo)
        free(gremio, elira, "tiene como maestra a", null)
        assertEquals(1, rows(RelationRowFilter(entityId = elira)).size)
        assertEquals(1, rows(RelationRowFilter(entityId = gremio, otherEntityId = elira)).size)
        assertEquals(1, rows(RelationRowFilter(entityId = elira, otherEntityId = gremio)).size)
        assertEquals(1, rows(RelationRowFilter(otherEntityId = elira)).size)
        assertEquals(emptyList(), rows(RelationRowFilter(entityId = elira, otherEntityId = varo)))
        assertEquals(2, rows().size)
    }

    @Test
    fun `an unknown entity is not found`() {
        assertFailsWith<EntityNotFound> { rows(RelationRowFilter(entityId = Uuid.random())) }
        assertFailsWith<EntityNotFound> { rows(RelationRowFilter(entityId = elira, otherEntityId = Uuid.random())) }
        assertFailsWith<EntityNotFound> { rows(RelationRowFilter(otherEntityId = Uuid.random())) }
    }

    @Test
    fun `a category keeps the free rows of that category with their chips and drops typed-only rows`() {
        world.addMember(gremio, elira)
        world.add(elira, puerto)
        free(elira, gremio, "aliada de", null, categories = listOf("política"))
        free(elira, varo, "hermana de", null, categories = listOf("parentesco"))
        val listed = rows(RelationRowFilter(categoryKey = relationKey("Política")))
        assertEquals(listOf("Elira|aliada de|Gremio|MEMBER_OF"), listed.map { it.describe() })
    }

    @Test
    fun `a typed kind lists only the links of that kind, each in its own row, even beside a free relation`() {
        world.addMember(gremio, elira)
        world.addMember(gremio, varo)
        world.add(elira, puerto)
        free(elira, gremio, "aliada de", null)
        val listed = rows(RelationRowFilter(typedKind = TypedRelationKind.MEMBER_OF))
        assertEquals(
            setOf("Elira|null|Gremio|MEMBER_OF", "Varo|null|Gremio|MEMBER_OF"),
            listed.map { it.describe() }.toSet(),
        )
        assertEquals(2, listed.size)
        assertEquals(
            listOf("Elira|null|Puerto|FREQUENTS"),
            rows(RelationRowFilter(typedKind = TypedRelationKind.FREQUENTS)).map { it.describe() },
        )
        assertEquals(emptyList(), rows(RelationRowFilter(typedKind = TypedRelationKind.KNOWS)))
    }

    @Test
    fun `the typed kind inside reads the hierarchy and honours the entity filter`() {
        val inn = entities.location("Posada", parent = puerto)
        entities.location("Faro")
        val listed = rows(RelationRowFilter(typedKind = TypedRelationKind.INSIDE, entityId = puerto))
        assertEquals(listOf("Posada|null|Puerto|INSIDE"), listed.map { it.describe() })
        assertEquals(listOf("inside:$inn"), listed.map { it.typed.single().key })
        assertEquals(emptyList(), rows(RelationRowFilter(typedKind = TypedRelationKind.INSIDE, entityId = varo)))
    }

    @Test
    fun `the class filter keeps only free rows without chips or only typed links each in its own row`() {
        world.addMember(gremio, elira)
        free(elira, gremio, "aliada de", null)
        free(elira, varo, "hermana de", null)
        val onlyFree = rows(RelationRowFilter(kind = RelationClass.FREE))
        assertEquals(setOf("Elira|aliada de|Gremio|", "Elira|hermana de|Varo|"), onlyFree.map { it.describe() }.toSet())
        assertEquals(
            listOf("Elira|null|Gremio|MEMBER_OF"),
            rows(RelationRowFilter(kind = RelationClass.TYPED)).map {
                it.describe()
            },
        )
        assertEquals(2, rows(RelationRowFilter(kind = RelationClass.ALL)).size)
    }

    @Test
    fun `contradictory filters give an empty list and not an error`() {
        world.addMember(gremio, elira)
        free(elira, gremio, "aliada de", null, categories = listOf("política"))
        assertEquals(
            emptyList(),
            rows(RelationRowFilter(kind = RelationClass.FREE, typedKind = TypedRelationKind.MEMBER_OF)),
        )
        assertEquals(
            emptyList(),
            rows(RelationRowFilter(kind = RelationClass.TYPED, categoryKey = relationKey("política"))),
        )
        assertEquals(
            emptyList(),
            rows(RelationRowFilter(kind = RelationClass.TYPED, validity = RelationValidity.PAST)),
        )
        assertEquals(
            emptyList(),
            rows(RelationRowFilter(typedKind = TypedRelationKind.MEMBER_OF, categoryKey = relationKey("política"))),
        )
    }

    @Test
    fun `typed-only rows count as unspecified for the validity filter`() {
        world.addMember(gremio, elira)
        free(elira, varo, "hermana de", null, validity = RelationValidity.PAST)
        free(elira, kael, "conoce a", null, validity = RelationValidity.CURRENT)
        assertEquals(
            listOf("Elira|null|Gremio|MEMBER_OF"),
            rows(RelationRowFilter(validity = RelationValidity.UNSPECIFIED)).map { it.describe() },
        )
        assertEquals(
            listOf("Elira|conoce a|Kael|"),
            rows(RelationRowFilter(validity = RelationValidity.CURRENT)).map { it.describe() },
        )
    }

    @Test
    fun `a typed link keeps its chip when its free relation is filtered by validity and has no row of its own`() {
        world.addMember(gremio, elira)
        free(elira, gremio, "aliada de", null, validity = RelationValidity.PAST)
        assertEquals(emptyList(), rows(RelationRowFilter(validity = RelationValidity.UNSPECIFIED)))
        assertEquals(
            listOf("Elira|aliada de|Gremio|MEMBER_OF"),
            rows(RelationRowFilter(validity = RelationValidity.PAST)).map { it.describe() },
        )
    }

    @Test
    fun `the order puts highlighted first, then unspecified, future and past, typed-only rows as unspecified`() {
        val later = Instant.parse("2026-03-01T10:00:00Z")
        val earlier = Instant.parse("2025-03-01T10:00:00Z")
        free(elira, varo, "pasada de", null, validity = RelationValidity.PAST)
        free(elira, kael, "futura de", null, validity = RelationValidity.FUTURE)
        free(varo, kael, "destacada de", null, highlighted = true, validity = RelationValidity.PAST)
        world.addMember(gremio, elira)
        world.add(varo, puerto)
        setCreatedAt(LinkKind.MEMBER_OF, earlier)
        setCreatedAt(LinkKind.FREQUENTS, later)
        assertEquals(
            listOf("destacada de", "Varo|null|Puerto", "Elira|null|Gremio", "futura de", "pasada de"),
            rows().map { row -> row.relation?.label ?: "${row.source.name}|null|${row.target.name}" },
        )
    }

    @Test
    fun `dentro de is dated by the last change of the child location`() {
        val inn = entities.location("Posada", parent = puerto)
        val cellar = entities.location("Bodega", parent = puerto)
        entities.touch(EntityRef(EntityType.LOCATION, inn), Instant.parse("2026-01-01T10:00:00Z"))
        entities.touch(EntityRef(EntityType.LOCATION, cellar), Instant.parse("2026-02-01T10:00:00Z"))
        val listed = rows()
        assertEquals(listOf("Bodega", "Posada"), listed.map { it.source.name })
        assertEquals(
            Instant.parse("2026-02-01T10:00:00Z"),
            listed
                .first()
                .typed
                .single()
                .changedAt,
        )
    }

    @Test
    fun `one batch read of names serves the whole list`() {
        world.addMember(gremio, elira)
        world.add(elira, puerto)
        free(elira, varo)
        entities.batchReads = 0
        rows()
        assertEquals(1, entities.batchReads)
    }

    @Test
    fun `a row whose end no longer exists is left out`() {
        world.addMember(gremio, elira)
        entities.forget(EntityRef(EntityType.ORGANIZATION, gremio))
        assertEquals(emptyList(), rows())
    }
}
