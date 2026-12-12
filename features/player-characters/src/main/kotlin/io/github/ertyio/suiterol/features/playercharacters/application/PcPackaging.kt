// SPDX-License-Identifier: AGPL-3.0-or-later
// The position and the sample numbers are the fixed values of the format table, not magic numbers.
@file:Suppress("MagicNumber")

package io.github.ertyio.suiterol.features.playercharacters.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.PackageSample
import io.github.ertyio.suiterol.core.entitygraph.PackageSampleContext
import io.github.ertyio.suiterol.core.entitygraph.PortableCopy
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.sampleId
import io.github.ertyio.suiterol.core.entitygraph.sampleLink
import io.github.ertyio.suiterol.core.entitygraph.timestamps

private const val KNOWS_LINK = 25
private const val MEMBER_LINK = 28
private const val KAEL = "Kael"
private const val GUILD = "Gremio de Mercaderes"

/** Where the PCs go in a package (spec 013 FR-002) and the PC of the sample campaign of the format. */
internal fun pcPackaging() =
    PackageEntry(
        type = EntityType.PC,
        position = 0,
        folder = "pjs",
        tipo = "pj",
        label = "PJs",
        noun = "personaje jugador",
        samples = listOf(PackageSample(KAEL, 7, example = true, build = ::kael)),
    )

private fun kael(context: PackageSampleContext): PortablePart {
    val self = context.ref(KAEL)
    val guild = context.ref(GUILD)
    return PortablePart(
        self,
        portableHeader {
            text("nombre", KAEL)
            text("jugador", "Marta")
            textList("roles", listOf("pícaro"))
            flag("activo", true, always = true)
            items("conoce", listOf(sampleLink(KNOWS_LINK, context.ref("Puerto Gris"))))
            items(
                "miembro_de",
                listOf(
                    PortableValue.Entry(
                        mapOf(
                            "id" to PortableValue.Text(sampleId(MEMBER_LINK).toString()),
                            "destino" to PortableValue.Reference(guild),
                            "destacada_por" to PortableValue.Items(listOf(PortableValue.Reference(self))),
                        ),
                    ),
                ),
            )
            items(
                "sabe",
                listOf(
                    PortableValue.Entry(
                        mapOf(
                            "origen" to PortableValue.Reference(guild),
                            "nombre_origen" to PortableValue.Text(GUILD),
                            "copiado" to PortableValue.Moment(context.copied),
                        ),
                    ),
                ),
            )
        } + context.timestamps(),
        listOf(
            PortableText("Descripción corta", "Un pícaro del puerto."),
            PortableText("Vínculos", "Le debe la vida a ${context.mention("Varo")}."),
            PortableText(
                "Lo que sabe",
                "",
                listOf(PortableCopy(guild, guild.id, GUILD, "Comercian con sal y especias.")),
            ),
        ),
    )
}
