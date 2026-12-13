// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.CLASES
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.CONCEPTOS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.OBJETOS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.ORGANIZACIONES
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.PJS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.PNJS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.UBICACIONES

private const val WITH_RELATIONS_PERCENT = 35
private const val VALIDITY_PERCENT = 70
private const val DRAFT_PERCENT = 8
private const val HIGHLIGHT_PERCENT = 8
private const val DESCRIPTION_PERCENT = 40
private const val CATEGORY_PERCENT = 60
private const val BY_PC_PERCENT = 10
private const val SECOND = 2

/** The relations of the first PNJ, fixed so that every attribute of a free relation appears in any package. */
private val FIXED =
    listOf(
        RelationText("conoce a", "es conocido por", listOf("amistad"), "Se conocen desde niños.") to
            RelationState("vigente", draft = false, highlighted = false),
        RelationText("fue rival de", null, listOf("rivalidad"), null) to
            RelationState("pasada", draft = true, highlighted = false),
        RelationText("será aliado de", "será aliado de", emptyList(), null) to
            RelationState("futura", draft = false, highlighted = true),
    )

/** The relation of the first PJ, which that PJ highlights (`destacada_por`). */
private val HIGHLIGHTED =
    RelationText("protege a", "está bajo la protección de", listOf("promesa"), null) to
        RelationState("vigente", draft = false, highlighted = false)

/** The free relations (`relaciones`): any entity but an information item may be the other end. */
internal class RelationPlanner(
    private val world: GenWorld,
) {
    fun plan() {
        val first = world.of(PNJS)[0]
        val targets = listOf(world.of(PNJS)[1], world.of(PNJS)[SECOND], world.of(UBICACIONES)[0])
        FIXED.forEachIndexed { position, (text, state) ->
            first.relations += relation(targets[position], text, state, emptyList())
        }
        val pc = world.of(PJS)[0]
        pc.relations += relation(world.of(PNJS)[1], HIGHLIGHTED.first, HIGHLIGHTED.second, listOf(pc))
        for (entity in world.all()) {
            if (entity != first && entity != pc && world.chance(WITH_RELATIONS_PERCENT)) randomRelations(entity)
        }
    }

    private fun relation(
        target: GenEntity,
        text: RelationText,
        state: RelationState,
        by: List<GenEntity>,
    ) = GenRelation(world.ids.next(), target, text, state, by, Dates.stamp(world.random))

    private fun randomRelations(source: GenEntity) {
        val folders = listOf(PJS, PNJS, UBICACIONES, ORGANIZACIONES, CONCEPTOS, OBJETOS, CLASES)
        val used = mutableListOf(source)
        repeat(world.between(1, SECOND)) {
            val target = world.distinct(world.of(world.oneOf(folders)), 1, used).firstOrNull() ?: return@repeat
            used += target
            source.relations += randomRelation(source, target)
        }
    }

    private fun randomRelation(
        source: GenEntity,
        target: GenEntity,
    ): GenRelation {
        val (label, inverse) = world.oneOf(TextWords.relationLabels)
        val categories = if (world.chance(CATEGORY_PERCENT)) listOf(world.oneOf(TextWords.categories)) else emptyList()
        val description =
            if (world.chance(DESCRIPTION_PERCENT)) "Se remonta a ${world.oneOf(TextWords.things)}." else null
        val validity = if (world.chance(VALIDITY_PERCENT)) world.oneOf(listOf("vigente", "pasada", "futura")) else null
        val state = RelationState(validity, world.chance(DRAFT_PERCENT), world.chance(HIGHLIGHT_PERCENT))
        val pc = listOf(source, target).firstOrNull { it.folder == PJS }
        val by = if (pc != null && world.chance(BY_PC_PERCENT)) listOf(pc) else emptyList()
        return relation(target, RelationText(label, inverse, categories, description), state, by)
    }
}
