// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.knowledge

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.PortableCopy
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.entries
import io.github.ertyio.suiterol.core.entitygraph.moment
import io.github.ertyio.suiterol.core.entitygraph.reference
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.features.knowledge.application.BlockStore
import io.github.ertyio.suiterol.features.knowledge.application.CopyStore
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeDirectory
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgePorting
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeRepository
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeBlock
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeCopy
import io.github.ertyio.suiterol.features.knowledge.domain.CopyState
import io.github.ertyio.suiterol.features.knowledge.domain.KnowledgeRoles
import io.github.ertyio.suiterol.features.knowledge.domain.copyStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class PortingKnowledgeStore :
    KnowledgeRepository,
    BlockStore,
    CopyStore {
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

    override fun deleteCopiesOfPc(pcId: Uuid) = error("unused")

    override fun renameSourceInCopies(
        sourceId: Uuid,
        name: String,
    ) = error("unused")

    override fun countCopiesOfSource(sourceId: Uuid) = error("unused")

    override fun countCopiesOfPc(pcId: Uuid) = error("unused")
}

class KnowledgePortingTest {
    private val store = PortingKnowledgeStore()
    private val known = mutableMapOf<Uuid, EntitySummary>()
    private val porting = KnowledgePorting(store, KnowledgeDirectory { known[it] }, testRoles)
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val at = { n: Long -> Instant.fromEpochMilliseconds(1_700_000_000_000 + n * 1_000) }

    private val port = EntityRef(EntityType.LOCATION, Uuid.generateV7())
    private val smith = EntityRef(EntityType.CHARACTER_CLASS, Uuid.generateV7())
    private val gone = EntityRef(EntityType.ORGANIZATION, Uuid.generateV7())
    private val lyra = EntityRef(EntityType.PC, Uuid.generateV7())

    init {
        known[port.id] = EntitySummary(port, "Puerto")
        known[smith.id] = EntitySummary(smith, "Herrera")
    }

    @Test
    fun `owns the block key and section of sources and the copies of PCs`() {
        assertEquals(listOf("conocimiento_comun_modificado"), porting.keys(EntityType.LOCATION).map { it.name })
        assertEquals(listOf("conocimiento_comun_modificado"), porting.keys(EntityType.ORGANIZATION).map { it.name })
        assertEquals(listOf("conocimiento_comun_modificado"), porting.keys(EntityType.CHARACTER_CLASS).map { it.name })
        assertEquals(listOf("conocimiento_comun_modificado"), porting.keys(EntityType.WORLD_CONCEPT).map { it.name })
        assertEquals(listOf("Conocimiento común"), porting.sections(EntityType.WORLD_CONCEPT).map { it.heading })
        assertEquals(listOf("Conocimiento común"), porting.sections(EntityType.CHARACTER_CLASS).map { it.heading })
        assertEquals(listOf("sabe"), porting.keys(EntityType.PC).map { it.name })
        val copies = porting.sections(EntityType.PC).single()
        assertEquals("Lo que sabe", copies.heading)
        assertTrue(copies.copies)
        assertTrue(porting.keys(EntityType.NPC).isEmpty() && porting.sections(EntityType.INFORMATION).isEmpty())
        val entry = porting.keys(EntityType.PC).single().entry
        assertEquals(listOf("origen", "origen_id", "nombre_origen", "copiado"), entry.map { it.name })
        assertEquals(listOf(false, false, true, true), entry.map { it.required })
    }

    private fun portingWith(
        type: EntityType,
        role: KnowledgeRole,
    ) = KnowledgePorting(store, KnowledgeDirectory { known[it] }, KnowledgeRoles(mapOf(type to role)))

    @Test
    fun `a source type has the keys and the section of the block`() {
        val source = portingWith(EntityType.NPC, KnowledgeRole.SOURCE)

        assertEquals(listOf("conocimiento_comun_modificado"), source.keys(EntityType.NPC).map { it.name })
        assertEquals(listOf("Conocimiento común"), source.sections(EntityType.NPC).map { it.heading })
    }

    @Test
    fun `a holder type has the keys and the section of the copies`() {
        val holder = portingWith(EntityType.NPC, KnowledgeRole.HOLDER)

        assertEquals(listOf("sabe"), holder.keys(EntityType.NPC).map { it.name })
        assertTrue(holder.sections(EntityType.NPC).single().copies)
    }

    @Test
    fun `a type with no role has no keys and no sections`() {
        val none = portingWith(EntityType.INFORMATION, KnowledgeRole.NONE)

        assertTrue(none.keys(EntityType.INFORMATION).isEmpty())
        assertTrue(none.sections(EntityType.INFORMATION).isEmpty())
    }

    @Test
    fun `a block exports with its text and the time it was written`() {
        store.saveBlock(CommonKnowledgeBlock(port, "Se sabe", at(1)))
        val part = porting.export().single()
        assertEquals(port, part.ref)
        assertEquals(at(1), part.header.moment("conocimiento_comun_modificado"))
        assertEquals(listOf(PortableText("Conocimiento común", "Se sabe")), part.texts)
    }

    @Test
    fun `copies of existing and deleted sources export with and without a path`() {
        store.saveCopy(CommonKnowledgeCopy(lyra.id, port, "Puerto", "Del puerto", at(3)))
        store.saveCopy(CommonKnowledgeCopy(lyra.id, gone, "Orden antigua", "De la orden", at(4)))
        val part = porting.export().single()
        val entries = part.header.entries("sabe")
        val fromPort = entries.first { it.fields.reference("origen") != null }.fields
        assertEquals(at(3), fromPort.moment("copiado"))
        val fromGone = entries.first { it.fields.reference("origen") == null }.fields
        assertEquals(gone.id.toString(), fromGone.text("origen_id"))
        assertEquals("Orden antigua", fromGone.text("nombre_origen"))
        val copies = part.texts.single().copies
        assertEquals(
            setOf(
                PortableCopy(port, port.id, "Puerto", "Del puerto"),
                PortableCopy(null, gone.id, "Orden antigua", "De la orden"),
            ),
            copies.toSet(),
        )
        assertEquals("", part.texts.single().markdown)
    }

    @Test
    fun `import keeps blocks, copies, times and the copy of a deleted source, and the state is recomputed`() {
        store.saveBlock(CommonKnowledgeBlock(port, "Nuevo texto", at(5)))
        store.saveCopy(CommonKnowledgeCopy(lyra.id, port, "Puerto", "Texto viejo", at(3)))
        store.saveCopy(CommonKnowledgeCopy(lyra.id, gone, "Orden antigua", "De la orden", at(4)))
        val exported = porting.export()
        val other = PortingKnowledgeStore()
        KnowledgePorting(other, KnowledgeDirectory { known[it] }, testRoles).import(exported, now)
        assertEquals(store.blocks, other.blocks)
        assertEquals(store.copies, other.copies)
        assertEquals(
            CopyState.OUTDATED,
            copyStateOf(other.findCopy(lyra.id, port.id), other.findBlock(port.id)),
        )
        assertEquals(exported, KnowledgePorting(other, KnowledgeDirectory { known[it] }, testRoles).export())
    }

    @Test
    fun `a block over 20000 characters is an error of its file and 20000 is accepted`() {
        val concept = EntityRef(EntityType.WORLD_CONCEPT, Uuid.generateV7())

        fun part(length: Int) =
            PortablePart(concept, emptyMap(), listOf(PortableText("Conocimiento común", "x".repeat(length))))
        assertEquals(emptyList(), porting.check(listOf(part(20_000)), setOf(concept)))
        val problem = porting.check(listOf(part(20_001)), setOf(concept)).single()
        assertEquals("el conocimiento común supera los 20 000 caracteres", problem.message)
        assertEquals(concept, problem.ref)
        assertTrue(!problem.warning)
    }

    @Test
    fun `a missing block time takes the import time`() {
        porting.import(
            listOf(PortablePart(smith, emptyMap(), listOf(PortableText("Conocimiento común", "Forjan")))),
            now,
        )
        assertEquals(now, store.findBlock(smith.id)?.updatedAt)
    }

    @Test
    fun `an entry is paired with its subsection by source, not by position`() {
        val entries =
            listOf(
                entry(port, "Puerto", at(1)),
                entry(null, "Orden antigua", at(2), gone.id),
            )
        val part =
            PortablePart(
                lyra,
                mapOf("sabe" to PortableValue.Items(entries)),
                listOf(
                    PortableText(
                        "Lo que sabe",
                        "",
                        listOf(
                            PortableCopy(null, Uuid.NIL, "Orden antigua", "De la orden"),
                            PortableCopy(port, port.id, "Puerto", "Del puerto"),
                        ),
                    ),
                ),
            )
        assertTrue(porting.check(listOf(part), setOf(port, lyra)).isEmpty())
        porting.import(listOf(part), now)
        assertEquals("Del puerto", store.findCopy(lyra.id, port.id)?.text)
        assertEquals("De la orden", store.findCopy(lyra.id, gone.id)?.text)
        assertEquals(EntityType.ORGANIZATION, store.findCopy(lyra.id, gone.id)?.source?.type)
    }

    @Test
    fun `an origen_id that is an entity of the campaign takes its type`() {
        val part =
            PortablePart(
                lyra,
                mapOf("sabe" to PortableValue.Items(listOf(entry(null, "Herrera", at(1), smith.id)))),
                listOf(PortableText("Lo que sabe", "", listOf(PortableCopy(null, Uuid.NIL, "Herrera", "Forjan")))),
            )
        porting.import(listOf(part), now)
        assertEquals(smith, store.findCopy(lyra.id, smith.id)?.source)
    }

    @Test
    fun `problems of copies are reported with their line`() {
        val noSource = PortableValue.Entry(mapOf("nombre_origen" to PortableValue.Text("Sin origen")), line = 4)
        val twice = listOf(entry(port, "Puerto", at(1), line = 5), entry(port, "Puerto", at(2), line = 6))
        val part =
            PortablePart(
                lyra,
                mapOf("sabe" to PortableValue.Items(listOf(noSource) + twice)),
                listOf(
                    PortableText(
                        "Lo que sabe",
                        "",
                        listOf(
                            PortableCopy(port, port.id, "Puerto", "Del puerto"),
                            PortableCopy(null, Uuid.NIL, "Fantasma", "x"),
                        ),
                    ),
                ),
            )
        val problems = porting.check(listOf(part), setOf(port, lyra))
        val errors = problems.filter { !it.warning }
        assertEquals(listOf(4, 6), errors.map { it.line })
        assertTrue(problems.filter { it.warning }.isNotEmpty())
    }

    @Test
    fun `knowledge names no entity`() {
        assertNull(porting.nameOf(PortablePart(port, emptyMap())))
    }

    private fun entry(
        source: EntityRef?,
        name: String,
        copied: Instant,
        sourceId: Uuid? = null,
        line: Int? = null,
    ) = PortableValue.Entry(
        buildMap {
            source?.let { put("origen", PortableValue.Reference(it)) }
            sourceId?.let { put("origen_id", PortableValue.Text(it.toString())) }
            put("nombre_origen", PortableValue.Text(name))
            put("copiado", PortableValue.Moment(copied))
        },
        line,
    )
}
