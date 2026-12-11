// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.domain

import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortableKind

/** The header of `Campaña.md` (spec 013 FR-003, plan 3): the keys portability itself declares. */
object CampaignFile {
    /** The scope of a package that holds the whole campaign. */
    const val SCOPE_COMPLETE = "completa"

    /** The scope of a package that holds part of a campaign (imported all the same, with a warning). */
    const val SCOPE_PARTIAL = "parcial"

    /** The headings that read as headings of the format in `Campaña.md`. */
    val HEADINGS: Set<String> = setOf(PackageLayout.DESCRIPTION_HEADING, PackageLayout.INDEX_HEADING)

    /** The keys of the images list of the header. */
    val IMAGE_KEYS: List<PortableKey> =
        listOf(
            PortableKey("id", PortableKind.TEXT, help = "Id de la imagen (UUID); si falta, se crea uno nuevo."),
            PortableKey("nombre", PortableKind.TEXT, required = true, help = "Nombre de la imagen."),
            PortableKey(
                "fichero",
                PortableKind.TEXT,
                required = true,
                help = "Ruta del fichero de la imagen desde la raíz del paquete.",
            ),
            PortableKey("subida", PortableKind.MOMENT, help = "Cuándo se subió (ISO 8601, UTC)."),
        )

    /** The keys of the header, in file order. */
    val KEYS: List<PortableKey> =
        listOf(
            PortableKey(
                "formato",
                PortableKind.TEXT,
                required = true,
                help = "Versión del formato; esta aplicación escribe la 2 y lee la 1 y la 2.",
            ),
            PortableKey(
                "alcance",
                PortableKind.CHOICE,
                choices = listOf(SCOPE_COMPLETE, SCOPE_PARTIAL),
                help = "«completa» (toda la campaña) o «parcial»; se importa igual, con un aviso si es parcial.",
            ),
            PortableKey("nombre", PortableKind.TEXT, required = true, help = "Nombre de la campaña."),
            PortableKey(
                "imagenes",
                PortableKind.ENTRY_LIST,
                entry = IMAGE_KEYS,
                help = "Las imágenes de la campaña, usadas o no.",
            ),
        )
}
