// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.domain

/** Longest fragment shown for a result, in characters, ellipses included (plan 004 section 5). */
const val MAX_FRAGMENT_LENGTH = 120

private const val ELLIPSIS = "…"
private const val CONTEXT_BEFORE = 30

/**
 * Shortens [parts] to at most [MAX_FRAGMENT_LENGTH] characters around the first highlighted part, adding
 * an ellipsis where text was cut. Adjacent parts with the same flag are merged.
 */
fun trimFragment(parts: List<FragmentPart>): List<FragmentPart> {
    val total = parts.sumOf { it.text.length }
    if (total <= MAX_FRAGMENT_LENGTH) return merge(parts)
    val firstHighlight = parts.takeWhile { !it.highlighted }.sumOf { it.text.length }
    val window = MAX_FRAGMENT_LENGTH - 2 * ELLIPSIS.length
    val start = (firstHighlight - CONTEXT_BEFORE).coerceIn(0, total - window)
    val end = start + window
    val out = mutableListOf<FragmentPart>()
    if (start > 0) out += FragmentPart(ELLIPSIS, false)
    var offset = 0
    for (part in parts) {
        val from = maxOf(start, offset)
        val to = minOf(end, offset + part.text.length)
        if (from < to) out += FragmentPart(part.text.substring(from - offset, to - offset), part.highlighted)
        offset += part.text.length
    }
    if (end < total) out += FragmentPart(ELLIPSIS, false)
    return merge(out)
}

private fun merge(parts: List<FragmentPart>): List<FragmentPart> {
    val out = mutableListOf<FragmentPart>()
    for (part in parts) {
        if (part.text.isEmpty()) continue
        val last = out.lastOrNull()
        if (last != null && last.highlighted == part.highlighted) {
            out[out.size - 1] = FragmentPart(last.text + part.text, part.highlighted)
        } else {
            out += part
        }
    }
    return out
}
