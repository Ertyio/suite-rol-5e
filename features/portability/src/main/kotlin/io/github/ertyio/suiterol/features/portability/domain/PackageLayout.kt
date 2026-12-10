// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.domain

import io.github.ertyio.suiterol.core.entitygraph.EntityType

/** The folder of the package that holds the files of one entity type, in the order of the index (spec 013 FR-002). */
enum class PackageFolder(
    val type: EntityType,
    val folder: String,
    val tipo: String,
    val label: String,
) {
    /** Player characters. */
    PCS(EntityType.PC, "pjs", "pj", "PJs"),

    /** Non-player characters. */
    NPCS(EntityType.NPC, "pnjs", "pnj", "PNJs"),

    /** Locations. */
    LOCATIONS(EntityType.LOCATION, "ubicaciones", "ubicacion", "Ubicaciones"),

    /** Organizations. */
    ORGANIZATIONS(EntityType.ORGANIZATION, "organizaciones", "organizacion", "Organizaciones"),

    /** Information items. */
    INFORMATION(EntityType.INFORMATION, "informacion", "informacion", "Información"),

    /** Character classes. */
    CLASSES(EntityType.CHARACTER_CLASS, "clases", "clase", "Clases"),

    /** World concepts (format 2, spec 014 FR-022). */
    CONCEPTS(EntityType.WORLD_CONCEPT, "conceptos", "concepto", "Conceptos del mundo"),
    ;

    companion object {
        /** The folder of [type]. */
        fun of(type: EntityType): PackageFolder = entries.first { it.type == type }

        /** The folder named [name] (`pnjs`), or null. */
        fun named(name: String): PackageFolder? = entries.firstOrNull { it.folder == name }

        /** The folder whose `tipo` is [tipo], or null. */
        fun withTipo(tipo: String): PackageFolder? = entries.firstOrNull { it.tipo == tipo }
    }
}

/** The fixed names of the package format (spec 013 FR-002, FR-003, FR-006, FR-007; version 2, spec 014 FR-021). */
object PackageLayout {
    /** The format version this app writes and reads. */
    const val FORMAT_VERSION = 2

    /** The root file with the campaign and its index. */
    const val CAMPAIGN_FILE = "Campaña.md"

    /** The root file that describes the format. */
    const val FORMAT_FILE = "FORMATO.md"

    /** The root file with the JSON Schema of the headers. */
    const val SCHEMA_FILE = "esquema.json"

    /** The folder of the images. */
    const val IMAGES_FOLDER = "imagenes"

    /** The extension of an entity file. */
    const val ENTITY_EXTENSION = ".md"

    /** The generated section that lists every link of the file; ignored on import. */
    const val LINKS_HEADING = "Vínculos (generado: se ignora al importar)"

    /** The generated index of `Campaña.md`; ignored on import. */
    const val INDEX_HEADING = "Índice"

    /** The description of the campaign in `Campaña.md`. */
    const val DESCRIPTION_HEADING = "Descripción"

    /** The alt text of the portrait line. */
    const val PORTRAIT_ALT = "Retrato"

    /** The reading of the parent location in `Vínculos` (the key `dentro_de`). */
    const val PARENT_KEY = "dentro_de"

    /** The header key of an entity's disambiguator. */
    const val DISAMBIGUATOR_KEY = "distintivo"
}
