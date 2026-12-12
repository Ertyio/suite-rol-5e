// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.knowledge

import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.knowledge.application.CopiesKept
import io.github.ertyio.suiterol.features.knowledge.application.CopiesOf
import io.github.ertyio.suiterol.features.knowledge.application.CopyNotFound
import io.github.ertyio.suiterol.features.knowledge.application.CopyToPcs
import io.github.ertyio.suiterol.features.knowledge.application.GetBlock
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeDirectory
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeRepository
import io.github.ertyio.suiterol.features.knowledge.application.NoCommonKnowledge
import io.github.ertyio.suiterol.features.knowledge.application.PcCommonKnowledge
import io.github.ertyio.suiterol.features.knowledge.application.PcKnowledgeSources
import io.github.ertyio.suiterol.features.knowledge.application.PcNotFound
import io.github.ertyio.suiterol.features.knowledge.application.PcRemoved
import io.github.ertyio.suiterol.features.knowledge.application.PcSources
import io.github.ertyio.suiterol.features.knowledge.application.RemoveCopy
import io.github.ertyio.suiterol.features.knowledge.application.RewriteBlockText
import io.github.ertyio.suiterol.features.knowledge.application.SaveBlock
import io.github.ertyio.suiterol.features.knowledge.application.SourceNotFound
import io.github.ertyio.suiterol.features.knowledge.application.SourceReindex
import io.github.ertyio.suiterol.features.knowledge.application.SourceRemoved
import io.github.ertyio.suiterol.features.knowledge.application.TextMentions
import io.github.ertyio.suiterol.features.knowledge.application.UnsupportedSourceType
import io.github.ertyio.suiterol.features.knowledge.application.UpdatePcClasses
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeBlock
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeCopy
import io.github.ertyio.suiterol.features.knowledge.domain.CopyState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class FakeRepository : KnowledgeRepository {
    val blocks = linkedMapOf<Uuid, CommonKnowledgeBlock>()
    val copies = linkedMapOf<Pair<Uuid, Uuid>, CommonKnowledgeCopy>()

    override fun findBlock(sourceId: Uuid) = blocks[sourceId]

    override fun allBlocks() = blocks.values.toList()

    override fun findBlocks(sourceIds: Collection<Uuid>) = sourceIds.mapNotNull { blocks[it] }

    override fun saveBlock(block: CommonKnowledgeBlock) {
        blocks[block.source.id] = block
    }

    override fun deleteBlock(sourceId: Uuid) {
        blocks.remove(sourceId)
    }

    override fun findCopy(
        pcId: Uuid,
        sourceId: Uuid,
    ) = copies[pcId to sourceId]

    override fun copiesOfPc(pcId: Uuid) = copies.values.filter { it.pc == pcId }

    override fun allCopies() = copies.values.toList()

    override fun copiesOfSource(sourceId: Uuid) = copies.values.filter { it.source.id == sourceId }

    override fun saveCopy(copy: CommonKnowledgeCopy) {
        copies[copy.pc to copy.source.id] = copy
    }

    override fun deleteCopy(
        pcId: Uuid,
        sourceId: Uuid,
    ) = copies.remove(pcId to sourceId) != null

    override fun deleteCopiesOfPc(pcId: Uuid) {
        copies.keys.removeAll { it.first == pcId }
    }

    override fun renameSourceInCopies(
        sourceId: Uuid,
        name: String,
    ) {
        copies.replaceAll { _, copy -> if (copy.source.id == sourceId) copy.copy(sourceName = name) else copy }
    }

    override fun countCopiesOfSource(sourceId: Uuid) = copiesOfSource(sourceId).size

    override fun countCopiesOfPc(pcId: Uuid) = copiesOfPc(pcId).size
}

private class FakeDirectory : KnowledgeDirectory {
    val entities = mutableMapOf<Uuid, EntitySummary>()

    fun add(
        type: EntityType,
        name: String,
    ): Uuid {
        val id = Uuid.generateV7()
        entities[id] = EntitySummary(EntityRef(type, id), name)
        return id
    }

    override fun find(id: Uuid) = entities[id]
}

private class FakeMentions : TextMentions {
    val calls = mutableListOf<Triple<Uuid, MentionField, String?>>()

    override fun sync(
        entityId: Uuid,
        field: MentionField,
        markdown: String?,
    ): String? {
        calls += Triple(entityId, field, markdown)
        return markdown?.replace("viejo", "nuevo")
    }
}

private class FakeTransactions : TransactionRunner {
    var depth = 0
    var committed = 0

    override fun <T> inTransaction(block: () -> T): T {
        depth++
        try {
            return block().also { if (depth == 1) committed++ }
        } finally {
            depth--
        }
    }
}

private class Clocks : Clock {
    var current = Instant.parse("2026-01-01T10:00:00Z")

    override fun now(): Instant = current

    fun advance() {
        current = Instant.fromEpochMilliseconds(current.toEpochMilliseconds() + 60_000)
    }
}

class KnowledgeUseCasesTest {
    private val repository = FakeRepository()
    private val directory = FakeDirectory()
    private val mentions = FakeMentions()
    private val reindexed = mutableListOf<EntityRef>()
    private val transactions = FakeTransactions()
    private val clock = Clocks()
    private var related = PcSources(emptyList(), emptyList(), emptyList())
    private val sources = PcKnowledgeSources { related }

    private val getBlock = GetBlock(repository, directory, testRoles)
    private val saveBlock =
        SaveBlock(repository, directory, testRoles, mentions, SourceReindex { reindexed += it }, transactions, clock)
    private val copyToPcs = CopyToPcs(repository, directory, testRoles, transactions, clock)
    private val pcKnowledge = PcCommonKnowledge(repository, directory, sources)
    private val updateClasses = UpdatePcClasses(repository, directory, sources, pcKnowledge, transactions, clock)

    private val guild = directory.add(EntityType.ORGANIZATION, "Gremio")
    private val port = directory.add(EntityType.LOCATION, "Puerto Gris")
    private val rogue = directory.add(EntityType.CHARACTER_CLASS, "Pícaro")
    private val tongue = directory.add(EntityType.WORLD_CONCEPT, "Lengua de las Mareas")
    private val kael = directory.add(EntityType.PC, "Kael")
    private val mira = directory.add(EntityType.PC, "Mira")
    private val npc = directory.add(EntityType.NPC, "Elira")

    @Test
    fun `saving a block stores it, syncs its mentions and reindexes the source in one transaction`() {
        val view = saveBlock(guild, "  Conocen el viejo código ")
        assertEquals("Conocen el nuevo código", view.text)
        assertEquals("Conocen el nuevo código", repository.blocks.getValue(guild).text)
        assertEquals(clock.now(), view.updatedAt)
        assertEquals(
            listOf<Triple<Uuid, MentionField, String?>>(
                Triple(guild, MentionField.COMMON_KNOWLEDGE, "Conocen el viejo código"),
            ),
            mentions.calls,
        )
        assertEquals(listOf(EntityRef(EntityType.ORGANIZATION, guild)), reindexed)
        assertEquals(1, transactions.committed)
    }

    @Test
    fun `a blank text deletes the block and its mentions`() {
        saveBlock(guild, "Algo")
        val view = saveBlock(guild, "   ")
        assertNull(repository.findBlock(guild))
        assertNull(view.text)
        assertNull(view.updatedAt)
        assertEquals(Triple(guild, MentionField.COMMON_KNOWLEDGE, null), mentions.calls.last())
        assertEquals(2, reindexed.size)
        assertNull(saveBlock(guild, null).text)
    }

    @Test
    fun `saving a block changes no copy`() {
        saveBlock(guild, "Uno")
        copyToPcs(guild, listOf(kael))
        saveBlock(guild, "Dos")
        assertEquals("Uno", repository.findCopy(kael, guild)?.text)
        saveBlock(guild, "")
        assertEquals("Uno", repository.findCopy(kael, guild)?.text)
        assertEquals(1, getBlock(guild).assignees.size)
    }

    @Test
    fun `a block belongs to an organization, a location, a class or a world concept`() {
        assertFailsWith<UnsupportedSourceType> { saveBlock(npc, "x") }
        assertFailsWith<UnsupportedSourceType> { saveBlock(kael, "x") }
        assertFailsWith<SourceNotFound> { saveBlock(Uuid.random(), "x") }
        assertFailsWith<SourceNotFound> { getBlock(Uuid.random()) }
        saveBlock(port, "x")
        saveBlock(rogue, "x")
        saveBlock(tongue, "x")
        assertEquals(setOf(port, rogue, tongue), repository.blocks.keys)
    }

    @Test
    fun `a text over the limit is invalid and changes nothing`() {
        assertFailsWith<InvalidFields> { saveBlock(guild, "x".repeat(20_001)) }
        assertFailsWith<InvalidFields> { saveBlock(tongue, "x".repeat(20_001)) }
        assertTrue(repository.blocks.isEmpty())
        assertTrue(reindexed.isEmpty())
    }

    @Test
    fun `a block of 20000 characters is accepted for every source and 10000 is no longer the limit`() {
        for (source in listOf(guild, port, rogue, tongue)) {
            assertEquals(20_000, saveBlock(source, "x".repeat(20_000)).text?.length)
        }
        assertEquals(4, repository.blocks.size)
    }

    @Test
    fun `a world concept block is copied to PCs like any other`() {
        saveBlock(tongue, "Se habla en la costa")
        copyToPcs(tongue, listOf(kael))
        val copy = repository.findCopy(kael, tongue)!!
        assertEquals("Lengua de las Mareas", copy.sourceName)
        saveBlock(tongue, "Se habla en la costa y en las islas")
        assertEquals(CopyState.OUTDATED, getBlock(tongue).assignees.single().state)
    }

    @Test
    fun `copying stores the current text and name, once per PC and source`() {
        saveBlock(guild, "Uno")
        val view = copyToPcs(guild, listOf(kael, mira, kael))
        assertEquals(2, repository.copies.size)
        val copy = repository.findCopy(kael, guild)!!
        assertEquals("Uno", copy.text)
        assertEquals("Gremio", copy.sourceName)
        assertEquals(clock.now(), copy.copiedAt)
        assertEquals(
            listOf("Kael" to CopyState.UP_TO_DATE, "Mira" to CopyState.UP_TO_DATE),
            view.assignees.map {
                it.name to
                    it.state
            },
        )
    }

    @Test
    fun `copying again replaces an outdated copy and leaves an up to date one alone`() {
        saveBlock(guild, "Uno")
        copyToPcs(guild, listOf(kael))
        val first = repository.findCopy(kael, guild)!!
        clock.advance()
        copyToPcs(guild, listOf(kael))
        assertEquals(first, repository.findCopy(kael, guild))
        saveBlock(guild, "Dos")
        assertEquals(CopyState.OUTDATED, getBlock(guild).assignees.single().state)
        clock.advance()
        copyToPcs(guild, listOf(kael))
        val second = repository.findCopy(kael, guild)!!
        assertEquals("Dos", second.text)
        assertEquals(clock.now(), second.copiedAt)
        assertEquals(1, repository.copies.size)
    }

    @Test
    fun `an unknown PC changes nothing`() {
        saveBlock(guild, "Uno")
        assertFailsWith<PcNotFound> { copyToPcs(guild, listOf(kael, Uuid.random())) }
        assertFailsWith<PcNotFound> { copyToPcs(guild, listOf(npc)) }
        assertTrue(repository.copies.isEmpty())
    }

    @Test
    fun `copying from a source with no block is a conflict`() {
        assertEquals(guild, assertFailsWith<NoCommonKnowledge> { copyToPcs(guild, listOf(kael)) }.sourceId)
        assertFailsWith<SourceNotFound> { copyToPcs(Uuid.random(), listOf(kael)) }
        assertFailsWith<UnsupportedSourceType> { copyToPcs(npc, listOf(kael)) }
        assertTrue(repository.copies.isEmpty())
    }

    @Test
    fun `a rename of a mentioned entity does not outdate a copy`() {
        val elira = Uuid.generateV7()
        saveBlock(guild, "Habla con @[Elira](entity:$elira)")
        copyToPcs(guild, listOf(kael))
        repository.saveBlock(repository.findBlock(guild)!!.copy(text = "Habla con @[Elira la Vieja](entity:$elira)"))
        assertEquals(CopyState.UP_TO_DATE, getBlock(guild).assignees.single().state)
        assertFalse(pcKnowledge(kael).copies.single().outdated)
    }

    @Test
    fun `a copy of a source with no block is not outdated`() {
        saveBlock(guild, "Uno")
        copyToPcs(guild, listOf(kael))
        saveBlock(guild, "")
        assertEquals(CopyState.UP_TO_DATE, getBlock(guild).assignees.single().state)
        assertFalse(pcKnowledge(kael).copies.single().outdated)
    }

    @Test
    fun `the PC's knowledge shows current names, alphabetically, and outdated copies`() {
        saveBlock(guild, "Uno")
        saveBlock(port, "Puerto")
        copyToPcs(guild, listOf(kael))
        copyToPcs(port, listOf(kael))
        saveBlock(port, "Puerto nuevo")
        directory.entities[guild] = EntitySummary(EntityRef(EntityType.ORGANIZATION, guild), "Zeta")
        val view = pcKnowledge(kael)
        assertEquals(listOf("Puerto Gris", "Zeta"), view.copies.map { it.source.name })
        assertEquals(listOf(true, false), view.copies.map { it.outdated })
        assertTrue(view.copies.all { it.source.exists })
    }

    @Test
    fun `a deleted source shows its frozen name and is not outdated`() {
        saveBlock(guild, "Uno")
        copyToPcs(guild, listOf(kael))
        SourceRemoved(repository, mentions, transactions)(guild, "Gremio final")
        directory.entities.remove(guild)
        val copy = pcKnowledge(kael).copies.single()
        assertEquals("Gremio final", copy.source.name)
        assertFalse(copy.source.exists)
        assertFalse(copy.outdated)
        assertEquals("Uno", copy.text)
        assertNull(repository.findBlock(guild))
        assertEquals(Triple(guild, MentionField.COMMON_KNOWLEDGE, null), mentions.calls.last())
    }

    @Test
    fun `the sources of a PC are missing, outdated or up to date, and only those with a block count`() {
        val noBlock = directory.add(EntityType.ORGANIZATION, "Sin bloque")
        saveBlock(guild, "Uno")
        saveBlock(port, "Puerto")
        saveBlock(rogue, "Clase")
        copyToPcs(guild, listOf(kael))
        copyToPcs(port, listOf(kael))
        saveBlock(port, "Puerto nuevo")
        related = PcSources(listOf(guild, noBlock), listOf(port), listOf(rogue, rogue))
        val states = pcKnowledge(kael).sources
        assertEquals(
            listOf(guild to CopyState.UP_TO_DATE, port to CopyState.OUTDATED, rogue to CopyState.MISSING),
            states.map { it.source.id to it.state },
        )
        assertEquals(EntityType.CHARACTER_CLASS, states.last().source.type)
    }

    @Test
    fun `the knowledge of an unknown PC is not found`() {
        assertFailsWith<PcNotFound> { pcKnowledge(Uuid.random()) }
        assertFailsWith<PcNotFound> { pcKnowledge(guild) }
    }

    @Test
    fun `updating the classes copies every class with a block in one transaction`() {
        val smith = directory.add(EntityType.CHARACTER_CLASS, "Herrero")
        val noBlock = directory.add(EntityType.CHARACTER_CLASS, "Bardo")
        saveBlock(rogue, "Clase")
        saveBlock(smith, "Fragua")
        related = PcSources(listOf(guild), emptyList(), listOf(rogue, smith, noBlock))
        val before = transactions.committed
        val view = updateClasses(kael)
        assertEquals(before + 1, transactions.committed)
        assertEquals(setOf(rogue, smith), repository.copiesOfPc(kael).map { it.source.id }.toSet())
        assertEquals(2, view.copies.size)
        assertTrue(view.sources.all { it.state == CopyState.UP_TO_DATE })
    }

    @Test
    fun `updating the classes leaves up to date copies alone and refreshes outdated ones`() {
        saveBlock(rogue, "Clase")
        related = PcSources(emptyList(), emptyList(), listOf(rogue))
        updateClasses(kael)
        val first = repository.findCopy(kael, rogue)!!
        clock.advance()
        updateClasses(kael)
        assertEquals(first, repository.findCopy(kael, rogue))
        saveBlock(rogue, "Clase nueva")
        clock.advance()
        updateClasses(kael)
        assertEquals("Clase nueva", repository.findCopy(kael, rogue)?.text)
        assertFailsWith<PcNotFound> { updateClasses(Uuid.random()) }
    }

    @Test
    fun `removing a copy keeps the block and fails for a copy that does not exist`() {
        saveBlock(guild, "Uno")
        copyToPcs(guild, listOf(kael))
        val remove = RemoveCopy(repository, directory, transactions)
        remove(kael, guild)
        assertTrue(repository.copies.isEmpty())
        assertEquals("Uno", repository.findBlock(guild)?.text)
        assertFailsWith<CopyNotFound> { remove(kael, guild) }
        assertFailsWith<PcNotFound> { remove(Uuid.random(), guild) }
    }

    @Test
    fun `rewriting a block keeps its time, leaves the copies and reindexes`() {
        saveBlock(guild, "Uno")
        copyToPcs(guild, listOf(kael))
        val written = repository.findBlock(guild)!!.updatedAt
        clock.advance()
        reindexed.clear()
        RewriteBlockText(repository, SourceReindex { reindexed += it }, transactions)(guild, "Uno con Elira")
        assertEquals("Uno con Elira", repository.findBlock(guild)?.text)
        assertEquals(written, repository.findBlock(guild)?.updatedAt)
        assertEquals("Uno", repository.findCopy(kael, guild)?.text)
        assertEquals(listOf(EntityRef(EntityType.ORGANIZATION, guild)), reindexed)
        assertFailsWith<NoCommonKnowledge> {
            RewriteBlockText(repository, SourceReindex { }, transactions)(port, "x")
        }
    }

    @Test
    fun `removing a PC deletes its copies only and counts them`() {
        saveBlock(guild, "Uno")
        saveBlock(port, "Puerto")
        copyToPcs(guild, listOf(kael, mira))
        copyToPcs(port, listOf(kael))
        assertEquals(2, CopiesOf(repository)(kael))
        assertEquals(2, CopiesKept(repository)(guild))
        PcRemoved(repository, transactions)(kael)
        assertEquals(0, CopiesOf(repository)(kael))
        assertEquals(1, CopiesKept(repository)(guild))
        assertEquals(0, CopiesKept(repository)(port))
        assertEquals("Uno", repository.findCopy(mira, guild)?.text)
        assertEquals("Uno", repository.findBlock(guild)?.text)
    }
}
