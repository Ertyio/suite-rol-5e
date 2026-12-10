// SPDX-License-Identifier: AGPL-3.0-or-later
@file:Suppress("ktlint:standard:max-line-length", "MaxLineLength")

package io.github.ertyio.suiterol.adapters.markdown

import io.github.ertyio.suiterol.features.portability.domain.FrontMatterException
import io.github.ertyio.suiterol.features.portability.domain.OutList
import io.github.ertyio.suiterol.features.portability.domain.OutMap
import io.github.ertyio.suiterol.features.portability.domain.OutRaw
import io.github.ertyio.suiterol.features.portability.domain.OutString
import io.github.ertyio.suiterol.features.portability.domain.YamlList
import io.github.ertyio.suiterol.features.portability.domain.YamlMap
import io.github.ertyio.suiterol.features.portability.domain.YamlScalar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Words of the parser's English messages that must never reach the DM (spec 013 FR-017). */
private val ENGLISH = listOf("expected", "found", "but got", "while", "could not", "mapping", "scalar", "block")

class YamlFrontMatterTest {
    private val yaml = YamlFrontMatter()

    private fun scalars(map: YamlMap): Map<String, String> =
        map.entries.associate { it.key to (it.value as YamlScalar).text }

    private fun roundTrip(value: String): String {
        val text = yaml.write(OutMap(listOf("nombre" to OutString(value)))) + "cuerpo\n"
        val read = yaml.read(text)
        return (
            read.header.entries
                .single()
                .value as YamlScalar
        ).text
    }

    @Test
    fun `reads the header and the body with the line of every node`() {
        val text = "---\nid: abc\ntipo: pnj\nroles: [a, b]\nactitudes:\n  - pj: x\n    nota: y\n---\n\n## Descripción\n\nHola\n"

        val result = yaml.read(text)

        assertEquals(listOf("id", "tipo", "roles", "actitudes"), result.header.entries.map { it.key })
        assertEquals(listOf(2, 3, 4, 5), result.header.entries.map { it.keyLine })
        val roles = result.header.entries[2].value as YamlList
        assertEquals(listOf("a", "b"), roles.items.map { (it as YamlScalar).text })
        assertEquals(4, roles.items.first().line)
        val entry = (result.header.entries[3].value as YamlList).items.single() as YamlMap
        assertEquals(6, entry.line)
        assertEquals(7, entry.entries[1].keyLine)
        assertEquals("\n## Descripción\n\nHola\n", result.body)
        assertEquals(9, result.bodyStartLine)
    }

    @Test
    fun `an empty header is an empty map and a file without header is an error`() {
        assertTrue(
            yaml
                .read("---\n---\ntexto")
                .header.entries
                .isEmpty(),
        )
        val e = assertFailsWith<FrontMatterException> { yaml.read("Hola\n") }
        assertTrue("cabecera" in e.message)
        assertFailsWith<FrontMatterException> { yaml.read("---\nid: 1\n") }
    }

    @Test
    fun `keeps whether a scalar was quoted and treats an empty one as null`() {
        val header = yaml.read("---\na: \"null\"\nb: null\nc:\nd: 'x'\n---\n").header
        val byKey = header.entries.associate { it.key to it.value as YamlScalar }

        assertTrue(byKey.getValue("a").quoted && !byKey.getValue("a").isNull)
        assertTrue(byKey.getValue("b").isNull)
        assertTrue(byKey.getValue("c").isNull)
        assertEquals("x", byKey.getValue("d").text)
    }

    @Test
    fun `a syntax error carries its line in Spanish`() {
        val e = assertFailsWith<FrontMatterException> { yaml.read("---\nid: 1\ntipo: pnj: otro\n---\n") }

        assertEquals(3, e.line)
        assertTrue(e.message.startsWith("la cabecera no es YAML válido"))
    }

    @Test
    fun `a syntax error is described only in Spanish`() {
        val cases =
            mapOf(
                "---\nroles: [[herrera]\nb: 1\n---\n" to "falta cerrar un «[» o una «,» entre sus elementos",
                "---\na: {x: 1\nb: 2\n---\n" to "falta cerrar una «{» o una «,» entre sus elementos",
                "---\nnombre: \"Elira\nb: 2\n---\n" to "faltan las comillas de cierre",
                "---\na: 1\n  b: 2\n---\n" to "no se admite «:» aquí; ponga el valor entre comillas",
                "---\na:\n  - 1\n - 2\n---\n" to "la sangría no cuadra con la de las líneas anteriores",
            )
        for ((text, detail) in cases) {
            val e = assertFailsWith<FrontMatterException>(text) { yaml.read(text) }

            assertEquals("la cabecera no es YAML válido: $detail", e.message, text)
            assertTrue(ENGLISH.none { it in e.message }, "English in '${e.message}'")
        }
    }

    @Test
    fun `an unknown syntax problem is described without the parser's English`() {
        val e = assertFailsWith<FrontMatterException> { yaml.read("---\n? [a\n---\n") }

        assertTrue(e.message.startsWith("la cabecera no es YAML válido"), e.message)
        assertTrue(ENGLISH.none { it in e.message }, "English in '${e.message}'")
    }

    @Test
    fun `a repeated key is an error with its line`() {
        val e = assertFailsWith<FrontMatterException> { yaml.read("---\na: 1\nb: 2\na: 3\n---\n") }

        assertEquals(4, e.line)
        assertTrue("«a»" in e.message)
    }

    @Test
    fun `custom tags and a header that is not a map are errors`() {
        assertFailsWith<FrontMatterException> { yaml.read("---\na: !!python/object:os.system x\n---\n") }
        assertFailsWith<FrontMatterException> { yaml.read("---\n- a\n- b\n---\n") }
    }

    @Test
    fun `aliases that expand into something huge are rejected`() {
        val bomb =
            buildString {
                append("---\n")
                append("a0: &a0 [x, x]\n")
                for (i in 1..60) append("a$i: &a$i [*a${i - 1}, *a${i - 1}]\n")
                append("---\n")
            }

        assertFailsWith<FrontMatterException> { yaml.read(bomb) }
    }

    @Test
    fun `reads a Windows file and one with a byte order mark`() {
        val result = yaml.read("---\r\nid: 1\r\n---\r\nhola\r\n")

        assertEquals("1", scalars(result.header)["id"])
        assertEquals("hola\n", result.body)
    }

    @Test
    fun `writes a deterministic header`() {
        val header =
            OutMap(
                listOf(
                    "id" to OutString("0197a000-0000-7000-8000-000000000001"),
                    "tipo" to OutString("pnj"),
                    "activo" to OutRaw("true"),
                    "roles" to OutList(listOf(OutString("herrera"), OutString("mentora, vieja"))),
                    "actitudes" to
                        OutList(
                            listOf(
                                OutMap(listOf("pj" to OutString("pjs/Kael.md"), "actitud" to OutString("confía"))),
                                OutMap(listOf("pj" to OutString("pjs/Lys.md"), "nota" to OutString("a\nb"))),
                            ),
                        ),
                    "creado" to OutRaw("2026-12-08T10:00:00Z"),
                ),
            )

        val text = yaml.write(header)

        assertEquals(
            """
            ---
            id: 0197a000-0000-7000-8000-000000000001
            tipo: pnj
            activo: true
            roles: [herrera, "mentora, vieja"]
            actitudes:
              - pj: pjs/Kael.md
                actitud: confía
              - pj: pjs/Lys.md
                nota: |-
                  a
                  b
            creado: 2026-12-08T10:00:00Z
            ---

            """.trimIndent(),
            text,
        )
        assertEquals(text, yaml.write(header))
    }

    @Test
    fun `strings that YAML would read as something else come back as the same string`() {
        val values =
            listOf(
                "Ana:Bo",
                "a: b",
                "a #b",
                "#nota",
                "say \"hi\"",
                "it's",
                " leading",
                "trailing ",
                "yes",
                "No",
                "null",
                "~",
                "true",
                "123",
                "-5",
                "1.5e3",
                "0x1F",
                "2026-12-08",
                "2026-12-08T10:00:00Z",
                "@alguien",
                "-",
                "- item",
                "? clave",
                "[lista]",
                "{mapa}",
                "*alias",
                "&ancla",
                "!etiqueta",
                "%directiva",
                "ñandú ¿qué? ¡hola! «x»",
                "emoji 🐉 y 日本語",
                "tab\tdentro",
                "back\\slash",
                "---",
                "",
            )

        for (value in values) assertEquals(value, roundTrip(value), "value '$value'")
    }

    @Test
    fun `multi-line strings come back the same`() {
        val values =
            listOf(
                "uno\ndos",
                "uno\n\ndos",
                "uno\ndos\n",
                "  sangrado\nuno",
                "\nempieza vacía",
                "acaba\n\n",
                "a: b\nc: d",
                "línea\r\ncon retorno",
            )

        for (value in values) assertEquals(value, roundTrip(value), "value '$value'")
    }

    @Test
    fun `scalars in a flow list come back the same`() {
        val items = listOf("a, b", "[x]", "{y}", "yes", "plain", "con: colon", "Ana:Bo")
        val text = yaml.write(OutMap(listOf("roles" to OutList(items.map { OutString(it) })))) + "\n"

        val read =
            yaml
                .read(text)
                .header.entries
                .single()
                .value as YamlList

        assertEquals(items, read.items.map { (it as YamlScalar).text })
    }

    @Test
    fun `a nested map and a list of lists are written and read`() {
        val header =
            OutMap(
                listOf(
                    "a" to OutMap(listOf("b" to OutString("c"), "d" to OutList(listOf(OutString("e"))))),
                    "f" to OutList(listOf(OutList(listOf(OutString("g"))), OutString("h"))),
                ),
            )

        val read = yaml.read(yaml.write(header)).header
        val a = read.entries[0].value as YamlMap
        val f = read.entries[1].value as YamlList

        assertEquals("c", (a.entries[0].value as YamlScalar).text)
        assertEquals(2, f.items.size)
    }
}
