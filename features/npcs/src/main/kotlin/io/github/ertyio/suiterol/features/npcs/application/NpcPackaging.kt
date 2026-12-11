// SPDX-License-Identifier: AGPL-3.0-or-later
// The position and the sample numbers are the fixed values of the format table, not magic numbers.
@file:Suppress("MagicNumber")

package io.github.ertyio.suiterol.features.npcs.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.PackageSample
import io.github.ertyio.suiterol.core.entitygraph.PackageSampleContext
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.sampleId
import io.github.ertyio.suiterol.core.entitygraph.sampleLink
import io.github.ertyio.suiterol.core.entitygraph.timestamps

private const val PORTRAIT = 9
private const val FREQUENTS_LINK = 21
private const val MEMBER_LINK = 22
private const val CLASS_LINK = 23
private const val ATTITUDE_ID = 26
private const val RELATION_ID = 27
private const val ELIRA = "Elira"
private const val VARO = "Varo"

/** Where the NPCs go in a package (spec 013 FR-002) and the NPCs of the sample campaign of the format. */
internal fun npcPackaging() =
    PackageEntry(
        type = EntityType.NPC,
        position = 1,
        folder = "pnjs",
        tipo = "pnj",
        label = "PNJs",
        noun = "personaje no jugador",
        samples =
            listOf(
                PackageSample(ELIRA, 5, example = true, build = ::elira),
                PackageSample(VARO, 6, build = ::varo),
            ),
    )

private fun varo(context: PackageSampleContext) =
    PortablePart(
        context.ref(VARO),
        portableHeader {
            text("nombre", VARO)
            items(
                "actitudes",
                listOf(
                    PortableValue.Entry(
                        mapOf(
                            "id" to PortableValue.Text(sampleId(ATTITUDE_ID).toString()),
                            "pj" to PortableValue.Reference(context.ref("Kael")),
                            "actitud" to PortableValue.Text("confía"),
                            "nota" to PortableValue.Text("Le debe un favor."),
                        ),
                    ),
                ),
            )
        } + context.timestamps(),
        listOf(PortableText("Descripción", "Hermano de ${context.mention(ELIRA)}.")),
    )

private fun elira(context: PackageSampleContext): PortablePart {
    val port = context.ref("Puerto Gris")
    return PortablePart(
        context.ref(ELIRA),
        portableHeader {
            text("nombre", ELIRA)
            text("distintivo", "la herrera")
            textList("roles", listOf("herrera"))
            text("relacion_con_la_party", "aliado")
            text("estado_narrativo", "vivo")
            image("retrato", sampleId(PORTRAIT))
            items("frecuenta", listOf(sampleLink(FREQUENTS_LINK, port)))
            items("miembro_de", listOf(sampleLink(MEMBER_LINK, context.ref("Gremio de Mercaderes"))))
            items("clases", listOf(sampleLink(CLASS_LINK, context.ref("Herrero"))))
            items("relaciones", listOf(siblingRelation(context)))
        } + context.timestamps(),
        listOf(
            PortableText("Descripción", "Vive en ${context.mention("Puerto Gris")}."),
            PortableText("Motivaciones", "Quiere reabrir la forja."),
            PortableText("Secreto (solo DM)", "Debe dinero al Gremio."),
        ),
    )
}

private fun siblingRelation(context: PackageSampleContext) =
    PortableValue.Entry(
        mapOf(
            "id" to PortableValue.Text(sampleId(RELATION_ID).toString()),
            "destino" to PortableValue.Reference(context.ref(VARO)),
            "etiqueta" to PortableValue.Text("hermana de"),
            "etiqueta_inversa" to PortableValue.Text("hermano de"),
            "categorias" to PortableValue.Items(listOf(PortableValue.Text("parentesco"))),
            "vigencia" to PortableValue.Text("vigente"),
            "descripcion" to PortableValue.Text("Crecieron en el puerto."),
            "creado" to PortableValue.Moment(context.created),
            "modificado" to PortableValue.Moment(context.modified),
        ),
    )
