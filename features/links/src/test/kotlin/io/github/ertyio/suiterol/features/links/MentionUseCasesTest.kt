// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.FindEntity
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.MentionTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class MentionUseCasesTest {
    private val world = World()
    private val entities = world.entities
    private val elira = entities.npc("Elira")
    private val puerto = entities.location("Puerto")
    private val gremio = entities.organization("Gremio")
    private val source = EntityRef(EntityType.NPC, entities.npc("Bran"))

    private fun ref(
        type: EntityType,
        id: Uuid,
    ) = EntityRef(type, id)

    private fun token(
        name: String,
        id: Uuid,
    ) = MentionTokens.render(name, id)

    private fun mentions(field: MentionField = MentionField.DESCRIPTION) =
        world.links.rows.filter { it.kind == LinkKind.MENTION && it.source == source && it.field == field }

    // SyncMentions

    @Test
    fun `saving a text stores one link per mentioned entity and field, in order of appearance`() {
        val text = "${token("Elira", elira)} va a ${token("Puerto", puerto)} con ${token("Elira", elira)}"
        assertEquals(text, world.sync(source, MentionField.DESCRIPTION, text))
        assertEquals(listOf(elira, puerto), mentions().map { it.target.id })
        assertEquals(listOf(EntityType.NPC, EntityType.LOCATION), mentions().map { it.target.type })
        assertTrue(world.transactions.runs > 0)
    }

    @Test
    fun `a token gets the current name of its entity`() {
        val result = world.sync(source, MentionField.DESCRIPTION, "ve a ${token("Elyra vieja", elira)}")
        assertEquals("ve a ${token("Elira", elira)}", result)
    }

    @Test
    fun `an own-text token keeps its text on save and still links the entity`() {
        val own = MentionTokens.render("la sacerdotisa", elira, ownText = true)
        val text = "ve a $own y a ${token("Vieja", elira)}"
        assertEquals("ve a $own y a ${token("Elira", elira)}", world.sync(source, MentionField.DESCRIPTION, text))
        assertEquals(listOf(elira), mentions().map { it.target.id })
    }

    @Test
    fun `an own-text token of a missing entity becomes its text as plain text`() {
        val absent = Uuid.random()
        val text = MentionTokens.render("el faro", absent, ownText = true)
        assertEquals("el faro", world.sync(source, MentionField.DESCRIPTION, text))
        assertTrue(mentions().isEmpty())
    }

    @Test
    fun `a token whose entity is missing becomes its stored name as plain text and stores no link`() {
        val result = world.sync(source, MentionField.SECRET, "ve a ${token("Fantasma", Uuid.random())}")
        assertEquals("ve a Fantasma", result)
        assertEquals(emptyList(), mentions(MentionField.SECRET))
    }

    @Test
    fun `a token that points to the text's own entity becomes plain text and stores no link`() {
        val result = world.sync(source, MentionField.DESCRIPTION, "yo soy ${token("Bran", source.id)}")
        assertEquals("yo soy Bran", result)
        assertEquals(emptyList(), mentions())
    }

    @Test
    fun `saving again replaces the links of that field only`() {
        world.sync(source, MentionField.DESCRIPTION, token("Elira", elira))
        world.sync(source, MentionField.SECRET, token("Gremio", gremio))
        world.sync(source, MentionField.DESCRIPTION, token("Puerto", puerto))
        assertEquals(listOf(puerto), mentions().map { it.target.id })
        assertEquals(listOf(gremio), mentions(MentionField.SECRET).map { it.target.id })
    }

    @Test
    fun `a text without mentions or no text removes the links and returns the text`() {
        world.sync(source, MentionField.DESCRIPTION, token("Elira", elira))
        assertEquals("sin menciones", world.sync(source, MentionField.DESCRIPTION, "sin menciones"))
        assertEquals(emptyList(), mentions())
        world.sync(source, MentionField.DESCRIPTION, token("Elira", elira))
        assertNull(world.sync(source, MentionField.DESCRIPTION, null))
        assertEquals(emptyList(), mentions())
    }

    @Test
    fun `a mention links no two entities of the same text to each other`() {
        world.sync(source, MentionField.DESCRIPTION, "${token("Elira", elira)} ${token("Puerto", puerto)}")
        assertEquals(
            setOf(source),
            world.links.rows
                .map { it.source }
                .toSet(),
        )
    }

    // MentionsRenamed

    private fun savedText(
        owner: EntityRef,
        field: MentionField,
        text: String,
    ) {
        world.texts.texts[owner to field] = text
        world.sync(owner, field, text)
    }

    @Test
    fun `a rename rewrites the name in every text that mentions the entity`() {
        val second = EntityRef(EntityType.ORGANIZATION, gremio)
        savedText(source, MentionField.DESCRIPTION, "con ${token("Elira", elira)} y ${token("Elira", elira)}")
        savedText(second, MentionField.SECRET, token("Elira", elira))
        savedText(source, MentionField.SECRET, "nada")
        entities.rename(ref(EntityType.NPC, elira), "Elira Vance")
        world.renamed(ref(EntityType.NPC, elira))
        val renamed = token("Elira Vance", elira)
        assertEquals("con $renamed y $renamed", world.texts.texts[source to MentionField.DESCRIPTION])
        assertEquals(renamed, world.texts.texts[second to MentionField.SECRET])
        assertEquals("nada", world.texts.texts[source to MentionField.SECRET])
        assertEquals(2, world.texts.writes.size)
    }

    @Test
    fun `a rename leaves the own-text tokens as they are`() {
        val own = MentionTokens.render("la sacerdotisa", elira, ownText = true)
        savedText(source, MentionField.DESCRIPTION, "$own y ${token("Elira", elira)}")
        entities.rename(ref(EntityType.NPC, elira), "Elira Vance")
        world.renamed(ref(EntityType.NPC, elira))
        assertEquals("$own y ${token("Elira Vance", elira)}", world.texts.texts[source to MentionField.DESCRIPTION])
        savedText(source, MentionField.SECRET, own)
        world.texts.writes.clear()
        world.renamed(ref(EntityType.NPC, elira))
        assertEquals(emptyList(), world.texts.writes)
    }

    @Test
    fun `a rename that changes no token writes nothing`() {
        savedText(source, MentionField.DESCRIPTION, token("Elira", elira))
        world.renamed(ref(EntityType.NPC, elira))
        assertEquals(emptyList(), world.texts.writes)
    }

    @Test
    fun `an entity that no longer exists is left alone`() {
        savedText(source, MentionField.DESCRIPTION, token("Elira", elira))
        entities.forget(ref(EntityType.NPC, elira))
        world.renamed(ref(EntityType.NPC, elira))
        assertEquals(emptyList(), world.texts.writes)
    }

    @Test
    fun `a cascade of renames stops at the entities already visited`() {
        // Two untitled items whose names come from their texts, each mentioning the other: a cycle.
        val a = EntityRef(EntityType.INFORMATION, entities.information("uno"))
        val b = EntityRef(EntityType.INFORMATION, entities.information("dos"))
        savedText(a, MentionField.TEXT, "ver ${token("dos", b.id)}")
        savedText(b, MentionField.TEXT, "ver ${token("uno", a.id)}")
        var reported = 0
        world.texts.afterWrite = { written ->
            reported++
            // Writing a text changes the item's display name, so its owner reports a rename.
            entities.rename(written, "${entities.summary(written)!!.name}!")
            world.renamed(written)
        }
        entities.rename(a, "tres")
        world.renamed(a)
        assertEquals(2, reported)
    }

    // RemoveEntityLinks

    @Test
    fun `deleting an entity turns its mentions into plain text and removes every link of it`() {
        val npc = ref(EntityType.NPC, elira)
        val place = ref(EntityType.LOCATION, puerto)
        val item = EntityRef(EntityType.INFORMATION, entities.information("Pista"))
        savedText(source, MentionField.DESCRIPTION, "con ${token("Elira", elira)} y ${token("Puerto", puerto)}")
        savedText(npc, MentionField.SECRET, token("Puerto", puerto))
        world.add(elira, puerto)
        world.addOperatesIn(gremio, puerto)
        world.addAbout(item.id, puerto)
        world.changed.npcs.clear()
        world.removeEntityLinks(place)
        assertEquals("con ${token("Elira", elira)} y Puerto", world.texts.texts[source to MentionField.DESCRIPTION])
        assertEquals("Puerto", world.texts.texts[npc to MentionField.SECRET])
        assertTrue(world.links.involving(puerto).isEmpty())
        assertEquals(listOf(elira), world.changed.npcs)
        assertEquals(1, world.links.rows.count { it.kind == LinkKind.MENTION })
    }

    @Test
    fun `deleting an entity keeps the shown text of its own-text mentions`() {
        val place = ref(EntityType.LOCATION, puerto)
        savedText(source, MentionField.DESCRIPTION, "en ${MentionTokens.render("el muelle", puerto, ownText = true)}")
        world.removeEntityLinks(place)
        assertEquals("en el muelle", world.texts.texts[source to MentionField.DESCRIPTION])
    }

    @Test
    fun `deleting removes the mention links of its own texts, highlights and notifies the members`() {
        val pc = entities.pc("Kael")
        val npc = ref(EntityType.NPC, elira)
        val organization = ref(EntityType.ORGANIZATION, gremio)
        savedText(organization, MentionField.DESCRIPTION, token("Elira", elira))
        world.addMember(gremio, elira)
        world.addMember(gremio, pc)
        world.setAttitude(elira, pc, AttitudeValue.NEUTRAL, null)
        val attitude = world.links.rows.single { it.kind == LinkKind.ATTITUDE_TOWARDS }
        world.highlight(pc, attitude.id)
        world.membership.members.clear()
        world.removeEntityLinks(organization)
        assertEquals(emptyList(), world.links.rows.filter { it.kind == LinkKind.MENTION })
        assertEquals(setOf(npc, ref(EntityType.PC, pc)), world.membership.members.toSet())
        assertEquals(1, world.links.highlights.size)
        world.removeEntityLinks(ref(EntityType.PC, pc))
        assertEquals(emptyList(), world.links.rows)
        assertTrue(world.links.highlights.isEmpty())
    }

    // MentionedIn

    @Test
    fun `mentioned in lists the texts newest first, without the items that are also about the entity`() {
        val old = ref(EntityType.NPC, entities.npc("Vieja"))
        val recent = ref(EntityType.LOCATION, entities.location("Reciente"))
        val unknown = ref(EntityType.ORGANIZATION, entities.organization("Sin fecha"))
        val aboutToo = ref(EntityType.INFORMATION, entities.information("Pista"))
        val onlyMention = ref(EntityType.INFORMATION, entities.information("Nota"))
        entities.touch(old, Instant.parse("2026-01-01T00:00:00Z"))
        entities.touch(recent, Instant.parse("2026-02-01T00:00:00Z"))
        entities.touch(onlyMention, Instant.parse("2026-01-15T00:00:00Z"))
        listOf(old, recent, unknown, aboutToo, onlyMention).forEach {
            world.sync(it, MentionField.entries.first(), token("Elira", elira))
        }
        world.sync(recent, MentionField.SECRET, token("Elira", elira))
        world.addAbout(aboutToo.id, elira)
        val entries = world.mentionedIn(elira)
        assertEquals(
            listOf("Reciente", "Reciente", "Nota", "Vieja", "Sin fecha"),
            entries.map { it.source.name },
        )
        assertEquals(setOf(MentionField.DESCRIPTION, MentionField.SECRET), entries.take(2).map { it.field }.toSet())
        assertFailsWith<EntityNotFound> { world.mentionedIn(Uuid.random()) }
    }

    // FindEntity

    @Test
    fun `find entity gives the summary of an id of any type and fails for an unknown id`() {
        val nota = entities.information("Nota")
        val found = FindEntity(entities)(nota)
        assertEquals(EntityType.INFORMATION, found.ref.type)
        assertEquals("Nota", found.name)
        assertFailsWith<EntityNotFound> { FindEntity(entities)(Uuid.random()) }
    }

    // LinkCounts

    @Test
    fun `link counts give each kind, the highlights and the texts that mention the entity`() {
        val pc = entities.pc("Kael")
        val npc = ref(EntityType.NPC, elira)
        val item = entities.information("Pista")
        world.add(elira, puerto)
        world.addMember(gremio, elira)
        world.setAttitude(elira, pc, AttitudeValue.NEUTRAL, null)
        world.addAbout(item, elira)
        world.highlight(
            pc,
            world.links.rows
                .single { it.kind == LinkKind.ATTITUDE_TOWARDS }
                .id,
        )
        savedText(source, MentionField.DESCRIPTION, token("Elira", elira))
        savedText(source, MentionField.SECRET, token("Elira", elira))
        savedText(npc, MentionField.SECRET, token("Puerto", puerto))
        val impact = world.linkCounts(npc)
        assertEquals(1, impact.memberships)
        assertEquals(1, impact.attitudes)
        assertEquals(1, impact.frequents)
        assertEquals(0, impact.operatesIn)
        assertEquals(1, impact.about)
        assertEquals(1, impact.highlights)
        assertEquals(2, impact.mentionedIn)
        assertFailsWith<EntityNotFound> { world.linkCounts(ref(EntityType.NPC, Uuid.random())) }
    }

    @Test
    fun `link counts give the role links of a class and of a character`() {
        val pc = entities.pc("Kael")
        val picaro = entities.characterClass("Pícaro")
        listOf(pc, elira).forEach { holder ->
            val type = if (holder == pc) EntityType.PC else EntityType.NPC
            world.links.insertIfAbsent(
                Link(
                    Uuid.generateV7(),
                    LinkKind.HAS_CLASS,
                    ref(type, holder),
                    ref(EntityType.CHARACTER_CLASS, picaro),
                    Instant.parse("2026-01-01T10:00:00Z"),
                ),
            )
        }
        assertEquals(2, world.linkCounts(ref(EntityType.CHARACTER_CLASS, picaro)).roles)
        assertEquals(1, world.linkCounts(ref(EntityType.PC, pc)).roles)
        assertEquals(0, world.linkCounts(ref(EntityType.LOCATION, puerto)).roles)
    }

    @Test
    fun `the counts include the objects a character holds and the locations of an object, in either direction`() {
        val item = Uuid.generateV7()
        val at = Instant.parse("2026-01-01T10:00:00Z")
        world.links.insertIfAbsent(
            Link(Uuid.generateV7(), LinkKind.HOLDS, ref(EntityType.NPC, elira), ref(EntityType.ITEM, item), at),
        )
        world.links.insertIfAbsent(
            Link(
                Uuid.generateV7(),
                LinkKind.LOCATED_IN,
                ref(EntityType.ITEM, item),
                ref(EntityType.LOCATION, puerto),
                at,
            ),
        )
        val npc = world.linkCounts(ref(EntityType.NPC, elira))
        assertEquals(1, npc.holds)
        assertEquals(0, npc.locatedIn)
        val place = world.linkCounts(ref(EntityType.LOCATION, puerto))
        assertEquals(0, place.holds)
        assertEquals(1, place.locatedIn)
        assertEquals(0, world.linkCounts(ref(EntityType.ORGANIZATION, gremio)).holds)
    }
}
