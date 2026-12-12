// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.features.links.domain.MentionTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class MentionTokensTest {
    private val id = Uuid.generateV7()
    private val other = Uuid.generateV7()

    @Test
    fun `renders and parses a token`() {
        val token = MentionTokens.render("Elira", id)
        assertEquals("@[Elira](entity:$id)", token)
        val parsed = MentionTokens.parse("Habla con $token ahora").single()
        assertEquals("Elira", parsed.name)
        assertEquals(id, parsed.id)
        assertEquals(token, "Habla con $token ahora".substring(parsed.start, parsed.end))
    }

    @Test
    fun `escapes brackets and backslashes in the name and reads them back`() {
        val token = MentionTokens.render("""Lobo] \ de [Hierro""", id)
        assertEquals("""@[Lobo\] \\ de \[Hierro](entity:$id)""", token)
        assertEquals("""Lobo] \ de [Hierro""", MentionTokens.parse(token).single().name)
    }

    @Test
    fun `reads a name with an unbalanced opening bracket`() {
        val token = MentionTokens.render("Lobo [de Hierro", id)
        assertEquals("@[Lobo \\[de Hierro](entity:$id)", token)
        assertEquals("Lobo [de Hierro", MentionTokens.parse(token).single().name)
    }

    @Test
    fun `finds several tokens and ignores malformed ones`() {
        val text =
            "@[A](entity:$id) @[B](entity:not-a-uuid) @[](entity:$id) @[C](entity:$id " +
                "@[D](http://x) @[E\nF](entity:$id) @[G](entity:$other)"
        assertEquals(listOf("A", "G"), MentionTokens.parse(text).map { it.name })
    }

    @Test
    fun `an unclosed token is text`() {
        assertEquals(emptyList(), MentionTokens.parse("@[Elira](entity:$id"))
        assertEquals(emptyList(), MentionTokens.parse("@[Elira"))
        assertEquals(emptyList(), MentionTokens.parse("no tokens here @ [x]"))
    }

    @Test
    fun `rewrite replaces the chosen tokens and keeps the rest of the text`() {
        val text = "uno @[A](entity:$id) dos @[B](entity:$other) tres"
        val result = MentionTokens.rewrite(text) { if (it.id == id) MentionTokens.render("Nuevo", id) else null }
        assertEquals("uno @[Nuevo](entity:$id) dos @[B](entity:$other) tres", result)
        assertEquals(text, MentionTokens.rewrite(text) { null })
    }

    @Test
    fun `plain text turns the tokens of one entity into their stored name`() {
        val text = "@[Elira](entity:$id) y @[Bran](entity:$other) y @[Elira](entity:$id)"
        assertEquals("Elira y @[Bran](entity:$other) y Elira", MentionTokens.toPlainText(text, id))
    }

    @Test
    fun `an own-text token renders and parses with the marker`() {
        val text = MentionTokens.render("la [vieja] posada", id, ownText = true)
        assertEquals("@[la \\[vieja\\] posada](entity:$id?own)", text)
        val token = MentionTokens.parse("a $text b").single()
        assertEquals("la [vieja] posada", token.name)
        assertEquals(true, token.ownText)
        assertEquals(2 to 2 + text.length, token.start to token.end)
        assertEquals(false, MentionTokens.parse(MentionTokens.render("X", id)).single().ownText)
    }

    @Test
    fun `a token with an unknown marker is text`() {
        assertEquals(emptyList(), MentionTokens.parse("@[A](entity:$id?other)"))
        assertEquals(emptyList(), MentionTokens.parse("@[A](entity:$id?own"))
    }

    @Test
    fun `plain text of an entity keeps the shown text of own-text tokens`() {
        val text = "@[la posada](entity:$id?own) y @[Elira](entity:$id)"
        assertEquals("la posada y Elira", MentionTokens.toPlainText(text, id))
    }
}
