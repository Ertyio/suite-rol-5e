// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.playercharacters.application.PcDescriber
import io.github.ertyio.suiterol.features.playercharacters.application.PcLocationNames
import io.github.ertyio.suiterol.features.playercharacters.application.PcNotFound
import io.github.ertyio.suiterol.features.playercharacters.application.PcOrganizationNames
import io.github.ertyio.suiterol.features.playercharacters.application.PcRepository
import io.github.ertyio.suiterol.features.playercharacters.application.PortraitImageNotFound
import io.github.ertyio.suiterol.features.playercharacters.application.PortraitImages
import io.github.ertyio.suiterol.features.playercharacters.application.RemovePcPortrait
import io.github.ertyio.suiterol.features.playercharacters.application.SetPcPortrait
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class Repository : PcRepository {
    val rows = linkedMapOf<Uuid, PlayerCharacter>()

    override fun insert(pc: PlayerCharacter) {
        rows[pc.id] = pc
    }

    override fun update(pc: PlayerCharacter) {
        rows[pc.id] = pc
    }

    override fun find(id: Uuid): PlayerCharacter? = rows[id]

    override fun findByNameKey(key: NameKey): List<PlayerCharacter> = rows.values.filter { NameKey.of(it.name) == key }

    override fun all(): List<PlayerCharacter> = rows.values.toList()

    override fun allRoles(): List<String> = emptyList()

    override fun delete(id: Uuid) {
        rows.remove(id)
    }

    override fun count(): Int = rows.size

    override fun setPortrait(
        id: Uuid,
        imageId: Uuid?,
    ) {
        rows[id] = rows.getValue(id).copy(portraitImageId = imageId)
    }

    override fun clearPortrait(imageId: Uuid) {
        rows.replaceAll { _, pc -> if (pc.portraitImageId == imageId) pc.copy(portraitImageId = null) else pc }
    }

    override fun withPortrait(): List<PlayerCharacter> = rows.values.filter { it.portraitImageId != null }
}

/** Spec 012 FR-006, FR-008, FR-009, FR-010 for PCs. */
class PcPortraitTest {
    private val repository = Repository()
    private val images = mutableSetOf<Uuid>()
    private val transactions =
        object : TransactionRunner {
            override fun <T> inTransaction(block: () -> T): T = block()
        }
    private val set = SetPcPortrait(repository, PortraitImages { it in images }, transactions)
    private val remove = RemovePcPortrait(repository, transactions)
    private val describer =
        PcDescriber(repository, PcOrganizationNames { emptyList() }, PcLocationNames { emptyList() })
    private val stamp = Instant.parse("2026-01-01T10:00:00Z")

    private fun image() = Uuid.generateV7().also { images += it }

    private fun pc(
        name: String,
        active: Boolean = true,
    ): Uuid =
        Uuid.generateV7().also {
            repository.insert(PlayerCharacter(it, name, null, null, null, null, active, stamp, stamp))
        }

    @Test
    fun `sets, changes and removes the portrait without touching updatedAt`() {
        val id = pc("Kael")
        val first = image()
        val second = image()
        set(id, first)
        assertEquals(first, repository.find(id)?.portraitImageId)
        set(id, second)
        assertEquals(second, repository.find(id)?.portraitImageId)
        remove(id)
        assertNull(repository.find(id)?.portraitImageId)
        assertEquals(stamp, repository.find(id)?.updatedAt)
    }

    @Test
    fun `an unknown PC or image is not found and removing a missing portrait is fine`() {
        val id = pc("Kael")
        assertFailsWith<PcNotFound> { set(Uuid.generateV7(), image()) }
        assertFailsWith<PortraitImageNotFound> { set(id, Uuid.generateV7()) }
        assertNull(repository.find(id)?.portraitImageId)
        remove(id)
        assertFailsWith<PcNotFound> { remove(Uuid.generateV7()) }
    }

    @Test
    fun `the summary and the reference carry the portrait, inactive ones included`() {
        val id = pc("Kael", active = false)
        val portrait = image()
        set(id, portrait)
        val summary = describer.summary(id)
        assertEquals(portrait, summary?.portraitImageId)
        assertEquals(true, summary?.inactive)
        assertEquals(portrait, repository.find(id)?.toRef()?.portraitImageId)
    }

    @Test
    fun `clearing an image removes it from every PC that has it`() {
        val shared = image()
        val a = pc("Kael")
        val b = pc("Mira")
        set(a, shared)
        set(b, shared)
        assertEquals(setOf(a, b), repository.withPortrait().map { it.id }.toSet())
        repository.clearPortrait(shared)
        assertEquals(emptyList(), repository.withPortrait())
    }
}
