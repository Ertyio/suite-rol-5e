// SPDX-License-Identifier: AGPL-3.0-or-later
// The position and the sample numbers are the fixed values of the format table, not magic numbers.
@file:Suppress("MagicNumber")

package io.github.ertyio.suiterol.features.information.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.PackageSample
import io.github.ertyio.suiterol.core.entitygraph.PackageSampleContext
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.sampleLink
import io.github.ertyio.suiterol.core.entitygraph.timestamps

private const val ABOUT_NPC_LINK = 24
private const val ABOUT_CONCEPT_LINK = 29
private const val DARK_LIGHTHOUSE = "El faro apagado"

/** Where the information items go in a package (spec 013 FR-002) and the one of the sample campaign of the format. */
internal fun infoItemPackaging() =
    PackageEntry(
        type = EntityType.INFORMATION,
        position = 4,
        folder = "informacion",
        tipo = "informacion",
        label = "Información",
        noun = "elemento de información",
        titleKey = "titulo",
        samples = listOf(PackageSample(DARK_LIGHTHOUSE, 8, example = true, build = ::darkLighthouse)),
    )

private fun darkLighthouse(context: PackageSampleContext): PortablePart {
    val elira = context.ref("Elira")
    return PortablePart(
        context.ref(DARK_LIGHTHOUSE),
        portableHeader {
            text("titulo", DARK_LIGHTHOUSE)
            flag("rumor", true)
            items(
                "sobre",
                listOf(
                    sampleLink(ABOUT_NPC_LINK, elira),
                    sampleLink(ABOUT_CONCEPT_LINK, context.ref("Lengua de las Mareas")),
                ),
            )
        } + context.timestamps(),
        listOf(PortableText(null, "Dicen que ${context.mention("Elira")} sabe por qué se apagó el faro.")),
    )
}
