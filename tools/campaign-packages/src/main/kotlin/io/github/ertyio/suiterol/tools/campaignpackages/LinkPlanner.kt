// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.CLASES
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.CONCEPTOS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.INFORMACION
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.OBJETOS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.ORGANIZACIONES
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.PJS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.PNJS
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder.UBICACIONES

private const val HIGHLIGHT_PERCENT = 4
private const val QUANTITY_PERCENT = 40
private const val OBJECT_LOCATION_PERCENT = 70
private const val DEEP = 2
private const val MAX_ABOUT = 3
private const val MAX_PLACES = 3
private const val FLAG_PERCENT = 25

/**
 * The typed links of each entity (FR-015). The first entity of each folder carries a fixed set of cases, so that any
 * package holds them; the rest are drawn, with the first entities of a folder receiving most of the links.
 */
internal class LinkPlanner(
    private val world: GenWorld,
) {
    fun plan() {
        for (entity in world.all()) {
            when (entity.folder) {
                PJS -> player(entity)
                PNJS -> character(entity)
                ORGANIZACIONES -> organization(entity)
                INFORMACION -> information(entity)
                OBJETOS -> objectLocation(entity)
                CONCEPTOS, UBICACIONES, CLASES -> Unit
            }
        }
    }

    private fun player(e: GenEntity) {
        add(e, "conoce", pick(e, UBICACIONES, 1, MAX_PLACES), highlight = true)
        add(e, "miembro_de", pick(e, ORGANIZACIONES, 0, 2), highlight = true)
        add(e, "clases", pick(e, CLASES, 1, 2), highlight = true)
        add(e, "tiene", pick(e, OBJETOS, 0, 2), quantities = true)
    }

    private fun character(e: GenEntity) {
        add(e, "frecuenta", pick(e, UBICACIONES, 1, MAX_PLACES))
        add(e, "miembro_de", pick(e, ORGANIZACIONES, 0, 2))
        add(e, "clases", pick(e, CLASES, 0, 2))
        add(e, "tiene", pick(e, OBJETOS, 0, 2), quantities = true)
        for (pc in pick(e, PJS, 0, 2)) {
            val note =
                if (world.chance(QUANTITY_PERCENT) ||
                    e.index == 0
                ) {
                    world.oneOf(TextWords.attitudeNotes)
                } else {
                    null
                }
            val fields =
                listOfNotNull(
                    "actitud" to Yaml.scalar(if (e.index == 0) "neutral" else world.oneOf(TextWords.attitudes)),
                    note?.let { "nota" to Yaml.scalar(it) },
                )
            e.links.getOrPut("actitudes") { mutableListOf() } += GenLink(world.ids.next(), pc, "pj", fields)
        }
    }

    private fun organization(e: GenEntity) = add(e, "opera_en", pick(e, UBICACIONES, 1, MAX_PLACES))

    private fun information(e: GenEntity) {
        val forced =
            when (e.index) {
                0 -> listOf(world.of(PNJS)[0], world.of(UBICACIONES)[0])
                1 -> listOf(world.of(ORGANIZACIONES)[0], world.of(OBJETOS)[0])
                2 -> listOf(world.of(CONCEPTOS)[0], world.of(PJS)[0])
                else -> emptyList()
            }
        val subjects = mutableListOf<GenEntity>().apply { addAll(forced) }
        val folders = listOf(PNJS, UBICACIONES, ORGANIZACIONES, CONCEPTOS, OBJETOS, PJS)
        val wanted = if (forced.isEmpty()) world.between(1, MAX_ABOUT) else forced.size
        while (subjects.size < wanted) {
            val candidate = world.skewed(world.of(world.oneOf(folders)))
            if (candidate !in subjects) subjects += candidate
        }
        add(e, "sobre", subjects, highlight = true)
        e.draft = e.index == 0 || (e.index > 2 && world.chance(FLAG_PERCENT))
        e.rumor = e.index == 1 || (e.index > 2 && world.chance(FLAG_PERCENT))
    }

    private fun objectLocation(e: GenEntity) {
        val places = world.of(UBICACIONES)
        if (e.index == 0) {
            val place = places[minOf(DEEP, places.size - 1)]
            e.links["esta_en"] =
                mutableListOf(
                    GenLink(world.ids.next(), place, fields = listOf("cantidad" to "120.5", "unidad" to "kg")),
                )
        } else if (world.chance(OBJECT_LOCATION_PERCENT)) {
            add(e, "esta_en", listOf(world.skewed(places)), quantities = true)
        }
    }

    /** The targets of a key: the first entity of the folder for the first entity of this one, then drawn ones. */
    private fun pick(
        e: GenEntity,
        folder: PackageFolder,
        min: Int,
        max: Int,
    ): List<GenEntity> {
        val all = world.of(folder)
        val forced = if (e.index == 0) listOf(all[0]) else emptyList()
        return forced + world.distinct(all, maxOf(0, world.between(min, max) - forced.size), forced)
    }

    private fun add(
        e: GenEntity,
        key: String,
        targets: List<GenEntity>,
        quantities: Boolean = false,
        highlight: Boolean = false,
    ) {
        if (targets.isEmpty()) return
        val links = e.links.getOrPut(key) { mutableListOf() }
        for ((position, target) in targets.withIndex()) {
            val first = e.index == 0 && position == 0
            val fields = if (quantities) quantityFields(first) else emptyList()
            val highlighted = highlight && (first || world.chance(HIGHLIGHT_PERCENT)) && e.folder == PJS
            links +=
                GenLink(
                    world.ids.next(),
                    target,
                    fields = fields,
                    highlightedBy = if (highlighted) listOf(e) else emptyList(),
                )
        }
    }

    private fun quantityFields(first: Boolean): List<Pair<String, String>> =
        when {
            first -> {
                listOf("cantidad" to "2.50", "unidad" to Yaml.scalar("kg"))
            }

            world.chance(QUANTITY_PERCENT) -> {
                listOf(
                    "cantidad" to world.oneOf(TextWords.quantities),
                    "unidad" to Yaml.scalar(world.oneOf(TextWords.units)),
                )
            }

            else -> {
                emptyList()
            }
        }
}
