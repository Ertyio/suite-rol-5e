// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import java.text.Normalizer

// The checks of spec 018 FR-001 to FR-005 over the files of a package. Each returns the problems it finds, one line
// per offending file, so a failing test lists them all. `TestCampaignFilesTest` runs them on the folder of the
// campaign; `FileChecksTest` proves with tiny packages that each one can fail.

internal object FileChecks {
    private val DATE_KEYS = setOf("creado", "modificado", "conocimiento_comun_modificado")
    private val DATE_VALUE = Regex("""^\d{4}-\d{2}-\d{2}""")
    private val INVALID_IN_NAMES = Regex("""[\\/:*?"<>|\u0000-\u001f]""")
    private const val MAX_NAME_LENGTH = 100
    private const val MAX_FIRST_WORDS = 60

    /** FR-001, FR-002: only `Campaña.md` and the eight folders, `.md` files, one `tipo` per folder, the counts. */
    fun structureAndCounts(
        content: PackageContent,
        expected: Map<PackageFolder, Int>,
    ): List<String> {
        val problems = mutableListOf<String>()
        if (CAMPAIGN_FILE !in content.files) problems += "$CAMPAIGN_FILE: missing"
        for (path in content.files.keys) {
            val folder = PackageFolder.entries.firstOrNull { path.startsWith(it.folder + "/") }
            val inFolder =
                folder != null && path.removePrefix(folder.folder + "/").let { '/' !in it && it.endsWith(".md") }
            if (path != CAMPAIGN_FILE && !inFolder) problems += "$path: not in the structure of a package"
        }
        problems += content.unreadable
        for (entity in content.entities) {
            val type = entity.header.value("tipo").scalar()
            if (type !=
                entity.folder.type
            ) {
                problems +=
                    "${entity.path}: tipo is '$type', the folder says '${entity.folder.type}'"
            }
        }
        for ((folder, count) in expected) {
            val actual = content.inFolder(folder).size
            if (actual != count) problems += "${folder.folder}/: $actual files, expected $count"
        }
        return problems
    }

    /** FR-001: no `id` key at any depth, no UUID anywhere, and `copiado` is the only date. */
    fun noIds(content: PackageContent): List<String> {
        val problems = mutableListOf<String>()
        for ((path, text) in content.files) {
            if (UUID.containsMatchIn(text)) problems += "$path: contains a UUID"
        }
        val headers =
            content.entities.map { it.path to it.header } +
                listOfNotNull(content.campaignHeader?.let { CAMPAIGN_FILE to it })
        for ((path, header) in headers) {
            header
                .allKeys()
                .filter { it == "id" }
                .distinct()
                .forEach { problems += "$path: has an 'id' key" }
            header
                .allKeys()
                .filter { it in DATE_KEYS }
                .distinct()
                .forEach { problems += "$path: has the date key '$it'" }
            val otherDates =
                header
                    .walk()
                    .filter { (key, node) ->
                        key != "copiado" && node.scalar()?.let(DATE_VALUE::containsMatchIn) == true
                    }.map { (key, node) -> "'${node.scalar()}' under '$key'" }
                    .toList()
            otherDates.forEach { problems += "$path: has a date outside 'copiado': $it" }
        }
        return problems
    }

    /** FR-001: every reference of a header and every link of a body points to a file of the package. */
    fun unresolvedLinks(content: PackageContent): List<String> {
        val problems = mutableListOf<String>()
        for (entity in content.entities) {
            entity.references
                .filter { content.resolve(entity.path, it) == null }
                .forEach { problems += "${entity.path}: the reference '$it' does not resolve" }
            entity.links
                .filter { !isExternal(it.target) && content.resolve(entity.path, it.target) == null }
                .forEach { problems += "${entity.path}: the link '${it.target}' does not resolve" }
        }
        return problems
    }

    /** The motivations of an NPC are plain text: a link there would be shown as it is written (spec 007). */
    fun linksInPlainSections(content: PackageContent): List<String> =
        content.inFolder(PackageFolder.PNJS).flatMap { npc ->
            linksOf(sectionOf(npc.body, "Motivaciones").orEmpty())
                .map { "${npc.path}: '## Motivaciones' takes no mentions, and it has '[${it.text}]'" }
        }

    /** FR-004: every entity has a link, a relation or a mention, written by it or toward it. */
    fun isolatedEntities(content: PackageContent): List<String> {
        val connected = mutableSetOf<String>()
        for (entity in content.entities) {
            val targets =
                (
                    entity.references.mapNotNull { content.resolve(entity.path, it) } +
                        entity.links.mapNotNull { content.resolve(entity.path, it.target) }
                ).filter { it != entity.path && content.entity(it) != null }
            if (targets.isNotEmpty()) connected += entity.path
            connected += targets
        }
        return content.entities.filter { it.path !in connected }.map { "${it.path}: no link, relation or mention" }
    }

    /** NFC for every name, and no two files of a folder that differ only in case. */
    fun namesAndFiles(content: PackageContent): List<String> {
        val problems = mutableListOf<String>()
        for (path in content.files.keys) {
            if (!Normalizer.isNormalized(path, Normalizer.Form.NFC)) problems += "$path: the file name is not in NFC"
        }
        for (entity in content.entities) {
            for (key in listOf("nombre", "distintivo", "titulo")) {
                val text = entity.header.value(key).scalar() ?: continue
                if (!Normalizer.isNormalized(text, Normalizer.Form.NFC)) {
                    problems +=
                        "${entity.path}: '$key' is not in NFC"
                }
            }
        }
        content.files.keys
            .groupBy { it.lowercase() }
            .filterValues { it.size > 1 }
            .forEach { (_, paths) -> problems += "files that differ only in case: ${paths.sorted()}" }
        return problems
    }

    /** File names: `<nombre>.md` or `<nombre> (<distintivo>).md`; an information, its title or its first words. */
    fun fileNames(content: PackageContent): List<String> =
        content.entities.mapNotNull { entity ->
            val base = entity.name.ifEmpty { firstWords(entity) }
            if (base.isEmpty()) return@mapNotNull "${entity.path}: no name"
            val written = entity.disambiguator?.let { "$base ($it)" } ?: base
            val expected = fileNameOf(written) + ".md"
            val actual = entity.path.substringAfterLast('/')
            if (actual == expected) null else "${entity.path}: the file should be called '$expected'"
        }

    /** The first words of an untitled information, up to [MAX_FIRST_WORDS] characters, with its links as their text. */
    private fun firstWords(entity: EntityFile): String {
        if (entity.folder != PackageFolder.INFORMACION) return ""
        val text =
            LINK.replace(
                entity.body
                    .trim()
                    .lineSequence()
                    .first(),
            ) { it.groupValues[1] }
        return if (text.length <= MAX_FIRST_WORDS) text else text.take(MAX_FIRST_WORDS).substringBeforeLast(' ')
    }

    private fun fileNameOf(text: String): String =
        text
            .replace(INVALID_IN_NAMES, "-")
            .trim { it == '.' || it == ' ' }
            .take(MAX_NAME_LENGTH)
            .ifEmpty { "sin nombre" }

    private val REGIONS = setOf("La Costa Rota", "Veyra", "Marca de Salbrenna", "Páramo de Quellar")
    private val TOWNS = listOf("Puerto Gris", "Cuvarín", "Torvane", "Hallescu", "Ostrelle", "Mirrane")
    private val ADJACENT =
        listOf(
            "El Puerto",
            "Salinas de Cuvarín",
            "Viñedos de Vallmar",
            "Granja de los Mathew",
            "Campo de Caravanas",
            "Cantera Vítrea",
        )

    /** FR-003: the tree of the locations. */
    fun locations(content: PackageContent): List<String> {
        val locations = content.inFolder(PackageFolder.UBICACIONES)
        val parentOf = locations.associate { it.path to it.parent?.let { ref -> content.resolve(it.path, ref) } }
        val problems = locationTree(locations, parentOf).toMutableList()

        fun one(name: String): EntityFile? =
            locations.filter { it.name == name }.singleOrNull().also {
                if (it == null) problems += "ubicaciones/: expected exactly one location called '$name'"
            }

        val regions = REGIONS.mapNotNull { one(it) }.map { it.path }.toSet()
        val towns = TOWNS.mapNotNull { one(it) }.map { it.path }.toSet()
        val adjacent = ADJACENT.mapNotNull { one(it) }
        problems += towns.filter { parentOf[it] !in regions }.map { "$it: a town must be inside a region" }
        for (place in adjacent) {
            if (parentOf[place.path] !in regions) problems += "${place.path}: an adjacent place must be inside a region"
            val next =
                place.relations.count {
                    it.value("etiqueta").scalar() == "está junto a" &&
                        it.value("destino").scalar()?.let { ref -> content.resolve(place.path, ref) } in towns
                }
            if (next != 1) problems += "${place.path}: expected one relation 'está junto a' to a town, found $next"
        }
        val inTowns = locations.filter { parentOf[it.path] in towns }
        if (inTowns.size != 22) problems += "ubicaciones/: ${inTowns.size} places inside a town, expected 22"
        val special = regions + towns + adjacent.map { it.path }
        val sites = locations.filter { it.path !in special && it !in inTowns }
        if (sites.size != 22) problems += "ubicaciones/: ${sites.size} adventure sites, expected 22"
        return problems
    }

    /** Every location but the four regions is inside a location, and the tree has no cycle. */
    private fun locationTree(
        locations: List<EntityFile>,
        parentOf: Map<String, String?>,
    ): List<String> {
        val problems = mutableListOf<String>()
        for (location in locations) {
            val ref = location.parent ?: continue
            val parent = parentOf[location.path]
            if (parent == null || !parent.startsWith(PackageFolder.UBICACIONES.folder + "/")) {
                problems += "${location.path}: dentro_de '$ref' is not a location"
            }
        }
        val roots = locations.filter { it.parent == null }.map { it.name }.toSet()
        if (roots != REGIONS) problems += "ubicaciones/: the locations without dentro_de are $roots, expected $REGIONS"
        for (location in locations) {
            val seen = mutableSetOf(location.path)
            var current = parentOf[location.path]
            while (current != null) {
                if (!seen.add(current)) {
                    problems += "${location.path}: the tree of locations has a cycle"
                    break
                }
                current = parentOf[current]
            }
        }
        return problems
    }

    /** FR-005: common roles, single roles and the pantheon. */
    fun roles(content: PackageContent): List<String> {
        val problems = mutableListOf<String>()
        val perRole =
            content
                .inFolder(PackageFolder.PNJS)
                .flatMap { npc ->
                    npc.roles
                        .map { it.trim().lowercase() }
                        .toSet()
                        .map { it to npc.name }
                }.groupBy({ it.first }, { it.second })
        val gods = perRole["divinidad"].orEmpty().size
        if (gods != 6) problems += "pnjs/: $gods NPCs with the role 'divinidad', expected 6"
        val common = perRole.filter { (role, npcs) -> role != "divinidad" && npcs.size >= 8 }.keys
        if (common.size <
            4
        ) {
            problems += "pnjs/: ${common.size} common roles (8 or more NPCs), expected at least 4: $common"
        }
        val single = perRole.filterValues { it.size == 1 }.keys
        if (single.size < 20) problems += "pnjs/: ${single.size} roles used once, expected at least 20"
        return problems
    }
}
