// SPDX-License-Identifier: AGPL-3.0-or-later
// The position and the sample numbers are the fixed values of the format table, not magic numbers.
@file:Suppress("MagicNumber")

package io.github.ertyio.suiterol.features.organizations.application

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

private const val OPERATES_IN_LINK = 20
private const val GUILD = "Gremio de Mercaderes"

/** Where the organizations go in a package (spec 013 FR-002) and the one of the sample campaign of the format. */
internal fun organizationPackaging() =
    PackageEntry(
        type = EntityType.ORGANIZATION,
        position = 3,
        folder = "organizaciones",
        tipo = "organizacion",
        label = "Organizaciones",
        noun = "organización",
        samples = listOf(PackageSample(GUILD, 4, example = true, build = ::guild)),
    )

private fun guild(context: PackageSampleContext) =
    PortablePart(
        context.ref(GUILD),
        portableHeader {
            text("nombre", GUILD)
            textList("tipos", listOf("gremio"))
            items("opera_en", listOf(sampleLink(OPERATES_IN_LINK, context.ref("Puerto Gris"))))
        } + context.timestamps() + mapOf("conocimiento_comun_modificado" to PortableValue.Moment(context.modified)),
        listOf(
            PortableText("Descripción", "Comercian con sal y especias."),
            PortableText("Conocimiento común", "Comercian con sal y especias."),
            PortableText("Secreto (solo DM)", "Paga a la guardia."),
        ),
    )
