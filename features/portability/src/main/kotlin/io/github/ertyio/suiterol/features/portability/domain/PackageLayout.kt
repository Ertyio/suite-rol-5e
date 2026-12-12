// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.domain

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
