// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.features.npcs.application.NpcChanges
import io.github.ertyio.suiterol.features.npcs.application.NpcDescriber
import io.github.ertyio.suiterol.features.npcs.application.NpcNotFound
import io.github.ertyio.suiterol.features.npcs.application.PortraitImageNotFound
import io.github.ertyio.suiterol.features.npcs.application.PortraitImages
import io.github.ertyio.suiterol.features.npcs.application.RemoveNpcPortrait
import io.github.ertyio.suiterol.features.npcs.application.SetNpcPortrait
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.uuid.Uuid

/** Spec 012 FR-006, FR-008, FR-009, FR-010, FR-014 for NPCs. */
class NpcPortraitTest {
    private val world = World()
    private val images = mutableSetOf<Uuid>()
    private val set = SetNpcPortrait(world.repository, PortraitImages { it in images }, world.transactions)
    private val remove = RemoveNpcPortrait(world.repository, world.transactions)
    private val describer = NpcDescriber(world.repository, world.locationNames, world.organizationNames)

    private fun image() = Uuid.generateV7().also { images += it }

    @Test
    fun `sets, changes and removes the portrait`() {
        val id = world.add("Elira")
        val first = image()
        val second = image()
        set(id, first)
        assertEquals(first, world.get(id).portraitImageId)
        set(id, second)
        assertEquals(second, world.get(id).portraitImageId)
        remove(id)
        assertNull(world.get(id).portraitImageId)
    }

    @Test
    fun `an image can be the portrait of several NPCs`() {
        val shared = image()
        val a = world.add("Elira")
        val b = world.add("Varo")
        set(a, shared)
        set(b, shared)
        remove(a)
        assertNull(world.get(a).portraitImageId)
        assertEquals(shared, world.get(b).portraitImageId)
    }

    @Test
    fun `an unknown NPC or image is not found and nothing changes`() {
        val id = world.add("Elira")
        assertFailsWith<NpcNotFound> { set(Uuid.generateV7(), image()) }
        assertFailsWith<PortraitImageNotFound> { set(id, Uuid.generateV7()) }
        assertNull(world.get(id).portraitImageId)
        assertFailsWith<NpcNotFound> { remove(Uuid.generateV7()) }
    }

    @Test
    fun `removing a portrait that is not there is not an error`() {
        val id = world.add("Elira")
        remove(id)
        assertNull(world.get(id).portraitImageId)
    }

    @Test
    fun `setting a portrait changes neither updatedAt nor the search document`() {
        val id = world.add("Elira")
        val before = world.get(id).updatedAt
        val documents = world.indexer.documents.size
        set(id, image())
        assertEquals(before, world.get(id).updatedAt)
        assertEquals(documents, world.indexer.documents.size)
    }

    @Test
    fun `the general update keeps the portrait`() {
        val id = world.add("Elira")
        val portrait = image()
        set(id, portrait)
        world.update(id, NpcChanges(description = Change.Set("Tabernera")))
        assertEquals(portrait, world.get(id).portraitImageId)
    }

    @Test
    fun `the summary and the reference carry the portrait`() {
        val id = world.add("Elira")
        assertNull(describer.summary(id)?.portraitImageId)
        val portrait = image()
        set(id, portrait)
        assertEquals(portrait, describer.summary(id)?.portraitImageId)
        assertEquals(portrait, world.list().single().portraitImageId)
    }

    @Test
    fun `lists the NPCs with a portrait and clears an image from all of them`() {
        val shared = image()
        val a = world.add("Elira")
        val b = world.add("Varo")
        world.add("Sin retrato")
        set(a, shared)
        set(b, shared)
        assertEquals(
            setOf(a, b),
            world.repository
                .withPortrait()
                .map { it.id }
                .toSet(),
        )
        world.repository.clearPortrait(shared)
        assertEquals(emptyList(), world.repository.withPortrait())
    }
}
