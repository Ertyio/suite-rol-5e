// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.application.DuplicateRelation
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.FreeRelationNotFound
import io.github.ertyio.suiterol.features.links.application.FreeRelationPatch
import io.github.ertyio.suiterol.features.links.application.NewFreeRelation
import io.github.ertyio.suiterol.features.links.application.NoInverseLabel
import io.github.ertyio.suiterol.features.links.application.SameEntity
import io.github.ertyio.suiterol.features.links.application.UpdateFreeRelation
import io.github.ertyio.suiterol.features.links.domain.FreeRelationFilter
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import io.github.ertyio.suiterol.features.links.domain.SUGGESTED_CATEGORIES
import io.github.ertyio.suiterol.features.links.domain.relationKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

class FreeRelationUseCasesTest {
    private val world = World()
    private val entities = world.entities
    private val elira = entities.npc("Elira")
    private val varo = entities.npc("Varo")
    private val puerto = entities.location("Puerto")
    private val clase = entities.characterClass("Pícaro")
    private val gremio = entities.organization("Gremio")
    private val thorin = entities.pc("Thorin")
    private val pista = entities.information("Pista")

    private fun npc(id: Uuid) = EntityRef(EntityType.NPC, id)

    @Suppress("LongParameterList")
    private fun create(
        source: Uuid = elira,
        target: Uuid = varo,
        label: String = "hermana de",
        inverse: String? = null,
        categories: List<String> = emptyList(),
        validity: RelationValidity = RelationValidity.UNSPECIFIED,
        highlighted: Boolean = false,
    ) = world.createFreeRelation(
        NewFreeRelation(source, target, label, inverse, categories, validity, highlighted = highlighted),
    )

    private fun stored() = world.links.freeRelations.toList()

    // Create

    @Test
    fun `creates a relation with the defaults and the summaries of its ends`() {
        val view = create(inverse = "hermano de")
        val relation = view.relation
        assertEquals(listOf(relation), stored())
        assertEquals(npc(elira), relation.source)
        assertEquals(npc(varo), relation.target)
        assertEquals("hermana de", relation.label)
        assertEquals("hermano de", relation.inverseLabel)
        assertEquals(RelationValidity.UNSPECIFIED, relation.validity)
        assertFalse(relation.draft)
        assertFalse(relation.highlighted)
        assertNull(relation.description)
        assertEquals(FixedClock.now(), relation.updatedAt)
        assertEquals(FixedClock.now(), relation.createdAt)
        assertEquals("Elira", view.source.name)
        assertEquals("Varo", view.target.name)
        assertTrue(world.transactions.runs > 0)
    }

    @Test
    fun `every ordered pair of the six types can be related`() {
        val ids = listOf(elira, puerto, thorin, gremio, pista, clase)
        ids.forEach { from -> ids.filter { it != from }.forEach { to -> create(from, to, "se relaciona con") } }
        assertEquals(30, stored().size)
    }

    @Test
    fun `an entity cannot be related to itself`() {
        assertFailsWith<SameEntity> { create(elira, elira) }
        assertEquals(emptyList(), stored())
        assertEquals(emptyList(), world.relationsChanged.pairs)
    }

    @Test
    fun `an unknown end is not found and nothing is stored`() {
        assertFailsWith<EntityNotFound> { create(elira, Uuid.random()) }
        assertFailsWith<EntityNotFound> { create(Uuid.random(), varo) }
        assertEquals(emptyList(), stored())
    }

    @Test
    fun `the same ends, direction and label ignoring case and accents are a duplicate`() {
        create(label = "Hermána de")
        assertFailsWith<DuplicateRelation> { create(label = "  HERMANA DE ") }
        assertEquals(1, stored().size)
    }

    @Test
    fun `another label or the opposite direction is a different relation`() {
        create()
        create(label = "amiga de")
        create(source = varo, target = elira)
        assertEquals(3, stored().size)
    }

    @Test
    fun `an invalid label or inverse label names every invalid field`() {
        val error =
            assertFailsWith<InvalidFields> {
                create(label = " ", inverse = "a".repeat(81), categories = listOf(""))
            }
        assertEquals(setOf("label", "inverseLabel", "categories"), error.errors.map { it.field }.toSet())
        assertEquals(emptyList(), stored())
    }

    @Test
    fun `a blank inverse label is none and labels are trimmed`() {
        val relation = create(label = "  hermana de ", inverse = "   ").relation
        assertEquals("hermana de", relation.label)
        assertNull(relation.inverseLabel)
    }

    @Test
    fun `categories are deduplicated ignoring case and accents, keeping the first spelling`() {
        val relation = create(categories = listOf("Rivalidad vieja", "rivalidad VIEJA", "Íntima", "íntima")).relation
        assertEquals(listOf("Rivalidad vieja", "íntima"), relation.categories)
    }

    @Test
    fun `a typed category equal to one of the campaign uses its spelling`() {
        create(categories = listOf("Deuda de sangre"))
        val relation = create(label = "debe a", categories = listOf("deuda de SANGRE")).relation
        assertEquals(listOf("Deuda de sangre"), relation.categories)
    }

    @Test
    fun `a typed category equal to a suggested one uses the suggested spelling`() {
        assertEquals(listOf("jerárquica"), create(categories = listOf("JERARQUICA")).relation.categories)
    }

    @Test
    fun `the pair is reported once when a relation is created`() {
        create()
        assertEquals(listOf(npc(elira) to npc(varo)), world.relationsChanged.pairs)
    }

    // Update

    private fun updateWith(
        clock: Clock,
        patch: FreeRelationPatch,
        id: Uuid,
    ) = UpdateFreeRelation(
        world.freeRelations,
        entities,
        world.transactions,
        clock,
        world.relationsChanged,
    )(
        id,
        patch,
    )

    @Test
    fun `an edit changes only the given fields and stores the time of the change`() {
        val relation = create(inverse = "hermano de", categories = listOf("parentesco")).relation
        val later = Instant.parse("2026-02-01T10:00:00Z")
        val clock =
            object : Clock {
                override fun now() = later
            }
        val view =
            updateWith(
                clock,
                FreeRelationPatch(
                    label = "prima de",
                    validity = RelationValidity.PAST,
                    draft = true,
                    highlighted = true,
                ),
                relation.id,
            )
        val edited = view.relation
        assertEquals("prima de", edited.label)
        assertEquals("hermano de", edited.inverseLabel)
        assertEquals(listOf("parentesco"), edited.categories)
        assertEquals(RelationValidity.PAST, edited.validity)
        assertTrue(edited.draft)
        assertTrue(edited.highlighted)
        assertEquals(later, edited.updatedAt)
        assertEquals(relation.createdAt, edited.createdAt)
        assertEquals(listOf(edited), stored())
        assertEquals("Elira", view.source.name)
    }

    @Test
    fun `an empty inverse label or description removes it`() {
        val relation = create(inverse = "hermano de").relation
        world.updateFreeRelation(relation.id, FreeRelationPatch(description = "Crecieron juntos"))
        val cleared =
            world
                .updateFreeRelation(
                    relation.id,
                    FreeRelationPatch(inverseLabel = "", description = " "),
                ).relation
        assertNull(cleared.inverseLabel)
        assertNull(cleared.description)
    }

    @Test
    fun `invert reads the relation from the other end`() {
        val relation = create(inverse = "hermano de").relation
        val inverted = world.updateFreeRelation(relation.id, FreeRelationPatch(invert = true)).relation
        assertEquals(npc(varo), inverted.source)
        assertEquals(npc(elira), inverted.target)
        assertEquals("hermano de", inverted.label)
        assertEquals("hermana de", inverted.inverseLabel)
        assertEquals(relation.id, inverted.id)
    }

    @Test
    fun `invert without an inverse label is refused and changes nothing`() {
        val relation = create().relation
        assertFailsWith<NoInverseLabel> { world.updateFreeRelation(relation.id, FreeRelationPatch(invert = true)) }
        assertEquals(npc(elira), world.getFreeRelation(relation.id).relation.source)
    }

    @Test
    fun `inverting into an existing relation is a duplicate`() {
        val relation = create(inverse = "hermano de").relation
        create(source = varo, target = elira, label = "Hermano DE")
        assertFailsWith<DuplicateRelation> { world.updateFreeRelation(relation.id, FreeRelationPatch(invert = true)) }
        assertEquals(npc(elira), world.getFreeRelation(relation.id).relation.source)
    }

    @Test
    fun `renaming into an existing label is a duplicate but keeping it is not`() {
        val relation = create().relation
        create(label = "amiga de")
        assertFailsWith<DuplicateRelation> {
            world.updateFreeRelation(
                relation.id,
                FreeRelationPatch(label = "AMIGA de"),
            )
        }
        world.updateFreeRelation(relation.id, FreeRelationPatch(label = "HERMANA de"))
    }

    @Test
    fun `an edit reports the pair, also when inverted`() {
        val relation = create(inverse = "hermano de").relation
        world.relationsChanged.clear()
        world.updateFreeRelation(relation.id, FreeRelationPatch(invert = true))
        assertEquals(listOf(npc(varo) to npc(elira)), world.relationsChanged.pairs)
    }

    @Test
    fun `an invalid edit stores nothing and an unknown relation is not found`() {
        val relation = create().relation
        assertFailsWith<InvalidFields> { world.updateFreeRelation(relation.id, FreeRelationPatch(label = " ")) }
        assertEquals("hermana de", stored().single().label)
        assertFailsWith<FreeRelationNotFound> { world.updateFreeRelation(Uuid.random(), FreeRelationPatch()) }
    }

    // Get and delete

    @Test
    fun `reads and deletes a relation, reporting the pair`() {
        val relation = create().relation
        assertEquals(relation, world.getFreeRelation(relation.id).relation)
        world.relationsChanged.clear()
        world.deleteFreeRelation(relation.id)
        assertEquals(emptyList(), stored())
        assertEquals(listOf(npc(elira) to npc(varo)), world.relationsChanged.pairs)
        assertFailsWith<FreeRelationNotFound> { world.getFreeRelation(relation.id) }
        assertFailsWith<FreeRelationNotFound> { world.deleteFreeRelation(relation.id) }
    }

    // List

    @Test
    fun `lists in the order of the spec with one batch read`() {
        val past = create(label = "pasada", validity = RelationValidity.PAST).relation
        val future = create(label = "futura", validity = RelationValidity.FUTURE).relation
        val current = create(label = "vigente", validity = RelationValidity.CURRENT).relation
        val starred = create(label = "destacada", validity = RelationValidity.PAST, highlighted = true).relation
        val before = entities.batchReads
        val listed = world.listFreeRelations()
        assertEquals(before + 1, entities.batchReads)
        assertEquals(listOf(starred.id, current.id, future.id, past.id), listed.map { it.relation.id })
        assertEquals("Elira", listed.first().source.name)
    }

    @Test
    fun `filters by entity in either direction`() {
        create(elira, varo, "a")
        create(varo, puerto, "b")
        create(puerto, thorin, "c")
        assertEquals(
            setOf("a", "b"),
            world
                .listFreeRelations(FreeRelationFilter(entityId = varo))
                .map {
                    it.relation.label
                }.toSet(),
        )
        assertEquals(
            setOf("a", "b"),
            world.listFreeRelations(FreeRelationFilter(otherEntityId = varo)).map { it.relation.label }.toSet(),
        )
    }

    @Test
    fun `two entity filters give the relations between them whatever their order`() {
        create(elira, varo, "a")
        create(varo, elira, "b")
        create(varo, puerto, "c")
        val ab = world.listFreeRelations(FreeRelationFilter(entityId = elira, otherEntityId = varo))
        val ba = world.listFreeRelations(FreeRelationFilter(entityId = varo, otherEntityId = elira))
        assertEquals(setOf("a", "b"), ab.map { it.relation.label }.toSet())
        assertEquals(ab.map { it.relation.id }, ba.map { it.relation.id })
    }

    @Test
    fun `filters by category ignoring case and accents and by validity`() {
        create(label = "a", categories = listOf("Íntima"), validity = RelationValidity.PAST)
        create(label = "b", categories = listOf("amistad"), validity = RelationValidity.PAST)
        create(label = "c", categories = listOf("íntima"), validity = RelationValidity.CURRENT)
        assertEquals(
            setOf("a", "c"),
            world
                .listFreeRelations(
                    FreeRelationFilter(categoryKey = relationKey("INTIMA")),
                ).map { it.relation.label }
                .toSet(),
        )
        assertEquals(
            listOf("a"),
            world
                .listFreeRelations(
                    FreeRelationFilter(categoryKey = relationKey("intima"), validity = RelationValidity.PAST),
                ).map { it.relation.label },
        )
    }

    @Test
    fun `an unknown filtered entity is not found`() {
        assertFailsWith<EntityNotFound> { world.listFreeRelations(FreeRelationFilter(entityId = Uuid.random())) }
        assertFailsWith<EntityNotFound> {
            world.listFreeRelations(FreeRelationFilter(entityId = elira, otherEntityId = Uuid.random()))
        }
    }

    // Suggestions

    @Test
    fun `label suggestions contain the text ignoring case and accents, most used first`() {
        create(elira, varo, "hermana de", "hermano de")
        create(elira, puerto, "hermana de", "hermano de")
        create(elira, thorin, "HERMANO de")
        create(elira, gremio, "amiga de")
        val found = world.labelSuggestions("HERMÁN")
        assertEquals(listOf("hermano de", "hermana de"), found.map { it.text })
        assertEquals(listOf(3, 2), found.map { it.uses })
        assertEquals("hermana de", found.first().pairedWith)
        assertEquals("hermano de", found.last().pairedWith)
        assertEquals(listOf("amiga de"), world.labelSuggestions("amig").map { it.text })
    }

    @Test
    fun `a text used with several inverses is paired with the one used most`() {
        create(elira, varo, "debe a", "acreedor")
        create(elira, puerto, "debe a", "prestamista")
        create(elira, thorin, "debe a", "prestamista")
        assertEquals("prestamista", world.labelSuggestions("debe").single().pairedWith)
    }

    @Test
    fun `label suggestions have at most ten items and none without a match`() {
        (1..12).forEach { create(elira, varo, "etiqueta $it") }
        assertEquals(10, world.labelSuggestions("etiqueta").size)
        assertEquals(10, world.labelSuggestions("").size)
        assertEquals(emptyList(), world.labelSuggestions("zzz"))
    }

    @Test
    fun `category suggestions are the twelve, then the campaign others alphabetically`() {
        create(label = "a", categories = listOf("Zoología", "parentesco", "Alianza", "ZOOLOGIA2"))
        val suggestions = world.categorySuggestions()
        assertEquals(SUGGESTED_CATEGORIES, suggestions.take(12))
        assertEquals(listOf("Alianza", "Zoología", "ZOOLOGIA2"), suggestions.drop(12))
    }

    @Test
    fun `an unused campaign gets just the twelve categories`() {
        assertEquals(SUGGESTED_CATEGORIES, world.categorySuggestions())
    }

    // Relations by key (search results)

    @Test
    fun `the relation behind a key is found with its ends, and an unknown key is absent`() {
        val relation = create(elira, varo, "hermana de", "hermano de").relation
        val found = world.relationsByKey(listOf(relation.id.toString(), Uuid.random().toString(), "inside:nope"))
        assertEquals(setOf(relation.id.toString()), found.keys)
        val row = found.getValue(relation.id.toString())
        assertEquals(relation, row.relation)
        assertEquals(npc(elira), row.source.ref)
        assertEquals(npc(varo), row.target.ref)
    }

    @Test
    fun `the relation behind a key carries the typed link of its pair whatever the stored direction`() {
        world.addMember(gremio, elira)
        val relation = create(gremio, elira, "tiene como maestra a").relation
        val row = world.relationsByKey(listOf(relation.id.toString())).getValue(relation.id.toString())
        assertEquals(listOf("MEMBER_OF"), row.typed.map { it.kind.name })
    }

    // Deletion of an entity

    @Test
    fun `counts the free relations of an entity in both directions`() {
        create(elira, varo, "a")
        create(thorin, elira, "b")
        create(varo, puerto, "c")
        assertEquals(2, world.linkCounts(npc(elira)).freeRelations)
        assertEquals(1, world.linkCounts(EntityRef(EntityType.PC, thorin)).freeRelations)
        assertEquals(2, world.linkCounts(npc(varo)).freeRelations)
    }

    @Test
    fun `deleting an entity deletes its free relations and reports it as removed`() {
        create(elira, varo, "a")
        create(thorin, elira, "b")
        create(varo, puerto, "c")
        world.removeEntityLinks(npc(elira))
        assertEquals(listOf("c"), stored().map { it.label })
        assertEquals(listOf(elira), world.relationsRemoved.ids)
        assertTrue(world.links.involving(elira).none { it.kind == LinkKind.FREE_RELATION })
    }

    @Test
    fun `the link repository does not store free relations`() {
        val relation = create().relation
        assertFailsWith<IllegalArgumentException> {
            world.links.insertIfAbsent(
                Link(
                    relation.id,
                    LinkKind.FREE_RELATION,
                    relation.source,
                    relation.target,
                    FixedClock.now(),
                ),
            )
        }
    }

    @Test
    fun `counts the distinct relations that start or end at some entities`() {
        create(source = elira, target = varo)
        create(source = varo, target = elira, label = "debe dinero a")
        create(source = gremio, target = elira, label = "vigila a")
        create(source = puerto, target = thorin, label = "vio nacer a")
        assertEquals(3, world.countFreeRelations(listOf(elira)))
        assertEquals(2, world.countFreeRelations(listOf(varo)))
        assertEquals(3, world.countFreeRelations(listOf(elira, varo)))
        assertEquals(4, world.countFreeRelations(listOf(elira, puerto)))
        assertEquals(0, world.countFreeRelations(listOf(pista)))
        assertEquals(0, world.countFreeRelations(emptyList()))
    }
}
