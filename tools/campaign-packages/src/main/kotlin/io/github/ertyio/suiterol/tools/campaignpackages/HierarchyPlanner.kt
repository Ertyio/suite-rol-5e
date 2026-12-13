// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

private const val ROOT_PERCENT = 25
private const val SPECIALIZATION_PERCENT = 30
private const val CHAIN = 2

/**
 * The two hierarchies: a location is inside an earlier one, a class specializes an earlier one. Pointing only at
 * earlier entities leaves no cycle. The first three of each form a chain, so nested locations always exist (FR-015).
 */
internal class HierarchyPlanner(
    private val world: GenWorld,
) {
    fun plan() {
        val places = world.of(PackageFolder.UBICACIONES)
        for (place in places) {
            place.parent =
                when {
                    place.index == 0 -> null
                    place.index <= CHAIN -> places[place.index - 1]
                    world.chance(ROOT_PERCENT) -> null
                    else -> world.skewed(places.subList(0, place.index))
                }
        }
        val classes = world.of(PackageFolder.CLASES)
        for (trade in classes) {
            val parent =
                when {
                    trade.index == 0 -> null
                    trade.index <= CHAIN -> classes[trade.index - 1]
                    world.chance(SPECIALIZATION_PERCENT) -> world.skewed(classes.subList(0, trade.index))
                    else -> null
                }
            if (parent != null) trade.links["especializacion_de"] = mutableListOf(GenLink(world.ids.next(), parent))
        }
    }
}
