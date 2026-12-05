// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.FieldError
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.features.npcs.application.NpcChanges
import io.github.ertyio.suiterol.features.npcs.application.NpcDescriber
import io.github.ertyio.suiterol.features.npcs.domain.DimensionFilter
import io.github.ertyio.suiterol.features.npcs.domain.NarrativeStatus
import io.github.ertyio.suiterol.features.npcs.domain.PartyStance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class NpcDimensionsTest {
    private val world = World()

    @Test
    fun `a new NPC has no party stance, narrative status or secret part`() {
        val npc = world.get(world.add("Elira"))
        assertNull(npc.partyStance)
        assertNull(npc.narrativeStatus)
        assertNull(npc.secret)
    }

    @Test
    fun `each dimension is set, kept by other edits and set back to unset`() {
        val id = world.add("Elira")
        world.update(id, NpcChanges(partyStance = Change.Set(PartyStance.ALLY)))
        val after = world.update(id, NpcChanges(narrativeStatus = Change.Set(NarrativeStatus.WOUNDED)))
        assertEquals(PartyStance.ALLY, after.partyStance)
        assertEquals(NarrativeStatus.WOUNDED, after.narrativeStatus)
        val renamed = world.update(id, NpcChanges(description = Change.Set("Mercader")))
        assertEquals(PartyStance.ALLY, renamed.partyStance)
        val cleared = world.update(id, NpcChanges(partyStance = Change.Set(null), narrativeStatus = Change.Set(null)))
        assertNull(cleared.partyStance)
        assertNull(cleared.narrativeStatus)
    }

    @Test
    fun `the list carries the dimensions and filters combine by value or unset`() {
        val elira = world.add("Elira")
        val brunilda = world.add("Brunilda")
        val marla = world.add("Marla")
        val ally = Change.Set(PartyStance.ALLY)
        world.update(elira, NpcChanges(partyStance = ally, narrativeStatus = Change.Set(NarrativeStatus.ALIVE)))
        world.update(brunilda, NpcChanges(partyStance = ally, narrativeStatus = Change.Set(NarrativeStatus.DEAD)))
        world.update(marla, NpcChanges(partyStance = Change.Set(PartyStance.ENEMY)))
        val all = world.list()
        assertEquals(PartyStance.ALLY, all.single { it.id == elira }.partyStance)
        assertNull(all.single { it.id == marla }.narrativeStatus)
        val allies = world.list(partyStance = DimensionFilter.only(PartyStance.ALLY))
        assertEquals(listOf(brunilda, elira), allies.map { it.id })
        assertEquals(
            listOf(elira),
            world.list(DimensionFilter.only(PartyStance.ALLY), DimensionFilter.only(NarrativeStatus.ALIVE)).map {
                it.id
            },
        )
        assertEquals(listOf(marla), world.list(narrativeStatus = DimensionFilter.unset()).map { it.id })
        assertEquals(3, world.list(DimensionFilter.any(), DimensionFilter.any()).size)
    }

    @Test
    fun `the secret part is stored apart, kept, cleared and indexed as a secret field`() {
        val id = world.add("Elira")
        val npc = world.update(id, NpcChanges(secret = Change.Set(" Es la espía ")))
        assertEquals("Es la espía", npc.secret)
        assertEquals("Es la espía", world.update(id, NpcChanges(description = Change.Set("x"))).secret)
        val field =
            world.indexer.documents
                .last()
                .fields
                .single { it.key == "secret" }
        assertEquals(true, field.secret)
        assertEquals(
            "Es la espía",
            NpcDescriber(world.repository, world.locationNames, world.organizationNames)
                .searchDocument(id)!!
                .fields
                .single {
                    it.key ==
                        "secret"
                }.text,
        )
        world.update(id, NpcChanges(secret = Change.Set(null)))
        assertEquals(
            false,
            world.indexer.documents
                .last()
                .fields
                .any { it.key == "secret" },
        )
    }

    @Test
    fun `a secret part longer than 10000 characters is rejected`() {
        val id = world.add("Elira")
        val tooLong = NpcChanges(secret = Change.Set("x".repeat(10_001)))
        val errors = assertFailsWith<InvalidFields> { world.update(id, tooLong) }.errors
        assertEquals(listOf(FieldError("secret", FieldErrorCode.TOO_LONG)), errors)
        world.update(id, NpcChanges(secret = Change.Set("x".repeat(10_000))))
    }
}
