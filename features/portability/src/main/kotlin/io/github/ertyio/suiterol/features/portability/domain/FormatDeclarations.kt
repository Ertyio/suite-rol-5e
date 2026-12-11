// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.domain

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableSection
import io.github.ertyio.suiterol.core.entitygraph.PortableValue

/**
 * The keys and sections the contributors declare for each type, put together (spec 013 plan 2.1): the format is these
 * declarations. `creado` and `modificado` go after every other key, as the last keys of the file.
 */
class FormatDeclarations(
    private val contributors: List<PortableContributor>,
    packageEntries: List<PackageEntry>,
) {
    /** How every type is placed in the package, in the order of the index and of the schema. */
    val entries: List<PackageEntry> = packageEntries.sortedBy { it.position }

    /** The placement of the entities of [type]. */
    fun entry(type: EntityType): PackageEntry = entries.first { it.type == type }

    /** The `tipo` of the files of [type]. */
    fun tipoOf(type: EntityType): String = entry(type).tipo

    /** The placement of the folder named [name] (`pnjs`), or null. */
    fun entryInFolder(name: String): PackageEntry? = entries.firstOrNull { it.folder == name }

    /** The placement of the files whose `tipo` is [tipo], or null. */
    fun entryWithTipo(tipo: String): PackageEntry? = entries.firstOrNull { it.tipo == tipo }

    /** The header keys of the files of [type] (without `id` and `tipo`), in file order. */
    fun keys(type: EntityType): List<PortableKey> {
        val all = contributors.flatMap { it.keys(type) }.distinctBy { it.name }
        return all.filter { it.name !in LAST_KEYS } +
            LAST_KEYS.mapNotNull { name -> all.firstOrNull { it.name == name } }
    }

    /** The sections of the files of [type], in file order. */
    fun sections(type: EntityType): List<PortableSection> =
        contributors.flatMap { it.sections(type) }.distinctBy { it.heading }.sortedBy { it.order }

    /** The headings that read as headings of the format in a file of [type], the generated one included. */
    fun headings(type: EntityType): Set<String> =
        sections(type).map { it.heading }.filter { it.isNotEmpty() }.toSet() + PackageLayout.LINKS_HEADING

    /** The heading of the section of copies of [type], or null. */
    fun copiesHeading(type: EntityType): String? = sections(type).firstOrNull { it.copies }?.heading

    /** The name of [part] as lists and mentions show it, from the first contributor that owns it. */
    fun nameOf(part: PortablePart): String? = contributors.firstNotNullOfOrNull { it.nameOf(part) }

    private companion object {
        val LAST_KEYS = listOf("creado", "modificado")
    }
}

/** The parts of one entity from several contributors put together: headers merged, texts appended. */
fun mergeParts(parts: List<PortablePart>): List<PortablePart> =
    parts.groupBy { it.ref }.map { (ref, same) ->
        val header = LinkedHashMap<String, PortableValue>()
        for (part in same) for ((key, value) in part.header) header.putIfAbsent(key, value)
        PortablePart(ref, header, same.flatMap { it.texts }.distinctBy { it.heading })
    }
