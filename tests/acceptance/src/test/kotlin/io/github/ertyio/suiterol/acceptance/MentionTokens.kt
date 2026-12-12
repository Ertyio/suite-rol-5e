// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

/** The key under which the steps remember information items (see `InformationSteps`). */
internal const val INFORMATION_KEY = "information"

/** Entity type word of the scenarios -> the key the steps remember it under. Adds "información" to [Kind]. */
internal fun typeKey(word: String): String = if (word == "información") INFORMATION_KEY else Kind.ofSpanish(word).key

/** Entity type word of the scenarios -> its REST resource under `/api/campaigns/{id}/`. */
internal fun typePath(word: String): String = if (word == "información") "information" else Kind.ofSpanish(word).path

/**
 * Turns the placeholders the scenarios write into the stored token `@[Name](entity:<uuid>)` (spec 007 FR-003),
 * using the ids the steps already keep:
 *
 * - `@[Elira]`: the one entity of the current campaign whose display key is `Elira`;
 * - `@[Nombre](PNJ: Elira)`: the NPC remembered as `Elira`, shown with `Nombre` (types: PNJ, PJ, ubicación,
 *   organización, información);
 * - `@[Intruso](PNJ en Otra: Intruso)`: as above, in the campaign `Otra`;
 * - `@[Fantasma](desconocida)`: a well-formed id that exists nowhere.
 *
 * A placeholder followed by `?own` is a mention with its own text (spec 017, plan §2.1): the stored token is
 * `@[Text](entity:<uuid>?own)`, e.g. `@[los Mercaderes](organización: Gremio)?own`.
 *
 * Text that is not a placeholder (such as `@Nadie`) is left as it is.
 */
internal fun resolveMentions(text: String): String =
    PLACEHOLDER.replace(text) { match ->
        val name = match.groupValues[1]
        val explicit = match.groups[2]?.value
        val id =
            when {
                explicit == null -> uniqueId(name)
                explicit == "desconocida" -> randomId()
                else -> explicitId(explicit)
            }
        val own = if (match.groups[3] != null) "?own" else ""
        "@[$name](entity:$id$own)"
    }

private val PLACEHOLDER = Regex("""@\[([^\]]*)](?:\(([^)]*)\))?(\?own)?""")
private val EXPLICIT =
    Regex("""(PNJ|PJ|ubicación|organización|clase u oficio|concepto|objeto|información)(?: en ([^:]+))?: (.+)""")
private val ALL_TYPES =
    listOf("PNJ", "PJ", "ubicación", "organización", "clase u oficio", "concepto", "objeto", "información")

private fun uniqueId(key: String): String {
    val w = world()
    val found = ALL_TYPES.mapNotNull { runCatching { w.entityId(typeKey(it), key) }.getOrNull() }.distinct()
    check(found.size == 1) { "the placeholder '@[$key]' matches ${found.size} entities (expected exactly one)" }
    return found.single()
}

private fun explicitId(explicit: String): String {
    val parts = checkNotNull(EXPLICIT.matchEntire(explicit)) { "unknown mention placeholder '($explicit)'" }
    val campaign = parts.groups[2]?.value ?: checkNotNull(world().currentCampaign)
    return world().entityId(typeKey(parts.groupValues[1]), parts.groupValues[3], campaign)
}
