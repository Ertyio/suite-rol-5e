// SPDX-License-Identifier: AGPL-3.0-or-later
// Detekt thresholds are tuned for application code; this file is a format table or a parser.
@file:Suppress("LongMethod", "MagicNumber", "TooManyFunctions")

package io.github.ertyio.suiterol.features.portability

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.PackageSample
import io.github.ertyio.suiterol.core.entitygraph.PortableCopy
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.features.portability.domain.StoredMentions
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * A fixed sample campaign, written in the terms of the format, whose export gives the examples of `FORMATO.md` (spec
 * 013 FR-012). It has an entity of every type, a link of every kind, a class that specializes another with its
 * description (spec 014 FR-023) and a copy of common knowledge.
 */
object SampleFixture {
    private val CREATED = Instant.parse("2026-01-10T10:00:00Z")
    private val MODIFIED = Instant.parse("2026-02-01T18:30:00Z")
    private val COPIED = Instant.parse("2026-01-20T21:15:00Z")

    private fun id(n: Int) = Uuid.parse("0197a000-0000-7000-8000-%012d".format(n))

    private val herrero = EntityRef(EntityType.CHARACTER_CLASS, id(1))
    private val puertoGris = EntityRef(EntityType.LOCATION, id(2))
    private val faroViejo = EntityRef(EntityType.LOCATION, id(3))
    private val gremio = EntityRef(EntityType.ORGANIZATION, id(4))
    private val elira = EntityRef(EntityType.NPC, id(5))
    private val varo = EntityRef(EntityType.NPC, id(6))
    private val kael = EntityRef(EntityType.PC, id(7))
    private val faroApagado = EntityRef(EntityType.INFORMATION, id(8))
    private val retrato = id(9)
    private val lenguaMareas = EntityRef(EntityType.WORLD_CONCEPT, id(10))
    private val forjadorDeEcos = EntityRef(EntityType.CHARACTER_CLASS, id(11))

    /** The placement of every type, as the owners declare it, with samples that return the parts of this fixture. */
    fun entries(): List<PackageEntry> {
        val byName = parts().associateBy { names().getValue(it.ref) }

        fun entry(
            type: EntityType,
            position: Int,
            folder: String,
            tipo: String,
            label: String,
            noun: String,
            example: EntityRef,
            vararg samples: EntityRef,
            titleKey: String? = null,
        ) = PackageEntry(
            type = type,
            position = position,
            folder = folder,
            tipo = tipo,
            label = label,
            noun = noun,
            titleKey = titleKey,
            samples =
                samples.map { ref ->
                    val name = names().getValue(ref)
                    PackageSample(
                        name,
                        ref.id
                            .toString()
                            .takeLast(12)
                            .toInt(),
                        ref == example,
                    ) { byName.getValue(name) }
                },
        )
        return listOf(
            entry(
                EntityType.CHARACTER_CLASS,
                5,
                "clases",
                "clase",
                "Clases",
                "clase u oficio",
                forjadorDeEcos,
                herrero,
                forjadorDeEcos,
            ),
            entry(
                EntityType.LOCATION,
                2,
                "ubicaciones",
                "ubicacion",
                "Ubicaciones",
                "ubicación",
                faroViejo,
                puertoGris,
                faroViejo,
            ),
            entry(
                EntityType.ORGANIZATION,
                3,
                "organizaciones",
                "organizacion",
                "Organizaciones",
                "organización",
                gremio,
                gremio,
            ),
            entry(EntityType.NPC, 1, "pnjs", "pnj", "PNJs", "personaje no jugador", elira, elira, varo),
            entry(EntityType.PC, 0, "pjs", "pj", "PJs", "personaje jugador", kael, kael),
            entry(
                EntityType.INFORMATION,
                4,
                "informacion",
                "informacion",
                "Información",
                "elemento de información",
                faroApagado,
                faroApagado,
                titleKey = "titulo",
            ),
            entry(
                EntityType.WORLD_CONCEPT,
                6,
                "conceptos",
                "concepto",
                "Conceptos del mundo",
                "concepto del mundo",
                lenguaMareas,
                lenguaMareas,
            ),
        )
    }

    private fun names() =
        mapOf(
            herrero to "Herrero",
            forjadorDeEcos to "Forjador de ecos",
            puertoGris to "Puerto Gris",
            faroViejo to "Faro Viejo",
            gremio to "Gremio de Mercaderes",
            elira to "Elira",
            varo to "Varo",
            kael to "Kael",
            faroApagado to "El faro apagado",
            lenguaMareas to "Lengua de las Mareas",
        )

    private fun mention(
        ref: EntityRef,
        name: String,
    ) = StoredMentions.render(name, ref.id)

    private fun ref(ref: EntityRef) = PortableValue.Reference(ref)

    /** A link entry of the sample: its id (the ids 20 and up are links), its destination and the other fields. */
    private fun link(
        n: Int,
        destination: EntityRef,
        vararg others: Pair<String, PortableValue>,
    ) = PortableValue.Entry(
        mapOf("id" to PortableValue.Text(id(n).toString()), "destino" to ref(destination)) +
            others.toMap(),
    )

    private fun times() =
        portableHeader {
            moment("creado", CREATED)
            moment("modificado", MODIFIED)
        }

    private fun parts(): List<PortablePart> =
        listOf(
            PortablePart(
                herrero,
                portableHeader { text("nombre", "Herrero") } + times() +
                    mapOf("conocimiento_comun_modificado" to PortableValue.Moment(MODIFIED)),
                listOf(PortableText("Conocimiento común", "Conocen el hierro y el fuego.")),
            ),
            forjadorPart(),
            PortablePart(
                puertoGris,
                portableHeader {
                    text("nombre", "Puerto Gris")
                    textList("tipos", listOf("puerto"))
                } + times(),
                listOf(
                    PortableText("Descripción", "Un puerto de casas de piedra gris."),
                    PortableText("Secreto (solo DM)", "El faro oculta un alijo."),
                ),
            ),
            PortablePart(
                faroViejo,
                portableHeader {
                    text("nombre", "Faro Viejo")
                    textList("tipos", listOf("faro"))
                    reference("dentro_de", puertoGris)
                } + times(),
                listOf(
                    PortableText(
                        "Descripción",
                        "Una torre sin luz sobre los acantilados de ${mention(puertoGris, "Puerto Gris")}.",
                    ),
                ),
            ),
            PortablePart(
                gremio,
                portableHeader {
                    text("nombre", "Gremio de Mercaderes")
                    textList("tipos", listOf("gremio"))
                    items("opera_en", listOf(link(20, puertoGris)))
                } + times() + mapOf("conocimiento_comun_modificado" to PortableValue.Moment(MODIFIED)),
                listOf(
                    PortableText("Descripción", "Comercian con sal y especias."),
                    PortableText("Conocimiento común", "Comercian con sal y especias."),
                    PortableText("Secreto (solo DM)", "Paga a la guardia."),
                ),
            ),
            eliraPart(),
            PortablePart(
                varo,
                portableHeader {
                    text("nombre", "Varo")
                    items(
                        "actitudes",
                        listOf(
                            PortableValue.Entry(
                                mapOf(
                                    "id" to PortableValue.Text(id(26).toString()),
                                    "pj" to ref(kael),
                                    "actitud" to PortableValue.Text("confía"),
                                    "nota" to PortableValue.Text("Le debe un favor."),
                                ),
                            ),
                        ),
                    )
                } + times(),
                listOf(PortableText("Descripción", "Hermano de ${mention(elira, "Elira")}.")),
            ),
            kaelPart(),
            conceptPart(),
            PortablePart(
                faroApagado,
                portableHeader {
                    text("titulo", "El faro apagado")
                    flag("rumor", true)
                    items("sobre", listOf(link(24, elira), link(29, lenguaMareas)))
                } + times(),
                listOf(PortableText(null, "Dicen que ${mention(elira, "Elira")} sabe por qué se apagó el faro.")),
            ),
        )

    private fun forjadorPart(): PortablePart =
        PortablePart(
            forjadorDeEcos,
            portableHeader {
                text("nombre", "Forjador de ecos")
                items("especializacion_de", listOf(link(31, herrero)))
            } + times() + mapOf("conocimiento_comun_modificado" to PortableValue.Moment(MODIFIED)),
            listOf(
                PortableText("Descripción", "Herreros que templan el metal con canciones."),
                PortableText("Conocimiento común", "Cantan al forjar."),
            ),
        )

    private fun conceptPart(): PortablePart =
        PortablePart(
            lenguaMareas,
            portableHeader {
                text("nombre", "Lengua de las Mareas")
                textList("tipos", listOf("idioma"))
                items(
                    "relaciones",
                    listOf(
                        PortableValue.Entry(
                            mapOf(
                                "id" to PortableValue.Text(id(30).toString()),
                                "destino" to ref(puertoGris),
                                "etiqueta" to PortableValue.Text("se habla en"),
                                "etiqueta_inversa" to PortableValue.Text("lengua de"),
                            ),
                        ),
                    ),
                )
            } + times() + mapOf("conocimiento_comun_modificado" to PortableValue.Moment(MODIFIED)),
            listOf(
                PortableText("Descripción", "Idioma de los pescadores de ${mention(puertoGris, "Puerto Gris")}."),
                PortableText("Conocimiento común", "Se habla en toda la costa."),
                PortableText("Secreto (solo DM)", "Los contrabandistas lo usan como clave."),
            ),
        )

    private fun eliraPart(): PortablePart =
        PortablePart(
            elira,
            portableHeader {
                text("nombre", "Elira")
                text("distintivo", "la herrera")
                textList("roles", listOf("herrera"))
                text("relacion_con_la_party", "aliado")
                text("estado_narrativo", "vivo")
                image("retrato", retrato)
                items("frecuenta", listOf(link(21, puertoGris)))
                items("miembro_de", listOf(link(22, gremio)))
                items("clases", listOf(link(23, herrero)))
                items(
                    "relaciones",
                    listOf(
                        PortableValue.Entry(
                            mapOf(
                                "id" to PortableValue.Text(id(27).toString()),
                                "destino" to ref(varo),
                                "etiqueta" to PortableValue.Text("hermana de"),
                                "etiqueta_inversa" to PortableValue.Text("hermano de"),
                                "categorias" to PortableValue.Items(listOf(PortableValue.Text("parentesco"))),
                                "vigencia" to PortableValue.Text("vigente"),
                                "descripcion" to PortableValue.Text("Crecieron en el puerto."),
                                "creado" to PortableValue.Moment(CREATED),
                                "modificado" to PortableValue.Moment(MODIFIED),
                            ),
                        ),
                    ),
                )
            } + times(),
            listOf(
                PortableText("Descripción", "Vive en ${mention(puertoGris, "Puerto Gris")}."),
                PortableText("Motivaciones", "Quiere reabrir la forja."),
                PortableText("Secreto (solo DM)", "Debe dinero al Gremio."),
            ),
        )

    private fun kaelPart(): PortablePart =
        PortablePart(
            kael,
            portableHeader {
                text("nombre", "Kael")
                text("jugador", "Marta")
                textList("roles", listOf("pícaro"))
                flag("activo", true, always = true)
                items("conoce", listOf(link(25, puertoGris)))
                items(
                    "miembro_de",
                    listOf(
                        PortableValue.Entry(
                            mapOf(
                                "id" to PortableValue.Text(id(28).toString()),
                                "destino" to ref(gremio),
                                "destacada_por" to PortableValue.Items(listOf(ref(kael))),
                            ),
                        ),
                    ),
                )
                items(
                    "sabe",
                    listOf(
                        PortableValue.Entry(
                            mapOf(
                                "origen" to ref(gremio),
                                "nombre_origen" to PortableValue.Text("Gremio de Mercaderes"),
                                "copiado" to PortableValue.Moment(COPIED),
                            ),
                        ),
                    ),
                )
            } + times(),
            listOf(
                PortableText("Descripción corta", "Un pícaro del puerto."),
                PortableText("Vínculos", "Le debe la vida a ${mention(varo, "Varo")}."),
                PortableText(
                    "Lo que sabe",
                    "",
                    listOf(PortableCopy(gremio, gremio.id, "Gremio de Mercaderes", "Comercian con sal y especias.")),
                ),
            ),
        )
}
