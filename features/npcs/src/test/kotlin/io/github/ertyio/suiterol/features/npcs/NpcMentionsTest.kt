// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.npcs.application.NpcChanges
import io.github.ertyio.suiterol.features.npcs.application.NpcNotFound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.Uuid

class NpcMentionsTest {
    private val world = World()

    @Test
    fun `a new description is synchronised and stored canonical`() {
        val npc = world.create(NewNpc("Elira", description = "Rival del viejo"))
        assertEquals("Rival del nuevo", npc.description)
        assertEquals(listOf(MentionCall(npc.id, MentionField.DESCRIPTION, "Rival del viejo")), world.mentions.calls)
        val document = world.indexer.documents.last()
        assertEquals("Rival del nuevo", document.fields.single { it.key == "description" }.text)
    }

    @Test
    fun `only the texts that are set are synchronised, and a null one removes its mentions`() {
        val id = world.add("Elira")
        world.mentions.calls.clear()
        world.update(id, NpcChanges(motivations = Change.Set("Oro")))
        assertEquals(emptyList<MentionCall>(), world.mentions.calls)
        val updated =
            world.update(id, NpcChanges(description = Change.Set(null), secret = Change.Set("Odia al viejo")))
        assertEquals("Odia al nuevo", updated.secret)
        assertEquals(
            listOf(
                MentionCall(id, MentionField.DESCRIPTION, null),
                MentionCall(id, MentionField.SECRET, "Odia al viejo"),
            ),
            world.mentions.calls,
        )
    }

    @Test
    fun `a change of name or disambiguator is reported, other changes are not`() {
        val id = world.add("Elira")
        world.update(id, NpcChanges(motivations = Change.Set("Oro")))
        assertEquals(emptyList<Uuid>(), world.renamed.ids)
        world.update(id, NpcChanges(name = Change.Set("Elira Vance")))
        world.update(id, NpcChanges(disambiguator = Change.Set("la maga")))
        assertEquals(listOf(id, id), world.renamed.ids)
    }

    @Test
    fun `rewriting a text keeps updatedAt, reindexes, and does not touch links or the rename callback`() {
        val id = world.add("Elira")
        val before = world.repository.rows.getValue(id)
        val documents = world.indexer.documents.size
        world.mentions.calls.clear()
        world.rewrite(id, MentionField.SECRET, "Odia a Valther")
        val after = world.repository.rows.getValue(id)
        assertEquals("Odia a Valther", after.secret)
        assertEquals(before.updatedAt, after.updatedAt)
        assertEquals(documents + 1, world.indexer.documents.size)
        assertEquals(emptyList<Uuid>(), world.renamed.ids)
        assertEquals(emptyList<MentionCall>(), world.mentions.calls)
        assertFailsWith<IllegalArgumentException> { world.rewrite(id, MentionField.BONDS, "x") }
        assertFailsWith<NpcNotFound> { world.rewrite(Uuid.random(), MentionField.SECRET, "x") }
    }
}
