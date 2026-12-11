// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.uuid.Uuid

class CharacterClassSearchDocumentTest {
    private val characterClass =
        CharacterClass(Uuid.random(), "Pícaro", Instant.fromEpochMilliseconds(0), Instant.fromEpochMilliseconds(0))

    @Test
    fun `without a block the document holds only the name`() {
        assertEquals(listOf("name"), characterClass.toSearchDocument(null, null).fields.map { it.key })
        assertEquals(listOf("name"), characterClass.toSearchDocument("  ", "").fields.map { it.key })
    }

    @Test
    fun `the description is a Markdown field after the name and a blank one is left out`() {
        val described = characterClass.copy(description = "Templan **el metal**")
        val fields = described.toSearchDocument("Bloque", null).fields
        assertEquals(listOf("name", "description", "commonKnowledge"), fields.map { it.key })
        assertEquals(listOf(false, true, true), fields.map { it.markdown })
        assertEquals(listOf(false, false, false), fields.map { it.secret })
        val blank = characterClass.copy(description = "  ").toSearchDocument(null, null)
        assertEquals(listOf("name"), blank.fields.map { it.key })
    }

    @Test
    fun `the block is Markdown and its emphasis plain text`() {
        val fields = characterClass.toSearchDocument("Hola **mundo**", "mundo").fields
        assertEquals(listOf("name", "commonKnowledge", "commonKnowledgeEmphasis"), fields.map { it.key })
        assertEquals(listOf(false, true, false), fields.map { it.markdown })
        assertEquals(listOf(false, false, false), fields.map { it.secret })
    }

    @Test
    fun `orders by name key then id`() {
        val a = CharacterClassRef(Uuid.random(), "árbol")
        val b = CharacterClassRef(Uuid.random(), "Barro")
        assertEquals(listOf(a, b), listOf(b, a).sortedWith(characterClassOrder))
    }
}
