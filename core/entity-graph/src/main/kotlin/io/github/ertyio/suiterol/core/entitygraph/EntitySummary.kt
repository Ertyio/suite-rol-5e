// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

/** What lists and search show about an entity: its [ref], [name] and an optional [disambiguator]. */
data class EntitySummary(
    val ref: EntityRef,
    val name: String,
    val disambiguator: String? = null,
)
