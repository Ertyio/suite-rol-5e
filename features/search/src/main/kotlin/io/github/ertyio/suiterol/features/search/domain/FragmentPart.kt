// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.domain

/** A piece of a field text; [highlighted] marks the part that matched the search. */
data class FragmentPart(
    val text: String,
    val highlighted: Boolean,
)
