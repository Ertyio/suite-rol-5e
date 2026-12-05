// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

/**
 * What lists and search show about an entity: its [ref], [name] and an optional [disambiguator].
 * [inactive] is set only for inactive player characters; [draft] and [rumor] only for information items.
 */
data class EntitySummary(
    val ref: EntityRef,
    val name: String,
    val disambiguator: String? = null,
    val inactive: Boolean = false,
    val draft: Boolean = false,
    val rumor: Boolean = false,
)
