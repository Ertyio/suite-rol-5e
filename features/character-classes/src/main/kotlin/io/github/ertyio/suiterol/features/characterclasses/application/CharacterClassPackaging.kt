// SPDX-License-Identifier: AGPL-3.0-or-later
// The position and the sample numbers are the fixed values of the format table, not magic numbers.
@file:Suppress("MagicNumber")

package io.github.ertyio.suiterol.features.characterclasses.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.PackageSample
import io.github.ertyio.suiterol.core.entitygraph.PackageSampleContext
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.sampleLink
import io.github.ertyio.suiterol.core.entitygraph.timestamps

private const val SPECIALIZED_LINK = 31
private const val BLACKSMITH = "Herrero"
private const val ECHO_FORGER = "Forjador de ecos"

/** Where the classes go in a package (spec 013 FR-002) and the classes of the sample campaign of the format. */
internal fun characterClassPackaging() =
    PackageEntry(
        type = EntityType.CHARACTER_CLASS,
        position = 5,
        folder = "clases",
        tipo = "clase",
        label = "Clases",
        noun = "clase u oficio",
        samples =
            listOf(
                PackageSample(BLACKSMITH, 1, build = ::blacksmith),
                PackageSample(ECHO_FORGER, 11, example = true, build = ::echoForger),
            ),
    )

private fun blacksmith(context: PackageSampleContext) =
    PortablePart(
        context.ref(BLACKSMITH),
        portableHeader { text("nombre", BLACKSMITH) } + context.timestamps() +
            mapOf("conocimiento_comun_modificado" to PortableValue.Moment(context.modified)),
        listOf(PortableText("Conocimiento común", "Conocen el hierro y el fuego.")),
    )

private fun echoForger(context: PackageSampleContext) =
    PortablePart(
        context.ref(ECHO_FORGER),
        portableHeader {
            text("nombre", ECHO_FORGER)
            items("especializacion_de", listOf(sampleLink(SPECIALIZED_LINK, context.ref(BLACKSMITH))))
        } + context.timestamps() + mapOf("conocimiento_comun_modificado" to PortableValue.Moment(context.modified)),
        listOf(
            PortableText("Descripción", "Herreros que templan el metal con canciones."),
            PortableText("Conocimiento común", "Cantan al forjar."),
        ),
    )
