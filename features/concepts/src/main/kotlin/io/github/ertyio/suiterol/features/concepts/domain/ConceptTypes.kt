// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.concepts.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey

/**
 * Spec 014 FR-003: the starting types that start with [prefix] (ignoring case and accents), in their order, then the
 * [used] types that are not among them (by key), alphabetically by key; of the variants of one key, the first in
 * [used] (which comes in order of first use) is kept. At most [MAX_SUGGESTIONS].
 */
fun suggestTypes(
    prefix: String,
    used: List<String>,
): List<String> {
    val key = NameKey.of(prefix).value
    val starting = STARTING_TYPES.filter { NameKey.of(it).value.startsWith(key) }
    val startingKeys = STARTING_TYPES.map { NameKey.of(it) }.toSet()
    val own =
        used
            .filter { NameKey.of(it) !in startingKeys && NameKey.of(it).value.startsWith(key) }
            .groupBy { NameKey.of(it) }
            .map { (typeKey, variants) -> typeKey.value to variants.first() }
            .sortedBy { it.first }
            .map { it.second }
    return (starting + own).take(MAX_SUGGESTIONS)
}

/** The spelling of [typed] among [known] when one is equal ignoring case and accents, else [typed] trimmed. */
fun canonicalType(
    typed: String,
    known: List<String>,
): String {
    val key = NameKey.of(typed)
    return known.firstOrNull { NameKey.of(it) == key } ?: typed.trim()
}
