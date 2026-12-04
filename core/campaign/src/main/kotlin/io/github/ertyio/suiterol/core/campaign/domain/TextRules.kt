// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.domain

/**
 * Text limits and trimming shared by campaigns, NPCs and locations (spec 004 §4, FR-002, FR-011).
 * Values are trimmed; a text made only of spaces is empty.
 */
object TextRules {
    const val NAME_MAX = 120
    const val DISAMBIGUATOR_MAX = 60
    const val TAG_MAX = 40
    const val CAMPAIGN_DESCRIPTION_MAX = 500
    const val LONG_TEXT_MAX = 10_000

    /**
     * Runs [block], which checks fields through a [Checker]; throws [InvalidFields] naming every
     * invalid field if any check failed, otherwise returns the block's result.
     */
    fun <T> validate(block: Checker.() -> T): T {
        val checker = Checker()
        val result = checker.block()
        if (checker.errors.isNotEmpty()) throw InvalidFields(checker.errors.toList())
        return result
    }

    /** Collects the errors of the fields it checks. */
    class Checker internal constructor() {
        internal val errors = mutableListOf<FieldError>()

        /** A required text of 1..[max] characters after trimming. Returns the trimmed text. */
        fun required(
            field: String,
            value: String,
            max: Int,
        ): String {
            val text = value.trim()
            if (text.isEmpty()) {
                errors += FieldError(field, FieldErrorCode.REQUIRED)
            } else if (text.length > max) {
                errors += FieldError(field, FieldErrorCode.TOO_LONG)
            }
            return text
        }

        /** An optional text of at most [max] characters; blank or null becomes null. */
        fun optional(
            field: String,
            value: String?,
            max: Int,
        ): String? {
            val text = value?.trim().orEmpty()
            if (text.isEmpty()) return null
            if (text.length > max) errors += FieldError(field, FieldErrorCode.TOO_LONG)
            return text
        }

        /**
         * Free tags: each trimmed, 1..[max] characters; repeated tags (same-name rule) are dropped,
         * keeping the first. Returns the kept tags in order.
         */
        fun tags(
            field: String,
            values: List<String>,
            max: Int,
        ): List<String> {
            val seen = mutableSetOf<NameKey>()
            val kept = mutableListOf<String>()
            for (value in values) {
                val tag = required(field, value, max)
                if (tag.isNotEmpty() && seen.add(NameKey.of(tag))) kept += tag
            }
            return kept
        }
    }
}
