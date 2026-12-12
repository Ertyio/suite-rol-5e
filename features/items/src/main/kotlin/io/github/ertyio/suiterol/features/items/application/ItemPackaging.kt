// SPDX-License-Identifier: AGPL-3.0-or-later
// The position and the sample numbers are the fixed values of the format table, not magic numbers.
@file:Suppress("MagicNumber")

package io.github.ertyio.suiterol.features.items.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.PackageSample
import io.github.ertyio.suiterol.core.entitygraph.PackageSampleContext
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.timestamps

private const val DAWN_NEEDLE = "Aguja del Alba"
private const val SAMPLE_NUMBER = 12

/** Where the objects go in a package (spec 016 FR-021) and the one of the sample campaign of the format. */
internal fun itemPackaging() =
    PackageEntry(
        type = EntityType.ITEM,
        position = 7,
        folder = "objetos",
        tipo = "objeto",
        label = "Objetos",
        noun = "objeto",
        samples = listOf(PackageSample(DAWN_NEEDLE, SAMPLE_NUMBER, example = true, build = ::dawnNeedle)),
    )

private fun dawnNeedle(context: PackageSampleContext): PortablePart =
    PortablePart(
        context.ref(DAWN_NEEDLE),
        portableHeader {
            text("nombre", DAWN_NEEDLE)
            textList("tipos", listOf("reliquia"))
        } + context.timestamps(),
        listOf(
            PortableText("Descripción", "Aguja de plata que se guarda en ${context.mention("Faro Viejo")}."),
            PortableText("Secreto (solo DM)", "Señala siempre hacia el faro apagado."),
        ),
    )
