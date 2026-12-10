// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.information

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.flag
import io.github.ertyio.suiterol.features.information.application.InfoItemPorting
import io.github.ertyio.suiterol.features.information.application.InfoItemRepository
import io.github.ertyio.suiterol.features.information.application.PlainText
import io.github.ertyio.suiterol.features.information.domain.InfoItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class PortingInfoStore : InfoItemRepository {
    val rows = linkedMapOf<Uuid, InfoItem>()

    override fun insert(item: InfoItem) {
        rows[item.id] = item
    }

    override fun all(
        draft: Boolean?,
        rumor: Boolean?,
    ): List<InfoItem> = rows.values.toList()

    override fun find(id: Uuid): InfoItem? = rows[id]

    override fun update(item: InfoItem) = error("unused")

    override fun delete(id: Uuid) = error("unused")

    override fun count(): Int = rows.size
}

private object PlainAsIs : PlainText {
    override fun convert(markdown: String): String = markdown

    override fun emphasis(markdown: String): String = ""
}

class InfoItemPortingTest {
    private val store = PortingInfoStore()
    private val porting = InfoItemPorting(store, PlainAsIs)
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val created = Instant.parse("2026-01-02T03:04:05Z")

    private fun part(
        title: String?,
        text: String?,
    ) = PortablePart(
        EntityRef(EntityType.INFORMATION, Uuid.generateV7()),
        listOfNotNull(title?.let { "titulo" to PortableValue.Text(it, line = 2) }).toMap(),
        listOfNotNull(text?.let { PortableText(null, it) }),
    )

    @Test
    fun `owns the informacion keys and the text without heading`() {
        assertEquals(
            listOf("titulo", "borrador", "rumor", "creado", "modificado"),
            porting.keys(EntityType.INFORMATION).map { it.name },
        )
        assertEquals(listOf(""), porting.sections(EntityType.INFORMATION).map { it.heading })
        assertTrue(porting.keys(EntityType.NPC).isEmpty())
    }

    @Test
    fun `exports drafts and rumours and imports them back`() {
        val item =
            InfoItem(
                Uuid.generateV7(),
                "Faro",
                "Arde",
                draft = true,
                rumor = true,
                createdAt = created,
                updatedAt = now,
            )
        val plain = InfoItem(Uuid.generateV7(), null, "Solo texto", false, false, created, created)
        store.insert(item)
        store.insert(plain)
        val exported = porting.export()
        assertEquals(setOf(true), exported.mapNotNull { it.header.flag("borrador") }.toSet())
        assertTrue(exported.first { it.ref.id == plain.id }.header.flag("rumor") == null)
        val other = PortingInfoStore()
        InfoItemPorting(other, PlainAsIs).import(exported, now)
        assertEquals(item, other.find(item.id))
        assertEquals(plain, other.find(plain.id))
        assertEquals(exported, InfoItemPorting(other, PlainAsIs).export())
    }

    @Test
    fun `an item without text, or with a text that is too long, is an error`() {
        assertEquals(1, porting.check(listOf(part("Faro", null)), emptySet()).size)
        assertEquals(1, porting.check(listOf(part(null, "  ")), emptySet()).size)
        assertEquals(1, porting.check(listOf(part(null, "x".repeat(20_001))), emptySet()).size)
        assertEquals(1, porting.check(listOf(part("t".repeat(121), "texto")), emptySet()).size)
        assertTrue(porting.check(listOf(part("Faro", "texto")), emptySet()).isEmpty())
    }

    @Test
    fun `the name is the title or else the first words of the text`() {
        assertEquals("Faro", porting.nameOf(part("Faro", "Arde")))
        val long = "palabra ".repeat(20).trim()
        val name = porting.nameOf(part(null, long))!!
        assertTrue(name.endsWith("…") && name.length <= 61)
        assertNull(porting.nameOf(part("Faro", "x").let { it.copy(ref = EntityRef(EntityType.NPC, it.ref.id)) }))
    }
}
