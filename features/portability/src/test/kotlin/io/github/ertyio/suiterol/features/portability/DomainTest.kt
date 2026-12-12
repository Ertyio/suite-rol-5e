// SPDX-License-Identifier: AGPL-3.0-or-later
@file:Suppress("ktlint:standard:max-line-length", "MaxLineLength")

package io.github.ertyio.suiterol.features.portability

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.portability.domain.FileNames
import io.github.ertyio.suiterol.features.portability.domain.InlineLinks
import io.github.ertyio.suiterol.features.portability.domain.LinkLookup
import io.github.ertyio.suiterol.features.portability.domain.LinkResolver
import io.github.ertyio.suiterol.features.portability.domain.MarkdownBody
import io.github.ertyio.suiterol.features.portability.domain.MentionTarget
import io.github.ertyio.suiterol.features.portability.domain.NameCandidate
import io.github.ertyio.suiterol.features.portability.domain.NamedEntity
import io.github.ertyio.suiterol.features.portability.domain.PackagePaths
import io.github.ertyio.suiterol.features.portability.domain.StoredMentions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class FileNamesTest {
    private fun id(n: Int) = Uuid.parse("0197a000-0000-7000-8000-%012d".format(n))

    @Test
    fun `forbidden characters become dashes and the edges are trimmed`() {
        assertEquals("Cala -Sur--Este", FileNames.clean("Cala <Sur>/Este"))
        assertEquals("Paso- Hueso", FileNames.clean("Paso: Hueso"))
        assertEquals("¿Quién-", FileNames.clean("¿Quién?"))
        assertEquals("Cueva-Honda-Fría", FileNames.clean("Cueva*Honda|Fría"))
        assertEquals("Norte-Sur", FileNames.clean("Norte\\Sur"))
        assertEquals("Isla Perdida", FileNames.clean(".Isla Perdida."))
        assertEquals("a-b-c", FileNames.clean("a\tb\u0001c"))
    }

    @Test
    fun `an empty name is sin nombre and a long one is cut to 100`() {
        assertEquals("sin nombre", FileNames.clean("..."))
        assertEquals("sin nombre", FileNames.clean("   "))
        assertEquals(100, FileNames.clean("n".repeat(120)).length)
        assertEquals("n".repeat(99), FileNames.clean("n".repeat(99) + " " + "x".repeat(30)))
    }

    @Test
    fun `the first words are cut at a word within 60 characters`() {
        assertEquals("Hay una sirena en la cala.", FileNames.firstWords("Hay una sirena en la cala."))
        assertEquals(
            "El faro se apagó hace tres noches y nadie sabe por qué, ni",
            FileNames.firstWords("El faro se apagó hace tres noches y nadie sabe por qué, ni siquiera el farero."),
        )
        assertEquals("a".repeat(60), FileNames.firstWords("a".repeat(80)))
        assertEquals("uno dos tres", FileNames.firstWords("uno\n  dos\ttres"))
    }

    @Test
    fun `homonyms take their disambiguator and a name still repeated gets a number in id order`() {
        val names =
            FileNames.assign(
                listOf(
                    NameCandidate(id(1), "Elira", "la herrera"),
                    NameCandidate(id(2), "elira", "la bruja"),
                    NameCandidate(id(3), "Ana/Bo"),
                    NameCandidate(id(4), "Ana:Bo"),
                    NameCandidate(id(5), "Ana-Bo"),
                    NameCandidate(id(6), "Sola"),
                ),
                ".md",
            )

        assertEquals("Elira (la herrera).md", names[id(1)])
        assertEquals("elira (la bruja).md", names[id(2)])
        assertEquals("Ana-Bo.md", names[id(3)])
        assertEquals("Ana-Bo (2).md", names[id(4)])
        assertEquals("Ana-Bo (3).md", names[id(5)])
        assertEquals("Sola.md", names[id(6)])
    }

    @Test
    fun `a homonym without disambiguator keeps the plain name and the first by id wins`() {
        val names =
            FileNames.assign(
                listOf(
                    NameCandidate(id(2), "Elira"),
                    NameCandidate(id(1), "Elira", "la herrera"),
                    NameCandidate(id(3), "Elira"),
                ),
                ".md",
            )

        assertEquals("Elira (la herrera).md", names[id(1)])
        assertEquals("Elira.md", names[id(2)])
        assertEquals("Elira (2).md", names[id(3)])
    }

    @Test
    fun `images keep their extension and repeated names get numbers`() {
        val names =
            FileNames.assign(
                listOf(NameCandidate(id(1), "mapa/norte"), NameCandidate(id(2), "MAPA-norte")),
                ".png",
            )

        assertEquals("mapa-norte.png", names[id(1)])
        assertEquals("MAPA-norte (2).png", names[id(2)])
    }
}

class PackagePathsTest {
    @Test
    fun `normalises and resolves`() {
        assertEquals("pnjs/Elira.md", PackagePaths.normalise("pnjs//./Elira.md"))
        assertEquals("pnjs/Elira.md", PackagePaths.normalise("a/../pnjs/Elira.md"))
        assertNull(PackagePaths.normalise("../fuera.md"))
        assertEquals(
            "ubicaciones/Puerto Gris.md",
            PackagePaths.resolve("pnjs/Varo.md", "../ubicaciones/Puerto Gris.md"),
        )
        assertEquals("pnjs/Elira.md", PackagePaths.resolve("pnjs/Varo.md", "Elira.md"))
        assertNull(PackagePaths.resolve("pnjs/Varo.md", "../../fuera.md"))
    }

    @Test
    fun `writes the path of a file relative to another`() {
        assertEquals("../pnjs/Elira.md", PackagePaths.relative("ubicaciones/Puerto Gris.md", "pnjs/Elira.md"))
        assertEquals("Varo.md", PackagePaths.relative("pnjs/Elira.md", "pnjs/Varo.md"))
        assertEquals("pnjs/Elira.md", PackagePaths.relative("Campaña.md", "pnjs/Elira.md"))
    }

    @Test
    fun `a destination with spaces or parentheses is written between angle brackets`() {
        assertEquals("pnjs/Elira.md", PackagePaths.destination("pnjs/Elira.md"))
        assertEquals("<pnjs/Elira (2).md>", PackagePaths.destination("pnjs/Elira (2).md"))
        assertEquals("<a b.md>", PackagePaths.destination("a b.md"))
    }

    @Test
    fun `decodes percent escapes and leaves invalid ones`() {
        assertEquals("Puerto Gris.md", PackagePaths.decodePercent("Puerto%20Gris.md"))
        assertEquals("Ñandú", PackagePaths.decodePercent("%C3%91and%C3%BA"))
        assertEquals("100%", PackagePaths.decodePercent("100%"))
        assertEquals("%zz", PackagePaths.decodePercent("%zz"))
    }
}

class MarkdownBodyTest {
    private val headings =
        setOf("Descripción", "Motivaciones", "Lo que sabe", "Vínculos (generado: se ignora al importar)")

    @Test
    fun `reads the preamble and the sections with their lines`() {
        val body = "\n![Retrato](../imagenes/a.png)\n\n## Descripción\n\nUno\ndos\n\n## Motivaciones\nTres\n\n## Otro\ncuatro\n"

        val parsed = MarkdownBody.parse(body, 10, headings, "Lo que sabe")

        assertEquals("![Retrato](../imagenes/a.png)", parsed.preamble)
        assertEquals(11, parsed.preambleLine)
        assertEquals(listOf("Descripción", "Motivaciones"), parsed.sections.map { it.heading })
        assertEquals("Uno\ndos", parsed.sections[0].markdown)
        assertEquals(15, parsed.sections[0].line)
        assertEquals("Tres\n\n## Otro\ncuatro", parsed.sections[1].markdown)
    }

    @Test
    fun `a line equal to a heading is escaped and unescaped`() {
        val text = "Vi esto:\n## Motivaciones\n\\## Descripción\n## Otro"

        val escaped = MarkdownBody.escape(text, headings)

        assertEquals("Vi esto:\n\\## Motivaciones\n\\\\## Descripción\n## Otro", escaped)
        val parsed = MarkdownBody.parse("## Descripción\n\n$escaped\n", 1, headings, null)
        assertEquals(listOf("Descripción"), parsed.sections.map { it.heading })
        assertEquals(text, parsed.sections.single().markdown)
    }

    @Test
    fun `the generated links section ends the text and is not a section of the entity`() {
        val body = "## Descripción\n\nHola\n\n## Vínculos (generado: se ignora al importar)\n\n- a: [b](c.md)\n"

        val parsed = MarkdownBody.parse(body, 1, headings, null)

        assertEquals("Hola", parsed.sections.first().markdown)
        assertEquals("- a: [b](c.md)", parsed.sections.last().markdown)
    }

    @Test
    fun `reads the copies of a section with their headings`() {
        val body =
            "## Lo que sabe\n\n### [Gremio](<../organizaciones/Gremio de Mercaderes.md>)\n\nSal\ny especias.\n\n### Casa vieja\n\n\\### no es título\n"

        val parsed = MarkdownBody.parse(body, 1, headings, "Lo que sabe")

        assertEquals(2, parsed.copies.size)
        assertEquals("Gremio", parsed.copies[0].name)
        assertEquals("../organizaciones/Gremio de Mercaderes.md", parsed.copies[0].destination)
        assertEquals("Sal\ny especias.", parsed.copies[0].markdown)
        assertEquals(3, parsed.copies[0].line)
        assertNull(parsed.copies[1].destination)
        assertEquals("Casa vieja", parsed.copies[1].name)
        assertEquals("### no es título", parsed.copies[1].markdown)
    }

    @Test
    fun `a copy escapes its own subheadings and headings of the format`() {
        val escaped = MarkdownBody.escape("a\n### b\n## Descripción", headings, subheadings = true)

        assertEquals("a\n\\### b\n\\## Descripción", escaped)
    }
}

class InlineLinksTest {
    private val elira = EntityRef(EntityType.NPC, Uuid.parse("0197a000-0000-7000-8000-000000000005"))
    private val puerto = EntityRef(EntityType.LOCATION, Uuid.parse("0197a000-0000-7000-8000-000000000002"))
    private val absent = Uuid.parse("0197a000-0000-7000-8000-0000000000ff")

    private fun resolver(self: EntityRef? = null): LinkResolver =
        LinkResolver(
            self = self,
            byId = { id ->
                when (id) {
                    elira.id -> NamedEntity(elira, "Elira")
                    puerto.id -> NamedEntity(puerto, "Puerto Gris")
                    else -> null
                }
            },
            byDestination = { destination ->
                when (destination.substringAfterLast('/')) {
                    "Elira.md" -> LinkLookup.Found(NamedEntity(elira, "Elira"))
                    "Puerto Gris.md" -> LinkLookup.Found(NamedEntity(puerto, "Puerto Gris"))
                    "Nada.md" -> LinkLookup.Absent
                    else -> LinkLookup.Other
                }
            },
        )

    @Test
    fun `export writes a link with the current name and a relative destination`() {
        val text = "Vive en ${StoredMentions.render(
            "Puerto Gris",
            puerto.id,
        )} y ${StoredMentions.render("Elira", elira.id)}."

        val exported =
            InlineLinks.export(text, "informacion/El faro.md") {
                when (it) {
                    puerto.id -> MentionTarget("Puerto Plata", "ubicaciones/Puerto Plata.md")
                    elira.id -> MentionTarget("Elira [la herrera]", "pnjs/Elira.md")
                    else -> null
                }
            }

        assertEquals(
            "Vive en [Puerto Plata](<../ubicaciones/Puerto Plata.md>) y [Elira \\[la herrera\\]](../pnjs/Elira.md).",
            exported,
        )
    }

    @Test
    fun `export leaves the name as plain text when the entity is not exported`() {
        val text = "Ver ${StoredMentions.render("Faro Perdido", absent)}. Y @[mal](entity:no-es-uuid)."

        assertEquals("Ver Faro Perdido. Y @[mal](entity:no-es-uuid).", InlineLinks.export(text, "pnjs/A.md") { null })
    }

    @Test
    fun `export writes the text the mention shows, whatever its kind`() {
        val own = StoredMentions.render("el puerto", puerto.id, ownText = true)
        val exported =
            InlineLinks.export("Vive en $own y en ${StoredMentions.render("Puerto Gris", puerto.id)}.", "pnjs/A.md") {
                MentionTarget("Puerto Gris", "ubicaciones/Puerto Gris.md")
            }
        assertEquals(
            "Vive en [el puerto](<../ubicaciones/Puerto Gris.md>) y en [Puerto Gris](<../ubicaciones/Puerto Gris.md>).",
            exported,
        )
    }

    @Test
    fun `import turns links to entity files and entity ids into tokens, by name or with their own text`() {
        val text =
            "Vive en [el puerto](<../ubicaciones/Puerto Gris.md>), en [PUERTO gris](../ubicaciones/Puerto Gris.md), " +
                "odia [la web](https://example.com) y a [Elira](entity:${elira.id}) o [la herrera](entity:${elira.id})."

        val imported = InlineLinks.import(text, resolver())

        assertEquals(
            "Vive en ${StoredMentions.render("el puerto", puerto.id, ownText = true)}, " +
                "en ${StoredMentions.render("Puerto Gris", puerto.id)}, " +
                "odia [la web](https://example.com) y a ${StoredMentions.render("Elira", elira.id)} " +
                "o ${StoredMentions.render("la herrera", elira.id, ownText = true)}.",
            imported.markdown,
        )
        assertEquals(emptyList(), imported.warnings)
    }

    @Test
    fun `a text equal to the name ignoring case and accents follows the name`() {
        val imported = InlineLinks.import("A [ÉLIRA](entity:${elira.id}).", resolver())

        assertEquals("A ${StoredMentions.render("Elira", elira.id)}.", imported.markdown)
    }

    @Test
    fun `an alias mark passes through the import unchanged`() {
        val text = "Es [la **Hermandad**]{.alias} y [x]{.alias}."

        val imported = InlineLinks.import(text, resolver())

        assertEquals(text, imported.markdown)
        assertEquals(emptyList(), imported.warnings)
    }

    @Test
    fun `stored mentions read and write the own text marker`() {
        val own = StoredMentions.render("la herrera", elira.id, ownText = true)
        assertEquals("@[la herrera](entity:${elira.id}?own)", own)
        val token = StoredMentions.parse("a $own b").single()
        assertEquals(true, token.ownText)
        assertEquals("la herrera", token.name)
        assertEquals(false, StoredMentions.parse(StoredMentions.render("Elira", elira.id)).single().ownText)
    }

    @Test
    fun `import leaves plain text and a warning for something absent`() {
        val text = "Uno @[Faro Perdido](entity:$absent)\ndos [Nada](../pnjs/Nada.md) y [x](entity:$absent)"

        val imported = InlineLinks.import(text, resolver())

        assertEquals("Uno Faro Perdido\ndos Nada y x", imported.markdown)
        assertEquals(listOf(0, 1, 1), imported.warnings.map { it.lineOffset })
        assertEquals(true, "Faro Perdido" in imported.warnings[0].message)
        assertEquals(true, "../pnjs/Nada.md" in imported.warnings[1].message)
    }

    @Test
    fun `import turns a link to the file itself into plain text and leaves images and other links`() {
        val text = "Soy [yo](../pnjs/Elira.md), ![retrato](../imagenes/a.png) y [ancla](#x) y [mail](mailto:a@b.c)"

        val imported = InlineLinks.import(text, resolver(self = elira))

        assertEquals("Soy yo, ![retrato](../imagenes/a.png) y [ancla](#x) y [mail](mailto:a@b.c)", imported.markdown)
    }

    @Test
    fun `finds links with nested brackets, parentheses and titles`() {
        val link = InlineLinks.linkAt("[a [b] c](<x (1).md>) y", 0)
        assertEquals("a [b] c", link?.label)
        assertEquals("x (1).md", link?.destination)
        assertEquals("x(1).md", InlineLinks.linkAt("[a](x(1).md)", 0)?.destination)
        assertEquals("x.md", InlineLinks.linkAt("[a](x.md \"título\")", 0)?.destination)
        assertNull(InlineLinks.linkAt("[a](x.md", 0))
        assertNull(InlineLinks.linkAt("[a] (x.md)", 0))
    }
}
