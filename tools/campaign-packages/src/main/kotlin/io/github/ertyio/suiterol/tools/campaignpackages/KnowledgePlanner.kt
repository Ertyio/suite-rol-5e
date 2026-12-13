// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.CLASES
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.CONCEPTOS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.ORGANIZACIONES
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.PJS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.UBICACIONES
import java.text.Normalizer
import java.util.Locale

private val MARKS = Regex("\\p{M}+")
private const val KNOWLEDGE_PERCENT = 50
private const val COPIES_PERCENT = 50
private const val OUTDATED_PERCENT = 50
private const val FIRST_FIXED = 2
private const val MAX_COPIES = 2

/** Common knowledge (`## Conocimiento común`) and the copies of it that PCs hold (`sabe`, `## Lo que sabe`). */
internal class KnowledgePlanner(
    private val world: GenWorld,
) {
    private val knowing = listOf(UBICACIONES, ORGANIZACIONES, CLASES, CONCEPTOS)

    /** The first two entities of each folder have common knowledge, so any package holds a copy to make. */
    fun writeKnowledge() {
        for (entity in knowing.flatMap { world.of(it) }) {
            if (entity.index >= FIRST_FIXED && !world.chance(KNOWLEDGE_PERCENT)) continue
            val first = world.oneOf(TextWords.things)
            val second = world.oneOf(TextWords.things).replaceFirstChar { Character.toUpperCase(it) }
            entity.knowledge = "Todos conocen $first. $second es lo que se cuenta en la comarca."
            entity.knowledgeModified = Dates.at(Dates.random(world.random))
        }
    }

    /**
     * The first PC holds an outdated copy of a location and of an organization and an up to date one of a class; the
     * others hold copies at random. The text of an up to date copy is the knowledge of its source, word for word.
     */
    fun writeCopies() {
        for (pc in world.of(PJS)) {
            if (pc.index == 0) {
                val sources = listOf(UBICACIONES, ORGANIZACIONES, CLASES).map { world.of(it)[0] }
                sources.forEachIndexed { position, source -> copy(pc, source, outdated = position != 2) }
            } else if (world.chance(COPIES_PERCENT)) {
                val sources = knowing.map { world.skewed(world.of(it)) }
                for (source in sources.filter { it.knowledge != null }.take(MAX_COPIES)) {
                    copy(pc, source, world.chance(OUTDATED_PERCENT))
                }
            }
            // The export lists the copies by the name of their source, without case and accents (then by id).
            pc.copies.sortBy { sortKey(it.source.name) }
        }
    }

    private fun copy(
        pc: GenEntity,
        source: GenEntity,
        outdated: Boolean,
    ) {
        val current = source.knowledge ?: return
        val text = if (outdated) "Antes se decía que ${world.oneOf(TextWords.things)}." else current
        pc.copies += GenCopy(source, Dates.at(Dates.random(world.random)), text)
    }

    private fun sortKey(name: String): String =
        Normalizer
            .normalize(name, Normalizer.Form.NFD)
            .replace(MARKS, "")
            .lowercase(Locale.ROOT)
}
