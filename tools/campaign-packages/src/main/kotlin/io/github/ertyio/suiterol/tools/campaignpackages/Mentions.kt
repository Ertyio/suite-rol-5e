// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

private const val OWN_TEXT_PERCENT = 50
private const val MAX_MENTIONS = 2

/** Mentions of other entities as Markdown links, written as the export writes them (spec 017 FR-016). */
internal class Mentions(
    private val world: GenWorld,
) {
    /** `[name](path)` follows the name of [to]; `[own text](path)` shows a text of its own. */
    fun mention(
        from: GenEntity,
        to: GenEntity,
        own: Boolean = world.chance(OWN_TEXT_PERCENT),
    ): String {
        val label = if (own) world.oneOf(TextWords.ownTexts.getValue(to.folder)) else to.name
        return "[$label](${destination(from.path, to.path)})"
    }

    /** One sentence per entity [e] is linked to (or the fixed pair of the first PNJ: one by name, one own text). */
    fun sentences(e: GenEntity): String {
        val linked =
            (
                e.links.values
                    .flatten()
                    .map { it.target } + e.relations.map { it.target } + listOfNotNull(e.parent)
            ).filter { it != e }
                .distinct()
        val fixed = e.index == 0 && e.folder == PackageFolder.PNJS
        val targets =
            when {
                fixed -> listOf(world.of(PackageFolder.UBICACIONES)[0], world.of(PackageFolder.ORGANIZACIONES)[0])
                linked.isNotEmpty() -> world.distinct(linked, minOf(MAX_MENTIONS, linked.size))
                else -> emptyList()
            }
        return targets
            .mapIndexed { position, target ->
                val own = if (fixed) position == 1 else world.chance(OWN_TEXT_PERCENT)
                "${world.oneOf(TextWords.connectors)} ${mention(e, target, own)}."
            }.joinToString(" ")
    }

    companion object {
        /** The destination of a link from the file [from] to the file [to]: relative, between `<>` with spaces. */
        fun destination(
            from: String,
            to: String,
        ): String {
            val sameFolder = from.substringBefore('/') == to.substringBefore('/')
            val relative = if (sameFolder) to.substringAfter('/') else "../$to"
            return if (relative.any { it == ' ' || it == '(' || it == ')' }) "<$relative>" else relative
        }
    }
}
