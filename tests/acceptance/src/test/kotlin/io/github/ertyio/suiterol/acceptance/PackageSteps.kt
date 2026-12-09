// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import java.net.URLDecoder
import java.util.UUID
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps that export a campaign and read the downloaded package (routes: plan 013 §2.6; format: plan §3). The
 * package is read with `java.util.zip`; a file is named by its path from the root of the package. Headers are
 * read as lines of text (no YAML library): a header "line" is a trimmed line without a leading list dash, so
 * `  - destino: pnjs/Varo.md` is the line `destino: pnjs/Varo.md` whatever the indentation the writer uses.
 */
class PackageSteps {
    private val state get() = world().portability

    // --- Export ---

    @Cuando("exporto la campaña {string}")
    fun exportCampaign(name: String) {
        val w = world()
        w.get("/api/campaigns/" + w.campaignId(name) + "/export")
        assertEquals(200, w.status, "the export of '$name' failed: ${w.body}")
        state.exports += readZip(w.bodyBytes)
        state.contentDisposition =
            w.response
                ?.headers
                ?.get("Content-Disposition")
                .orEmpty()
        Thread.sleep(CLOCK_TICK_MS)
    }

    @Entonces("la descarga se llama {string}")
    fun downloadIsNamed(expected: String) {
        val header = state.contentDisposition
        val encoded = Regex("""filename\*=UTF-8''([^;]+)""").find(header)?.groupValues?.get(1)
        val plain = Regex("""filename="([^"]*)"""").find(header)?.groupValues?.get(1)
        val actual = encoded?.let { URLDecoder.decode(it.replace("+", "%2B"), Charsets.UTF_8) } ?: plain
        assertEquals(expected, actual, "download name in '$header'")
        assertTrue(header.startsWith("attachment"), "the answer must be an attachment: '$header'")
    }

    // --- Files of the package ---

    @Entonces("el paquete tiene el fichero {string}")
    fun hasFile(path: String) = assertTrue(path in pack().keys, "no file '$path' in ${pack().keys}")

    @Entonces("el paquete no tiene el fichero {string}")
    fun lacksFile(path: String) = assertFalse(path in pack().keys, "file '$path' should not be in ${pack().keys}")

    @Entonces("el paquete no tiene la carpeta {string}")
    fun lacksFolder(folder: String) =
        assertTrue(pack().keys.none { it.startsWith("$folder/") }, "folder '$folder' should not be in ${pack().keys}")

    @Entonces("el paquete tiene los ficheros:")
    fun hasFiles(table: DataTable) = table.asList().forEach { hasFile(checkNotNull(it)) }

    @Entonces("el paquete tiene exactamente estos ficheros:")
    fun hasExactlyFiles(table: DataTable) =
        assertEquals(table.asList().filterNotNull().toSet(), pack().keys.toSet(), "files of the package")

    @Entonces("el paquete tiene en la carpeta {string} un fichero de {int} veces la letra {string} y la extensión .md")
    fun hasLongFile(
        folder: String,
        times: Int,
        letter: String,
    ) = hasFile("$folder/" + letter.repeat(times) + ".md")

    @Entonces("el fichero {string} del paquete tiene los mismos bytes que el fichero subido {string}")
    fun sameBytesAsUpload(
        path: String,
        uploaded: String,
    ) = assertContentEquals(
        checkNotNull(world().uploadedFiles[uploaded]) { "no file '$uploaded' uploaded" },
        checkNotNull(pack()[path]) { "no file '$path' in ${pack().keys}" },
        "bytes of '$path'",
    )

    @Entonces("el fichero {string} contiene {string}")
    fun fileContains(
        path: String,
        text: String,
    ) = assertTrue(pack().text(path).contains(text), "'$path' lacks '$text':\n${pack().text(path)}")

    @Entonces("el fichero {string} no contiene {string}")
    fun fileLacks(
        path: String,
        text: String,
    ) = assertFalse(pack().text(path).contains(text), "'$path' should not contain '$text':\n${pack().text(path)}")

    @Entonces("ningún fichero de texto del paquete contiene {string}")
    fun noFileContains(text: String) {
        val found =
            pack()
                .keys
                .filter {
                    it.endsWith(
                        ".md",
                    ) || it.endsWith(".json")
                }.filter { pack().text(it).contains(text) }
        assertTrue(found.isEmpty(), "'$text' found in $found")
    }

    @Entonces("el fichero {string} es un JSON con la clave {string}")
    fun fileIsJsonWithKey(
        path: String,
        key: String,
    ) = assertTrue(key in Json.parseToJsonElement(pack().text(path)).jsonObject.keys, "no key '$key' in '$path'")

    // --- Header ---

    @Entonces("la cabecera de {string} incluye la línea {string}")
    fun headerHasLine(
        path: String,
        line: String,
    ) = assertTrue(line in doc(path).headerEntries, "header of '$path' lacks '$line': ${doc(path).header}")

    @Entonces("la cabecera de {string} no incluye la línea {string}")
    fun headerLacksLine(
        path: String,
        line: String,
    ) = assertFalse(line in doc(path).headerEntries, "header of '$path' should not have '$line': ${doc(path).header}")

    @Entonces("la cabecera de {string} tiene la clave {string}")
    fun headerHasKey(
        path: String,
        key: String,
    ) = assertTrue(topKeys(path).contains(key), "header of '$path' lacks the key '$key': ${doc(path).header}")

    @Entonces("la cabecera de {string} no tiene la clave {string}")
    fun headerLacksKey(
        path: String,
        key: String,
    ) = assertFalse(
        topKeys(path).contains(key),
        "header of '$path' should not have the key '$key': ${doc(path).header}",
    )

    @Entonces("la cabecera de {string} tiene una línea que empieza por {string}")
    fun headerHasLineStartingWith(
        path: String,
        prefix: String,
    ) = assertTrue(doc(path).headerEntries.any { it.startsWith(prefix) }, "no line '$prefix…' in ${doc(path).header}")

    @Entonces("la cabecera de {string} no cita {string}")
    fun headerDoesNotCite(
        path: String,
        text: String,
    ) = assertTrue(doc(path).header.none { it.contains(text) }, "header of '$path' cites '$text': ${doc(path).header}")

    /** The `id` line of [path] is the id the API gives to the entity ([type] and [key] as in the other steps). */
    @Entonces("la cabecera de {string} lleva el id del elemento de tipo {string} {string}")
    fun headerHasId(
        path: String,
        type: String,
        key: String,
    ) = headerHasLine(path, "id: " + world().entityId(typeKey(type), key))

    /** [prefix] is the key with its colon (`origen_id:`): the line is the prefix, a space and the id. */
    @Entonces("la cabecera de {string} incluye la línea {string} con el id del elemento de tipo {string} {string}")
    fun headerHasLineWithId(
        path: String,
        prefix: String,
        type: String,
        key: String,
    ) = headerHasLine(path, "$prefix " + world().entityId(typeKey(type), key))

    /**
     * The list [key] of the header of [path] has an entry with the line [line] (e.g. `destino: pnjs/Elira.md`) and an
     * `id` that is a UUID (spec 013 FR-007, G04).
     */
    @Entonces("la cabecera de {string} tiene en {string} una entrada {string} con su id")
    fun headerHasLinkEntry(
        path: String,
        key: String,
        line: String,
    ) {
        val header = doc(path).header
        val entry = listEntries(header, key).firstOrNull { line in it }
        assertNotNull(entry, "no entry '$line' in '$key' of '$path': $header")
        val id = entry.firstOrNull { it.startsWith("id: ") }?.removePrefix("id: ")
        assertNotNull(id, "the entry '$line' in '$key' of '$path' has no id: $header")
        UUID.fromString(id)
    }

    /** The entries of the block list [key] of [header], each as its trimmed lines (`- ` removed from the first). */
    private fun listEntries(
        header: List<String>,
        key: String,
    ): List<List<String>> {
        val start = header.indexOfFirst { it == "$key:" }
        if (start < 0) return emptyList()
        val entries = mutableListOf<MutableList<String>>()
        for (raw in header.drop(start + 1).takeWhile { it.startsWith(" ") || it.startsWith("- ") }) {
            val line = raw.trim()
            if (line.startsWith(
                    "- ",
                )
            ) {
                entries += mutableListOf(line.removePrefix("- ").trim())
            } else {
                entries.lastOrNull()?.add(line)
            }
        }
        return entries
    }

    @Entonces("la cabecera de {string} no tiene ninguna línea que empiece por {string}")
    fun headerLacksLineStartingWith(
        path: String,
        prefix: String,
    ) = assertTrue(doc(path).headerEntries.none { it.startsWith(prefix) }, "a line '$prefix…' in ${doc(path).header}")

    @Entonces("la clave {string} de la cabecera de {string} es una fecha ISO 8601 en UTC")
    fun headerKeyIsInstant(
        key: String,
        path: String,
    ) {
        val line = doc(path).header.firstOrNull { it.startsWith("$key: ") }
        val value = assertNotNull(line, "no key '$key' in ${doc(path).header}").removePrefix("$key: ").trim('"', '\'')
        assertTrue(INSTANT.matches(value), "'$value' is not an ISO 8601 instant in UTC")
    }

    // --- Body ---

    @Entonces("las secciones de {string} son, en este orden:")
    fun sectionsAre(
        path: String,
        table: DataTable,
    ) = assertEquals(table.asList(), doc(path).sections().map { it.first }, "sections of '$path'")

    @Entonces("la sección {string} de {string} es {string}")
    fun sectionIs(
        heading: String,
        path: String,
        text: String,
    ) = assertEquals(text, section(path, heading), "section '$heading' of '$path'")

    @Entonces("la sección {string} de {string} contiene {string}")
    fun sectionContains(
        heading: String,
        path: String,
        text: String,
    ) = assertTrue(section(path, heading).contains(text), "section '$heading' of '$path' lacks '$text'")

    @Entonces("el texto de {string} antes de las secciones es {string}")
    fun preambleIs(
        path: String,
        text: String,
    ) = assertEquals(text, doc(path).preamble(), "text before the sections of '$path'")

    @Entonces("el fichero {string} tiene la línea {string}")
    fun bodyHasLine(
        path: String,
        line: String,
    ) = assertTrue(line in doc(path).body.split("\n"), "no line '$line' in the body of '$path':\n${doc(path).body}")

    @Entonces("el fichero {string} tiene un enlace a {string} con el texto {string}")
    fun fileLinksTo(
        path: String,
        target: String,
        text: String,
    ) = assertTrue(
        FileLink(text, target) in linksOf(pack().text(path), path),
        "no link [$text]($target) in '$path': ${linksOf(pack().text(path), path)}",
    )

    @Entonces("el fichero {string} no enlaza a {string}")
    fun fileDoesNotLinkTo(
        path: String,
        target: String,
    ) = assertTrue(linksOf(pack().text(path), path).none { it.target == target }, "'$path' links to '$target'")

    /** The section `Vínculos` has a line `- <reading>: [name](path)` whose link goes to [target]. */
    @Entonces("los vínculos de {string} incluyen {string} hacia {string}")
    fun linksSectionHas(
        path: String,
        reading: String,
        target: String,
    ) {
        val found = linkLines(path).any { (r, link) -> r == reading && link.target == target }
        assertTrue(found, "no '$reading' towards '$target' in the links of '$path': ${linkLines(path)}")
    }

    @Entonces("los vínculos de {string} no incluyen {string} hacia {string}")
    fun linksSectionLacks(
        path: String,
        reading: String,
        target: String,
    ) = assertFalse(
        linkLines(path).any { (r, link) -> r == reading && link.target == target },
        "'$reading' towards '$target' should not be in the links of '$path'",
    )

    /** In `Lo que sabe`, the subsection [name] is headed by a link to [target] and holds [text]. */
    @Entonces("la subsección {string} de {string} enlaza a {string} y dice {string}")
    fun copyLinks(
        name: String,
        path: String,
        target: String,
        text: String,
    ) {
        val (heading, content) = copySubsection(path, name)
        assertEquals(
            listOf(FileLink(name, target)),
            linksOf(heading, path),
            "link of the subsection '$name' of '$path'",
        )
        assertEquals(text, content, "text of the subsection '$name' of '$path'")
    }

    /** A copy whose source no longer exists is headed by its name, without a link. */
    @Entonces("la subsección {string} de {string} no enlaza a nada y dice {string}")
    fun copyWithoutLink(
        name: String,
        path: String,
        text: String,
    ) {
        val (heading, content) = copySubsection(path, name)
        assertEquals("### $name", heading, "heading of the subsection '$name' of '$path'")
        assertEquals(text, content, "text of the subsection '$name' of '$path'")
    }

    // --- Index of Campaña.md ---

    @Entonces("el índice de Campaña.md tiene los tipos, en este orden:")
    fun indexTypesAre(table: DataTable) {
        val index = indexLines()
        assertEquals(
            table.asList(),
            index.filter { it.startsWith("### ") }.map { it.removePrefix("### ") },
            "index types",
        )
    }

    @Entonces("bajo {string} el índice de Campaña.md lista, en este orden:")
    fun indexListsUnder(
        type: String,
        table: DataTable,
    ) {
        val lines = indexLines().dropWhile { it != "### $type" }.drop(1).takeWhile { !it.startsWith("### ") }
        assertEquals(
            table.asList(),
            linksOf(lines.joinToString("\n"), "Campaña.md").map { it.target },
            "index under '$type'",
        )
    }

    // --- Determinism and shared documents ---

    @Entonces(
        "los dos últimos paquetes exportados tienen los mismos ficheros, en el mismo orden, y los mismos contenidos",
    )
    fun lastTwoAreEqual() {
        val (first, second) = state.exports.takeLast(2)
        assertEquals(first.keys.toList(), second.keys.toList(), "files and order")
        first.forEach { (path, bytes) -> assertContentEquals(bytes, second.getValue(path), "contents of '$path'") }
    }

    /** Both packages are equal after replacing [renamed] by [original] in `Campaña.md`. */
    @Entonces(
        "el primer y el último paquete exportados son iguales salvo que la campaña se llama {string} y no {string}",
    )
    fun firstAndLastDifferOnlyInName(
        renamed: String,
        original: String,
    ) {
        val first = state.exports.first()
        val last = state.exports.last()
        assertEquals(first.keys.toList(), last.keys.toList(), "files and order")
        for ((path, bytes) in first) {
            val other = last.getValue(path)
            if (path == "Campaña.md") {
                assertEquals(String(bytes), String(other).replace(renamed, original), "Campaña.md")
            } else {
                assertContentEquals(bytes, other, "contents of '$path'")
            }
        }
    }

    @Entonces("{string} es el mismo en el primer y en el último paquete exportados")
    fun sameInFirstAndLast(path: String) =
        assertContentEquals(state.exports.first().getValue(path), state.exports.last().getValue(path), "'$path'")

    // --- Helpers ---

    private fun pack(): PackageEntries = checkNotNull(state.exports.lastOrNull()) { "no package exported yet" }

    private fun doc(path: String) = Document(pack().text(path))

    private fun topKeys(path: String): List<String> =
        doc(path)
            .header
            .filter {
                it.isNotEmpty() && !it.first().isWhitespace() && !it.startsWith("-")
            }.map { it.substringBefore(":") }

    private fun section(
        path: String,
        heading: String,
    ): String =
        assertNotNull(
            doc(path).sections().firstOrNull { it.first == heading.removePrefix("## ") },
            "no section '$heading' in '$path': ${doc(path).sections().map { it.first }}",
        ).second

    private fun linkLines(path: String): List<Pair<String, FileLink>> =
        section(path, LINKS_HEADING).lines().mapNotNull { line ->
            val match = Regex("""^- (.+?): (\[.*)$""").find(line.trim()) ?: return@mapNotNull null
            linksOf(match.groupValues[2], path).firstOrNull()?.let { match.groupValues[1] to it }
        }

    private fun copySubsection(
        path: String,
        name: String,
    ): Pair<String, String> {
        val parts = Regex("""(?m)^(### .*)$""").split(section(path, "Lo que sabe")).drop(1)
        val headings = Regex("""(?m)^(### .*)$""").findAll(section(path, "Lo que sabe")).map { it.value }.toList()
        val index = headings.indexOfFirst { it.contains(name) }
        assertTrue(index >= 0, "no subsection '$name' in 'Lo que sabe' of '$path': $headings")
        return headings[index] to parts[index].trim()
    }

    private fun indexLines(): List<String> =
        doc("Campaña.md")
            .sections()
            .first { it.first == "Índice" }
            .second
            .lines()
            .map { it.trim() }

    private companion object {
        const val CLOCK_TICK_MS = 5L
        const val LINKS_HEADING = "Vínculos (generado: se ignora al importar)"
        val INSTANT = Regex("""\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?Z""")
    }
}
