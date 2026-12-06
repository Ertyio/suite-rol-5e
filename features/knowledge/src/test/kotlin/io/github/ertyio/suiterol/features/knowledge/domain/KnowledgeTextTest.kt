// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.knowledge.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class KnowledgeTextTest {
    private val id = Uuid.generateV7()
    private val other = Uuid.generateV7()

    @Test
    fun `plain texts are the same only when equal`() {
        assertTrue(KnowledgeText.sameKnowledge("Conocen la marca", "Conocen la marca"))
        assertFalse(KnowledgeText.sameKnowledge("Conocen la marca", "Conocen las marcas"))
    }

    @Test
    fun `a renamed mention keeps the knowledge`() {
        assertTrue(
            KnowledgeText.sameKnowledge("Habla con @[Elira](entity:$id).", "Habla con @[Elira la Vieja](entity:$id)."),
        )
    }

    @Test
    fun `a name with escaped brackets is read as one token`() {
        val escaped = "Ver @[A \\[x\\] \\\\ B](entity:$id) hoy"
        assertEquals("Ver @(entity:$id) hoy", KnowledgeText.reduced(escaped))
        assertTrue(KnowledgeText.sameKnowledge(escaped, "Ver @[Otro](entity:$id) hoy"))
    }

    @Test
    fun `a mention of another entity is another knowledge`() {
        assertFalse(KnowledgeText.sameKnowledge("@[Elira](entity:$id)", "@[Elira](entity:$other)"))
    }

    @Test
    fun `a token whose entity was deleted became text and differs`() {
        assertFalse(KnowledgeText.sameKnowledge("Habla con @[Elira](entity:$id).", "Habla con Elira."))
    }

    @Test
    fun `changed text around a mention differs`() {
        assertFalse(KnowledgeText.sameKnowledge("Ve a @[Elira](entity:$id) ya", "Ve a @[Elira](entity:$id) luego"))
    }

    @Test
    fun `malformed tokens stay as text`() {
        val badId = "@[Elira](entity:not-a-uuid)"
        val empty = "@[](entity:$id)"
        val unclosed = "@[Elira](entity:$id"
        val multiline = "@[Eli\nra](entity:$id)"
        for (text in listOf(badId, empty, unclosed, multiline)) assertEquals(text, KnowledgeText.reduced(text))
        assertFalse(KnowledgeText.sameKnowledge(badId, "@[Otro](entity:not-a-uuid)"))
    }

    @Test
    fun `several tokens are all reduced`() {
        assertEquals(
            "@(entity:$id) y @(entity:$other)",
            KnowledgeText.reduced("@[A](entity:$id) y @[B](entity:$other)"),
        )
    }

    @Test
    fun `a copy shows current names and the stored name of a deleted entity as text (FR-018)`() {
        val names = mapOf(id to "Elira [la Sabia]")
        assertEquals(
            "@[Elira \\[la Sabia\\]](entity:$id) y Bo[rin] mandan",
            KnowledgeText.withCurrentNames("@[Elira](entity:$id) y @[Bo\\[rin\\]](entity:$other) mandan") { names[it] },
        )
    }

    @Test
    fun `malformed tokens are kept when names are applied`() {
        val text = "@[Elira](entity:not-a-uuid) y @[](entity:$id)"
        assertEquals(text, KnowledgeText.withCurrentNames(text) { "X" })
    }
}
