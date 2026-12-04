// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.features.search.domain.allowedEdits
import io.github.ertyio.suiterol.features.search.domain.fuzzyCandidates
import io.github.ertyio.suiterol.features.search.domain.minimumTermLength
import io.github.ertyio.suiterol.features.search.domain.optimalStringAlignment
import io.github.ertyio.suiterol.features.search.domain.searchedWords
import kotlin.test.Test
import kotlin.test.assertEquals

class FuzzyMatchingTest {
    @Test
    fun `thresholds are 0 below 4, 1 up to 7 and 2 from 8`() {
        assertEquals(listOf(0, 0, 1, 1, 1, 1, 2, 2), listOf(1, 3, 4, 5, 6, 7, 8, 12).map(::allowedEdits))
    }

    @Test
    fun `distance counts insertion deletion substitution and adjacent swap as one`() {
        assertEquals(0, optimalStringAlignment("elira", "elira"))
        assertEquals(1, optimalStringAlignment("elira", "ellira"))
        assertEquals(1, optimalStringAlignment("elira", "elra"))
        assertEquals(1, optimalStringAlignment("elira", "elora"))
        assertEquals(1, optimalStringAlignment("elira", "eliar"))
        assertEquals(3, optimalStringAlignment("ca", "abc"))
        assertEquals(5, optimalStringAlignment("", "abcde"))
    }

    @Test
    fun `a typo and a swap match the beginning of a word`() {
        val vocabulary = listOf("elira", "puerto", "gris", "bartolomeo")
        assertEquals(listOf("elira"), fuzzyCandidates("elria", vocabulary))
        assertEquals(listOf("elira"), fuzzyCandidates("eliar", vocabulary))
        assertEquals(listOf("puerto"), fuzzyCandidates("pueto", vocabulary))
        assertEquals(listOf("bartolomeo"), fuzzyCandidates("brato", vocabulary))
    }

    @Test
    fun `two typos match only words of 8 or more characters`() {
        assertEquals(listOf("ventormenta"), fuzzyCandidates("vemtormemta", listOf("ventormenta")))
        assertEquals(emptyList(), fuzzyCandidates("alria", listOf("elira")))
    }

    @Test
    fun `short words have no candidates`() {
        assertEquals(emptyList(), fuzzyCandidates("ama", listOf("ana")))
    }

    @Test
    fun `terms that the prefix match already finds are left out`() {
        assertEquals(listOf("mara"), fuzzyCandidates("marta", listOf("marta", "martan", "mara")))
    }

    @Test
    fun `terms too short to hold the word are discarded`() {
        assertEquals(emptyList(), fuzzyCandidates("elira", listOf("eli")))
        assertEquals(4, minimumTermLength("elira"))
        assertEquals(3, minimumTermLength("ana"))
    }

    @Test
    fun `searched words are folded and split`() {
        assertEquals(listOf("bahia", "del", "faro"), searchedWords("  Bahía, del  BAHIA faro!"))
        assertEquals(emptyList(), searchedWords("  ... "))
    }
}
