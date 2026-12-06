// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.information.domain

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** The longest title of an information item, in characters (FR-001). */
const val TITLE_MAX = 120

/** The longest text of an information item, in characters (FR-001). */
const val TEXT_MAX = 20_000

/** Length of the name an untitled item shows (FR-002). */
const val EXCERPT_MAX = 60

private const val ELLIPSIS = "…"

/**
 * An information item: a fact, rumour or datum of the world (spec 006). Only [text] (Markdown) is required; [draft]
 * marks it as not yet canon and [rumor] as a belief that may be false (FR-009).
 */
data class InfoItem(
    val id: Uuid,
    val title: String?,
    val text: String,
    val draft: Boolean,
    val rumor: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    val ref: EntityRef get() = EntityRef(EntityType.INFORMATION, id)

    /**
     * The name of the item (FR-002): its title or, without one, the first [EXCERPT_MAX] characters of its text
     * without Markdown syntax ([plain] converts it), cut at a word boundary and followed by "…" when cut.
     */
    fun displayName(plain: (String) -> String): String = title ?: excerpt(plain(text))

    /**
     * The search document: the title as `name` when there is one, the text as Markdown (FR-016, FR-018) and, when
     * the text has strong-emphasis spans, `emphasis` with their plain text ([emphasisOf] extracts it; spec 007
     * FR-016).
     */
    fun toSearchDocument(emphasisOf: (String) -> String): SearchDocument =
        SearchDocument(
            ref,
            buildList {
                title?.let { add(SearchField("name", it, secret = false)) }
                add(SearchField("text", text, secret = false, markdown = true))
                emphasisOf(text).takeIf { it.isNotBlank() }?.let { add(SearchField("emphasis", it, secret = false)) }
            },
        )
}

private fun excerpt(plainText: String): String {
    val flat = plainText.split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
    if (flat.length <= EXCERPT_MAX) return flat
    val window = flat.substring(0, EXCERPT_MAX)
    val cut = if (flat[EXCERPT_MAX] == ' ') window else window.substringBeforeLast(' ', window)
    return cut.trimEnd() + ELLIPSIS
}
