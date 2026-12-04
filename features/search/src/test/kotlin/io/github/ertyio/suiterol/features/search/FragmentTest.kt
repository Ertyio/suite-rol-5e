// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.features.search.domain.FragmentPart
import io.github.ertyio.suiterol.features.search.domain.MAX_FRAGMENT_LENGTH
import io.github.ertyio.suiterol.features.search.domain.trimFragment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FragmentTest {
    @Test
    fun `a short fragment is kept`() {
        val parts = listOf(FragmentPart("Puerto de ", false), FragmentPart("pescadores", true))
        assertEquals(parts, trimFragment(parts))
    }

    @Test
    fun `a long fragment is cut around the first highlight within the limit`() {
        val parts =
            listOf(
                FragmentPart("a".repeat(200), false),
                FragmentPart("match", true),
                FragmentPart("b".repeat(200), false),
            )
        val trimmed = trimFragment(parts)
        assertTrue(trimmed.sumOf { it.text.length } <= MAX_FRAGMENT_LENGTH)
        assertEquals(1, trimmed.count { it.highlighted })
        assertEquals("match", trimmed.single { it.highlighted }.text)
        assertTrue(trimmed.first().text.startsWith("…"))
        assertTrue(trimmed.last().text.endsWith("…"))
    }

    @Test
    fun `a highlight at the start is not preceded by an ellipsis`() {
        val trimmed = trimFragment(listOf(FragmentPart("match", true), FragmentPart("x".repeat(300), false)))
        assertEquals(FragmentPart("match", true), trimmed.first())
        assertTrue(trimmed.sumOf { it.text.length } <= MAX_FRAGMENT_LENGTH)
    }
}
