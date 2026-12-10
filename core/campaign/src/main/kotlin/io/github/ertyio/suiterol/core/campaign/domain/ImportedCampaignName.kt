// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.domain

/** The name of a campaign created by an import (spec 013 FR-015). */
object ImportedCampaignName {
    private const val SUFFIX = "importada"
    private const val FIRST_NUMBER = 2

    /**
     * [name] when no campaign has it; otherwise `<name> (importada)`, then `<name> (importada 2)`, `(importada 3)`...,
     * the first one that is not [taken] (compared by [NameKey]). A name that would be longer than
     * [TextRules.NAME_MAX] is cut before the suffix.
     */
    fun of(
        name: String,
        taken: (NameKey) -> Boolean,
    ): String {
        val base = name.trim()
        if (!taken(NameKey.of(base))) return base
        var number = 1
        while (true) {
            val suffix = if (number == 1) " ($SUFFIX)" else " ($SUFFIX $number)"
            val candidate = base.take(TextRules.NAME_MAX - suffix.length).trimEnd() + suffix
            if (!taken(NameKey.of(candidate))) return candidate
            number = if (number == 1) FIRST_NUMBER else number + 1
        }
    }
}
