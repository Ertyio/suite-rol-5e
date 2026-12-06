// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.features.locations.application.LocationChanges
import io.github.ertyio.suiterol.features.locations.application.LocationNotFound
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.Uuid

class LocationMentionsTest {
    private val world = World()

    @Test
    fun `a new description and secret are synchronised and stored canonical`() {
        val created = world.create(NewLocation("Faro", description = "Torre del viejo", secret = "Guarda al viejo"))
        val location = created.location
        assertEquals("Torre del nuevo", location.description)
        assertEquals("Guarda al nuevo", location.secret)
        assertEquals(
            listOf(
                MentionCall(location.id, MentionField.DESCRIPTION, "Torre del viejo"),
                MentionCall(location.id, MentionField.SECRET, "Guarda al viejo"),
            ),
            world.mentions.calls,
        )
        val document = world.indexer.documents.last()
        assertEquals("Torre del nuevo", document.fields.single { it.key == "description" }.text)
    }

    @Test
    fun `only the texts that are set are synchronised`() {
        val id = world.add("Faro")
        world.mentions.calls.clear()
        world.update(id, LocationChanges(types = Change.Set(listOf("torre"))))
        assertEquals(emptyList<MentionCall>(), world.mentions.calls)
        val updated = world.update(id, LocationChanges(secret = Change.Set("Odia al viejo")))
        assertEquals("Odia al nuevo", updated.location.secret)
        assertEquals(listOf(MentionCall(id, MentionField.SECRET, "Odia al viejo")), world.mentions.calls)
    }

    @Test
    fun `a change of name or disambiguator is reported to the mentions, a move alone is not`() {
        val id = world.add("Faro")
        val parent = world.add("Costa")
        world.update(id, LocationChanges(parentId = Change.Set(parent)))
        assertEquals(emptyList<Uuid>(), world.renamed.ids)
        assertEquals(listOf(id), world.renamedOrMoved.ids)
        world.update(id, LocationChanges(name = Change.Set("Faro Viejo")))
        world.update(id, LocationChanges(disambiguator = Change.Set("norte")))
        assertEquals(listOf(id, id), world.renamed.ids)
    }

    @Test
    fun `rewriting a text keeps updatedAt and reindexes`() {
        val id = world.add("Faro")
        val before = world.repository.rows.getValue(id)
        val documents = world.indexer.documents.size
        world.rewrite(id, MentionField.DESCRIPTION, "Torre de Elira")
        val after = world.repository.rows.getValue(id)
        assertEquals("Torre de Elira", after.description)
        assertEquals(before.updatedAt, after.updatedAt)
        assertEquals(documents + 1, world.indexer.documents.size)
        assertEquals(emptyList<Uuid>(), world.renamed.ids)
        assertFailsWith<IllegalArgumentException> { world.rewrite(id, MentionField.BONDS, "x") }
        assertFailsWith<LocationNotFound> { world.rewrite(Uuid.random(), MentionField.SECRET, "x") }
    }
}
