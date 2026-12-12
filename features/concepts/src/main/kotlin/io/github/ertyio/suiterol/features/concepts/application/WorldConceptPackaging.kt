// SPDX-License-Identifier: AGPL-3.0-or-later
// The position and the sample numbers are the fixed values of the format table, not magic numbers.
@file:Suppress("MagicNumber")

package io.github.ertyio.suiterol.features.concepts.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.PackageSample
import io.github.ertyio.suiterol.core.entitygraph.PackageSampleContext
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.sampleId
import io.github.ertyio.suiterol.core.entitygraph.timestamps

private const val RELATION_ID = 30
private const val TIDES_TONGUE = "Lengua de las Mareas"

/** Where the concepts go in a package (spec 014 FR-022) and the one of the sample campaign of the format. */
internal fun worldConceptPackaging() =
    PackageEntry(
        type = EntityType.WORLD_CONCEPT,
        position = 6,
        folder = "conceptos",
        tipo = "concepto",
        label = "Conceptos del mundo",
        noun = "concepto del mundo",
        samples = listOf(PackageSample(TIDES_TONGUE, 10, example = true, build = ::tidesTongue)),
    )

private fun tidesTongue(context: PackageSampleContext): PortablePart {
    val port = context.ref("Puerto Gris")
    return PortablePart(
        context.ref(TIDES_TONGUE),
        portableHeader {
            text("nombre", TIDES_TONGUE)
            textList("tipos", listOf("idioma"))
            items(
                "relaciones",
                listOf(
                    PortableValue.Entry(
                        mapOf(
                            "id" to PortableValue.Text(sampleId(RELATION_ID).toString()),
                            "destino" to PortableValue.Reference(port),
                            "etiqueta" to PortableValue.Text("se habla en"),
                            "etiqueta_inversa" to PortableValue.Text("lengua de"),
                        ),
                    ),
                ),
            )
        } + context.timestamps() + mapOf("conocimiento_comun_modificado" to PortableValue.Moment(context.modified)),
        listOf(
            PortableText("Descripción", "Idioma de los pescadores de ${context.mention("Puerto Gris")}."),
            PortableText("Conocimiento común", "Se habla en toda la costa."),
            PortableText("Secreto (solo DM)", "Los contrabandistas lo usan como clave."),
        ),
    )
}
