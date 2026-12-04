// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey

/** The fields whose matches count as a match "in the name" (FR-024): the name and its disambiguator. */
val NAME_GROUP: Set<String> = setOf("name", "disambiguator")

private val NOT_WORD = Regex("[^\\p{L}\\p{N}]+")

/**
 * The searched words of [text]: split on anything that is not a letter or digit, lowercased and without
 * diacritics (the same folding as the index), without repeats, in order of appearance.
 */
fun searchedWords(text: String): List<String> =
    text
        .split(NOT_WORD)
        .filter { it.isNotEmpty() }
        .map { NameKey.of(it).value }
        .distinct()
