// SPDX-License-Identifier: AGPL-3.0-or-later
// The position and the sample numbers are the fixed values of the format table, not magic numbers.
@file:Suppress("MagicNumber")

package io.github.ertyio.suiterol.features.locations.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.PackageSample
import io.github.ertyio.suiterol.core.entitygraph.PackageSampleContext
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.timestamps

private const val GRAY_PORT = "Puerto Gris"
private const val OLD_LIGHTHOUSE = "Faro Viejo"

/** Where the locations go in a package (spec 013 FR-002) and the locations of the sample campaign of the format. */
internal fun locationPackaging() =
    PackageEntry(
        type = EntityType.LOCATION,
        position = 2,
        folder = "ubicaciones",
        tipo = "ubicacion",
        label = "Ubicaciones",
        noun = "ubicación",
        samples =
            listOf(
                PackageSample(GRAY_PORT, 2, build = ::grayPort),
                PackageSample(OLD_LIGHTHOUSE, 3, example = true, build = ::oldLighthouse),
            ),
    )

private fun grayPort(context: PackageSampleContext) =
    PortablePart(
        context.ref(GRAY_PORT),
        portableHeader {
            text("nombre", GRAY_PORT)
            textList("tipos", listOf("puerto"))
        } + context.timestamps(),
        listOf(
            PortableText("Descripción", "Un puerto de casas de piedra gris."),
            PortableText("Secreto (solo DM)", "El faro oculta un alijo."),
        ),
    )

private fun oldLighthouse(context: PackageSampleContext) =
    PortablePart(
        context.ref(OLD_LIGHTHOUSE),
        portableHeader {
            text("nombre", OLD_LIGHTHOUSE)
            textList("tipos", listOf("faro"))
            reference("dentro_de", context.ref(GRAY_PORT))
        } + context.timestamps(),
        listOf(
            PortableText(
                "Descripción",
                "Una torre sin luz sobre los acantilados de ${context.mention(GRAY_PORT)}.",
            ),
        ),
    )
