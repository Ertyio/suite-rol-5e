// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

/**
 * One searchable field. [key] is one of `name`, `disambiguator`, `description`, `motivations`, `tags`;
 * a [secret] field is never shown to players. A [markdown] field holds Markdown and is indexed as plain text.
 */
data class SearchField(
    val key: String,
    val text: String,
    val secret: Boolean,
    val markdown: Boolean = false,
)

/** The searchable content of the entity [ref]. */
data class SearchDocument(
    val ref: EntityRef,
    val fields: List<SearchField>,
)
