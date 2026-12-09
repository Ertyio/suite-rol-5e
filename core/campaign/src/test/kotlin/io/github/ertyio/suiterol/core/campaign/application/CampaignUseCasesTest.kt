// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.application

import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.FieldError
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignUseCasesTest {
    private val catalog = FakeCatalog()
    private val storage = FakeStorage()
    private val clock = FakeClock()
    private val create = CreateCampaign(catalog, storage, clock)
    private val list = ListCampaigns(catalog)
    private val open = OpenCampaign(catalog, storage, clock)
    private val update = UpdateCampaign(catalog)
    private val delete = DeleteCampaign(catalog, storage)

    @Test
    fun `creating makes the folder, the row and a UUIDv7 id`() {
        val campaign = create("  La Costa ", " Piratas ")
        assertEquals("La Costa", campaign.name)
        assertEquals("Piratas", campaign.description)
        assertEquals(
            7,
            campaign.id.value
                .toString()[14]
                .digitToInt(),
        )
        assertTrue(campaign.id in storage.folders)
        assertEquals(campaign, catalog.find(campaign.id))
        assertEquals(campaign.createdAt, campaign.lastUsedAt)
    }

    @Test
    fun `an empty name creates nothing`() {
        val failure = assertFailsWith<InvalidFields> { create("  ", null) }
        assertEquals(listOf(FieldError("name", FieldErrorCode.REQUIRED)), failure.errors)
        assertTrue(catalog.rows.isEmpty() && storage.folders.isEmpty())
    }

    @Test
    fun `limits of name and description are checked together`() {
        val failure = assertFailsWith<InvalidFields> { create("a".repeat(121), "d".repeat(501)) }
        assertEquals(listOf("name", "description"), failure.errors.map { it.field })
    }

    @Test
    fun `a name taken on create is refused ignoring case, accents and spaces`() {
        create("Élira", null)
        assertFailsWith<CampaignNameTaken> { create(" elira ", null) }
        assertEquals(1, catalog.rows.size)
        assertEquals(1, storage.folders.size)
    }

    @Test
    fun `a failing catalog write leaves no folder`() {
        val failing =
            object : CampaignCatalog by catalog {
                override fun add(campaign: io.github.ertyio.suiterol.core.campaign.domain.Campaign) = error("disk full")
            }
        assertFailsWith<IllegalStateException> { CreateCampaign(failing, storage, clock)("A", null) }
        assertTrue(storage.folders.isEmpty())
    }

    @Test
    fun `listing orders by last use and a never opened campaign counts as created`() {
        val first = create("Primera", null)
        clock.advance()
        val second = create("Segunda", null)
        clock.advance()
        val third = create("Tercera", null)
        assertEquals(listOf(third, second, first).map { it.id }, list().map { it.id })
        clock.advance()
        open(first.id)
        assertEquals(listOf(first, third, second).map { it.id }, list().map { it.id })
    }

    @Test
    fun `opening records the last use and opens the storage`() {
        val campaign = create("Primera", null)
        clock.advance()
        val opened = open(campaign.id)
        assertEquals(clock.current, opened.lastUsedAt)
        assertEquals(campaign.createdAt, opened.createdAt)
        assertEquals(opened, catalog.find(campaign.id))
        assertEquals(campaign.id, storage.opened)
    }

    @Test
    fun `a newer version is refused without recording the use`() {
        val campaign = create("Primera", null)
        storage.newer += campaign.id
        clock.advance()
        assertFailsWith<CampaignNewerVersion> { open(campaign.id) }
        assertEquals(campaign, catalog.find(campaign.id))
        assertNull(storage.opened)
    }

    @Test
    fun `opening an unknown campaign is not found`() {
        assertFailsWith<CampaignNotFound> { open(CampaignId.generate()) }
    }

    @Test
    fun `get returns the campaign with its counts`() {
        val campaign = create("Primera", null)
        val get = GetCampaign(catalog, FakeContents(mapOf(EntityType.NPC to 3, EntityType.LOCATION to 2)))
        val details = get(campaign.id)
        assertEquals(campaign, details.campaign)
        assertEquals(3, details.contents[EntityType.NPC])
        assertEquals(2, details.contents[EntityType.LOCATION])
        assertFailsWith<CampaignNotFound> { get(CampaignId.generate()) }
    }

    @Test
    fun `renaming changes the name and keeps the last use`() {
        val campaign = create("Primera", "x")
        clock.advance()
        val renamed = update(campaign.id, name = Change.Set(" Nueva "))
        assertEquals("Nueva", renamed.name)
        assertEquals("x", renamed.description)
        assertEquals(campaign.lastUsedAt, renamed.lastUsedAt)
        assertEquals(renamed, catalog.find(campaign.id))
    }

    @Test
    fun `a name taken on rename is refused but the own name in another case is allowed`() {
        val first = create("Primera", null)
        create("Segunda", null)
        assertFailsWith<CampaignNameTaken> { update(first.id, name = Change.Set("SEGUNDA")) }
        assertEquals("Primera", catalog.find(first.id)?.name)
        assertEquals("PRIMERA", update(first.id, name = Change.Set("PRIMERA")).name)
    }

    @Test
    fun `the description is set, kept and cleared`() {
        val campaign = create("Primera", "uno")
        assertEquals("dos", update(campaign.id, description = Change.Set("dos")).description)
        assertEquals("dos", update(campaign.id).description)
        assertNull(update(campaign.id, description = Change.Set(null)).description)
    }

    @Test
    fun `an invalid update changes nothing`() {
        val campaign = create("Primera", null)
        val failure = assertFailsWith<InvalidFields> { update(campaign.id, name = Change.Set(" ")) }
        assertEquals(listOf(FieldError("name", FieldErrorCode.REQUIRED)), failure.errors)
        assertEquals(campaign, catalog.find(campaign.id))
        assertFailsWith<CampaignNotFound> { update(CampaignId.generate(), name = Change.Set("A")) }
    }

    @Test
    fun `deleting needs the exact name`() {
        val campaign = create("Primera", null)
        for (wrong in listOf(null, "", "primera", "Primera ", "Segunda")) {
            assertFailsWith<DeletionNotConfirmed> { delete(campaign.id, wrong) }
        }
        assertEquals(campaign, catalog.find(campaign.id))
        assertTrue(campaign.id in storage.folders)
        delete(campaign.id, "Primera")
        assertNull(catalog.find(campaign.id))
        assertTrue(storage.folders.isEmpty())
    }

    @Test
    fun `deleting an unknown campaign is not found`() {
        assertFailsWith<CampaignNotFound> { delete(CampaignId.generate(), "x") }
    }

    private val prepare = PrepareImportedCampaign(catalog, storage, clock)
    private val publish = PublishImportedCampaign(catalog)
    private val discard = DiscardImportedCampaign(storage)

    @Test
    fun `a prepared campaign has a folder but is not in the list until it is published`() {
        val prepared = prepare(" La Costa ", " Piratas ")
        assertEquals("La Costa", prepared.name)
        assertEquals("Piratas", prepared.description)
        assertTrue(prepared.id in storage.folders)
        assertTrue(catalog.rows.isEmpty())
        assertEquals(prepared, publish(prepared))
        assertEquals(prepared, catalog.find(prepared.id))
    }

    @Test
    fun `a prepared campaign takes a free name`() {
        create("La Costa", null)
        assertEquals("La Costa (importada)", prepare("La Costa", null).name)
    }

    @Test
    fun `an invalid name or description prepares nothing`() {
        val failure = assertFailsWith<InvalidFields> { prepare("  ", "d".repeat(501)) }
        assertEquals(listOf("name", "description"), failure.errors.map { it.field })
        assertTrue(storage.folders.isEmpty())
    }

    @Test
    fun `publishing picks the name again when it was taken meanwhile`() {
        val prepared = prepare("La Costa", null)
        create("La Costa", null)
        assertEquals("La Costa (importada)", publish(prepared).name)
    }

    @Test
    fun `discarding deletes the folder`() {
        val prepared = prepare("La Costa", null)
        discard(prepared.id)
        assertTrue(storage.folders.isEmpty() && catalog.rows.isEmpty())
    }
}
