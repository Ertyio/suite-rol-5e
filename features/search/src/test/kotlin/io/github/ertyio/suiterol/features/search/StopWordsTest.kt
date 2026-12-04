// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.features.search.domain.STOP_WORDS
import io.github.ertyio.suiterol.features.search.domain.searchedWords
import io.github.ertyio.suiterol.features.search.domain.withoutStopWords
import kotlin.test.Test
import kotlin.test.assertEquals

class StopWordsTest {
    @Test
    fun `the list is exactly the confirmed one`() {
        val expected =
            "el la los las lo un una unos unas a al de del en con por para sin sobre " +
                "entre hacia desde hasta y e o u ni que"
        assertEquals(expected.split(" ").toSet(), STOP_WORDS)
    }

    @Test
    fun `stop words are removed when another word exists, in any case and accent`() {
        assertEquals(listOf("faro", "bahia"), withoutStopWords(searchedWords("EL Faro de la Bahía")))
        assertEquals(listOf("lago"), withoutStopWords(searchedWords("Él Lago")))
    }

    @Test
    fun `when every word is a stop word they are kept`() {
        assertEquals(listOf("el"), withoutStopWords(searchedWords("el")))
        assertEquals(listOf("de", "la"), withoutStopWords(searchedWords("De la")))
    }
}
