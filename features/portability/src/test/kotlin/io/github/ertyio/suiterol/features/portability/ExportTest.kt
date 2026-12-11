// SPDX-License-Identifier: AGPL-3.0-or-later
@file:Suppress("ktlint:standard:max-line-length", "MaxLineLength")

package io.github.ertyio.suiterol.features.portability

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.features.portability.application.ExportCampaignPackage
import io.github.ertyio.suiterol.features.portability.domain.StoredMentions
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class ExportTest {
    private val h = Harness()

    @AfterTest
    fun clean() = h.clean()

    private fun ref(
        type: EntityType,
        n: Int,
    ) = EntityRef(type, Uuid.parse("0197a000-0000-7000-8000-%012d".format(n + 100)))

    private fun npc(
        n: Int,
        name: String,
        distinguisher: String? = null,
        description: String? = null,
    ) = PortablePart(
        ref(EntityType.NPC, n),
        portableHeader {
            text("nombre", name)
            text("distintivo", distinguisher)
        },
        listOfNotNull(description?.let { PortableText("Descripción", it) }),
    )

    @Test
    fun `exports the files in a fixed order, folder by folder`() {
        h.loadSample()

        val files = h.exportTexts().keys.toList()

        assertEquals(
            listOf(
                "Campaña.md",
                "FORMATO.md",
                "esquema.json",
                "pjs/Kael.md",
                "pnjs/Elira.md",
                "pnjs/Varo.md",
                "ubicaciones/Faro Viejo.md",
                "ubicaciones/Puerto Gris.md",
                "organizaciones/Gremio de Mercaderes.md",
                "informacion/El faro apagado.md",
                "clases/Forjador de ecos.md",
                "clases/Herrero.md",
                "conceptos/Lengua de las Mareas.md",
                "imagenes/elira.png",
            ),
            files,
        )
    }

    @Test
    @Suppress("LongMethod") // the expected file is one text
    fun `writes the file of an NPC with its header, portrait, sections and links`() {
        h.loadSample()

        assertEquals(
            """
            ---
            id: 0197a000-0000-7000-8000-000000000005
            tipo: pnj
            nombre: Elira
            distintivo: la herrera
            roles: [herrera]
            relacion_con_la_party: aliado
            estado_narrativo: vivo
            retrato: imagenes/elira.png
            frecuenta:
              - id: 0197a000-0000-7000-8000-000000000021
                destino: ubicaciones/Puerto Gris.md
            miembro_de:
              - id: 0197a000-0000-7000-8000-000000000022
                destino: organizaciones/Gremio de Mercaderes.md
            clases:
              - id: 0197a000-0000-7000-8000-000000000023
                destino: clases/Herrero.md
            relaciones:
              - id: 0197a000-0000-7000-8000-000000000027
                destino: pnjs/Varo.md
                etiqueta: hermana de
                etiqueta_inversa: hermano de
                categorias: [parentesco]
                vigencia: vigente
                descripcion: Crecieron en el puerto.
                creado: 2026-01-10T10:00:00Z
                modificado: 2026-02-01T18:30:00Z
            creado: 2026-01-10T10:00:00Z
            modificado: 2026-02-01T18:30:00Z
            ---

            ![Retrato](../imagenes/elira.png)

            ## Descripción

            Vive en [Puerto Gris](<../ubicaciones/Puerto Gris.md>).

            ## Motivaciones

            Quiere reabrir la forja.

            ## Secreto (solo DM)

            Debe dinero al Gremio.

            ## Vínculos (generado: se ignora al importar)

            - clase: [Herrero](../clases/Herrero.md)
            - frecuenta: [Puerto Gris](<../ubicaciones/Puerto Gris.md>)
            - hermana de: [Varo](Varo.md)
            - información: [El faro apagado](<../informacion/El faro apagado.md>)
            - la mencionan: [El faro apagado](<../informacion/El faro apagado.md>)
            - la mencionan: [Varo](Varo.md)
            - menciona: [Puerto Gris](<../ubicaciones/Puerto Gris.md>)
            - miembro de: [Gremio de Mercaderes](<../organizaciones/Gremio de Mercaderes.md>)

            """.trimIndent(),
            h.exportTexts().getValue("pnjs/Elira.md"),
        )
    }

    @Test
    fun `writes Campaña dot md with the images and the index sorted by name`() {
        h.loadSample()

        assertEquals(
            """
            ---
            formato: 2
            alcance: completa
            nombre: La Costa Rota
            imagenes:
              - id: 0197a000-0000-7000-8000-000000000009
                nombre: elira
                fichero: imagenes/elira.png
                subida: 2026-01-10T10:00:00Z
            ---

            ## Descripción

            Una costa de naufragios y gremios.

            ## Índice

            ### PJs

            - [Kael](pjs/Kael.md)

            ### PNJs

            - [Elira (la herrera)](pnjs/Elira.md)
            - [Varo](pnjs/Varo.md)

            ### Ubicaciones

            - [Faro Viejo](<ubicaciones/Faro Viejo.md>)
            - [Puerto Gris](<ubicaciones/Puerto Gris.md>)

            ### Organizaciones

            - [Gremio de Mercaderes](<organizaciones/Gremio de Mercaderes.md>)

            ### Información

            - [El faro apagado](<informacion/El faro apagado.md>)

            ### Clases

            - [Forjador de ecos](<clases/Forjador de ecos.md>)
            - [Herrero](clases/Herrero.md)

            ### Conceptos del mundo

            - [Lengua de las Mareas](<conceptos/Lengua de las Mareas.md>)

            """.trimIndent(),
            h.exportTexts().getValue("Campaña.md"),
        )
    }

    @Test
    fun `a PC file has the sections of the sheet, the copies and the generated links`() {
        h.loadSample()

        val text = h.exportTexts().getValue("pjs/Kael.md")

        val headings = text.lines().filter { it.startsWith("## ") }
        assertEquals(
            listOf(
                "## Descripción corta",
                "## Vínculos",
                "## Lo que sabe",
                "## Vínculos (generado: se ignora al importar)",
            ),
            headings,
        )
        assertTrue(
            "### [Gremio de Mercaderes](<../organizaciones/Gremio de Mercaderes.md>)\n\nComercian con sal y especias." in
                text,
        )
        assertTrue("    destacada_por: [pjs/Kael.md]" in text)
    }

    @Test
    fun `two exports of the same campaign are the same bytes`() {
        h.loadSample()

        val first = h.exportBytes()
        Thread.sleep(1_100)

        assertContentEquals(first, h.exportBytes())
    }

    @Test
    fun `a folder with nothing is left out and an empty campaign has only the documents`() {
        h.contributors[0].stored += npc(1, "Elira")

        assertEquals(listOf("Campaña.md", "FORMATO.md", "esquema.json", "pnjs/Elira.md"), h.exportTexts().keys.toList())
    }

    @Test
    fun `homonyms take the disambiguator and the rest a number in id order`() {
        h.contributors[0].stored +=
            listOf(
                npc(1, "Elira", "la herrera"),
                npc(2, "Elira", "la bruja"),
                npc(3, "Ana/Bo"),
                npc(4, "Ana:Bo"),
                npc(5, "Cala <Sur>/Este"),
            )

        val files = h.exportTexts()

        assertTrue(
            files.keys.containsAll(
                listOf(
                    "pnjs/Elira (la herrera).md",
                    "pnjs/Elira (la bruja).md",
                    "pnjs/Ana-Bo.md",
                    "pnjs/Ana-Bo (2).md",
                    "pnjs/Cala -Sur--Este.md",
                ),
            ),
        )
        assertTrue("nombre: Ana:Bo" in files.getValue("pnjs/Ana-Bo (2).md"))
        assertTrue("nombre: Ana/Bo" in files.getValue("pnjs/Ana-Bo.md"))
    }

    @Test
    fun `an information item takes its title or the first words of its text`() {
        val ids = listOf(ref(EntityType.INFORMATION, 1), ref(EntityType.INFORMATION, 2), ref(EntityType.INFORMATION, 3))
        h.contributors[0].stored +=
            listOf(
                PortablePart(
                    ids[0],
                    portableHeader { text("titulo", "El faro apagado") },
                    listOf(PortableText(null, "Texto")),
                ),
                PortablePart(ids[1], portableHeader { }, listOf(PortableText(null, "Hay una sirena en la cala."))),
                PortablePart(
                    ids[2],
                    portableHeader { },
                    listOf(
                        PortableText(
                            null,
                            "El faro se apagó hace tres noches y nadie sabe por qué, ni siquiera el farero.",
                        ),
                    ),
                ),
            )

        val files = h.exportTexts().keys.filter { it.startsWith("informacion/") }

        assertEquals(
            listOf(
                "informacion/El faro apagado.md",
                "informacion/El faro se apagó hace tres noches y nadie sabe por qué, ni.md",
                "informacion/Hay una sirena en la cala.md",
            ),
            files,
        )
    }

    @Test
    fun `a line equal to a heading is written with a backslash`() {
        h.contributors[0].stored +=
            npc(1, "Varo", description = "Vi esto:\n## Motivaciones\n\\## Secreto (solo DM)\ny nada más.")

        val text = h.exportTexts().getValue("pnjs/Varo.md")

        assertTrue("\n\\## Motivaciones\n" in text)
        assertTrue("\n\\\\## Secreto (solo DM)\n" in text)
        assertEquals(
            listOf("## Descripción", "## Vínculos (generado: se ignora al importar)"),
            text.lines().filter {
                it.startsWith("## ")
            },
        )
    }

    @Test
    fun `mentions become relative links with the current name and no token is left`() {
        val puerto = ref(EntityType.LOCATION, 1)
        val elira = ref(EntityType.NPC, 2)
        val ausente = Uuid.parse("0197a000-0000-7000-8000-0000000000ff")
        h.contributors[0].stored +=
            listOf(
                PortablePart(puerto, portableHeader { text("nombre", "Puerto Plata") }),
                PortablePart(
                    elira,
                    portableHeader { text("nombre", "Elira") },
                    listOf(
                        PortableText(
                            "Descripción",
                            "Vive en ${StoredMentions.render(
                                "Puerto Gris",
                                puerto.id,
                            )} y odia a ${StoredMentions.render("Faro Perdido", ausente)}.",
                        ),
                    ),
                ),
            )

        val text = h.exportTexts().getValue("pnjs/Elira.md")

        assertTrue("Vive en [Puerto Plata](<../ubicaciones/Puerto Plata.md>) y odia a Faro Perdido." in text)
        assertFalse("entity:" in text || "@[" in text)
    }

    @Test
    fun `a copy of a deleted source has its id and name and no path`() {
        val kael = ref(EntityType.PC, 1)
        val gone = Uuid.parse("0197a000-0000-7000-8000-0000000000aa")
        h.contributors[2].stored +=
            PortablePart(
                kael,
                portableHeader {
                    items(
                        "sabe",
                        listOf(
                            PortableValue.Entry(
                                mapOf(
                                    "origen_id" to PortableValue.Text(gone.toString()),
                                    "nombre_origen" to PortableValue.Text("Gremio"),
                                    "copiado" to
                                        PortableValue.Moment(
                                            kotlin.time.Instant.parse("2026-01-20T21:15:00Z"),
                                        ),
                                ),
                            ),
                        ),
                    )
                },
                listOf(
                    PortableText(
                        "Lo que sabe",
                        "",
                        listOf(
                            io.github.ertyio.suiterol.core.entitygraph
                                .PortableCopy(null, gone, "Gremio", "Sal."),
                        ),
                    ),
                ),
            )
        h.contributors[0].stored += PortablePart(kael, portableHeader { text("nombre", "Kael") })

        val text = h.exportTexts().getValue("pjs/Kael.md")

        assertTrue("  - origen_id: $gone\n    nombre_origen: Gremio\n" in text)
        assertFalse("- origen: " in text)
        assertTrue("### Gremio\n\nSal." in text)
    }

    @Test
    fun `the export of an unknown campaign is the error of the porting and leaves nothing behind`() {
        val failing =
            object : io.github.ertyio.suiterol.features.portability.application.CampaignPorting by h.porting {
                override fun <T> run(
                    campaignId: Uuid,
                    block: (io.github.ertyio.suiterol.features.portability.application.PortingContext) -> T,
                ): T = throw NoSuchElementException("campaña desconocida")
            }

        val failure = runCatching { ExportCampaignPackage(failing, h.archives, h.frontMatter)(Uuid.generateV7()) }

        assertTrue(failure.exceptionOrNull() is NoSuchElementException)
        assertTrue(h.leftovers().isEmpty())
    }

    @Test
    fun `the download is named after the campaign as a safe file name`() {
        val exported = ExportCampaignPackage(h.porting, h.archives, h.frontMatter)(Uuid.generateV7())
        exported.close()

        assertEquals("La Costa Rota.zip", exported.fileName)
        assertTrue(h.leftovers().isEmpty())
    }
}
