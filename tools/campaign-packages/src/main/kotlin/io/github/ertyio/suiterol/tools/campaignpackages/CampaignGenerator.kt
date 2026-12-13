// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import java.util.Random
import java.util.TreeMap

private const val MIN_PER_FOLDER = 3
private const val MAX_PER_FOLDER = 20_000

/** Writes synthetic campaigns from a seed (FR-013 to FR-015). It knows no data folder: it only builds text. */
object CampaignGenerator {
    /**
     * The files of the package: path -> text, sorted by path. The same [parameters] give the same files on any machine
     * (FR-014): only `java.util.Random` and fixed instants, no clock, no locale, no hash order.
     */
    fun generate(parameters: GeneratorParameters): Map<String, String> {
        validate(parameters.counts)
        val random = Random(parameters.seed)
        val world = GenWorld.create(random, parameters.counts)
        initialise(world)
        HierarchyPlanner(world).plan()
        LinkPlanner(world).plan()
        RelationPlanner(world).plan()
        TextMaker(world).fill()
        val files = TreeMap<String, String>()
        files[CAMPAIGN_FILE_NAME] = campaignFile(parameters.seed)
        for (entity in world.all()) files[entity.path] = EntityRenderer.render(entity)
        return LinkedHashMap(files)
    }

    private const val CAMPAIGN_FILE_NAME = "Campaña.md"

    private fun validate(counts: Map<PackageFolder, Int>) {
        for (folder in PackageFolder.entries) {
            val count = requireNotNull(counts[folder]) { "Missing count for the folder '${folder.folder}'." }
            require(count in MIN_PER_FOLDER..MAX_PER_FOLDER) {
                "The folder '${folder.folder}' needs between $MIN_PER_FOLDER and $MAX_PER_FOLDER entities, not $count."
            }
        }
    }

    /** The data that does not depend on links: roles, kinds and the fixed attributes of PCs and NPCs. */
    private fun initialise(world: GenWorld) {
        for (entity in world.all()) {
            val kinds = TextWords.kinds[entity.folder].orEmpty()
            when (entity.folder) {
                PackageFolder.PJS -> {
                    entity.roles = listOf(world.oneOf(kinds))
                    entity.extras =
                        listOf(
                            "jugador" to Yaml.scalar("Jugador ${entity.index + 1}"),
                            "activo" to "true",
                        )
                }

                PackageFolder.PNJS -> {
                    entity.roles = if (world.chance(ROLE_PERCENT)) listOf(world.oneOf(kinds)) else emptyList()
                    entity.extras = narrativeState(world)
                }

                PackageFolder.CLASES, PackageFolder.INFORMACION -> {
                    Unit
                }

                else -> {
                    entity.kinds = if (world.chance(ROLE_PERCENT)) listOf(world.oneOf(kinds)) else emptyList()
                }
            }
        }
    }

    private const val ROLE_PERCENT = 70

    private fun campaignFile(seed: Long): String =
        "---\nformato: 2\nalcance: completa\nnombre: Campaña generada $seed\n---\n\n" +
            "## Descripción\n\nCampaña sintética para medir la escala de la aplicación. Se genera a partir de una " +
            "semilla: la misma semilla da el mismo paquete.\n"

    private fun narrativeState(world: GenWorld): List<Pair<String, String>> =
        listOfNotNull(
            if (world.chance(ROLE_PERCENT)) "relacion_con_la_party" to world.oneOf(TextWords.partyRelations) else null,
            if (world.chance(ROLE_PERCENT)) "estado_narrativo" to world.oneOf(TextWords.states) else null,
        )
}
