// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.features.search.domain.AliasMarks
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec 017 FR-003, FR-007, FR-016: the alias marks of a Markdown text. */
class AliasMarksTest {
    @Test
    fun `reads every alias in order, trimmed`() {
        assertEquals(
            listOf("la Hermandad", "el Faro"),
            AliasMarks.aliases("Es [ la Hermandad ]{.alias} y también [el Faro]{.alias}."),
        )
    }

    @Test
    fun `keeps the bold inside an alias as Markdown`() {
        assertEquals(listOf("la **Hermandad**"), AliasMarks.aliases("[la **Hermandad**]{.alias}"))
    }

    @Test
    fun `bold alone and an ordinary link are not aliases`() {
        assertEquals(emptyList(), AliasMarks.aliases("**Hermandad** y [web](https://example.com) y [x]{.otro}"))
    }

    @Test
    fun `a blank alias is ignored`() {
        assertEquals(listOf("b"), AliasMarks.aliases("[  ]{.alias} [b]{.alias}"))
    }

    @Test
    fun `an escaped bracket belongs to the content`() {
        assertEquals(listOf("a\\]b"), AliasMarks.aliases("[a\\]b]{.alias}"))
    }

    @Test
    fun `a literal escaped mark typed as text is not an alias`() {
        assertEquals(emptyList(), AliasMarks.aliases("\\[x]{.alias}"))
        assertEquals(listOf("x"), AliasMarks.aliases("\\\\[x]{.alias}"))
    }

    @Test
    fun `an alias never holds a mention nor a line break`() {
        val id = "0197a000-0000-7000-8000-000000000001"
        assertEquals(emptyList(), AliasMarks.aliases("[ver @[Elira](entity:$id)]{.alias}"))
        assertEquals(emptyList(), AliasMarks.aliases("[uno\ndos]{.alias}"))
    }

    @Test
    fun `unmark replaces each mark by its content and leaves the rest`() {
        assertEquals(
            "Es la **Hermandad** y [x](http://y) y \\[z]{.alias}",
            AliasMarks.unmark("Es [la **Hermandad**]{.alias} y [x](http://y) y \\[z]{.alias}"),
        )
        assertEquals("sin marcas", AliasMarks.unmark("sin marcas"))
    }
}
