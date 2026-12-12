// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownPlainTextTest {
    private val converter = MarkdownPlainText()

    @Test
    fun `emphasis marks are dropped`() {
        assertEquals("bold and italic and strong", converter.convert("**bold** and *italic* and __strong__"))
    }

    @Test
    fun `heading markers are dropped and the heading ends a line`() {
        assertEquals("Title\nSubtitle\nbody", converter.convert("# Title\n\n### Subtitle\n\nbody"))
    }

    @Test
    fun `nested lists lose their markers and keep one item per line`() {
        val markdown = "- one\n  - nested a\n  - nested b\n- two\n\n1. first\n2. second"
        assertEquals("one\nnested a\nnested b\ntwo\nfirst\nsecond", converter.convert(markdown))
    }

    @Test
    fun `a link keeps its text and drops its address`() {
        assertEquals("see the guild now", converter.convert("see [the guild](https://example.org/g) now"))
    }

    @Test
    fun `a script tag comes out as literal text`() {
        assertEquals("<script>alert(1)</script>", converter.convert("<script>alert(1)</script>"))
        assertEquals("a <b>x</b> c", converter.convert("a <b>x</b> c"))
    }

    @Test
    fun `a single line break is kept`() {
        assertEquals("line one\nline two", converter.convert("line one\nline two"))
        assertEquals("line one\nline two", converter.convert("line one  \nline two"))
    }

    @Test
    fun `an empty string stays empty`() {
        assertEquals("", converter.convert(""))
    }

    @Test
    fun `escaped characters are unescaped`() {
        assertEquals("2 * 3 = 6", converter.convert("2 \\* 3 = 6"))
    }

    @Test
    fun `the same converter serves the ports of search and of information`() {
        val search: io.github.ertyio.suiterol.features.search.application.PlainText = converter
        val information: io.github.ertyio.suiterol.features.information.application.PlainText = converter
        assertEquals("one two", search.convert("**one** two"))
        assertEquals("one two", information.convert("**one** two"))
    }

    private val id = "0190a1b2-c3d4-7e5f-8a9b-0c1d2e3f4a5b"

    @Test
    fun `a mention token comes out as its name without the at sign or the address`() {
        assertEquals("Elira prometió volver", converter.convert("@[Elira](entity:$id) prometió volver"))
        assertEquals("Hola Elira y Bran", converter.convert("Hola @[Elira](entity:$id) y @[Bran](entity:$id)"))
        assertEquals("a bold Elira", converter.convert("a **bold** @[Elira](entity:$id)"))
    }

    @Test
    fun `a mention token with an escaped bracket keeps the bracket`() {
        assertEquals("El Lobo] ruge", converter.convert("El @[Lobo\\]](entity:$id) ruge"))
    }

    @Test
    fun `a mention token with an escaped unbalanced opening bracket keeps the bracket`() {
        assertEquals("El Lobo [de Hierro ruge", converter.convert("El @[Lobo \\[de Hierro](entity:$id) ruge"))
    }

    @Test
    fun `an ordinary link next to a token keeps only its text and an at sign of its own stays`() {
        assertEquals(
            "see the guild and Elira",
            converter.convert("see [the guild](https://example.org/g) and @[Elira](entity:$id)"),
        )
        assertEquals("write to @the guild", converter.convert("write to @[the guild](https://example.org/g)"))
    }

    @Test
    fun `emphasis gives the plain text of each strong span, one per line`() {
        assertEquals("tesoro\nfaro", converter.emphasis("Hay un **tesoro** y __faro__ y *cursiva*"))
        assertEquals("", converter.emphasis("sin negrita, solo *cursiva* y `**codigo**`"))
        assertEquals("", converter.emphasis(""))
        assertEquals("uno dos", converter.emphasis("**uno dos**"))
    }

    @Test
    fun `a mention token inside bold is indexed as the name of the entity`() {
        assertEquals("Elira", converter.emphasis("Dicen que **@[Elira](entity:$id)** huyó"))
        assertEquals("la Elira vieja", converter.emphasis("**la @[Elira](entity:$id) vieja**"))
    }

    @Test
    fun `a nested strong span is taken once`() {
        assertEquals("a b c", converter.emphasis("**a __b__ c**"))
    }

    @Test
    fun `an alias mark comes out as its content, bold inside included`() {
        assertEquals("Es la Hermandad.", converter.convert("Es [la **Hermandad**]{.alias}."))
        assertEquals("Hermandad", converter.emphasis("Es [la **Hermandad**]{.alias}."))
        assertEquals("Hermandad", converter.emphasis("Es la [**Hermandad**]{.alias}."))
        assertEquals("", converter.emphasis("Es [la Hermandad]{.alias}."))
        assertEquals("a ]b", converter.convert("[a \\]b]{.alias}"))
    }

    @Test
    fun `a literal escaped alias mark stays visible as text`() {
        assertEquals("[x]{.alias}", converter.convert("\\[x]{.alias}"))
    }
}
