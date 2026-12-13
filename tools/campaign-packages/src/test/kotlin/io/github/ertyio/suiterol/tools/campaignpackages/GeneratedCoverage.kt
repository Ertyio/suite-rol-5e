// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

// What FR-015 asks of every generated package, as a list of what is missing. A generated package must not need the
// seed to be lucky: the checks run at `small` and at the minimum counts (3 of each type).

private val TYPED_LINKS =
    mapOf(
        PackageFolder.PJS to listOf("conoce", "miembro_de", "clases", "tiene"),
        PackageFolder.PNJS to listOf("frecuenta", "miembro_de", "clases", "tiene", "actitudes"),
        PackageFolder.UBICACIONES to listOf("dentro_de"),
        PackageFolder.ORGANIZACIONES to listOf("opera_en"),
        PackageFolder.INFORMACION to listOf("sobre"),
        PackageFolder.CLASES to listOf("especializacion_de"),
        PackageFolder.OBJETOS to listOf("esta_en"),
    )
private val DECIMAL = Regex("""^\d+\.\d+$""")
private val UUID_V7 = Regex("""^[0-9a-f]{8}-[0-9a-f]{4}-7[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$""")
private const val COMMON_KNOWLEDGE = "Conocimiento común"
private const val WHAT_THEY_KNOW = "Lo que sabe"

internal fun missingCoverage(files: Map<String, String>): List<String> {
    val content = PackageContent(files)
    return content.unreadable +
        structureCoverage(content, files) +
        relationCoverage(content) +
        textCoverage(content) +
        copyCoverage(content)
}

/** Only the cases that are missing are listed: each check is a pair of what it asks and whether it holds. */
private fun missingOf(checks: List<Pair<String, Boolean>>): List<String> =
    checks.filterNot { it.second }.map { it.first }

private fun structureCoverage(
    content: PackageContent,
    files: Map<String, String>,
): List<String> {
    val checks =
        mutableListOf("$CAMPAIGN_FILE with formato 2" to (content.campaignHeader?.value("formato").scalar() == "2"))
    for (folder in PackageFolder.entries) {
        checks +=
            "an entity in ${folder.folder}/" to content.inFolder(folder).isNotEmpty()
    }
    for ((folder, keys) in TYPED_LINKS) {
        for (key in keys) {
            checks +=
                "a typed link '$key' in ${folder.folder}/" to
                content.inFolder(folder).any {
                    it.header
                        .value(key)
                        .items()
                        .isNotEmpty()
                }
        }
    }
    checks +=
        "a link highlighted by a PC ('destacada_por')" to
        content.entities.any { "destacada_por" in it.header.allKeys() }
    val locations = content.inFolder(PackageFolder.UBICACIONES)
    val parents = locations.associate { it.path to it.parent?.let { ref -> content.resolve(it.path, ref) } }
    checks += "a location inside a location that is inside another (nested locations)" to
        parents.values.any { parent -> parent != null && parents[parent] != null }
    checks += "a root location" to locations.any { it.parent == null }
    val ids = content.entities.mapNotNull { it.header.value("id").scalar() }
    checks +=
        "an id (UUID version 7) in every entity" to (ids.size == content.entities.size && ids.all(UUID_V7::matches))
    checks += "ids that do not repeat" to (ids.toSet().size == ids.size)
    checks += "every reference and link resolving to a file" to FileChecks.unresolvedLinks(content).isEmpty()
    checks += "paths sorted" to (files.keys.toList() == files.keys.sorted())
    return missingOf(checks)
}

private fun relationCoverage(content: PackageContent): List<String> {
    val relations = content.entities.flatMap { it.relations }
    val checks = mutableListOf("a free relation" to relations.isNotEmpty())
    for (key in listOf("etiqueta", "etiqueta_inversa", "categorias", "descripcion")) {
        checks += "a free relation with '$key'" to relations.any { it.value(key).items().isNotEmpty() }
    }
    for (validity in listOf("vigente", "pasada", "futura")) {
        checks +=
            "a free relation with vigencia '$validity'" to relations.any { it.value("vigencia").scalar() == validity }
    }
    checks += "a draft free relation" to relations.any { it.value("borrador").scalar() == "true" }
    checks += "a highlighted free relation" to relations.any { it.value("destacada").scalar() == "true" }
    checks += "a free relation highlighted by a PC ('destacada_por')" to
        relations.any { it.value("destacada_por").items().isNotEmpty() }
    checks += "a free relation without inverse label" to relations.any { it.value("etiqueta_inversa").scalar() == null }
    return missingOf(checks)
}

private fun textCoverage(content: PackageContent): List<String> {
    val information = content.inFolder(PackageFolder.INFORMACION)
    val quantities =
        content.entities.flatMap { e ->
            e.header
                .walk()
                .filter { (key, _) ->
                    key == "cantidad" ||
                        key == "unidad"
                }.toList()
        }
    val mentions =
        content.entities.flatMap { from ->
            // The headings of "Lo que sabe" are links to the source of each copy, not mentions.
            linksOf(withoutGeneratedLinks(from.body).lines().filterNot { it.startsWith("### ") }.joinToString("\n"))
                .mapNotNull { link -> content.target(from, link.target)?.let { link to it } }
        }
    return missingOf(
        listOf(
            "a quantity with decimals" to
                quantities.any { (key, node) -> key == "cantidad" && node.scalar()?.let(DECIMAL::matches) == true },
            "a unit next to a quantity" to quantities.any { (key, node) -> key == "unidad" && node.scalar() != null },
            "a draft information item" to information.any { it.header.value("borrador").scalar() == "true" },
            "a rumour" to information.any { it.header.value("rumor").scalar() == "true" },
            "a secret" to content.entities.any { sectionOf(it.body, "Secreto (solo DM)") != null },
            "an alias" to content.entities.any { hasAlias(it.body) },
            "a block of common knowledge" to content.entities.any { sectionOf(it.body, COMMON_KNOWLEDGE) != null },
            "a mention that follows the name of its entity" to
                mentions.any { (link, to) -> simplified(link.text) == simplified(to.name) },
            "a mention with its own text" to
                mentions.any { (link, to) ->
                    simplified(link.text) != simplified(to.name)
                },
        ),
    )
}

private fun copyCoverage(content: PackageContent): List<String> {
    val copies = copiesOf(content)
    return missingOf(
        listOf(
            "a copy of common knowledge ('sabe')" to
                content.inFolder(PackageFolder.PJS).any {
                    it.header
                        .value("sabe")
                        .items()
                        .isNotEmpty()
                },
            "a copy with its text under '$WHAT_THEY_KNOW'" to copies.isNotEmpty(),
            "an outdated copy" to copies.any { (copy, origin) -> copy != origin },
            "an up to date copy" to copies.any { (copy, origin) -> copy == origin },
        ),
    )
}

/** For each subsection of "Lo que sabe" of a PC: its text and the common knowledge of the entity it links to. */
private fun copiesOf(content: PackageContent): List<Pair<String, String>> =
    content.inFolder(PackageFolder.PJS).flatMap { pc ->
        val section = sectionOf(pc.body, WHAT_THEY_KNOW).orEmpty()
        section
            .split(Regex("(?m)^### "))
            .drop(1)
            .mapNotNull { block ->
                val heading = block.substringBefore('\n')
                val origin = linksOf(heading).firstOrNull()?.let { content.target(pc, it.target) }
                val knowledge = origin?.let { sectionOf(it.body, COMMON_KNOWLEDGE) }
                if (knowledge == null) null else block.substringAfter('\n', "").trim() to knowledge
            }
    }

/** True when two entities of one folder share name and distintivo (a name may repeat only with its distintivo). */
internal fun repeatedNames(files: Map<String, String>): List<String> =
    PackageContent(files)
        .entities
        .groupBy { Triple(it.folder, it.name.lowercase(), it.disambiguator?.lowercase()) }
        .filterValues { it.size > 1 }
        .map { (key, entities) ->
            "${key.first.folder}/ '${key.second}' ${key.third.orEmpty()}: ${entities.map { it.path }}"
        }

internal fun namesWithDistintivo(files: Map<String, String>): Int =
    PackageContent(files).entities.count { it.disambiguator != null }
