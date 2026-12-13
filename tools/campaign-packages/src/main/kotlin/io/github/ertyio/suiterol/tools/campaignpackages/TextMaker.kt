// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.CLASES
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.INFORMACION
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.OBJETOS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.ORGANIZACIONES
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.PJS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.PNJS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.UBICACIONES

private const val SECRET_PERCENT = 30
private const val ALIAS_PERCENT = 8
private const val MOTIVATION_PERCENT = 70
private const val SECOND_PARAGRAPH_PERCENT = 30
private const val MAX_SUBJECTS = 2
private const val OWN_TEXT_PERCENT = 50

internal const val DESCRIPTION = "Descripción"
internal const val KNOWLEDGE = "Conocimiento común"
internal const val SECRET = "Secreto (solo DM)"
internal const val KNOWS = "Lo que sabe"

/** Writes the texts of every entity (FR-015): schematic Spanish made from the lists of [TextWords]. */
internal class TextMaker(
    private val world: GenWorld,
) {
    private val mentions = Mentions(world)

    fun fill() {
        val knowledge = KnowledgePlanner(world)
        knowledge.writeKnowledge()
        knowledge.writeCopies()
        for (entity in world.all()) {
            when (entity.folder) {
                PJS -> player(entity)
                PNJS -> character(entity)
                INFORMACION -> information(entity)
                CLASES -> trade(entity)
                else -> place(entity)
            }
        }
    }

    private fun player(e: GenEntity) {
        e.sections += "Descripción corta" to sentence(TextWords.personVerbs)
        mentions.sentences(e).takeIf { it.isNotEmpty() }?.let { e.sections += "Vínculos" to it }
    }

    private fun character(e: GenEntity) {
        e.sections += DESCRIPTION to describe(e, TextWords.personVerbs)
        if (e.index == 0 || world.chance(MOTIVATION_PERCENT)) {
            e.sections += "Motivaciones" to "Quiere ${world.oneOf(TextWords.goals)}."
        }
        secret(e)
    }

    private fun place(e: GenEntity) {
        val verbs =
            when (e.folder) {
                UBICACIONES -> TextWords.placeVerbs
                ORGANIZACIONES -> TextWords.groupVerbs
                OBJETOS -> TextWords.thingVerbs
                else -> TextWords.ideaVerbs
            }
        e.sections += DESCRIPTION to describe(e, verbs)
        e.knowledge?.let { e.sections += KNOWLEDGE to it }
        secret(e)
    }

    private fun trade(e: GenEntity) {
        e.sections += DESCRIPTION to "Quien lo ejerce vive de ${world.oneOf(TextWords.things)}."
        e.knowledge?.let { e.sections += KNOWLEDGE to it }
    }

    private fun information(e: GenEntity) {
        val subjects =
            e.links
                .getValue("sobre")
                .map { it.target }
                .take(MAX_SUBJECTS)
        val about = subjects.joinToString(" y ") { mentions.mention(e, it, world.chance(OWN_TEXT_PERCENT)) }
        val text = StringBuilder("Lo que se dice de $about es ${world.oneOf(TextWords.things)}.")
        if (e.rumor) text.append(" Nadie lo ha confirmado.")
        if (e.index == 0 || world.chance(SECOND_PARAGRAPH_PERCENT)) {
            text.append("\n\n").append(sentence(TextWords.thingVerbs))
        }
        e.sections += "" to text.toString()
    }

    private fun describe(
        e: GenEntity,
        verbs: List<String>,
    ): String {
        val parts = mutableListOf(sentence(verbs), "Lo más visible es ${world.oneOf(TextWords.traits)}.")
        mentions.sentences(e).takeIf { it.isNotEmpty() }?.let { parts += it }
        if (e.index == 0 || world.chance(ALIAS_PERCENT)) {
            parts += "También se le conoce como [${world.oneOf(TextWords.aliases)}]{.alias}."
        }
        return parts.joinToString(" ")
    }

    private fun secret(e: GenEntity) {
        if (e.index == 0 || world.chance(SECRET_PERCENT)) {
            e.sections += SECRET to "En realidad ${world.oneOf(TextWords.secrets)}."
        }
    }

    private fun sentence(verbs: List<String>): String = "${world.oneOf(verbs)} ${world.oneOf(TextWords.things)}."
}
