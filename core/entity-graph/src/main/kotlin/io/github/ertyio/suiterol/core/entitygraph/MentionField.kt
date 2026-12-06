// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

/**
 * The long texts of an entity that can hold mentions (spec 007). [stored] is the value kept in the `field` column
 * of a `MENTION` link and the name of the text in the HTTP contract.
 */
enum class MentionField(
    val stored: String,
) {
    /** The description of an NPC, location, organization or PC. */
    DESCRIPTION("description"),

    /** The secret of an NPC, location or organization. */
    SECRET("secret"),

    /** The bonds of a PC. */
    BONDS("bonds"),

    /** The text of an information item. */
    TEXT("text"),

    /** The common knowledge block of an organization, a location or a class (spec 008). */
    COMMON_KNOWLEDGE("commonKnowledge"),
    ;

    companion object {
        /** The field whose [stored] value is [value], or null when there is none. */
        fun fromStored(value: String): MentionField? = entries.firstOrNull { it.stored == value }
    }
}
